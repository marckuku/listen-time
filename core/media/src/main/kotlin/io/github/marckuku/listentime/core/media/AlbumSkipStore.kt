package io.github.marckuku.listentime.core.media

import android.content.Context
import io.github.marckuku.listentime.core.model.AlbumSkip

/** The intro and outro each album skips, kept on this device. An album without an entry skips nothing. */
class AlbumSkipStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("album-skip", Context.MODE_PRIVATE)

    fun get(albumId: String): AlbumSkip {
        val parts = preferences.getString(albumId, null)?.split(',') ?: return AlbumSkip()
        val intro = parts.getOrNull(0)?.toIntOrNull()
        val outro = parts.getOrNull(1)?.toIntOrNull()
        return if (parts.size == 2 && intro != null && outro != null) AlbumSkip(intro, outro).coerced() else AlbumSkip()
    }

    fun set(albumId: String, skip: AlbumSkip) {
        val editor = preferences.edit()
        if (skip.isOff) editor.remove(albumId) else editor.putString(albumId, "${skip.introSeconds},${skip.outroSeconds}")
        editor.apply()
    }

    fun exportAll(): Map<String, AlbumSkip> = buildMap {
        for (key in preferences.all.keys) {
            val skip = this@AlbumSkipStore.get(key)
            if (!skip.isOff) put(key, skip)
        }
    }

    fun replaceAll(values: Map<String, AlbumSkip>) {
        val editor = preferences.edit().clear()
        values.forEach { (albumId, skip) ->
            val coerced = skip.coerced()
            if (albumId.isNotBlank() && !coerced.isOff) {
                editor.putString(albumId, "${coerced.introSeconds},${coerced.outroSeconds}")
            }
        }
        editor.apply()
    }
}