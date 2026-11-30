package io.github.marckuku.listentime.core.media

import android.content.Context
import io.github.marckuku.listentime.core.model.ContentKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Which kind of content played last, kept on disk. Both kinds bring their queue back at launch, and this decides which
 * of the two the mini player, the full player and the notification show: the one the listener was last hearing.
 */
internal class PlaybackKindStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("playback-kind", Context.MODE_PRIVATE)
    private val mutableLast = MutableStateFlow(
        preferences.getString(Key, null)?.let { saved -> ContentKind.entries.firstOrNull { it.key == saved } },
    )

    /** Null until something has played on this device. */
    val last: StateFlow<ContentKind?> = mutableLast.asStateFlow()

    fun set(kind: ContentKind) {
        if (mutableLast.value == kind) return
        mutableLast.value = kind
        preferences.edit().putString(Key, kind.key).apply()
    }

    private companion object {
        const val Key = "last"
    }
}
