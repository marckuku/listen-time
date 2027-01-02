package io.github.marckuku.listentime.shared.book

import io.github.marckuku.listentime.core.ai.AiSettingsStore
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import io.github.marckuku.listentime.core.book.model.HttpTtsEmotion
import io.github.marckuku.listentime.core.book.model.HttpTtsSource
import io.github.marckuku.listentime.core.book.model.HttpTtsSpeaker
import io.github.marckuku.listentime.core.book.model.ReaderSettings
import io.github.marckuku.listentime.core.book.model.TtsEngineType
import io.github.marckuku.listentime.core.book.narration.RoleGender
import io.github.marckuku.listentime.core.book.narration.RoleTier
import io.github.marckuku.listentime.core.book.narration.SegmentKind
import io.github.marckuku.listentime.core.book.narration.SharedNarrationBookmark
import io.github.marckuku.listentime.core.book.narration.VoiceRef
import io.github.marckuku.listentime.core.data.KeyValueStore
import io.github.marckuku.listentime.core.media.ListenHistoryStore
import io.github.marckuku.listentime.core.media.ListenRecord
import io.github.marckuku.listentime.core.media.NarrationCoordinator
import io.github.marckuku.listentime.core.media.PlatformAudioClipPlayer
import io.github.marckuku.listentime.core.media.PlatformSystemTts
import io.github.marckuku.listentime.core.media.SleepTimerState
import io.github.marckuku.listentime.core.media.SystemTtsVoiceInfo
import io.github.marckuku.listentime.core.model.PlaybackItem
import io.github.marckuku.listentime.core.platform.monotonicNanos
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

private val NarrationJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = false
}

private const val HttpLookaheadCount = 3
private const val HttpSynthMaxAttempts = 2

/** Matches Android `NarrationTimeline`: body text clock at 4 characters per second at 1×. */
internal class SharedNarrationTimeline(
    length: Int,
    rate: Float,
) {
    private val charsPerSecond = 4.0 * rate.coerceIn(0.5f, 3.0f)
    val durationMs: Long = (length.coerceAtLeast(0) * 1000.0 / charsPerSecond).toLong()

    fun timeAt(offset: Int): Long =
        (offset.coerceAtLeast(0) * 1000.0 / charsPerSecond).toLong().coerceIn(0L, durationMs)

    fun offsetAt(positionMs: Long): Int =
        (positionMs.coerceIn(0L, durationMs) * charsPerSecond / 1000.0).roundToInt()
}

private data class NarrationChapterPlaybackItem(
    override val key: String,
    override val title: String,
    override val subtitle: String,
    override val coverUrl: String?,
) : PlaybackItem

