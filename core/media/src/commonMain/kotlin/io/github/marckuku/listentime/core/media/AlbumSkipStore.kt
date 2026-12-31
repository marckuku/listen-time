package io.github.marckuku.listentime.core.media

import io.github.marckuku.listentime.core.data.KeyValueStore
import io.github.marckuku.listentime.core.model.AlbumSkip

/** The intro and outro each album skips, kept on this device. An album without an entry skips nothing. */
class AlbumSkipStore(private val preferences: KeyValueStore) {
    fun get(albumId: String): AlbumSkip {
        val parts = preferences.getString(albumId, null)?.split(',') ?: return AlbumSkip()
        val intro = parts.getOrNull(0)?.toIntOrNull()
        val outro = parts.getOrNull(1)?.toIntOrNull()
        return if (parts.size == 2 && intro != null && outro != null) AlbumSkip(intro, outro).coerced() else AlbumSkip()
    }

    fun set(albumId: String, skip: AlbumSkip) {
        preferences.edit {
            if (skip.isOff) remove(albumId) else putString(albumId, "${skip.introSeconds},${skip.outroSeconds}")
        }
    }

    fun exportAll(): Map<String, AlbumSkip> = buildMap {
        for (key in preferences.getAll().keys) {
            val skip = this@AlbumSkipStore.get(key)
            if (!skip.isOff) put(key, skip)
        }
    }

    fun replaceAll(values: Map<String, AlbumSkip>) {
        preferences.edit {
            clear()
            values.forEach { (albumId, skip) ->
                val coerced = skip.coerced()
                if (albumId.isNotBlank() && !coerced.isOff) {
                    putString(albumId, "${coerced.introSeconds},${coerced.outroSeconds}")
                }
            }
        }
    }
}
