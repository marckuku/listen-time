package io.github.marckuku.listentime.core.media

import io.github.marckuku.listentime.core.data.KeyValueStore

/**
 * The sleep timer length last started on this device. The next timer opens at that length, because people tend to set
 * the same one each time.
 */
class SleepTimerStore(private val preferences: KeyValueStore) {
    fun minutes(): Int = preferences.getInt(Minutes, DefaultMinutes).takeIf { it in MinMinutes..MaxMinutes } ?: DefaultMinutes

    fun setMinutes(minutes: Int) {
        preferences.edit { putInt(Minutes, minutes.coerceIn(MinMinutes, MaxMinutes)) }
    }

    private companion object {
        const val Minutes = "minutes"
        const val DefaultMinutes = 30
        const val MinMinutes = 1
        const val MaxMinutes = 120
    }
}
