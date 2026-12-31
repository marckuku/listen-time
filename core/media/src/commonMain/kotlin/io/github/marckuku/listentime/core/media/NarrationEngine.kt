package io.github.marckuku.listentime.core.media

import io.github.marckuku.listentime.core.platform.monotonicNanos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/** Installed OS TTS engine descriptor (Android TTS engine package, macOS/iOS AVSpeech, Windows SAPI, Linux speech-dispatcher). */
data class SystemTtsEngineInfo(
    val packageName: String,
    val label: String,
)

/** Available system TTS voice descriptor shared across all platforms. */
data class SystemTtsVoiceInfo(
    val name: String,
    val displayName: String,
    val localeTag: String,
    val isNetwork: Boolean,
)

/** Non-blocking UI feedback emitted by narration controllers instead of platform-bound Android Toasts. */
enum class NarrationUiNotice {
    ChapterLoadFailed,
    SynthesisFailed,
    EngineUnavailable,
}

/**
 * Cross-platform contract for OS-native text-to-speech engines:
 * - Android: `android.speech.tts.TextToSpeech`
 * - macOS / iOS: `AVSpeechSynthesizer`
 * - Windows / Linux: SAPI / `speech-dispatcher`
 */
interface PlatformSystemTts {
    suspend fun queryEngines(): List<SystemTtsEngineInfo>
    suspend fun queryVoices(enginePackage: String = ""): List<SystemTtsVoiceInfo>
    suspend fun speak(
        utteranceId: String,
        text: String,
        rate: Float,
        pitch: Float = 1f,
        enginePackage: String = "",
        voiceName: String = "",
        onStart: () -> Unit = {},
        onDone: () -> Unit = {},
        onError: (String?) -> Unit = {},
    )
    fun stop()
    fun release()
}

/**
 * Lightweight cross-platform audio clip player dedicated to HTTP TTS novel read-aloud.
 * Kept strictly separate from audiobook/music [PlatformAudioEngine] and Ximalaya `UsageLedger`.
 */
interface PlatformAudioClipPlayer {
    suspend fun playClip(
        bytes: ByteArray,
        contentType: String? = null,
        onStart: () -> Unit = {},
    ): Result<Unit>

    fun stop()
    fun release()
}

/** Lightweight cross-platform chapter narration playback state used by [NarrationCoordinator]. */
data class NarrationProgress(
    val active: Boolean = false,
    val speaking: Boolean = false,
    val paused: Boolean = false,
    val chapterIndex: Int = 0,
    val totalChapters: Int = 0,
    val utteranceIndex: Int = 0,
    val totalUtterances: Int = 0,
    val speechRate: Float = 1f,
)

/**
 * Platform-independent sentence-queue & sleep-timer coordinator for novel read-aloud.
 * Delegates actual speech output to [PlatformSystemTts] or an HTTP TTS audio engine, and exposes
 * [notices] for Snackbar presentation instead of Android `Toast`.
 */
class NarrationCoordinator(
    scope: CoroutineScope,
    readSleepMinutes: () -> Int = { 30 },
    saveSleepMinutes: (Int) -> Unit = {},
    clockMs: () -> Long = { monotonicNanos() / 1_000_000L },
    private val onSleepExpired: () -> Unit = {},
) {
    val sleepTimer = SleepTimerController(
        readMinutes = readSleepMinutes,
        saveMinutes = saveSleepMinutes,
        scope = scope,
        clockMs = clockMs,
        onExpire = onSleepExpired,
    )

    private val mutableProgress = MutableStateFlow(NarrationProgress())
    val progress: StateFlow<NarrationProgress> = mutableProgress.asStateFlow()

    private val mutableNotices = MutableSharedFlow<NarrationUiNotice>(extraBufferCapacity = 4)
    val notices: SharedFlow<NarrationUiNotice> = mutableNotices.asSharedFlow()

    fun emitNotice(notice: NarrationUiNotice) {
        mutableNotices.tryEmit(notice)
    }

    fun updateProgress(transform: (NarrationProgress) -> NarrationProgress) {
        mutableProgress.value = transform(mutableProgress.value)
    }

    fun reset() {
        sleepTimer.cancel()
        mutableProgress.value = NarrationProgress()
    }
}
