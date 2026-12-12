package io.github.marckuku.listentime.speech

import io.github.marckuku.listentime.core.media.EpisodeAudioSource
import io.github.marckuku.listentime.core.media.EpisodeMediaCache
import io.github.marckuku.listentime.core.media.PlaybackArbiter
import io.github.marckuku.listentime.core.media.PlaybackController
import io.github.marckuku.listentime.core.media.PlaybackPhase
import io.github.marckuku.listentime.core.model.ContentKind
import io.github.marckuku.listentime.core.protocol.XmlyTranscript
import io.github.marckuku.listentime.core.speech.ModelDownloadState
import io.github.marckuku.listentime.core.speech.TranscriptManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Automatically starts on-device transcription for the current audiobook episode when no official manuscript exists.
 *
 * Trigger rules:
 * - Only runs while the app is in the foreground with the screen awake (works both with MiniPlayer visible and inside
 *   the full player; no need to stay on the Transcript tab).
 * - Only triggers while an audiobook episode is actively playing (`wantsToPlay`), OR while the listener is on the
 *   Transcript tab (even if paused). Never triggers for music.
 * - Requires the offline speech pack to already be installed (never prompts or downloads automatically) and a local or
 *   already-active audio source (never charges extra listening time).
 * - Pauses auto-started transcription if the app stays in the background / screen-off for more than 15 seconds, while
 *   preserving partial cues so waking back into the app resumes cleanly. Manual transcriptions are never paused.
 */
