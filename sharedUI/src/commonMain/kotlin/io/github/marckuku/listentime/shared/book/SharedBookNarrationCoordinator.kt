package io.github.marckuku.listentime.shared.book

import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import io.github.marckuku.listentime.core.book.model.TtsEngineType
import io.github.marckuku.listentime.core.media.NarrationCoordinator
import io.github.marckuku.listentime.core.media.PlatformSystemTts
import io.github.marckuku.listentime.core.media.SleepTimerState
import io.github.marckuku.listentime.core.media.SystemTtsVoiceInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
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
    val chapterIndex: Int = 0,
    val totalChapters: Int = 0,
    val chapterTitle: String = "",
    val paragraphIndex: Int = 0,
    val totalParagraphs: Int = 0,
    val currentText: String = "",
    val speechRate: Float = 1.0f,
    val voiceName: String = "",
    val engineType: TtsEngineType = TtsEngineType.System,
    val stopAfterChapter: Boolean = false,
    val sleepPresetMinutes: Int? = null,
    val sleepTimer: SleepTimerState = SleepTimerState(),
    val error: String? = null,
)

private data class SpeakUnit(
    val paragraphIndex: Int,
    val text: String,
)

/**
 * Cross-platform novel read-aloud controller wired to [PlatformSystemTts] and [NarrationCoordinator].
 * Strictly never touches Ximalaya `UsageLedger`, album playback speed, or music sleep timers.
 */
class SharedBookNarrationCoordinator(
    private val books: SharedBookGateway,
    private val systemTts: PlatformSystemTts?,
    private val scope: CoroutineScope,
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
    private var units: List<SpeakUnit> = emptyList()
    private var unitCursor: Int = 0
    private var speakJob: Job? = null

    init {
        scope.launch {
            coordinator.sleepTimer.state.collect { timer ->
                mutableState.value = mutableState.value.copy(sleepTimer = timer)
            }
        }
    }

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
        onPauseExternalAudio()
        activeBook = book
        activeChapters = chapters
        val settings = books.readerSettings.value
        val built = buildSpeakUnits(chapterTitle, paragraphs)
        units = built
        unitCursor = built.indexOfFirst { it.paragraphIndex >= startParagraphIndex }.takeIf { it >= 0 } ?: 0
        mutableState.value = mutableState.value.copy(
            active = true,
            speaking = false,
            paused = false,
            loading = false,
            bookUrl = book.bookUrl,
            bookName = book.name,
            chapterIndex = chapterIndex,
            totalChapters = chapters.size,
            chapterTitle = chapterTitle,
            paragraphIndex = built.getOrNull(unitCursor)?.paragraphIndex?.coerceAtLeast(0) ?: 0,
            totalParagraphs = paragraphs.size,
            currentText = built.getOrNull(unitCursor)?.text.orEmpty(),
            speechRate = settings.ttsSpeechRate.coerceIn(0.5f, 3.0f),
            voiceName = settings.ttsSystemVoiceName,
            engineType = settings.ttsEngineType,
            error = null,
        )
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
        speakJob?.cancel()
        speakJob = null
        systemTts?.stop()
        if (mutableState.value.active) {
            mutableState.value = mutableState.value.copy(speaking = false, paused = true, loading = false)
        }
    }

    fun resume() {
        val cur = mutableState.value
        if (!cur.active || units.isEmpty()) return
        onPauseExternalAudio()
        mutableState.value = cur.copy(paused = false, error = null)
        launchSpeakLoop()
    }

    fun stop() {
        speakJob?.cancel()
        speakJob = null
        systemTts?.stop()
        coordinator.reset()
        activeBook = null
        activeChapters = emptyList()
        units = emptyList()
        unitCursor = 0
        mutableState.value = SharedBookNarrationState(
            speechRate = books.readerSettings.value.ttsSpeechRate.coerceIn(0.5f, 3.0f),
            voiceName = books.readerSettings.value.ttsSystemVoiceName,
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

    fun selectSystemVoice(voiceName: String) {
        books.updateReaderSettings {
            it.copy(ttsEngineType = TtsEngineType.System, ttsSystemVoiceName = voiceName)
        }
        mutableState.value = mutableState.value.copy(
            engineType = TtsEngineType.System,
            voiceName = voiceName,
        )
        if (mutableState.value.active && !mutableState.value.paused) {
            launchSpeakLoop()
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

    private fun loadAndSpeakChapter(targetIndex: Int) {
        val book = activeBook ?: return
        val chapter = activeChapters.getOrNull(targetIndex) ?: return
        speakJob?.cancel()
        systemTts?.stop()
        mutableState.value = mutableState.value.copy(
            loading = true,
            speaking = false,
            chapterIndex = targetIndex,
            chapterTitle = chapter.title,
            error = null,
        )
        speakJob = scope.launch {
            val loaded = books.loadChapterText(book, chapter, activeChapters)
            loaded.onSuccess { text ->
                val paragraphs = splitChapterParagraphs(text.body)
                units = buildSpeakUnits(text.title, paragraphs)
                unitCursor = 0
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
                )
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
        speakJob?.cancel()
        systemTts?.stop()
        speakJob = scope.launch {
            runSpeakLoop()
        }
    }

    private suspend fun runSpeakLoop() {
        val tts = systemTts
        if (tts == null) {
            mutableState.value = mutableState.value.copy(
                speaking = false,
                paused = true,
                error = "tts_unavailable",
            )
            return
        }
        try {
            while (unitCursor in units.indices) {
                val unit = units[unitCursor]
                syncCursorState()
                val settings = books.readerSettings.value
                val finished = CompletableDeferred<String?>()
                tts.speak(
                    utteranceId = "book-${mutableState.value.chapterIndex}-$unitCursor",
                    text = unit.text,
                    rate = settings.ttsSpeechRate.coerceIn(0.5f, 3.0f),
                    pitch = settings.ttsPitch.coerceIn(0.5f, 2.0f),
                    enginePackage = settings.ttsSystemEnginePkg,
                    voiceName = settings.ttsSystemVoiceName,
                    onStart = {
                        mutableState.value = mutableState.value.copy(speaking = true, paused = false, error = null)
                    },
                    onDone = {
                        finished.complete(null)
                    },
                    onError = { err ->
                        finished.complete(err ?: "tts_error")
                    },
                )
                val error = finished.await()
                if (error != null) {
                    mutableState.value = mutableState.value.copy(
                        speaking = false,
                        paused = true,
                        error = error,
                    )
                    return
                }
                unitCursor++
            }

            if (mutableState.value.stopAfterChapter) {
                mutableState.value = mutableState.value.copy(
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
            mutableState.value = mutableState.value.copy(speaking = false, paused = true)
        } catch (cancel: CancellationException) {
            systemTts.stop()
            throw cancel
        }
    }

    private fun syncCursorState() {
        val unit = units.getOrNull(unitCursor) ?: return
        mutableState.value = mutableState.value.copy(
            paragraphIndex = unit.paragraphIndex.coerceAtLeast(0),
            currentText = unit.text,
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

    private fun buildSpeakUnits(chapterTitle: String, paragraphs: List<String>): List<SpeakUnit> {
        val list = ArrayList<SpeakUnit>()
        if (chapterTitle.isNotBlank()) {
            list.add(SpeakUnit(paragraphIndex = 0, text = chapterTitle.trim()))
        }
        paragraphs.forEachIndexed { idx, para ->
            splitSpeakableChunks(para).forEach { chunk ->
                list.add(SpeakUnit(paragraphIndex = idx, text = chunk))
            }
        }
        return list
    }
}
