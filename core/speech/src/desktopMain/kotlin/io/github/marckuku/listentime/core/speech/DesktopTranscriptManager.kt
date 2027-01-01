package io.github.marckuku.listentime.core.speech

import io.github.marckuku.listentime.core.ai.AiSettingsStore
import io.github.marckuku.listentime.core.ai.LlmClient
import io.github.marckuku.listentime.core.data.AppDirectories
import io.github.marckuku.listentime.core.data.KeyValueStore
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

/**
 * Desktop coordinator for on-device audiobook transcription, on-demand ASR model/runtime pack lifecycle,
 * cached generated transcripts, per-album glossaries, and LLM transcript refinement.
 */
class DesktopTranscriptManager(
    directories: AppDirectories,
    private val prefs: KeyValueStore,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    val aiSettings: AiSettingsStore? = null,
    val aiClient: LlmClient? = null,
) {
    val models = DesktopSpeechModelManager(
        directory = File(directories.dataDir, SpeechModelAssets.ModelDirRelPath),
        scope = scope,
    )
    val glossaries = AlbumGlossaryStore(File(directories.dataDir, "speech/glossaries.json"))
    val store = GeneratedTranscriptStore(File(directories.dataDir, "speech/transcripts"))

    private val transcriber = DesktopSherpaTranscriber(File(directories.cacheDir, "speech-pcm-tmp"))
    private val mutableAutoTranscribe = MutableStateFlow(prefs.getBoolean(AutoTranscribeKey, false))
    val autoTranscribe: StateFlow<Boolean> = mutableAutoTranscribe.asStateFlow()

    private val lock = Any()
    private var activeJob: Job? = null
    private var activeTrack: String? = null
    private var activeAlbumId: String? = null
    private var activeIsManual: Boolean = false
    private var activeLatestCues: List<TranscriptCue> = emptyList()
    private var activeLatestRanges: List<TimeRange> = emptyList()
    private var activeLatestDurationMs: Long = 0L
    private var idleReleaseJob: Job? = null
    private val suppressedAutoTracks = HashSet<String>()
    private val failedAutoTracks = HashSet<String>()

    private val refineLock = Any()
    private val refineJobs = HashMap<String, Job>()
    private val refinePendingTracks = HashSet<String>()
    private val mutableRefineStates = MutableStateFlow<Map<String, TranscriptRefineState>>(emptyMap())
    val refiningStates: StateFlow<Map<String, TranscriptRefineState>> = mutableRefineStates.asStateFlow()

    private val extractLock = Any()
    private val extractJobs = HashMap<String, Job>()
    private val mutableExtractStates = MutableStateFlow<Map<String, GlossaryExtractState>>(emptyMap())
    val glossaryExtractStates: StateFlow<Map<String, GlossaryExtractState>> = mutableExtractStates.asStateFlow()

    private val mutableStates = MutableStateFlow<Map<String, EpisodeTranscriptionState>>(emptyMap())
    val states: StateFlow<Map<String, EpisodeTranscriptionState>> = mutableStates.asStateFlow()

    fun setAutoTranscribe(enabled: Boolean) {
        if (enabled && !prefs.getBoolean(AutoTranscribePromptedKey, false)) {
            prefs.edit { putBoolean(AutoTranscribePromptedKey, true) }
        }
        if (mutableAutoTranscribe.value == enabled) return
        mutableAutoTranscribe.value = enabled
        prefs.edit { putBoolean(AutoTranscribeKey, enabled) }
        if (!enabled) pauseAutoIfRunning()
    }

    fun shouldPromptAutoTranscribe(): Boolean =
        !mutableAutoTranscribe.value && !prefs.getBoolean(AutoTranscribePromptedKey, false)

    fun markAutoTranscribePrompted() {
        if (!prefs.getBoolean(AutoTranscribePromptedKey, false)) {
            prefs.edit { putBoolean(AutoTranscribePromptedKey, true) }
        }
    }

    fun isAutoSuppressed(trackId: String): Boolean = synchronized(lock) {
        trackId in suppressedAutoTracks || trackId in failedAutoTracks
    }

    fun isRunning(trackId: String): Boolean = synchronized(lock) { activeTrack == trackId }

    fun loadCached(trackId: String): GeneratedTranscript? {
        val current = mutableStates.value[trackId]
        if (current is EpisodeTranscriptionState.Ready) return current.transcript
        if (current is EpisodeTranscriptionState.Running) return null
        val saved = store.read(trackId) ?: return null
        setState(trackId, EpisodeTranscriptionState.Ready(saved))
        return saved
    }

    /**
     * Transcribes an episode using an already-downloaded file or by waiting calmly for playback's local
     * [resolveLocalAudioFile] stream cache to complete (zero extra listening-time charges or network requests).
     */
    fun transcribeEpisode(
        albumId: String,
        trackId: String,
        anchorPositionMs: Long,
        manual: Boolean = true,
        resetExisting: Boolean = false,
        albumTitle: String = "",
        episodeTitle: String = "",
        albumIntro: String? = null,
        resolveLocalAudioFile: suspend () -> File?,
    ) {
        val paths = models.modelPaths()
        if (paths == null || !models.prepareNativeRuntime()) {
            setState(trackId, EpisodeTranscriptionState.Failed(TranscriptError.ModelMissing))
            return
        }

        val existing = if (resetExisting) null else store.read(trackId)
        if (existing != null && existing.complete) {
            setState(trackId, EpisodeTranscriptionState.Ready(existing))
            return
        }

        synchronized(lock) {
            if (manual) {
                suppressedAutoTracks.remove(trackId)
                failedAutoTracks.remove(trackId)
            }
            if (activeTrack == trackId && activeJob?.isActive == true) {
                if (manual) activeIsManual = true
                return
            }
            cancelLocked(suppressForUser = false)
            idleReleaseJob?.cancel()
            idleReleaseJob = null
            activeTrack = trackId
            activeAlbumId = albumId
            activeIsManual = manual
            activeLatestCues = existing?.cues.orEmpty()
            activeLatestRanges = existing?.coveredRanges.orEmpty()
            activeLatestDurationMs = existing?.durationMs ?: 0L
            setState(
                trackId,
                EpisodeTranscriptionState.Running(
                    cues = existing?.cues.orEmpty(),
                    waitingForAudio = true,
                    refinedCues = existing?.refinedCues.orEmpty(),
                    refinedRanges = existing?.refinedRanges.orEmpty(),
                ),
            )
            lateinit var launched: Job
            launched = scope.launch(Dispatchers.IO) {
                try {
                    val audioFile = resolveLocalAudioFile()
                    if (audioFile == null || !audioFile.isFile) {
                        if (!manual) synchronized(lock) { failedAutoTracks += trackId }
                        setState(trackId, EpisodeTranscriptionState.Failed(TranscriptError.AudioUnavailable))
                        return@launch
                    }
                    setState(
                        trackId,
                        EpisodeTranscriptionState.Running(
                            cues = existing?.cues.orEmpty(),
                            waitingForAudio = false,
                            refinedCues = existing?.refinedCues.orEmpty(),
                            refinedRanges = existing?.refinedRanges.orEmpty(),
                        ),
                    )
                    val result = transcriber.transcribeFile(
                        paths = paths,
                        audioFile = audioFile,
                        anchorPositionMs = anchorPositionMs,
                        existingCues = existing?.cues.orEmpty(),
                        existingRanges = existing?.coveredRanges.orEmpty(),
                        existingDurationMs = existing?.durationMs ?: 0L,
                        glossaryProvider = { glossaries.entriesFor(albumId) },
                    ) { progress ->
                        synchronized(lock) {
                            if (activeTrack == trackId) {
                                activeLatestCues = progress.cues
                                activeLatestRanges = progress.coveredRanges
                                activeLatestDurationMs = progress.durationMs
                            }
                        }
                        val currentRefined = currentRefinedFor(trackId)
                        if (progress.flushToDisk && progress.cues.isNotEmpty()) {
                            store.save(
                                GeneratedTranscript(
                                    trackId = trackId,
                                    albumId = albumId,
                                    cues = progress.cues,
                                    updatedAtMs = System.currentTimeMillis(),
                                    complete = false,
                                    durationMs = progress.durationMs,
                                    coveredRanges = progress.coveredRanges,
                                    refinedCues = currentRefined.first,
                                    refinedRanges = currentRefined.second,
                                ),
                            )
                        }
                        setState(
                            trackId,
                            EpisodeTranscriptionState.Running(
                                cues = progress.cues,
                                waitingForAudio = false,
                                refinedCues = currentRefined.first,
                                refinedRanges = currentRefined.second,
                            ),
                        )
                    }
                    val currentRefined = currentRefinedFor(trackId)
                    val finalTranscript = GeneratedTranscript(
                        trackId = trackId,
                        albumId = albumId,
                        cues = result.cues,
                        updatedAtMs = System.currentTimeMillis(),
                        complete = result.complete,
                        durationMs = result.durationMs,
                        coveredRanges = result.coveredRanges,
                        refinedCues = currentRefined.first,
                        refinedRanges = currentRefined.second,
                    )
                    if (result.cues.isNotEmpty() || result.complete) {
                        store.save(finalTranscript)
                    }
                    setState(trackId, EpisodeTranscriptionState.Ready(finalTranscript))
                    if (aiSettings?.config?.value?.let { it.isConfigured && it.asrRefineAutoEnabled } == true &&
                        finalTranscript.cues.isNotEmpty()
                    ) {
                        refineEpisode(
                            albumId = albumId,
                            albumTitle = albumTitle,
                            trackId = trackId,
                            episodeTitle = episodeTitle,
                            albumIntro = albumIntro,
                            resetExisting = false,
                            skipIfActive = true,
                        )
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (io: IOException) {
                    if (!manual) synchronized(lock) { failedAutoTracks += trackId }
                    setState(trackId, EpisodeTranscriptionState.Failed(TranscriptError.DecodeFailed))
                } catch (_: Throwable) {
                    if (!manual) synchronized(lock) { failedAutoTracks += trackId }
                    setState(trackId, EpisodeTranscriptionState.Failed(TranscriptError.RecognitionFailed))
                } finally {
                    synchronized(lock) {
                        if (activeJob === launched) {
                            activeJob = null
                            activeTrack = null
                            activeAlbumId = null
                            activeIsManual = false
                            scheduleIdleReleaseLocked()
                        }
                    }
                }
            }
            activeJob = launched
        }
    }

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
        cancelRefine(trackId)
        synchronized(lock) {
            suppressedAutoTracks += trackId
            if (activeTrack == trackId) cancelLocked(suppressForUser = true)
        }
        store.delete(trackId)
        setState(trackId, EpisodeTranscriptionState.Idle)
    }

    fun clearAllTranscripts() {
        cancelAllRefines()
        cancel(byUser = false)
        store.clearAll()
        mutableStates.value = emptyMap()
    }

    fun deleteModel() {
        cancel(byUser = false)
        scope.launch(Dispatchers.IO) {
            transcriber.release()
            models.deleteModel()
        }
    }

    fun refineEpisode(
        albumId: String,
        albumTitle: String,
        trackId: String,
        episodeTitle: String = "",
        albumIntro: String? = null,
        resetExisting: Boolean = true,
        skipIfActive: Boolean = false,
    ) {
        val client = aiClient ?: return
        val cfg = aiSettings?.config?.value ?: return
        if (!cfg.isConfigured) return
        val currentState = mutableStates.value[trackId]
        val activelyDecoding = currentState is EpisodeTranscriptionState.Running && !currentState.waitingForAudio
        if (resetExisting && activelyDecoding) return
        val base = snapshotForRefine(trackId) ?: return
        if (base.cues.isEmpty()) return

        synchronized(refineLock) {
            if (skipIfActive && refineJobs[trackId]?.isActive == true) {
                refinePendingTracks += trackId
                return
            }
            refinePendingTracks -= trackId
            val initialUnrefined = if (resetExisting) {
                base.cues.sortedBy { it.startMs }
            } else {
                TranscriptCueAlignment.unrefinedCues(base.cues, base.refinedCues)
            }
            if (initialUnrefined.isEmpty()) return
            refineJobs[trackId]?.cancel()
            val totalRaw = base.cues.size
            val initialDone = if (resetExisting) 0 else TranscriptCueAlignment.countRefinedRawCues(base.cues, base.refinedCues)
            setRefineState(trackId, TranscriptRefineState.Running(refinedCues = initialDone, totalCues = totalRaw, refinedUpToMs = 0L))
            lateinit var launched: Job
            launched = scope.launch(Dispatchers.IO) {
                try {
                    if (resetExisting) clearRefined(trackId)
                    var batchesDone = 0
                    var pendingReset = resetExisting
                    while (true) {
                        val latest = snapshotForRefine(trackId) ?: break
                        val targets = if (pendingReset) {
                            latest.cues.sortedBy { it.startMs }
                        } else {
                            TranscriptCueAlignment.unrefinedCues(latest.cues, latest.refinedCues)
                        }
                        val existingRefined = if (pendingReset) emptyList() else latest.refinedCues
                        pendingReset = false
                        if (targets.isEmpty()) {
                            val keepGoing = synchronized(refineLock) {
                                val hadPending = refinePendingTracks.remove(trackId)
                                val snap = if (hadPending) snapshotForRefine(trackId) else null
                                val hasMore = snap != null &&
                                    TranscriptCueAlignment.unrefinedCues(snap.cues, snap.refinedCues).isNotEmpty()
                                if (hasMore) true else {
                                    if (refineJobs[trackId] === launched) refineJobs.remove(trackId)
                                    false
                                }
                            }
                            if (keepGoing) continue
                            break
                        }
                        val batches = TranscriptRefiner.splitBatches(targets, existingRefined)
                        for (batch in batches) {
                            val liveBefore = snapshotForRefine(trackId) ?: latest
                            val contextPrefix = liveBefore.refinedCues
                                .filter { it.endMs <= batch.first().startMs + 500L }
                                .takeLast(TranscriptRefiner.ContextOverlap)
                            val result = TranscriptRefiner.refineBatch(
                                client = client,
                                albumTitle = albumTitle,
                                episodeTitle = episodeTitle,
                                albumIntro = albumIntro,
                                glossary = glossaries.entriesFor(albumId),
                                contextPrefix = contextPrefix,
                                batchCues = batch,
                            ).getOrElse { err ->
                                if (err is CancellationException) throw err
                                setRefineState(trackId, TranscriptRefineState.Failed(err.message?.trim()?.take(80)))
                                return@launch
                            }
                            val refreshed = commitRefinedBatch(trackId, result.cues) ?: snapshotForRefine(trackId)
                            batchesDone++
                            if (refreshed != null) {
                                val doneNow = TranscriptCueAlignment.countRefinedRawCues(refreshed.cues, refreshed.refinedCues)
                                setRefineState(
                                    trackId,
                                    TranscriptRefineState.Running(
                                        refinedCues = doneNow,
                                        totalCues = refreshed.cues.size,
                                        refinedUpToMs = result.coveredRange.endMs,
                                    ),
                                )
                            }
                        }
                        val keepGoing = synchronized(refineLock) {
                            val hadPending = refinePendingTracks.remove(trackId)
                            val snap = if (hadPending) snapshotForRefine(trackId) else null
                            val hasMore = snap != null &&
                                TranscriptCueAlignment.unrefinedCues(snap.cues, snap.refinedCues).isNotEmpty()
                            if (hasMore) true else {
                                if (refineJobs[trackId] === launched) refineJobs.remove(trackId)
                                false
                            }
                        }
                        if (!keepGoing) break
                    }
                    val finalSnap = snapshotForRefine(trackId)
                    if (batchesDone > 0 && finalSnap != null) {
                        val finalDone = TranscriptCueAlignment.countRefinedRawCues(finalSnap.cues, finalSnap.refinedCues)
                        setRefineState(trackId, TranscriptRefineState.Completed(finalDone, finalSnap.cues.size))
                    } else {
                        setRefineState(trackId, TranscriptRefineState.Idle)
                    }
                } catch (cancelled: CancellationException) {
                    setRefineState(trackId, TranscriptRefineState.Idle)
                    throw cancelled
                } catch (err: Throwable) {
                    setRefineState(trackId, TranscriptRefineState.Failed(err.message?.trim()?.take(80)))
                } finally {
                    synchronized(refineLock) {
                        if (refineJobs[trackId] === launched) refineJobs.remove(trackId)
                    }
                }
            }
            refineJobs[trackId] = launched
        }
    }

    fun cancelRefine(trackId: String) {
        synchronized(refineLock) {
            refinePendingTracks.remove(trackId)
            refineJobs.remove(trackId)?.cancel()
        }
        setRefineState(trackId, TranscriptRefineState.Idle)
    }

    fun dismissRefineNotice(trackId: String) {
        synchronized(refineLock) {
            val cur = mutableRefineStates.value[trackId]
            if (cur is TranscriptRefineState.Completed || cur is TranscriptRefineState.Failed) {
                setRefineState(trackId, TranscriptRefineState.Idle)
            }
        }
    }

    fun startExtractGlossaryFromAlbum(
        albumId: String,
        albumTitle: String,
        albumIntro: String?,
        includeImages: Boolean = false,
        fetchRichIntro: suspend () -> String?,
    ) {
        if (albumId.isBlank()) return
        val client = aiClient ?: return
        val cfg = aiSettings?.config?.value ?: return
        if (!cfg.isConfigured) return
        synchronized(extractLock) {
            if (extractJobs[albumId]?.isActive == true) return
            setExtractState(albumId, GlossaryExtractState.Running)
            lateinit var launched: Job
            launched = scope.launch(Dispatchers.IO) {
                try {
                    val richHtml = runCatching { fetchRichIntro() }.getOrNull()
                    val result = DesktopAlbumGlossaryExtractor.extractFromAlbum(
                        client = client,
                        albumTitle = albumTitle,
                        albumIntro = albumIntro,
                        richIntroHtml = richHtml,
                        existing = glossaries.entriesFor(albumId),
                        includeImages = includeImages,
                    )
                    result.fold(
                        onSuccess = { extracted ->
                            val added = glossaries.mergeExtractedEntries(albumId, albumTitle, extracted)
                            setExtractState(albumId, GlossaryExtractState.Completed(added))
                        },
                        onFailure = { err ->
                            if (err is CancellationException) throw err
                            setExtractState(albumId, GlossaryExtractState.Failed(err.message?.trim()?.take(80)))
                        },
                    )
                } catch (cancelled: CancellationException) {
                    setExtractState(albumId, GlossaryExtractState.Idle)
                    throw cancelled
                } catch (err: Throwable) {
                    setExtractState(albumId, GlossaryExtractState.Failed(err.message?.trim()?.take(80)))
                } finally {
                    synchronized(extractLock) {
                        if (extractJobs[albumId] === launched) extractJobs.remove(albumId)
                    }
                }
            }
            extractJobs[albumId] = launched
        }
    }

    fun dismissGlossaryExtractNotice(albumId: String) {
        synchronized(extractLock) {
            val cur = mutableExtractStates.value[albumId]
            if (cur is GlossaryExtractState.Completed || cur is GlossaryExtractState.Failed) {
                setExtractState(albumId, GlossaryExtractState.Idle)
            }
        }
    }

    suspend fun shutdown() {
        cancelAllRefines()
        cancel(byUser = false)
        models.cancelDownload()
        runCatching { transcriber.release() }
    }

    private fun cancelLocked(suppressForUser: Boolean) {
        val trackId = activeTrack
        val albumId = activeAlbumId
        val cues = activeLatestCues
        val ranges = activeLatestRanges
        val durationMs = activeLatestDurationMs
        activeJob?.cancel()
        activeJob = null
        activeTrack = null
        activeAlbumId = null
        activeIsManual = false
        if (trackId != null) {
            if (suppressForUser) suppressedAutoTracks += trackId
            if (cues.isNotEmpty() && albumId != null) {
                val refined = currentRefinedFor(trackId)
                val partial = GeneratedTranscript(
                    trackId = trackId,
                    albumId = albumId,
                    cues = cues,
                    updatedAtMs = System.currentTimeMillis(),
                    complete = false,
                    durationMs = durationMs,
                    coveredRanges = ranges,
                    refinedCues = refined.first,
                    refinedRanges = refined.second,
                )
                store.save(partial)
                setState(trackId, EpisodeTranscriptionState.Ready(partial))
            } else {
                val saved = store.read(trackId)
                setState(trackId, if (saved != null) EpisodeTranscriptionState.Ready(saved) else EpisodeTranscriptionState.Idle)
            }
        }
        scheduleIdleReleaseLocked()
    }

    private fun scheduleIdleReleaseLocked() {
        idleReleaseJob?.cancel()
        idleReleaseJob = scope.launch(Dispatchers.IO) {
            delay(IdleReleaseDelayMs)
            val stillIdle = synchronized(lock) { activeJob == null }
            if (stillIdle) {
                runCatching { transcriber.release() }
            }
        }
    }

    private fun cancelAllRefines() {
        synchronized(refineLock) {
            refinePendingTracks.clear()
            refineJobs.values.forEach { it.cancel() }
            refineJobs.clear()
        }
        mutableRefineStates.value = emptyMap()
    }

    private fun currentRefinedFor(trackId: String): Pair<List<TranscriptCue>, List<TimeRange>> {
        val cur = mutableStates.value[trackId]
        return when (cur) {
            is EpisodeTranscriptionState.Ready -> cur.transcript.refinedCues to cur.transcript.refinedRanges
            is EpisodeTranscriptionState.Running -> cur.refinedCues to cur.refinedRanges
            else -> {
                val saved = store.read(trackId)
                (saved?.refinedCues.orEmpty()) to (saved?.refinedRanges.orEmpty())
            }
        }
    }

    private fun snapshotForRefine(trackId: String): GeneratedTranscript? {
        return when (val cur = mutableStates.value[trackId]) {
            is EpisodeTranscriptionState.Ready -> cur.transcript
            is EpisodeTranscriptionState.Running -> {
                val saved = store.read(trackId)
                val albumId = synchronized(lock) { if (activeTrack == trackId) activeAlbumId else null }
                    ?: saved?.albumId.orEmpty()
                val durationMs = synchronized(lock) { if (activeTrack == trackId) activeLatestDurationMs else 0L }
                    .takeIf { it > 0L } ?: saved?.durationMs ?: 0L
                val ranges = synchronized(lock) { if (activeTrack == trackId) activeLatestRanges else emptyList() }
                    .ifEmpty { saved?.coveredRanges.orEmpty() }
                GeneratedTranscript(
                    trackId = trackId,
                    albumId = albumId,
                    cues = cur.cues,
                    updatedAtMs = System.currentTimeMillis(),
                    complete = false,
                    durationMs = durationMs,
                    coveredRanges = ranges,
                    refinedCues = cur.refinedCues,
                    refinedRanges = cur.refinedRanges,
                )
            }
            else -> store.read(trackId)
        }
    }

    private fun clearRefined(trackId: String) {
        val saved = store.read(trackId)
        if (saved != null) {
            store.save(saved.copy(refinedCues = emptyList(), refinedRanges = emptyList(), updatedAtMs = System.currentTimeMillis()))
        }
        when (val cur = mutableStates.value[trackId]) {
            is EpisodeTranscriptionState.Ready -> setState(
                trackId,
                EpisodeTranscriptionState.Ready(cur.transcript.copy(refinedCues = emptyList(), refinedRanges = emptyList())),
            )
            is EpisodeTranscriptionState.Running -> setState(
                trackId,
                cur.copy(refinedCues = emptyList(), refinedRanges = emptyList()),
            )
            else -> Unit
        }
    }

    private fun commitRefinedBatch(trackId: String, incomingRefinedCues: List<TranscriptCue>): GeneratedTranscript? {
        val base = snapshotForRefine(trackId) ?: return null
        val mergedRefined = TranscriptCueAlignment.mergeRefinedCues(base.refinedCues, incomingRefinedCues)
        val mergedRanges = TranscriptCueAlignment.rangesFromCues(mergedRefined)
        val updated = base.copy(
            refinedCues = mergedRefined,
            refinedRanges = mergedRanges,
            updatedAtMs = System.currentTimeMillis(),
        )
        store.save(updated)
        when (val cur = mutableStates.value[trackId]) {
            is EpisodeTranscriptionState.Ready -> setState(trackId, EpisodeTranscriptionState.Ready(updated))
            is EpisodeTranscriptionState.Running -> setState(
                trackId,
                cur.copy(refinedCues = mergedRefined, refinedRanges = mergedRanges),
            )
            else -> setState(trackId, EpisodeTranscriptionState.Ready(updated))
        }
        return updated
    }

    private fun setState(trackId: String, state: EpisodeTranscriptionState) {
        val next = mutableStates.value.toMutableMap()
        if (state is EpisodeTranscriptionState.Idle) next.remove(trackId) else next[trackId] = state
        mutableStates.value = next
    }

    private fun setRefineState(trackId: String, state: TranscriptRefineState) {
        val next = mutableRefineStates.value.toMutableMap()
        if (state is TranscriptRefineState.Idle) next.remove(trackId) else next[trackId] = state
        mutableRefineStates.value = next
    }

    private fun setExtractState(albumId: String, state: GlossaryExtractState) {
        val next = mutableExtractStates.value.toMutableMap()
        if (state is GlossaryExtractState.Idle) next.remove(albumId) else next[albumId] = state
        mutableExtractStates.value = next
    }

    companion object {
        private const val AutoTranscribeKey = "speech_auto_transcribe"
        private const val AutoTranscribePromptedKey = "speech_auto_transcribe_prompted"
        private const val IdleReleaseDelayMs = 45_000L
    }
}
