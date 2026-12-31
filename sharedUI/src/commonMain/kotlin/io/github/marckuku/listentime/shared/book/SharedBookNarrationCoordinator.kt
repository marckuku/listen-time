package io.github.marckuku.listentime.shared.book

import io.github.marckuku.listentime.core.ai.AiSettingsStore
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import io.github.marckuku.listentime.core.book.model.HttpTtsEmotion
import io.github.marckuku.listentime.core.book.model.HttpTtsSource
import io.github.marckuku.listentime.core.book.model.HttpTtsSpeaker
import io.github.marckuku.listentime.core.book.model.ReaderSettings
import io.github.marckuku.listentime.core.book.model.TtsEngineType
import io.github.marckuku.listentime.core.book.narration.SegmentKind
import io.github.marckuku.listentime.core.book.narration.VoiceRef
import io.github.marckuku.listentime.core.media.NarrationCoordinator
import io.github.marckuku.listentime.core.media.PlatformAudioClipPlayer
import io.github.marckuku.listentime.core.media.PlatformSystemTts
import io.github.marckuku.listentime.core.media.SleepTimerState
import io.github.marckuku.listentime.core.media.SystemTtsVoiceInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Live UI snapshot for novel read-aloud. Completely isolated from Ximalaya `UsageLedger`. */
data class SharedBookNarrationState(
    val active: Boolean = false,
    val speaking: Boolean = false,
    val paused: Boolean = false,
    val loading: Boolean = false,
    val bookUrl: String = "",
    val bookName: String = "",
    val bookCoverUrl: String? = null,
    val chapterIndex: Int = 0,
    val totalChapters: Int = 0,
    val chapterTitle: String = "",
    val paragraphIndex: Int = 0,
    val totalParagraphs: Int = 0,
    val currentText: String = "",
    val speechRate: Float = 1.0f,
    val voiceName: String = "",
    val engineType: TtsEngineType = TtsEngineType.System,
    val activeHttpSourceId: Long? = null,
    val activeVoiceLabel: String = "",
    val multiRoleActive: Boolean = false,
    val multiRoleAnalyzing: Boolean = false,
    val multiRoleProgressDone: Int = 0,
    val multiRoleProgressTotal: Int = 0,
    val currentSpeaker: String? = null,
    val previewing: Boolean = false,
    val previewKey: String? = null,
    val stopAfterChapter: Boolean = false,
    val sleepPresetMinutes: Int? = null,
    val sleepTimer: SleepTimerState = SleepTimerState(),
    val error: String? = null,
)

private sealed interface ResolvedSpeechTarget {
    data class System(
        val enginePackage: String,
        val voiceName: String,
        val label: String,
    ) : ResolvedSpeechTarget

    data class Http(
        val source: HttpTtsSource,
        val speaker: HttpTtsSpeaker?,
        val emotion: HttpTtsEmotion?,
        val label: String,
    ) : ResolvedSpeechTarget
}

private data class PrefetchedHttpAudio(
    val unitIndex: Int,
    val targetKey: String,
    val rate: Float,
    val deferred: Deferred<Result<SharedHttpTtsAudio>>,
)

/**
 * Cross-platform novel read-aloud controller wired to [PlatformSystemTts], [PlatformAudioClipPlayer],
 * Legado-compatible HTTP TTS synthesis, AI multi-role voice assignment, and [NarrationCoordinator].
 * Strictly never touches Ximalaya `UsageLedger`, album playback speed, or music sleep timers.
 */
