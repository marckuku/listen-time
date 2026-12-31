package io.github.marckuku.listentime.core.book.store

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream

fun BookCoverStore.addImage(id: String, bitmap: Bitmap) {
    val bytes = ByteArrayOutputStream().use { out ->
        check(bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out))
        out.toByteArray()
    }
    addImageBytes(id, bytes)
}

fun BookCoverStore.pin(bitmap: Bitmap): String {
    val bytes = ByteArrayOutputStream().use { out ->
        check(bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out))
        out.toByteArray()
    }
    return pinBytes(bytes)
}
