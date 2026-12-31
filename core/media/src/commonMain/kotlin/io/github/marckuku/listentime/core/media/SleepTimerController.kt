package io.github.marckuku.listentime.core.media

import io.github.marckuku.listentime.core.platform.monotonicNanos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Owns audiobook / narration sleep-timer countdowns and "pause at episode end" state independently from the player.
 */
class SleepTimerController(
    private val readMinutes: () -> Int,
    private val saveMinutes: (Int) -> Unit,
    private val scope: CoroutineScope,
    private val clockMs: () -> Long = { monotonicNanos() / 1_000_000L },
    private val onExpire: () -> Unit,
) {
    private val mutableState = MutableStateFlow(SleepTimerState())
    val state: StateFlow<SleepTimerState> = mutableState.asStateFlow()
    val atEpisodeEnd: Boolean get() = mutableState.value.atEpisodeEnd

    private var countdownJob: Job? = null
    private var currentDeadlineMs: Long = 0L

    fun start(minutes: Int) {
        saveMinutes(minutes)
        launchCountdown(minutes * 60_000L)
    }

    /** Extends an active minute countdown by [deltaMinutes], capped at [maxMinutes] without altering saved presets. */
    fun extend(deltaMinutes: Int, maxMinutes: Int = 120) {
        if (!mutableState.value.active || mutableState.value.atEpisodeEnd) return
        val remaining = (currentDeadlineMs - clockMs()).coerceAtLeast(0L)
        val extended = (remaining + deltaMinutes * 60_000L).coerceIn(1_000L, maxMinutes * 60_000L)
        launchCountdown(extended)
    }

    private fun launchCountdown(durationMs: Long) {
        countdownJob?.cancel()
        val deadline = clockMs() + durationMs
        currentDeadlineMs = deadline
        mutableState.value = SleepTimerState(remainingMs = (durationMs + 999) / 1000 * 1000)
        countdownJob = scope.launch {
            while (true) {
                val remaining = deadline - clockMs()
                if (remaining <= 0) break
                mutableState.value = SleepTimerState(remainingMs = (remaining + 999) / 1000 * 1000)
                delay(minOf(remaining, 1_000L))
            }
            currentDeadlineMs = 0L
            countdownJob = null
            mutableState.value = SleepTimerState()
            onExpire()
        }
    }

    fun lastMinutes(): Int = readMinutes()

    fun stopAtEpisodeEnd() {
        cancel()
        mutableState.value = SleepTimerState(atEpisodeEnd = true)
    }

    /** Clears the "stop at episode end" flag when an episode finishes naturally, returning true if it was active. */
    fun consumeEpisodeEnd(): Boolean {
        if (!mutableState.value.atEpisodeEnd) return false
        cancel()
        return true
    }

    fun cancel() {
        countdownJob?.cancel()
        countdownJob = null
        currentDeadlineMs = 0L
        if (mutableState.value.active) mutableState.value = SleepTimerState()
    }
}