class SharedBookNarrationCoordinator(
    private val books: SharedBookGateway,
    private val systemTts: PlatformSystemTts?,
    private val scope: CoroutineScope,
    private val audioClipPlayer: PlatformAudioClipPlayer? = null,
    private val aiSettings: AiSettingsStore? = null,
    private val onPauseExternalAudio: () -> Unit = {},
) {
    private val coordinator = NarrationCoordinator(
        scope = scope,
        onSleepExpired = { pause() },
    )

    private val mutableState = MutableStateFlow(SharedBookNarrationState())
    val state: StateFlow<SharedBookNarrationState> = mutableState.asStateFlow()

    private val mutableVoices = MutableStateFlow<List<SystemTtsVoiceInfo>>(emptyList())
    val availableVoices: StateFlow<List<SystemTtsVoiceInfo>> = mutableVoices.asStateFlow()

    private var activeBook: Book? = null
    private var activeChapters: List<BookChapter> = emptyList()
    private var units: List<SharedNarrationUtterance> = emptyList()
    private var unitCursor: Int = 0
    private var lineRoles: Map<Int, SharedNarrationLineRole> = emptyMap()
    private var speakJob: Job? = null
    private var roleAnalysisJob: Job? = null
    private var previewJob: Job? = null
    private var prefetched: PrefetchedHttpAudio? = null

    init {
        scope.launch {
            coordinator.sleepTimer.state.collect { timer ->
                mutableState.value = mutableState.value.copy(sleepTimer = timer)
            }
        }
    }

    fun currentBook(): Book? = activeBook

    fun refreshVoices() {
        val tts = systemTts ?: return
        scope.launch {
            val voices = runCatching { tts.queryVoices() }.getOrDefault(emptyList())
            mutableVoices.value = voices
        }
    }

    /** Starts reading [book] aloud from [chapterIndex] and [startParagraphIndex]. */
    fun start(
        book: Book,
        chapters: List<BookChapter>,
        chapterIndex: Int,
        paragraphs: List<String>,
        chapterTitle: String,
        startParagraphIndex: Int = 0,
    ) {
        stopPreview()
        onPauseExternalAudio()
        cancelJobsAndOutput()
        activeBook = book
        activeChapters = chapters
        val settings = books.readerSettings.value
        val useMultiRole = isMultiRoleEnabled()
        val body = paragraphs.joinToString("\n")
        val built = books.splitChapterForNarration(title = chapterTitle, body = body, multiRole = useMultiRole)
        units = built
        unitCursor = built.indexOfFirst { it.paragraphIndex >= startParagraphIndex }.takeIf { it >= 0 } ?: 0
        lineRoles = if (useMultiRole) books.heuristicAssignMultiRole(book.bookUrl, built) else emptyMap()

        mutableState.value = mutableState.value.copy(
            active = true,
            speaking = false,
            paused = false,
            loading = false,
            bookUrl = book.bookUrl,
            bookName = book.name,
            bookCoverUrl = book.displayCoverUrl,
            chapterIndex = chapterIndex,
            totalChapters = chapters.size,
            chapterTitle = chapterTitle,
            paragraphIndex = built.getOrNull(unitCursor)?.paragraphIndex?.coerceAtLeast(0) ?: 0,
            totalParagraphs = paragraphs.size,
            currentText = built.getOrNull(unitCursor)?.text.orEmpty(),
            speechRate = settings.ttsSpeechRate.coerceIn(0.5f, 3.0f),
            voiceName = settings.ttsSystemVoiceName,
            engineType = settings.ttsEngineType,
            activeHttpSourceId = settings.ttsHttpSourceId,
            activeVoiceLabel = resolveCurrentVoiceSummary(settings),
            multiRoleActive = useMultiRole,
            multiRoleAnalyzing = false,
            multiRoleProgressDone = 0,
            multiRoleProgressTotal = 0,
            currentSpeaker = lineRoles[built.getOrNull(unitCursor)?.index]?.speaker,
            error = null,
        )
        if (useMultiRole) {
            launchRoleAnalysis(book = book, chapterIndex = chapterIndex, chapterTitle = chapterTitle, chapterUnits = built)
        }
        launchSpeakLoop()
    }

    fun togglePlayPause() {
        val cur = mutableState.value
        if (!cur.active) return
        if (cur.paused || !cur.speaking) {
            resume()
        } else {
            pause()
        }
    }

    fun pause() {
        cancelSpeakAndPrefetch()
        stopAudioOutputs()
        if (mutableState.value.active) {
            mutableState.value = mutableState.value.copy(speaking = false, paused = true, loading = false)
        }
    }

    fun resume() {
        val cur = mutableState.value
        if (!cur.active || units.isEmpty()) return
        stopPreview()
        onPauseExternalAudio()
        mutableState.value = cur.copy(paused = false, error = null)
        launchSpeakLoop()
    }

    fun stop() {
        stopPreview()
        cancelJobsAndOutput()
        coordinator.reset()
        activeBook = null
        activeChapters = emptyList()
        units = emptyList()
        unitCursor = 0
        lineRoles = emptyMap()
        val settings = books.readerSettings.value
        mutableState.value = SharedBookNarrationState(
            speechRate = settings.ttsSpeechRate.coerceIn(0.5f, 3.0f),
            voiceName = settings.ttsSystemVoiceName,
            engineType = settings.ttsEngineType,
            activeHttpSourceId = settings.ttsHttpSourceId,
            activeVoiceLabel = resolveCurrentVoiceSummary(settings),
        )
    }

    fun previousParagraph() {
        if (!mutableState.value.active || units.isEmpty()) return
        val curPara = units.getOrNull(unitCursor)?.paragraphIndex ?: 0
        val prevIdx = units.indexOfLast { it.paragraphIndex < curPara }
        unitCursor = if (prevIdx >= 0) {
            val targetPara = units[prevIdx].paragraphIndex
            units.indexOfFirst { it.paragraphIndex == targetPara }.coerceAtLeast(0)
        } else {
            0
        }
        syncCursorState()
        if (!mutableState.value.paused) launchSpeakLoop()
    }

    fun nextParagraph() {
        if (!mutableState.value.active || units.isEmpty()) return
        val curPara = units.getOrNull(unitCursor)?.paragraphIndex ?: 0
        val nextIdx = units.indexOfFirst { it.paragraphIndex > curPara }
        if (nextIdx >= 0) {
            unitCursor = nextIdx
            syncCursorState()
            if (!mutableState.value.paused) launchSpeakLoop()
        } else {
            nextChapter()
        }
    }

    fun previousChapter() {
        val target = findAdjacentReadableChapter(mutableState.value.chapterIndex, -1) ?: return
        loadAndSpeakChapter(target)
    }

    fun nextChapter() {
        val target = findAdjacentReadableChapter(mutableState.value.chapterIndex, +1) ?: return
        loadAndSpeakChapter(target)
    }

    fun setSpeechRate(rate: Float) {
        val clamped = ((rate.coerceIn(0.5f, 3.0f) * 10f).toInt() / 10f)
        books.updateReaderSettings { it.copy(ttsSpeechRate = clamped) }
        mutableState.value = mutableState.value.copy(speechRate = clamped)
        if (mutableState.value.active && !mutableState.value.paused) {
            launchSpeakLoop()
        }
    }

    fun setEngineType(engineType: TtsEngineType) {
        val chosenHttpId = if (engineType == TtsEngineType.Http) {
            books.readerSettings.value.ttsHttpSourceId ?: books.httpTtsSources.value.firstOrNull()?.id
        } else {
            books.readerSettings.value.ttsHttpSourceId
        }
        books.updateReaderSettings {
            it.copy(ttsEngineType = engineType, ttsHttpSourceId = chosenHttpId)
        }
        val updated = books.readerSettings.value
        mutableState.value = mutableState.value.copy(
            engineType = updated.ttsEngineType,
            activeHttpSourceId = updated.ttsHttpSourceId,
            activeVoiceLabel = resolveCurrentVoiceSummary(updated),
            error = null,
        )
        if (mutableState.value.active && !mutableState.value.paused) {
            launchSpeakLoop()
        }
    }

    fun selectSystemVoice(voiceName: String) {
        books.updateReaderSettings {
            it.copy(ttsEngineType = TtsEngineType.System, ttsSystemVoiceName = voiceName)
        }
        books.clearForcedNarratorFallback()
        val updated = books.readerSettings.value
        mutableState.value = mutableState.value.copy(
            engineType = TtsEngineType.System,
            voiceName = voiceName,
            activeVoiceLabel = resolveCurrentVoiceSummary(updated),
            error = null,
        )
        if (mutableState.value.active && !mutableState.value.paused) {
            launchSpeakLoop()
        }
    }

    fun selectHttpTtsSource(sourceId: Long) {
        books.updateReaderSettings {
            it.copy(ttsEngineType = TtsEngineType.Http, ttsHttpSourceId = sourceId)
        }
        books.clearForcedNarratorFallback()
        val updated = books.readerSettings.value
        mutableState.value = mutableState.value.copy(
            engineType = TtsEngineType.Http,
            activeHttpSourceId = sourceId,
            activeVoiceLabel = resolveCurrentVoiceSummary(updated),
            error = null,
        )
        if (mutableState.value.active && !mutableState.value.paused) {
            launchSpeakLoop()
        }
    }

    fun onHttpTtsConfigChanged() {
        val updated = books.readerSettings.value
        mutableState.value = mutableState.value.copy(
            activeVoiceLabel = resolveCurrentVoiceSummary(updated),
        )
        if (mutableState.value.active && !mutableState.value.paused && updated.ttsEngineType == TtsEngineType.Http) {
            launchSpeakLoop()
        }
    }

    fun previewSystemVoice(
        voiceName: String,
        sampleText: String,
        onError: (String) -> Unit = {},
    ) {
        val key = "sys:$voiceName"
        if (mutableState.value.previewing && mutableState.value.previewKey == key) {
            stopPreview()
            return
        }
        if (mutableState.value.active && !mutableState.value.paused) {
            pause()
        }
        stopPreview()
        val tts = systemTts
        if (tts == null) {
            onError("tts_unavailable")
            return
        }
        onPauseExternalAudio()
        mutableState.value = mutableState.value.copy(previewing = true, previewKey = key)
        previewJob = scope.launch {
            try {
                val settings = books.readerSettings.value
                val done = CompletableDeferred<String?>()
                tts.speak(
                    utteranceId = "preview-sys-${voiceName.hashCode()}",
                    text = sampleText,
                    rate = settings.ttsSpeechRate.coerceIn(0.5f, 3.0f),
                    pitch = settings.ttsPitch.coerceIn(0.5f, 2.0f),
                    enginePackage = settings.ttsSystemEnginePkg,
                    voiceName = voiceName,
                    onDone = { done.complete(null) },
                    onError = { err -> done.complete(err ?: "tts_error") },
                )
                val err = done.await()
                if (err != null) onError(err)
            } catch (cancel: CancellationException) {
                tts.stop()
                throw cancel
            } finally {
                if (mutableState.value.previewKey == key) {
                    mutableState.value = mutableState.value.copy(previewing = false, previewKey = null)
                }
            }
        }
    }

    fun previewHttpTts(
        source: HttpTtsSource,
        sampleText: String,
        speaker: HttpTtsSpeaker? = null,
        emotion: HttpTtsEmotion? = null,
        onError: (String) -> Unit = {},
    ) {
        val key = "http:${source.id}:${speaker?.toneID.orEmpty()}"
        if (mutableState.value.previewing && mutableState.value.previewKey == key) {
            stopPreview()
            return
        }
        if (mutableState.value.active && !mutableState.value.paused) {
            pause()
        }
        stopPreview()
        val clipPlayer = audioClipPlayer
        if (clipPlayer == null) {
            onError("audio_clip_player_unavailable")
            return
        }
        onPauseExternalAudio()
        mutableState.value = mutableState.value.copy(previewing = true, previewKey = key)
        previewJob = scope.launch {
            try {
                val rate = books.readerSettings.value.ttsSpeechRate.coerceIn(0.5f, 3.0f)
                val synth = books.synthesizeHttpTts(
                    source = source,
                    text = sampleText,
                    rateMultiplier = rate,
                    speakerOverride = speaker,
                    emotionOverride = emotion,
                )
                synth.fold(
                    onSuccess = { audio ->
                        val playRes = clipPlayer.playClip(audio.bytes, audio.contentType)
                        playRes.onFailure { err -> onError(err.message ?: "play_failed") }
                    },
                    onFailure = { err ->
                        onError(err.message ?: "synthesis_failed")
                    },
                )
            } catch (cancel: CancellationException) {
                clipPlayer.stop()
                throw cancel
            } finally {
                if (mutableState.value.previewKey == key) {
                    mutableState.value = mutableState.value.copy(previewing = false, previewKey = null)
                }
            }
        }
    }

    fun stopPreview() {
        val wasPreviewing = mutableState.value.previewing
        previewJob?.cancel()
        previewJob = null
        if (wasPreviewing) {
            stopAudioOutputs()
            mutableState.value = mutableState.value.copy(previewing = false, previewKey = null)
        }
    }

    fun startSleepMinutes(minutes: Int) {
        mutableState.value = mutableState.value.copy(
            stopAfterChapter = false,
            sleepPresetMinutes = minutes,
        )
        coordinator.sleepTimer.start(minutes)
    }

    fun stopAfterCurrentChapter() {
        coordinator.sleepTimer.cancel()
        mutableState.value = mutableState.value.copy(
            stopAfterChapter = true,
            sleepPresetMinutes = null,
        )
    }

    fun cancelSleepTimer() {
        coordinator.sleepTimer.cancel()
        mutableState.value = mutableState.value.copy(
            stopAfterChapter = false,
            sleepPresetMinutes = null,
        )
    }

    fun setAutoNextChapter(enabled: Boolean) {
        books.updateReaderSettings { it.copy(ttsAutoNextChapter = enabled) }
    }

    fun setFollowPage(enabled: Boolean) {
        books.updateReaderSettings { it.copy(ttsFollowPage = enabled) }
    }

    private fun isMultiRoleEnabled(): Boolean {
        val cfg = aiSettings?.config?.value ?: return false
        return cfg.isConfigured && cfg.multiRoleEnabled
    }

    private fun launchRoleAnalysis(
        book: Book,
        chapterIndex: Int,
        chapterTitle: String,
        chapterUnits: List<SharedNarrationUtterance>,
    ) {
        roleAnalysisJob?.cancel()
        val hasDialogue = chapterUnits.any { it.kind == SegmentKind.Dialogue }
        if (!hasDialogue) return
        val availableEmotions = books.httpTtsSources.value
            .flatMap { it.emotions }
            .map { it.emotionName }
            .distinct()
        roleAnalysisJob = scope.launch(Dispatchers.Default) {
            mutableState.value = mutableState.value.copy(
                multiRoleAnalyzing = true,
                multiRoleProgressDone = 0,
                multiRoleProgressTotal = 0,
            )
            books.assignMultiRoleForChapter(
                book = book,
                chapterIndex = chapterIndex,
                chapterTitle = chapterTitle,
                utterances = chapterUnits,
                availableEmotions = availableEmotions,
                onProgress = { done, total ->
                    if (mutableState.value.active && mutableState.value.chapterIndex == chapterIndex) {
                        mutableState.value = mutableState.value.copy(
                            multiRoleProgressDone = done,
                            multiRoleProgressTotal = total,
                        )
                    }
                },
                onPartialUpdate = { partial ->
                    if (mutableState.value.active && mutableState.value.chapterIndex == chapterIndex) {
                        lineRoles = lineRoles + partial
                    }
                },
            ).onSuccess { full ->
                if (mutableState.value.active && mutableState.value.chapterIndex == chapterIndex) {
                    lineRoles = full
                }
            }
            if (mutableState.value.active && mutableState.value.chapterIndex == chapterIndex) {
                mutableState.value = mutableState.value.copy(multiRoleAnalyzing = false)
            }
        }
    }

    private fun loadAndSpeakChapter(targetIndex: Int) {
        val book = activeBook ?: return
        val chapter = activeChapters.getOrNull(targetIndex) ?: return
        cancelJobsAndOutput()
        mutableState.value = mutableState.value.copy(
            loading = true,
            speaking = false,
            chapterIndex = targetIndex,
            chapterTitle = chapter.title,
            currentSpeaker = null,
            error = null,
        )
        speakJob = scope.launch {
            val loaded = books.loadChapterText(book, chapter, activeChapters)
            loaded.onSuccess { text ->
                val paragraphs = splitChapterParagraphs(text.body)
                val useMultiRole = isMultiRoleEnabled()
                val built = books.splitChapterForNarration(title = text.title, body = text.body, multiRole = useMultiRole)
                units = built
                unitCursor = 0
                lineRoles = if (useMultiRole) books.heuristicAssignMultiRole(book.bookUrl, built) else emptyMap()
                books.updateReadingProgress(
                    bookUrl = book.bookUrl,
                    chapterIndex = targetIndex,
                    chapterPos = 0,
                    chapterTitle = text.title,
                    totalChapters = activeChapters.size,
                )
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    chapterIndex = targetIndex,
                    chapterTitle = text.title,
                    paragraphIndex = 0,
                    totalParagraphs = paragraphs.size,
                    currentText = units.firstOrNull()?.text.orEmpty(),
                    multiRoleActive = useMultiRole,
                    multiRoleAnalyzing = false,
                    currentSpeaker = lineRoles[units.firstOrNull()?.index]?.speaker,
                )
                if (useMultiRole) {
                    launchRoleAnalysis(book = book, chapterIndex = targetIndex, chapterTitle = text.title, chapterUnits = built)
                }
                if (!mutableState.value.paused) {
                    runSpeakLoop()
                }
            }.onFailure { err ->
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    speaking = false,
                    paused = true,
                    error = err.message ?: "load_failed",
                )
            }
        }
    }

    private fun launchSpeakLoop() {
        cancelSpeakAndPrefetch()
        stopAudioOutputs()
        speakJob = scope.launch {
            runSpeakLoop()
        }
    }

    private suspend fun runSpeakLoop() {
        try {
            while (unitCursor in units.indices) {
                val unit = units[unitCursor]
                val role = if (isMultiRoleEnabled()) lineRoles[unit.index] else null
                val settings = books.readerSettings.value
                val rate = settings.ttsSpeechRate.coerceIn(0.5f, 3.0f)
                val target = resolveSpeechTarget(unit = unit, role = role, settings = settings)

                mutableState.value = mutableState.value.copy(
                    paragraphIndex = unit.paragraphIndex.coerceAtLeast(0),
                    currentText = unit.text,
                    currentSpeaker = role?.speaker,
                    activeVoiceLabel = when (target) {
                        is ResolvedSpeechTarget.Http -> target.label
                        is ResolvedSpeechTarget.System -> target.label
                    },
                    engineType = when (target) {
                        is ResolvedSpeechTarget.Http -> TtsEngineType.Http
                        is ResolvedSpeechTarget.System -> TtsEngineType.System
                    },
                    error = null,
                )

                val error = when (target) {
                    is ResolvedSpeechTarget.Http -> speakHttpUnit(unit = unit, target = target, rate = rate)
                    is ResolvedSpeechTarget.System -> speakSystemUnit(unit = unit, target = target, settings = settings, rate = rate)
                }

                if (error != null) {
                    clearPrefetch()
                    mutableState.value = mutableState.value.copy(
                        loading = false,
                        speaking = false,
                        paused = true,
                        error = error,
                    )
                    return
                }
                unitCursor++
            }

            clearPrefetch()
            if (mutableState.value.stopAfterChapter) {
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    speaking = false,
                    paused = true,
                    stopAfterChapter = false,
                )
                return
            }

            if (books.readerSettings.value.ttsAutoNextChapter) {
                val next = findAdjacentReadableChapter(mutableState.value.chapterIndex, +1)
                if (next != null) {
                    loadAndSpeakChapter(next)
                    return
                }
            }
            mutableState.value = mutableState.value.copy(loading = false, speaking = false, paused = true)
        } catch (cancel: CancellationException) {
            clearPrefetch()
            stopAudioOutputs()
            throw cancel
        }
    }

    private suspend fun speakSystemUnit(
        unit: SharedNarrationUtterance,
        target: ResolvedSpeechTarget.System,
        settings: ReaderSettings,
        rate: Float,
    ): String? {
        val tts = systemTts ?: return "tts_unavailable"
        clearPrefetch()
        val finished = CompletableDeferred<String?>()
        tts.speak(
            utteranceId = "book-${mutableState.value.chapterIndex}-$unitCursor",
            text = unit.text,
            rate = rate,
            pitch = settings.ttsPitch.coerceIn(0.5f, 2.0f),
            enginePackage = target.enginePackage,
            voiceName = target.voiceName,
            onStart = {
                mutableState.value = mutableState.value.copy(loading = false, speaking = true, paused = false, error = null)
            },
            onDone = { finished.complete(null) },
            onError = { err -> finished.complete(err ?: "tts_error") },
        )
        return finished.await()
    }

    private suspend fun speakHttpUnit(
        unit: SharedNarrationUtterance,
        target: ResolvedSpeechTarget.Http,
        rate: Float,
    ): String? {
        val clipPlayer = audioClipPlayer ?: return "audio_clip_player_unavailable"
        val targetKey = httpTargetKey(target)
        val cachedDeferred = prefetched?.takeIf {
            it.unitIndex == unitCursor && it.targetKey == targetKey && it.rate == rate
        }?.deferred
        if (cachedDeferred == null) {
            clearPrefetch()
            mutableState.value = mutableState.value.copy(loading = true)
        } else {
            prefetched = null
        }

        val audioResult = if (cachedDeferred != null) {
            cachedDeferred.await()
        } else {
            books.synthesizeHttpTts(
                source = target.source,
                text = unit.text,
                rateMultiplier = rate,
                speakerOverride = target.speaker,
                emotionOverride = target.emotion,
            )
        }

        val audio = audioResult.getOrElse { err ->
            return err.message ?: "http_tts_failed"
        }

        // Prefetch the next sentence while the current clip is playing so turns feel seamless.
        scheduleNextHttpPrefetch(nextIndex = unitCursor + 1, rate = rate)

        val playRes = clipPlayer.playClip(
            bytes = audio.bytes,
            contentType = audio.contentType,
            onStart = {
                mutableState.value = mutableState.value.copy(loading = false, speaking = true, paused = false, error = null)
            },
        )
        return playRes.exceptionOrNull()?.let { it.message ?: "audio_play_failed" }
    }

    private fun scheduleNextHttpPrefetch(nextIndex: Int, rate: Float) {
        val nextUnit = units.getOrNull(nextIndex) ?: return
        val settings = books.readerSettings.value
        val nextRole = if (isMultiRoleEnabled()) lineRoles[nextUnit.index] else null
        val nextTarget = resolveSpeechTarget(nextUnit, nextRole, settings) as? ResolvedSpeechTarget.Http ?: return
        val nextKey = httpTargetKey(nextTarget)
        val existing = prefetched
        if (existing != null && existing.unitIndex == nextIndex && existing.targetKey == nextKey && existing.rate == rate) {
            return
        }
        clearPrefetch()
        val job = scope.async(Dispatchers.Default) {
            books.synthesizeHttpTts(
                source = nextTarget.source,
                text = nextUnit.text,
                rateMultiplier = rate,
                speakerOverride = nextTarget.speaker,
                emotionOverride = nextTarget.emotion,
            )
        }
        prefetched = PrefetchedHttpAudio(
            unitIndex = nextIndex,
            targetKey = nextKey,
            rate = rate,
            deferred = job,
        )
    }

    private fun resolveSpeechTarget(
        unit: SharedNarrationUtterance,
        role: SharedNarrationLineRole?,
        settings: ReaderSettings,
    ): ResolvedSpeechTarget {
        val bookUrl = activeBook?.bookUrl.orEmpty()
        if (isMultiRoleEnabled() && bookUrl.isNotEmpty()) {
            val ref = books.resolveVoiceForUtterance(
                bookUrl = bookUrl,
                kind = unit.kind,
                speaker = role?.speaker,
            )
            if (ref != null) {
                resolveVoiceRef(ref, role?.emotion)?.let { return it }
            }
        }
        return resolveDefaultSpeechTarget(settings, role?.emotion)
    }

    private fun resolveVoiceRef(ref: VoiceRef, emotionName: String?): ResolvedSpeechTarget? = when (ref.engineType) {
        TtsEngineType.System -> ResolvedSpeechTarget.System(
            enginePackage = ref.systemEnginePkg,
            voiceName = ref.systemVoiceName,
            label = ref.label.ifBlank { ref.systemVoiceName },
        )
        TtsEngineType.Http -> {
            val src = ref.httpSourceId?.let { id -> books.httpTtsSources.value.firstOrNull { it.id == id } }
                ?: return null
            val speaker = ref.httpToneId?.takeIf { it.isNotBlank() }?.let { tid ->
                src.speakers.firstOrNull { it.toneID == tid }
            } ?: src.activeSpeaker()
            val emotion = matchEmotion(src, emotionName) ?: src.activeEmotion()
            val label = if (speaker != null) "${src.name} · ${speaker.speakerName}" else src.name
            ResolvedSpeechTarget.Http(source = src, speaker = speaker, emotion = emotion, label = label)
        }
    }

    private fun resolveDefaultSpeechTarget(
        settings: ReaderSettings,
        emotionName: String? = null,
    ): ResolvedSpeechTarget {
        if (settings.ttsEngineType == TtsEngineType.Http) {
            val sources = books.httpTtsSources.value
            val src = settings.ttsHttpSourceId?.let { id -> sources.firstOrNull { it.id == id } }
                ?: sources.firstOrNull()
            if (src != null) {
                val speaker = src.activeSpeaker()
                val emotion = matchEmotion(src, emotionName) ?: src.activeEmotion()
                val label = if (speaker != null) "${src.name} · ${speaker.speakerName}" else src.name
                return ResolvedSpeechTarget.Http(source = src, speaker = speaker, emotion = emotion, label = label)
            }
        }
        return ResolvedSpeechTarget.System(
            enginePackage = settings.ttsSystemEnginePkg,
            voiceName = settings.ttsSystemVoiceName,
            label = settings.ttsSystemVoiceName,
        )
    }

    private fun matchEmotion(source: HttpTtsSource, emotionName: String?): HttpTtsEmotion? {
        val target = emotionName?.trim().orEmpty()
        if (target.isEmpty() || source.emotions.isEmpty()) return null
        return source.emotions.firstOrNull {
            it.emotionName.equals(target, ignoreCase = true) || it.emotionTag.equals(target, ignoreCase = true)
        }
    }

    private fun resolveCurrentVoiceSummary(settings: ReaderSettings): String =
        when (val t = resolveDefaultSpeechTarget(settings)) {
            is ResolvedSpeechTarget.Http -> t.label
            is ResolvedSpeechTarget.System -> t.label
        }

    private fun httpTargetKey(target: ResolvedSpeechTarget.Http): String =
        "${target.source.id}:${target.speaker?.toneID.orEmpty()}:${target.emotion?.emotionTag.orEmpty()}"

    private fun clearPrefetch() {
        prefetched?.deferred?.cancel()
        prefetched = null
    }

    private fun cancelSpeakAndPrefetch() {
        speakJob?.cancel()
        speakJob = null
        clearPrefetch()
    }

    private fun cancelJobsAndOutput() {
        cancelSpeakAndPrefetch()
        roleAnalysisJob?.cancel()
        roleAnalysisJob = null
        stopAudioOutputs()
    }

    private fun stopAudioOutputs() {
        systemTts?.stop()
        audioClipPlayer?.stop()
    }

    private fun syncCursorState() {
        val unit = units.getOrNull(unitCursor) ?: return
        mutableState.value = mutableState.value.copy(
            paragraphIndex = unit.paragraphIndex.coerceAtLeast(0),
            currentText = unit.text,
            currentSpeaker = if (isMultiRoleEnabled()) lineRoles[unit.index]?.speaker else null,
        )
    }

    private fun findAdjacentReadableChapter(fromIndex: Int, delta: Int): Int? {
        var idx = fromIndex + delta
        while (idx in activeChapters.indices) {
            if (!activeChapters[idx].isVolume) return idx
            idx += delta
        }
        return null
    }
}