class AutoTranscriptCoordinator(
    private val speech: TranscriptManager,
    private val playback: PlaybackController,
    private val arbiter: PlaybackArbiter,
    private val episodeCache: EpisodeMediaCache,
    private val transcriptApi: XmlyTranscript,
    private val scope: CoroutineScope,
) {
    private val foreground = MutableStateFlow(false)
    private val transcriptPageVisible = MutableStateFlow(false)

    private val manuscriptLock = Mutex()
    private val manuscriptCache = object : LinkedHashMap<String, String?>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String?>?): Boolean = size > MaxManuscriptCache
    }

    private var started = false
    private var evalJob: Job? = null
    private var backgroundPauseJob: Job? = null

    private data class EpisodeSignal(
        val albumId: String?,
        val trackId: String?,
        val wantsToPlay: Boolean,
        val readyStage: Boolean,
    )

    private data class TriggerSnapshot(
        val foreground: Boolean,
        val onTranscriptPage: Boolean,
        val autoEnabled: Boolean,
        val modelReady: Boolean,
        val activeKind: ContentKind?,
        val episode: EpisodeSignal,
    )

    fun start() {
        if (started) return
        started = true
        val episodeFlow = playback.state.map { state ->
            EpisodeSignal(
                albumId = state.selection?.album?.id,
                trackId = state.selection?.track?.id,
                wantsToPlay = state.wantsToPlay,
                readyStage = state.phase == PlaybackPhase.Buffering ||
                    state.phase == PlaybackPhase.Playing ||
                    state.phase == PlaybackPhase.Paused ||
                    state.phase == PlaybackPhase.Ended,
            )
        }.distinctUntilChanged()

        val modelReadyFlow = speech.models.state.map { it is ModelDownloadState.Ready }.distinctUntilChanged()
        val kindFlow = arbiter.nowPlaying.map { it.item?.let { item -> it.kind } }.distinctUntilChanged()

        scope.launch(Dispatchers.Default) {
            combine(
                combine(foreground, transcriptPageVisible, speech.autoTranscribe, ::Triple),
                combine(modelReadyFlow, kindFlow, episodeFlow, ::Triple),
            ) { left, right ->
                TriggerSnapshot(
                    foreground = left.first,
                    onTranscriptPage = left.second,
                    autoEnabled = left.third,
                    modelReady = right.first,
                    activeKind = right.second,
                    episode = right.third,
                )
            }.distinctUntilChanged().collect { snapshot ->
                handleSnapshot(snapshot)
            }
        }
    }

    fun onForegroundChanged(isForegroundAndInteractive: Boolean) {
        if (foreground.value == isForegroundAndInteractive) return
        foreground.value = isForegroundAndInteractive
        if (isForegroundAndInteractive) {
            backgroundPauseJob?.cancel()
            backgroundPauseJob = null
        } else {
            backgroundPauseJob?.cancel()
            backgroundPauseJob = scope.launch(Dispatchers.Default) {
                delay(BackgroundGraceMs)
                if (!foreground.value) {
                    speech.pauseAutoIfRunning()
                }
            }
        }
    }

    fun setTranscriptPageVisible(visible: Boolean) {
        transcriptPageVisible.value = visible
    }

    /**
     * Fetches the official manuscript for [trackId] and caches successful lookups (including `null` for episodes
     * without an official manuscript) so the coordinator and Transcript UI share one request.
     */
    suspend fun officialManuscript(trackId: String, forceRefresh: Boolean = false): String? {
        if (!forceRefresh) {
            manuscriptLock.withLock {
                if (manuscriptCache.containsKey(trackId)) return manuscriptCache[trackId]
            }
        }
        val fetched = transcriptApi.manuscript(trackId)
        manuscriptLock.withLock {
            manuscriptCache[trackId] = fetched
        }
        return fetched
    }

    private fun handleSnapshot(snapshot: TriggerSnapshot) {
        evalJob?.cancel()
        evalJob = null

        // Switching to music pauses any background auto-transcription for audiobooks.
        if (snapshot.activeKind == ContentKind.Song) {
            speech.pauseAutoIfRunning()
            return
        }

        if (!isEligible(snapshot)) return
        val albumId = snapshot.episode.albumId ?: return
        val trackId = snapshot.episode.trackId ?: return

        evalJob = scope.launch(Dispatchers.Default) {
            val debounceMs = if (snapshot.onTranscriptPage) TranscriptPageDebounceMs else PlaybackDebounceMs
            delay(debounceMs)
            evaluateAndStart(albumId, trackId)
        }
    }

    private fun isEligible(snapshot: TriggerSnapshot): Boolean {
        if (!snapshot.autoEnabled || !snapshot.foreground || !snapshot.modelReady) return false
        if (snapshot.activeKind == ContentKind.Song) return false
        val ep = snapshot.episode
        if (ep.albumId.isNullOrBlank() || ep.trackId.isNullOrBlank()) return false
        return ep.wantsToPlay || snapshot.onTranscriptPage
    }

    private suspend fun evaluateAndStart(albumId: String, trackId: String) {
        if (!speech.autoTranscribe.value || !foreground.value || !speech.models.isInstalled()) return
        if (arbiter.nowPlaying.value.item != null && arbiter.nowPlaying.value.kind == ContentKind.Song) return
        val currentSelection = playback.state.value.selection ?: return
        if (currentSelection.album.id != albumId || currentSelection.track.id != trackId) return
        if (!playback.state.value.wantsToPlay && !transcriptPageVisible.value) return
        if (speech.isRunning(trackId) || speech.isAutoSuppressed(trackId)) return

        val alreadyComplete = withContext(Dispatchers.IO) { speech.hasCompletedTranscript(trackId) }
        if (alreadyComplete) return

        val audio = playback.transcriptAudioSource(albumId, trackId, episodeCache) ?: return

        val official = try {
            officialManuscript(trackId)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Network/API error: do not auto-transcribe; let the transcript screen offer manual retry.
            return
        }
        if (official != null) return

        // Re-verify foreground, selection, and audio availability after network check before starting CPU work.
        if (!speech.autoTranscribe.value || !foreground.value || !speech.models.isInstalled()) return
        val latestState = playback.state.value
        val latestSelection = latestState.selection ?: return
        if (latestSelection.album.id != albumId || latestSelection.track.id != trackId) return
        if (!latestState.wantsToPlay && !transcriptPageVisible.value) return
        if (speech.isRunning(trackId) || speech.isAutoSuppressed(trackId)) return

        val freshAudio = playback.transcriptAudioSource(albumId, trackId, episodeCache) ?: audio
        val anchorMs = latestState.positionMs
        when (freshAudio) {
            is EpisodeAudioSource.LocalFile -> speech.transcribeFile(
                albumId = albumId,
                trackId = trackId,
                file = freshAudio.file,
                anchorPositionMs = anchorMs,
                manual = false,
            )
            is EpisodeAudioSource.CachedStream -> speech.transcribeDataSource(
                albumId = albumId,
                trackId = trackId,
                anchorPositionMs = anchorMs,
                manual = false,
                sourceFactory = { episodeCache.openMediaDataSource(freshAudio.cacheKey, freshAudio.url) },
            )
        }
    }

    companion object {
        private const val PlaybackDebounceMs = 1_500L
        private const val TranscriptPageDebounceMs = 250L
        private const val BackgroundGraceMs = 15_000L
        private const val MaxManuscriptCache = 32
    }
}
