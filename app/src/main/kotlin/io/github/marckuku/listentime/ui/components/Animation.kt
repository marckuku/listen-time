package io.github.marckuku.listentime.ui.components

import android.content.ContentResolver
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext

/**
 * False when the system has animations removed.
 *
 * Every skeleton block and playing mark on screen asks for this, so one observer follows the setting for the whole app
 * instead of one per block. Being watched rather than read once, turning 移除动画 on or off takes effect at once; the
 * writes below are all on the main thread, from composition and from the observer.
 */
@Composable
fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    SideEffect { AnimationSetting.watch(context) }
    return AnimationSetting.enabled
}

private object AnimationSetting {
    private val state = mutableStateOf(true)
    private var registered = false

    val enabled: Boolean get() = state.value

    fun watch(context: Context) {
        if (registered) return
        registered = true
        val resolver = context.contentResolver
        state.value = resolver.animationsEnabled()
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                state.value = resolver.animationsEnabled()
            }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
    }
}

private fun ContentResolver.animationsEnabled(): Boolean =
    Settings.Global.getFloat(this, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
