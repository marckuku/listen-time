package io.github.marckuku.listentime.core.book.narration

import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import kotlin.math.roundToInt
import kotlinx.serialization.Serializable

/**
 * Cross-platform serialized locator persisted inside `ListenHistoryStore` narration rows.
 * Matches Android `NarrationBookmark` JSON schema 1:1 so backups & `listen-history.db` are portable.
 */
@Serializable
data class SharedNarrationBookmark(
    val book: Book,
    val chapterIndex: Int,
    val chapterUrl: String,
    val textLength: Int,
    val originalOffset: Int? = null,
    val originalTitle: String? = null,
) {
    fun locate(chapters: List<BookChapter>, title: String): Int {
        fun matches(chapter: BookChapter) =
            !chapter.isVolume && chapterUrl.isNotBlank() && chapter.url == chapterUrl
        val original = chapters.getOrNull(chapterIndex)
        if (original != null && matches(original)) return chapterIndex
        val byUrl = chapters.indexOfFirst(::matches)
        if (byUrl >= 0) return byUrl
        val expectedTitle = originalTitle ?: title
        if (original != null && !original.isVolume && original.title == expectedTitle) return chapterIndex
        return chapters.indexOfFirst { !it.isVolume && it.title == expectedTitle }
    }

    fun offset(positionMs: Long, durationMs: Long): Int =
        if (durationMs <= 0L || positionMs !in 1L until durationMs) {
            0
        } else {
            originalOffset ?: (positionMs.toDouble() / durationMs.toDouble() * textLength).roundToInt()
        }
}
