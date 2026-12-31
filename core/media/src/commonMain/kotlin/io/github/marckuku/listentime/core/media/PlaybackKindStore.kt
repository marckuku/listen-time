package io.github.marckuku.listentime.core.media

import io.github.marckuku.listentime.core.data.KeyValueStore
import io.github.marckuku.listentime.core.model.ContentKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Which kind of content played last, kept on disk. Both kinds bring their queue back at launch, and this decides which
 * of the two the mini player, the full player and the notification show: the one the listener was last hearing.
 */
internal class PlaybackKindStore(private val preferences: KeyValueStore) {
    private val mutableLast = MutableStateFlow(
        preferences.getString(Key, null)?.let { saved -> ContentKind.entries.firstOrNull { it.key == saved } },
    )

    /** Null until something has played on this device. */
    val last: StateFlow<ContentKind?> = mutableLast.asStateFlow()

    fun set(kind: ContentKind) {
        if (mutableLast.value == kind) return
        mutableLast.value = kind
        preferences.edit { putString(Key, kind.key) }
    }

    private companion object {
        const val Key = "last"
    }
}