/** Live UI snapshot for novel read-aloud. Completely isolated from Ximalaya `UsageLedger`. */
data class SharedBookNarrationState(
    val active: Boolean = false,
    val speaking: Boolean = false,
    val paused: Boolean = false,
    val loading: Boolean = false,
    val bookUrl: String = "",
    val bookKey: String = "",
    val bookName: String = "",
    val bookAuthor: String = "",
    val bookCoverUrl: String? = null,
    val chapterIndex: Int = 0,
    val totalChapters: Int = 0,
    val chapterTitle: String = "",
    val paragraphs: List<String> = emptyList(),
    val textLength: Int = 0,
    val paragraphIndex: Int = -1,
    val totalParagraphs: Int = 0,
    val charOffset: Int = 0,
    val utteranceIndex: Int = 0,
    val totalUtterances: Int = 0,
    val currentText: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val canSeek: Boolean = false,
    val canPreviousChapter: Boolean = false,
    val canNextChapter: Boolean = false,
    val chapterFinished: Boolean = false,
    val speechRate: Float = 1.0f,
    val voiceName: String = "",
    val engineType: TtsEngineType = TtsEngineType.System,
    val activeHttpSourceId: Long? = null,
    val activeVoiceLabel: String = "",
    val multiRoleActive: Boolean = false,
    val multiRoleAnalyzing: Boolean = false,
    val multiRoleProgressDone: Int = 0,
    val multiRoleProgressTotal: Int = 0,
    val multiRoleError: String? = null,
    val currentSpeaker: String? = null,
    val paragraphSpeakers: Map<Int, List<SharedParagraphSpeakerChip>> = emptyMap(),
    val previewing: Boolean = false,
    val previewKey: String? = null,
    val stopAfterChapter: Boolean = false,
    val sleepPresetMinutes: Int? = null,
    val sleepTimer: SleepTimerState = SleepTimerState(),
    val error: String? = null,
) {
    val progress: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

private sealed interface ResolvedSpeechTarget {
    val cacheKeyPart: String
    val label: String

    data class System(
        val enginePackage: String,
        val voiceName: String,
        override val label: String,
    ) : ResolvedSpeechTarget {
        override val cacheKeyPart: String = "sys:$enginePackage:$voiceName"
    }

    data class Http(
        val source: HttpTtsSource,
        val speaker: HttpTtsSpeaker?,
        val emotion: HttpTtsEmotion?,
        override val label: String,
    ) : ResolvedSpeechTarget {
        override val cacheKeyPart: String =
            "http:${source.id}:${speaker?.toneID.orEmpty()}:${emotion?.emotionTag.orEmpty()}"
    }
}

private data class PrefetchedHttpAudio(
    val targetKey: String,
    val rate: Float,
    val deferred: Deferred<Result<SharedHttpTtsAudio>>,
)

/**
 * Cross-platform novel read-aloud controller wired to [PlatformSystemTts], [PlatformAudioClipPlayer],
 * Legado-compatible HTTP TTS synthesis with disk cache + multi-utterance lookahead + next-chapter prewarm,
 * AI multi-role voice assignment & cast management, [ListenHistoryStore] narration bookmarks,
 * and [NarrationCoordinator] sleep timer.
 *
 * Strictly never touches Ximalaya `UsageLedger`, album playback speed, or music sleep timers.
 */
class SharedBookNarrationCoordinator(
    private val books: SharedBookGateway,
    private val systemTts: PlatformSystemTts?,
    private val scope: CoroutineScope,
    private val audioClipPlayer: PlatformAudioClipPlayer? = null,
    private val aiSettings: AiSettingsStore? = null,
    private val listens: ListenHistoryStore? = null,
    private val sessionStore: KeyValueStore? = null,
    private val timerStore: KeyValueStore? = null,
    private val onPauseExternalAudio: () -> Unit = {},
) {
    private val coordinator = NarrationCoordinator(
        scope = scope,
        readSleepMinutes = { timerStore?.getInt("minutes", 30) ?: 30 },
        saveSleepMinutes = { mins -> timerStore?.edit { putInt("minutes", mins) } },
        onSleepExpired = { pause() },
    )

    private val mutableState = MutableStateFlow(SharedBookNarrationState())
    val state: StateFlow<SharedBookNarrationState> = mutableState.asStateFlow()

    private val mutableVoices = MutableStateFlow<List<SystemTtsVoiceInfo>>(emptyList())
    val availableVoices: StateFlow<List<SystemTtsVoiceInfo>> = mutableVoices.asStateFlow()

    private var activeBook: Book? = null
    private var activeBookKey: String = ""
    private var activeChapters: List<BookChapter> = emptyList()
    private var activeParagraphs: List<String> = emptyList()
    private var units: List<SharedNarrationUtterance> = emptyList()
    private var seekChunk: SharedNarrationUtterance? = null
    private var unitCursor: Int = 0
        set(value) {
            if (field != value && seekChunk != null) {
                prefetchMap.remove(field)?.deferred?.cancel()
                seekChunk = null
            }
            field = value
        }
    private var lineRoles: Map<Int, SharedNarrationLineRole> = emptyMap()
    private var activeTargetKey: String? = null
    private var speechStartedAtMs: Long = 0L
    private var pausedPositionMs: Long? = null

    private var speakJob: Job? = null
    private var tickerJob: Job? = null
    private var roleAnalysisJob: Job? = null
    private var prewarmJob: Job? = null
    private var prewarmedChapterKey: String = ""
    private var previewJob: Job? = null
    private val prefetchMap = LinkedHashMap<Int, PrefetchedHttpAudio>()

    init {
        scope.launch {
            coordinator.sleepTimer.state.collect { timer ->
                mutableState.value = mutableState.value.copy(
                    sleepTimer = timer,
                    stopAfterChapter = timer.atEpisodeEnd,
                    sleepPresetMinutes = if (!timer.active || timer.atEpisodeEnd) null else mutableState.value.sleepPresetMinutes,
                )
            }
        }
        // Live re-apply purification rules when edited while reading aloud (matches Android).
        scope.launch {
            books.purificationVersion.drop(1).collect {
                reapplyPurificationToActiveChapter()
            }
        }
        restoreSavedSessionIfCached()
    }

    fun currentBook(): Book? = activeBook
    fun currentChapters(): List<BookChapter> = activeChapters
    fun currentBookKey(): String = activeBookKey
    fun lastSleepMinutes(): Int = coordinator.sleepTimer.lastMinutes()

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
        activeBookKey = books.bookKeyFor(book.bookUrl)
        activeChapters = chapters
        prewarmedChapterKey = ""
        pausedPositionMs = null
        seekChunk = null

        val body = paragraphs.joinToString("\n")
        val targetIdx = setupChapterText(
            book = book,
            chapterIndex = chapterIndex,
            chapterTitle = chapterTitle,
            body = body,
            startParagraphIndex = startParagraphIndex,
        )
        unitCursor = targetIdx
        publishCursorState(speaking = false, paused = false, loading = false, error = null)
        saveSession(book, chapterIndex, currentCharOffset())
        if (isMultiRoleEnabled()) {
            launchRoleAnalysis(
                book = book,
                chapterIndex = chapterIndex,
                chapterTitle = chapterTitle,
                chapterUnits = units,
                startIndex = unitCursor,
            )
        }
        launchSpeakLoop()
    }

    /** Resumes a narrated novel directly from a `ListenRecord` in Library / Recent history. */
    fun resumeHistory(record: ListenRecord) {
        val raw = record.item ?: return
        val bookmark = runCatching {
            NarrationJson.decodeFromString(SharedNarrationBookmark.serializer(), raw)
        }.getOrNull() ?: return
        val book = books.findShelfBook(bookmark.book.bookUrl) ?: bookmark.book
        stopPreview()
        onPauseExternalAudio()
        cancelJobsAndOutput()
        activeBook = book
        activeBookKey = books.bookKeyFor(book.bookUrl)
        prewarmedChapterKey = ""
        pausedPositionMs = null
        seekChunk = null

        mutableState.value = mutableState.value.copy(
            active = true,
            speaking = false,
            paused = false,
            loading = true,
            bookUrl = book.bookUrl,
            bookKey = activeBookKey,
            bookName = book.name,
            bookAuthor = book.author,
            bookCoverUrl = book.displayCoverUrl,
            chapterIndex = bookmark.chapterIndex.coerceAtLeast(0),
            chapterTitle = record.trackTitle,
            error = null,
        )
        speakJob = scope.launch {
            val chapters = books.peekChapters(book.bookUrl).takeIf { it.isNotEmpty() }
                ?: books.loadChapters(book, forceRefresh = false).getOrDefault(emptyList())
            if (chapters.isEmpty()) {
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    speaking = false,
                    paused = true,
                    error = "chapters_empty",
                )
                return@launch
            }
            activeChapters = chapters
            val targetIdx = bookmark.locate(chapters, record.trackTitle)
                .takeIf { it in chapters.indices }
                ?: findAdjacentReadableChapter(-1, +1)
                ?: 0
            val offset = bookmark.offset(record.positionMs, record.durationMs)
            loadAndSpeakChapterInternal(targetIdx, charOffset = offset, autoPlay = true)
        }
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
        val cur = mutableState.value
        val snapPos = computeLivePositionMs(cur)
        cancelSpeakAndPrefetch()
        stopAudioOutputs()
        if (cur.active) {
            pausedPositionMs = snapPos
            mutableState.value = cur.copy(
                speaking = false,
                paused = true,
                loading = false,
                positionMs = snapPos,
            )
            recordHistory(mutableState.value, snapPos, flush = true)
            activeBook?.let { b ->
                val timeline = SharedNarrationTimeline(mutableState.value.textLength, mutableState.value.speechRate)
                saveSession(b, mutableState.value.chapterIndex, timeline.offsetAt(snapPos))
            }
        }
    }

    fun resume() {
        val cur = mutableState.value
        if (!cur.active) return
        val book = activeBook ?: return
        stopPreview()
        onPauseExternalAudio()
        if (units.isEmpty()) {
            // Restored session whose chapter text wasn't cached locally yet -> fetch now on explicit play.
            val targetChapter = cur.chapterIndex.coerceIn(0, (activeChapters.size - 1).coerceAtLeast(0))
            if (activeChapters.isNotEmpty()) {
                loadAndSpeakChapter(targetChapter, charOffset = cur.charOffset)
            }
            return
        }
        if (cur.chapterFinished) {
            val next = findAdjacentReadableChapter(cur.chapterIndex, +1)
            if (next != null) {
                loadAndSpeakChapter(next)
                return
            }
            unitCursor = 0
            seekChunk = null
            pausedPositionMs = 0L
        }
        mutableState.value = mutableState.value.copy(
            paused = false,
            chapterFinished = false,
            error = null,
        )
        if (isMultiRoleEnabled() && roleAnalysisJob?.isActive != true && lineRoles.isEmpty()) {
            launchRoleAnalysis(
                book = book,
                chapterIndex = mutableState.value.chapterIndex,
                chapterTitle = mutableState.value.chapterTitle,
                chapterUnits = units,
                startIndex = unitCursor,
            )
        }
        launchSpeakLoop()
    }

    fun stop() {
        stopPreview()
        val cur = mutableState.value
        if (cur.active) {
            val snapPos = computeLivePositionMs(cur)
            recordHistory(cur, snapPos, flush = true)
        }
        cancelJobsAndOutput()
        coordinator.reset()
        clearSavedSession()
        activeBook = null
        activeBookKey = ""
        activeChapters = emptyList()
        activeParagraphs = emptyList()
        units = emptyList()
        seekChunk = null
        unitCursor = 0
        lineRoles = emptyMap()
        activeTargetKey = null
        pausedPositionMs = null
        val settings = books.readerSettings.value
        mutableState.value = SharedBookNarrationState(
            speechRate = settings.ttsSpeechRate.coerceIn(0.5f, 3.0f),
            voiceName = settings.ttsSystemVoiceName,
            engineType = settings.ttsEngineType,
            activeHttpSourceId = settings.ttsHttpSourceId,
            activeVoiceLabel = resolveCurrentVoiceSummary(settings),
        )
    }

    /** Seeks within the current chapter along [SharedNarrationTimeline] (1:1 with Android `seekTo`). */
    fun seekTo(positionMs: Long) {
        val cur = mutableState.value
        if (!cur.active || units.isEmpty() || cur.textLength <= 0) return
        val timeline = SharedNarrationTimeline(cur.textLength, cur.speechRate)
        val clampedMs = positionMs.coerceIn(0L, timeline.durationMs)
        val targetOffset = timeline.offsetAt(clampedMs)
        val wasSpeaking = cur.speaking && !cur.paused
        cancelSpeakAndPrefetch()
        stopAudioOutputs()
        selectCharOffset(targetOffset)
        pausedPositionMs = if (wasSpeaking) null else clampedMs
        publishCursorState(
            speaking = false,
            paused = !wasSpeaking,
            loading = false,
            error = null,
            explicitPositionMs = clampedMs,
        )
        activeBook?.let { saveSession(it, cur.chapterIndex, targetOffset) }
        recordHistory(mutableState.value, clampedMs, flush = !wasSpeaking)
        if (wasSpeaking) launchSpeakLoop()
    }

    fun restartChapter() = seekTo(0L)

    fun jumpToParagraph(paragraphIndex: Int) {
        val cur = mutableState.value
        if (!cur.active || units.isEmpty()) return
        val idx = units.indexOfFirst { it.paragraphIndex >= paragraphIndex }.takeIf { it >= 0 } ?: 0
        val wasSpeaking = cur.speaking && !cur.paused
        cancelSpeakAndPrefetch()
        stopAudioOutputs()
        seekChunk = null
        unitCursor = idx
        val offset = currentCharOffset()
        val timeline = SharedNarrationTimeline(cur.textLength, cur.speechRate)
        val posMs = timeline.timeAt(offset)
        pausedPositionMs = if (wasSpeaking) null else posMs
        publishCursorState(
            speaking = false,
            paused = !wasSpeaking,
            loading = false,
            error = null,
            explicitPositionMs = posMs,
        )
        activeBook?.let { saveSession(it, cur.chapterIndex, offset) }
        recordHistory(mutableState.value, posMs, flush = !wasSpeaking)
        if (wasSpeaking) launchSpeakLoop()
    }

    fun jumpToChapter(chapterIndex: Int) {
        if (chapterIndex !in activeChapters.indices) return
        if (activeChapters[chapterIndex].isVolume) return
        loadAndSpeakChapter(chapterIndex, charOffset = 0)
    }

    fun previousParagraph() {
        val cur = mutableState.value
        if (!cur.active || units.isEmpty()) return
        val curPara = chunkAt(unitCursor)?.paragraphIndex ?: 0
        val prevIdx = units.indexOfLast { it.paragraphIndex < curPara }
        if (prevIdx >= 0) {
            val targetPara = units[prevIdx].paragraphIndex
            jumpToParagraph(targetPara.coerceAtLeast(0))
        } else {
            val prevChap = findAdjacentReadableChapter(cur.chapterIndex, -1)
            if (prevChap != null) {
                loadAndSpeakChapter(prevChap)
            } else {
                seekTo(0L)
            }
        }
    }

    fun nextParagraph() {
        val cur = mutableState.value
        if (!cur.active || units.isEmpty()) return
        val curPara = chunkAt(unitCursor)?.paragraphIndex ?: 0
        val nextIdx = units.indexOfFirst { it.paragraphIndex > curPara }
        if (nextIdx >= 0) {
            jumpToParagraph(units[nextIdx].paragraphIndex)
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
        val clamped = ((rate.coerceIn(0.5f, 3.0f) * 20f).roundToInt() / 20f).coerceIn(0.5f, 3.0f)
        books.updateReaderSettings { it.copy(ttsSpeechRate = clamped) }
        val cur = mutableState.value
        val timeline = SharedNarrationTimeline(cur.textLength, clamped)
        val nextPos = timeline.timeAt(cur.charOffset)
        mutableState.value = cur.copy(
            speechRate = clamped,
            durationMs = timeline.durationMs,
            positionMs = nextPos,
        )
        if (cur.active && !cur.paused) {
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
        prewarmJob?.cancel()
        prewarmJob = null
        prewarmedChapterKey = ""
        val updated = books.readerSettings.value
        val cur = mutableState.value
        mutableState.value = cur.copy(
            engineType = updated.ttsEngineType,
            activeHttpSourceId = updated.ttsHttpSourceId,
            activeVoiceLabel = resolveCurrentVoiceSummary(updated),
        )
        if (!cur.active) return
        clearPrefetch()
        if (isMultiRoleEnabled()) {
            mutableState.value = mutableState.value.copy(
                paragraphSpeakers = buildParagraphSpeakers(),
                currentSpeaker = resolvedSpeakerName(unitCursor),
            )
        }
        if (!cur.paused && units.isNotEmpty()) {
            val u = chunkAt(unitCursor)
            val nextTarget = u?.let {
                resolveSpeechTarget(it, if (isMultiRoleEnabled()) lineRoles[it.index] else null, updated)
            }
            if (isMultiRoleEnabled() && activeTargetKey != null && nextTarget?.cacheKeyPart == activeTargetKey) {
                scheduleHttpLookahead(unitCursor + 1, updated.ttsSpeechRate.coerceIn(0.5f, 3.0f))
            } else {
                launchSpeakLoop()
            }
        }
    }

    /** Refreshes multi-role voice bindings live; re-splits utterances if multi-role toggled while active. */
    fun refreshMultiRoleBindings(requeue: Boolean = true) {
        val cur = mutableState.value
        val multiNow = isMultiRoleEnabled()
        if (!cur.active) {
            mutableState.value = cur.copy(multiRoleActive = multiNow)
            return
        }
        val book = activeBook ?: return
        if (multiNow != cur.multiRoleActive && activeParagraphs.isNotEmpty()) {
            val wasSpeaking = cur.speaking && !cur.paused
            val snapOffset = SharedNarrationTimeline(cur.textLength, cur.speechRate)
                .offsetAt(computeLivePositionMs(cur))
            cancelJobsAndOutput()
            val body = activeParagraphs.joinToString("\n")
            setupChapterText(
                book = book,
                chapterIndex = cur.chapterIndex,
                chapterTitle = cur.chapterTitle,
                body = body,
                startParagraphIndex = 0,
            )
            selectCharOffset(snapOffset)
            publishCursorState(speaking = false, paused = !wasSpeaking, loading = false, error = null)
            if (multiNow) {
                launchRoleAnalysis(
                    book = book,
                    chapterIndex = cur.chapterIndex,
                    chapterTitle = cur.chapterTitle,
                    chapterUnits = units,
                    startIndex = unitCursor,
                )
            }
            if (wasSpeaking) launchSpeakLoop()
            return
        }

        if (multiNow) {
            mutableState.value = mutableState.value.copy(
                paragraphSpeakers = buildParagraphSpeakers(),
                currentSpeaker = resolvedSpeakerName(unitCursor),
            )
            if (requeue) {
                clearPrefetch()
                if (cur.speaking && !cur.paused && units.isNotEmpty()) {
                    val settings = books.readerSettings.value
                    val u = chunkAt(unitCursor)
                    val nextTarget = u?.let { resolveSpeechTarget(it, lineRoles[it.index], settings) }
                    if (activeTargetKey != null && nextTarget?.cacheKeyPart == activeTargetKey) {
                        scheduleHttpLookahead(unitCursor + 1, settings.ttsSpeechRate.coerceIn(0.5f, 3.0f))
                    } else {
                        launchSpeakLoop()
                    }
                }
            }
        }
    }

    /** Manually reassigns the speaker for a single dialogue utterance and persists it as a manual override. */
    fun reassignUtteranceSpeaker(utteranceIndex: Int, speakerName: String) {
        val clean = speakerName.trim()
        val book = activeBook ?: return
        if (clean.isEmpty()) return
        books.upsertManualCharacter(book.bookUrl, book.name, clean)
        val prev = lineRoles[utteranceIndex]
        val updated = LinkedHashMap(lineRoles)
        updated[utteranceIndex] = SharedNarrationLineRole(
            segmentIndex = utteranceIndex,
            speaker = clean,
            emotion = prev?.emotion,
            manualOverride = true,
        )
        lineRoles = updated
        val cur = mutableState.value
        scope.launch(Dispatchers.IO) {
            books.saveManualChapterRoles(
                bookUrl = book.bookUrl,
                chapterIndex = cur.chapterIndex,
                chapterTitle = cur.chapterTitle,
                utterances = units,
                assignments = updated,
            )
        }
        mutableState.value = cur.copy(
            paragraphSpeakers = buildParagraphSpeakers(),
            currentSpeaker = resolvedSpeakerName(unitCursor),
        )
        clearPrefetch()
        if (cur.speaking && !cur.paused && chunkAt(unitCursor)?.index == utteranceIndex) {
            launchSpeakLoop()
        }
    }

    fun retryMultiRoleAnalysis() {
        val book = activeBook ?: return
        if (!mutableState.value.active || units.isEmpty()) return
        mutableState.value = mutableState.value.copy(multiRoleError = null)
        roleAnalysisJob?.cancel()
        roleAnalysisJob = null
        launchRoleAnalysis(
            book = book,
            chapterIndex = mutableState.value.chapterIndex,
            chapterTitle = mutableState.value.chapterTitle,
            chapterUnits = units,
            startIndex = unitCursor,
        )
    }

    fun dismissMultiRoleError() {
        mutableState.value = mutableState.value.copy(multiRoleError = null)
    }

    fun previewVoiceRef(
        ref: VoiceRef,
        sampleText: String,
        onError: (String) -> Unit = {},
    ) {
        when (ref.engineType) {
            TtsEngineType.System -> previewSystemVoice(ref.systemVoiceName, sampleText, onError)
            TtsEngineType.Http -> {
                val src = ref.httpSourceId?.let { id -> books.httpTtsSources.value.firstOrNull { it.id == id } }
                if (src == null) {
                    onError("source_not_found")
                    return
                }
                val speaker = ref.httpToneId?.takeIf { it.isNotBlank() }?.let { tid ->
                    src.speakers.firstOrNull { it.toneID == tid }
                } ?: src.activeSpeaker()
                previewHttpTts(source = src, sampleText = sampleText, speaker = speaker, onError = onError)
            }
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

    fun extendSleepMinutes(minutes: Int) {
        coordinator.sleepTimer.extend(minutes)
    }

    fun stopAfterCurrentChapter() {
        mutableState.value = mutableState.value.copy(
            stopAfterChapter = true,
            sleepPresetMinutes = null,
        )
        coordinator.sleepTimer.stopAtEpisodeEnd()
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

    private fun setupChapterText(
        book: Book,
        chapterIndex: Int,
        chapterTitle: String,
        body: String,
        startParagraphIndex: Int,
    ): Int {
        val useMultiRole = isMultiRoleEnabled()
        val paras = splitChapterParagraphs(body)
        activeParagraphs = paras
        val built = books.splitChapterForNarration(title = chapterTitle, body = body, multiRole = useMultiRole)
        units = built
        seekChunk = null
        lineRoles = if (useMultiRole) books.heuristicAssignMultiRole(book.bookUrl, built) else emptyMap()
        val textLength = (paras.sumOf { it.length + 1 } - 1).coerceAtLeast(0)
        val settings = books.readerSettings.value
        val rate = settings.ttsSpeechRate.coerceIn(0.5f, 3.0f)
        val timeline = SharedNarrationTimeline(textLength, rate)
        val targetCursor = built.indexOfFirst { it.paragraphIndex >= startParagraphIndex }.takeIf { it >= 0 } ?: 0

        mutableState.value = mutableState.value.copy(
            active = true,
            bookUrl = book.bookUrl,
            bookKey = activeBookKey,
            bookName = book.name,
            bookAuthor = book.author,
            bookCoverUrl = book.displayCoverUrl,
            chapterIndex = chapterIndex,
            totalChapters = activeChapters.size,
            chapterTitle = chapterTitle,
            paragraphs = paras,
            textLength = textLength,
            totalParagraphs = paras.size,
            totalUtterances = built.size,
            durationMs = timeline.durationMs,
            canSeek = textLength > 0 && built.isNotEmpty(),
            canPreviousChapter = findAdjacentReadableChapter(chapterIndex, -1) != null,
            canNextChapter = findAdjacentReadableChapter(chapterIndex, +1) != null,
            chapterFinished = false,
            speechRate = rate,
            voiceName = settings.ttsSystemVoiceName,
            engineType = settings.ttsEngineType,
            activeHttpSourceId = settings.ttsHttpSourceId,
            activeVoiceLabel = resolveCurrentVoiceSummary(settings),
            multiRoleActive = useMultiRole,
            multiRoleAnalyzing = false,
            multiRoleProgressDone = 0,
            multiRoleProgressTotal = 0,
            multiRoleError = null,
            paragraphSpeakers = if (useMultiRole) buildParagraphSpeakers() else emptyMap(),
        )
        return targetCursor
    }

    private fun buildParagraphSpeakers(): Map<Int, List<SharedParagraphSpeakerChip>> {
        val book = activeBook ?: return emptyMap()
        if (!isMultiRoleEnabled() || units.isEmpty()) return emptyMap()
        val cast = books.castFor(book.bookUrl)
        val byPara = LinkedHashMap<Int, MutableList<SharedParagraphSpeakerChip>>()
        for (u in units) {
            if (u.kind != SegmentKind.Dialogue || u.paragraphIndex < 0) continue
            val assigned = lineRoles[u.index]?.speaker?.takeIf { it.isNotBlank() } ?: continue
            val character = cast.findByNameOrAlias(assigned)
            val chip = SharedParagraphSpeakerChip(
                utteranceIndex = u.index,
                speaker = character?.name ?: assigned,
                isExtra = character == null || character.tier == RoleTier.Extra,
                gender = character?.gender ?: RoleGender.Unknown,
            )
            val list = byPara.getOrPut(u.paragraphIndex) { mutableListOf() }
            if (list.none { it.speaker == chip.speaker }) {
                list += chip
            }
        }
        return byPara
    }

    private fun resolvedSpeakerName(cursor: Int): String? {
        val u = chunkAt(cursor) ?: return null
        if (u.kind != SegmentKind.Dialogue) return null
        return lineRoles[u.index]?.speaker?.takeIf { it.isNotBlank() }
    }

    private fun launchRoleAnalysis(
        book: Book,
        chapterIndex: Int,
        chapterTitle: String,
        chapterUnits: List<SharedNarrationUtterance>,
        startIndex: Int,
    ) {
        roleAnalysisJob?.cancel()
        val dialogueCount = chapterUnits.count { it.kind == SegmentKind.Dialogue }
        if (dialogueCount == 0) return
        val availableEmotions = books.httpTtsSources.value
            .flatMap { it.emotions }
            .map { it.emotionName }
            .distinct()
        roleAnalysisJob = scope.launch(Dispatchers.Default) {
            mutableState.value = mutableState.value.copy(
                multiRoleAnalyzing = true,
                multiRoleProgressDone = 0,
                multiRoleProgressTotal = dialogueCount,
                multiRoleError = null,
            )
            val result = books.assignMultiRoleForChapter(
                book = book,
                chapterIndex = chapterIndex,
                chapterTitle = chapterTitle,
                utterances = chapterUnits,
                startIndex = startIndex,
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
                        mutableState.value = mutableState.value.copy(
                            paragraphSpeakers = buildParagraphSpeakers(),
                            currentSpeaker = resolvedSpeakerName(unitCursor),
                        )
                    }
                },
            )
            if (mutableState.value.active && mutableState.value.chapterIndex == chapterIndex) {
                result.fold(
                    onSuccess = { full ->
                        lineRoles = full
                        mutableState.value = mutableState.value.copy(
                            multiRoleAnalyzing = false,
                            multiRoleError = null,
                            paragraphSpeakers = buildParagraphSpeakers(),
                            currentSpeaker = resolvedSpeakerName(unitCursor),
                        )
                        if (mutableState.value.speaking && !mutableState.value.paused) {
                            scheduleHttpLookahead(unitCursor + 1, books.readerSettings.value.ttsSpeechRate.coerceIn(0.5f, 3.0f))
                        }
                    },
                    onFailure = { err ->
                        mutableState.value = mutableState.value.copy(
                            multiRoleAnalyzing = false,
                            multiRoleError = err.message?.trim()?.take(80) ?: "failed",
                        )
                    },
                )
            }
        }
    }

    private fun loadAndSpeakChapter(targetIndex: Int, charOffset: Int = 0) {
        val book = activeBook ?: return
        val chapter = activeChapters.getOrNull(targetIndex) ?: return
        val cur = mutableState.value
        if (cur.active && cur.textLength > 0) {
            recordHistory(cur, computeLivePositionMs(cur), flush = true)
        }
        cancelJobsAndOutput()
        prewarmedChapterKey = ""
        pausedPositionMs = null
        seekChunk = null
        mutableState.value = cur.copy(
            active = true,
            loading = true,
            speaking = false,
            chapterIndex = targetIndex,
            chapterTitle = chapter.title,
            paragraphs = emptyList(),
            textLength = 0,
            paragraphIndex = -1,
            totalParagraphs = 0,
            utteranceIndex = 0,
            totalUtterances = 0,
            charOffset = charOffset,
            positionMs = 0L,
            durationMs = 0L,
            canSeek = false,
            canPreviousChapter = findAdjacentReadableChapter(targetIndex, -1) != null,
            canNextChapter = findAdjacentReadableChapter(targetIndex, +1) != null,
            chapterFinished = false,
            currentSpeaker = null,
            paragraphSpeakers = emptyMap(),
            multiRoleError = null,
            error = null,
        )
        speakJob = scope.launch {
            loadAndSpeakChapterInternal(targetIndex, charOffset, autoPlay = !mutableState.value.paused)
        }
    }

    private suspend fun loadAndSpeakChapterInternal(
        targetIndex: Int,
        charOffset: Int,
        autoPlay: Boolean,
    ) {
        val book = activeBook ?: return
        val chapter = activeChapters.getOrNull(targetIndex) ?: return
        val cached = books.readCachedChapterText(book, chapter)
        val loaded = if (cached != null) Result.success(cached) else books.loadChapterText(book, chapter, activeChapters)
        loaded.onSuccess { text ->
            setupChapterText(
                book = book,
                chapterIndex = targetIndex,
                chapterTitle = text.title,
                body = text.body,
                startParagraphIndex = 0,
            )
            if (charOffset > 0) {
                selectCharOffset(charOffset)
            } else {
                unitCursor = 0
                seekChunk = null
            }
            books.updateReadingProgress(
                bookUrl = book.bookUrl,
                chapterIndex = targetIndex,
                chapterPos = currentCharOffset(),
                chapterTitle = text.title,
                totalChapters = activeChapters.size,
            )
            saveSession(book, targetIndex, currentCharOffset())
            publishCursorState(speaking = false, paused = !autoPlay, loading = false, error = null)
            if (isMultiRoleEnabled()) {
                launchRoleAnalysis(
                    book = book,
                    chapterIndex = targetIndex,
                    chapterTitle = text.title,
                    chapterUnits = units,
                    startIndex = unitCursor,
                )
            }
            if (units.isEmpty()) {
                handleChapterFinished()
            } else if (autoPlay) {
                onPauseExternalAudio()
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

    private fun launchSpeakLoop() {
        onPauseExternalAudio()
        cancelSpeakAndPrefetch()
        stopAudioOutputs()
        speakJob = scope.launch {
            runSpeakLoop()
        }
    }

    private suspend fun runSpeakLoop() {
        try {
            startPositionTicker()
            while (unitCursor in units.indices) {
                val unit = chunkAt(unitCursor) ?: break
                val role = if (isMultiRoleEnabled()) lineRoles[unit.index] else null
                val settings = books.readerSettings.value
                val rate = settings.ttsSpeechRate.coerceIn(0.5f, 3.0f)
                val target = resolveSpeechTarget(unit = unit, role = role, settings = settings)
                activeTargetKey = target.cacheKeyPart

                val timeline = SharedNarrationTimeline(mutableState.value.textLength, rate)
                val startPosMs = if (unit.paragraphIndex < 0) 0L else timeline.timeAt(unit.charOffset)
                pausedPositionMs = null
                mutableState.value = mutableState.value.copy(
                    paragraphIndex = unit.paragraphIndex,
                    utteranceIndex = unitCursor,
                    charOffset = unit.charOffset,
                    currentText = unit.text,
                    positionMs = startPosMs,
                    durationMs = timeline.durationMs,
                    currentSpeaker = role?.speaker,
                    activeVoiceLabel = target.label,
                    engineType = when (target) {
                        is ResolvedSpeechTarget.Http -> TtsEngineType.Http
                        is ResolvedSpeechTarget.System -> TtsEngineType.System
                    },
                    error = null,
                )

                maybePrewarmNextChapter()

                val error = when (target) {
                    is ResolvedSpeechTarget.Http -> speakHttpUnit(unit = unit, target = target, rate = rate)
                    is ResolvedSpeechTarget.System -> speakSystemUnit(unit = unit, target = target, settings = settings, rate = rate)
                }

                if (error != null) {
                    clearPrefetch()
                    stopPositionTicker()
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

            stopPositionTicker()
            clearPrefetch()
            handleChapterFinished()
        } catch (cancel: CancellationException) {
            stopPositionTicker()
            clearPrefetch()
            stopAudioOutputs()
            throw cancel
        }
    }

    private suspend fun handleChapterFinished() {
        val cur = mutableState.value
        val endMs = cur.durationMs
        mutableState.value = cur.copy(
            loading = false,
            speaking = false,
            chapterFinished = true,
            positionMs = endMs,
        )
        recordHistory(mutableState.value, endMs, flush = true)

        if (coordinator.sleepTimer.consumeEpisodeEnd() || cur.stopAfterChapter) {
            pausedPositionMs = endMs
            mutableState.value = mutableState.value.copy(
                paused = true,
                stopAfterChapter = false,
                chapterFinished = true,
            )
            return
        }

        if (books.readerSettings.value.ttsAutoNextChapter) {
            val next = findAdjacentReadableChapter(cur.chapterIndex, +1)
            if (next != null) {
                loadAndSpeakChapter(next)
                return
            }
        }
        pausedPositionMs = endMs
        mutableState.value = mutableState.value.copy(paused = true)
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
                speechStartedAtMs = nowElapsedMs()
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
        val targetKey = target.cacheKeyPart
        val existing = prefetchMap.remove(unitCursor)?.takeIf {
            it.targetKey == targetKey && it.rate == rate
        }?.deferred
        if (existing == null) {
            mutableState.value = mutableState.value.copy(loading = true)
        }

        val audioResult = if (existing != null) {
            existing.await()
        } else {
            synthesizeHttpWithCacheAndRetry(target = target, text = unit.text, rate = rate)
        }

        val audio = audioResult.getOrElse { err ->
            return err.message ?: "http_tts_failed"
        }

        // Prefetch up to 3 upcoming sentences concurrently while current clip plays.
        scheduleHttpLookahead(fromIndex = unitCursor + 1, rate = rate)

        val playRes = clipPlayer.playClip(
            bytes = audio.bytes,
            contentType = audio.contentType,
            onStart = {
                speechStartedAtMs = nowElapsedMs()
                mutableState.value = mutableState.value.copy(loading = false, speaking = true, paused = false, error = null)
            },
        )
        return playRes.exceptionOrNull()?.let { it.message ?: "audio_play_failed" }
    }

    private suspend fun synthesizeHttpWithCacheAndRetry(
        target: ResolvedSpeechTarget.Http,
        text: String,
        rate: Float,
    ): Result<SharedHttpTtsAudio> {
        val cacheKey = "${target.cacheKeyPart}|${(rate * 100f).roundToInt()}|$text"
        books.readCachedHttpTtsAudio(cacheKey)?.let { cached ->
            return Result.success(cached)
        }
        var lastFailure: Result<SharedHttpTtsAudio>? = null
        repeat(HttpSynthMaxAttempts) { attempt ->
            val res = books.synthesizeHttpTts(
                source = target.source,
                text = text,
                rateMultiplier = rate,
                speakerOverride = target.speaker,
                emotionOverride = target.emotion,
            )
            if (res.isSuccess) {
                res.getOrNull()?.let { books.writeCachedHttpTtsAudio(cacheKey, it) }
                return res
            }
            lastFailure = res
            if (attempt + 1 < HttpSynthMaxAttempts) delay(280L)
        }
        return lastFailure ?: Result.failure(IllegalStateException("http_tts_failed"))
    }

    private fun scheduleHttpLookahead(fromIndex: Int, rate: Float) {
        val settings = books.readerSettings.value
        val multi = isMultiRoleEnabled()
        val endIdx = minOf(fromIndex + HttpLookaheadCount - 1, units.lastIndex)
        // Drop stale entries outside the active window.
        val staleKeys = prefetchMap.keys.filter { it < fromIndex || it > endIdx }
        staleKeys.forEach { k -> prefetchMap.remove(k)?.deferred?.cancel() }

        for (idx in fromIndex..endIdx) {
            val u = units.getOrNull(idx) ?: continue
            val role = if (multi) lineRoles[u.index] else null
            val target = resolveSpeechTarget(u, role, settings) as? ResolvedSpeechTarget.Http ?: continue
            val key = target.cacheKeyPart
            val existing = prefetchMap[idx]
            if (existing != null && existing.targetKey == key && existing.rate == rate && !existing.deferred.isCancelled) {
                continue
            }
            existing?.deferred?.cancel()
            val deferred = scope.async(Dispatchers.IO) {
                synthesizeHttpWithCacheAndRetry(target = target, text = u.text, rate = rate)
            }
            prefetchMap[idx] = PrefetchedHttpAudio(targetKey = key, rate = rate, deferred = deferred)
        }
    }

    private fun maybePrewarmNextChapter() {
        val book = activeBook ?: return
        if (!books.readerSettings.value.ttsAutoNextChapter || units.isEmpty()) return
        val multi = isMultiRoleEnabled()
        val threshold = if (multi) {
            minOf((units.size * 0.6f).toInt(), (units.size - 15).coerceAtLeast(0))
        } else {
            minOf((units.size * 0.75f).toInt(), (units.size - 6).coerceAtLeast(0))
        }
        if (unitCursor < threshold) return
        val nextIdx = findAdjacentReadableChapter(mutableState.value.chapterIndex, +1) ?: return
        val nextChapter = activeChapters.getOrNull(nextIdx) ?: return
        val targetKey = "${book.bookUrl}#$nextIdx"
        if (prewarmedChapterKey == targetKey) return
        prewarmedChapterKey = targetKey
        prewarmJob?.cancel()
        prewarmJob = scope.launch(Dispatchers.IO) {
            val loaded = books.readCachedChapterText(book, nextChapter)
                ?: books.loadChapterText(book, nextChapter, activeChapters).getOrNull()
                ?: return@launch
            if (multi) {
                val nextUnits = books.splitChapterForNarration(loaded.title, loaded.body, multiRole = true)
                val emotions = books.httpTtsSources.value.flatMap { it.emotions }.map { it.emotionName }.distinct()
                books.assignMultiRoleForChapter(
                    book = book,
                    chapterIndex = nextIdx,
                    chapterTitle = loaded.title,
                    utterances = nextUnits,
                    startIndex = 0,
                    availableEmotions = emotions,
                )
            }
        }
    }

    private suspend fun reapplyPurificationToActiveChapter() {
        val book = activeBook ?: return
        val cur = mutableState.value
        if (!cur.active) return
        val chapter = activeChapters.getOrNull(cur.chapterIndex) ?: return
        val reloaded = books.readCachedChapterText(book, chapter) ?: return
        val newBody = reloaded.body
        val newTitle = reloaded.title
        if (newTitle == cur.chapterTitle && splitChapterParagraphs(newBody) == activeParagraphs) return
        val snapOffset = SharedNarrationTimeline(cur.textLength, cur.speechRate)
            .offsetAt(computeLivePositionMs(cur))
        val wasSpeaking = cur.speaking && !cur.paused
        cancelJobsAndOutput()
        setupChapterText(
            book = book,
            chapterIndex = cur.chapterIndex,
            chapterTitle = newTitle,
            body = newBody,
            startParagraphIndex = 0,
        )
        selectCharOffset(snapOffset)
        publishCursorState(speaking = false, paused = !wasSpeaking, loading = false, error = null)
        if (isMultiRoleEnabled()) {
            launchRoleAnalysis(book, cur.chapterIndex, newTitle, units, unitCursor)
        }
        if (wasSpeaking) launchSpeakLoop()
    }

    private fun startPositionTicker() {
        stopPositionTicker()
        tickerJob = scope.launch {
            while (isActive) {
                delay(500L)
                val cur = mutableState.value
                if (!cur.active || !cur.speaking || cur.paused) continue
                val pos = computeLivePositionMs(cur)
                if (pos != cur.positionMs) {
                    mutableState.value = cur.copy(positionMs = pos)
                }
                recordHistory(mutableState.value, pos, flush = false)
            }
        }
    }

    private fun stopPositionTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun computeLivePositionMs(st: SharedBookNarrationState): Long {
        val timeline = SharedNarrationTimeline(st.textLength, st.speechRate)
        if (st.chapterFinished) return timeline.durationMs
        val start = if (st.paragraphIndex < 0) 0L else timeline.timeAt(st.charOffset)
        if (!st.speaking || st.paused || st.paragraphIndex < 0) return pausedPositionMs ?: start
        val elapsed = (nowElapsedMs() - speechStartedAtMs).coerceAtLeast(0L)
        return (start + elapsed).coerceAtMost(timeline.timeAt(st.charOffset + st.currentText.length))
    }

    private fun recordHistory(st: SharedBookNarrationState, positionMs: Long, flush: Boolean) {
        val store = listens ?: return
        val book = activeBook ?: return
        val chapter = activeChapters.getOrNull(st.chapterIndex) ?: return
        if (!st.active || activeBookKey.isBlank()) return
        val timeline = SharedNarrationTimeline(st.textLength, st.speechRate)
        val bookmark = SharedNarrationBookmark(
            book = book.copy(intro = null, variableJson = null),
            chapterIndex = st.chapterIndex,
            chapterUrl = chapter.url,
            textLength = st.textLength,
            originalOffset = timeline.offsetAt(positionMs),
            originalTitle = chapter.title,
        )
        val locator = runCatching {
            NarrationJson.encodeToString(SharedNarrationBookmark.serializer(), bookmark)
        }.getOrNull() ?: return
        val item = NarrationChapterPlaybackItem(
            key = "tts:$activeBookKey:${st.chapterIndex}",
            title = st.chapterTitle.ifBlank { chapter.title },
            subtitle = book.name,
            coverUrl = book.displayCoverUrl,
        )
        store.observeNarration(
            bookKey = activeBookKey,
            author = book.author,
            chapter = item,
            locator = locator,
            positionMs = positionMs,
            durationMs = st.durationMs,
        )
        if (flush) store.flush()
    }

    private fun saveSession(book: Book, chapterIndex: Int, charOffset: Int) {
        val store = sessionStore ?: return
        val compact = book.copy(intro = null, variableJson = null)
        val encoded = runCatching { NarrationJson.encodeToString(Book.serializer(), compact) }.getOrNull() ?: return
        store.edit {
            putString("book", encoded)
            putInt("chapter", chapterIndex)
            putInt("offset", charOffset)
        }
    }

    private fun clearSavedSession() {
        sessionStore?.edit {
            remove("book")
            remove("chapter")
            remove("offset")
        }
    }

    private fun restoreSavedSessionIfCached() {
        val store = sessionStore ?: return
        val rawBook = store.getString("book", null) ?: return
        scope.launch {
            val savedBook = runCatching { NarrationJson.decodeFromString(Book.serializer(), rawBook) }.getOrNull()
                ?: return@launch
            val book = books.findShelfBook(savedBook.bookUrl) ?: savedBook
            val idx = store.getInt("chapter", 0)
            val offset = store.getInt("offset", 0)
            val chapters = books.peekChapters(book.bookUrl)
            val chapter = chapters.getOrNull(idx) ?: return@launch
            if (mutableState.value.active) return@launch
            activeBook = book
            activeBookKey = books.bookKeyFor(book.bookUrl)
            activeChapters = chapters
            val cached = books.readCachedChapterText(book, chapter)
            if (cached != null) {
                setupChapterText(book, idx, cached.title, cached.body, startParagraphIndex = 0)
                if (offset > 0) selectCharOffset(offset)
                val posMs = SharedNarrationTimeline(mutableState.value.textLength, mutableState.value.speechRate)
                    .timeAt(currentCharOffset())
                pausedPositionMs = posMs
                publishCursorState(speaking = false, paused = true, loading = false, error = null, explicitPositionMs = posMs)
            } else {
                val settings = books.readerSettings.value
                mutableState.value = SharedBookNarrationState(
                    active = true,
                    speaking = false,
                    paused = true,
                    bookUrl = book.bookUrl,
                    bookKey = activeBookKey,
                    bookName = book.name,
                    bookAuthor = book.author,
                    bookCoverUrl = book.displayCoverUrl,
                    chapterIndex = idx,
                    totalChapters = chapters.size,
                    chapterTitle = chapter.title,
                    charOffset = offset,
                    canPreviousChapter = findAdjacentReadableChapter(idx, -1) != null,
                    canNextChapter = findAdjacentReadableChapter(idx, +1) != null,
                    speechRate = settings.ttsSpeechRate.coerceIn(0.5f, 3.0f),
                    voiceName = settings.ttsSystemVoiceName,
                    engineType = settings.ttsEngineType,
                    activeHttpSourceId = settings.ttsHttpSourceId,
                    activeVoiceLabel = resolveCurrentVoiceSummary(settings),
                )
            }
        }
    }

    private fun selectCharOffset(offset: Int) {
        val hit = units.speechAt(offset)
        if (hit == null) {
            seekChunk = null
            unitCursor = units.indexOfFirst { it.paragraphIndex >= 0 }.coerceAtLeast(0)
            return
        }
        unitCursor = hit.index
        val original = units.getOrNull(hit.index)
        seekChunk = if (original != null && hit != original) hit else null
    }

    private fun chunkAt(index: Int): SharedNarrationUtterance? =
        seekChunk?.takeIf { it.index == index } ?: units.getOrNull(index)

    private fun currentCharOffset(): Int = chunkAt(unitCursor)?.charOffset ?: 0

    private fun publishCursorState(
        speaking: Boolean,
        paused: Boolean,
        loading: Boolean,
        error: String?,
        explicitPositionMs: Long? = null,
    ) {
        val unit = chunkAt(unitCursor)
        val cur = mutableState.value
        val timeline = SharedNarrationTimeline(cur.textLength, cur.speechRate)
        val posMs = explicitPositionMs ?: if (unit == null || unit.paragraphIndex < 0) 0L else timeline.timeAt(unit.charOffset)
        mutableState.value = cur.copy(
            speaking = speaking,
            paused = paused,
            loading = loading,
            paragraphIndex = unit?.paragraphIndex ?: -1,
            utteranceIndex = unitCursor,
            charOffset = unit?.charOffset ?: 0,
            currentText = unit?.text.orEmpty(),
            positionMs = posMs,
            durationMs = timeline.durationMs,
            currentSpeaker = resolvedSpeakerName(unitCursor),
            error = error,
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

    private fun clearPrefetch() {
        prefetchMap.values.forEach { it.deferred.cancel() }
        prefetchMap.clear()
    }

    private fun cancelSpeakAndPrefetch() {
        stopPositionTicker()
        speakJob?.cancel()
        speakJob = null
        clearPrefetch()
    }

    private fun cancelJobsAndOutput() {
        cancelSpeakAndPrefetch()
        roleAnalysisJob?.cancel()
        roleAnalysisJob = null
        prewarmJob?.cancel()
        prewarmJob = null
        stopAudioOutputs()
    }

    private fun stopAudioOutputs() {
        systemTts?.stop()
        audioClipPlayer?.stop()
    }

    private fun findAdjacentReadableChapter(fromIndex: Int, delta: Int): Int? {
        var idx = fromIndex + delta
        while (idx in activeChapters.indices) {
            if (!activeChapters[idx].isVolume) return idx
            idx += delta
        }
        return null
    }

    private fun nowElapsedMs(): Long = monotonicNanos() / 1_000_000L
}

private fun List<SharedNarrationUtterance>.speechAt(offset: Int): SharedNarrationUtterance? {
    if (isEmpty()) return null
    val index = binarySearch { it.charOffset.compareTo(offset) }
    var target = if (index >= 0) index else (-index - 2).coerceAtLeast(0)
    while (target < lastIndex && (
            this[target].paragraphIndex < 0 ||
                this[target + 1].charOffset <= offset ||
                this[target].charOffset + this[target].text.length <= offset
            )
    ) {
        target++
    }
    while (target < size) {
        val chunk = this[target]
        if (chunk.paragraphIndex < 0) {
            target++
            continue
        }
        val skip = (offset - chunk.charOffset).coerceIn(0, (chunk.text.length - 1).coerceAtLeast(0))
        val adjustedSkip = if (skip > 0 && chunk.text[skip].isLowSurrogate() && chunk.text[skip - 1].isHighSurrogate()) {
            skip - 1
        } else {
            skip
        }
        val sliced = chunk.text.drop(adjustedSkip)
        if (sliced.any { it.isLetterOrDigit() }) {
            return if (adjustedSkip == 0) chunk else chunk.copy(charOffset = chunk.charOffset + adjustedSkip, text = sliced)
        }
        target++
    }
    return null
}
