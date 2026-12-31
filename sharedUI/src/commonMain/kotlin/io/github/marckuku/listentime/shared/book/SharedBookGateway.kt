package io.github.marckuku.listentime.shared.book

import io.github.marckuku.listentime.core.ai.AiSettingsStore
import io.github.marckuku.listentime.core.ai.LlmClient
import io.github.marckuku.listentime.core.book.model.AggregatedSearchBook
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import io.github.marckuku.listentime.core.book.model.BookSource
import io.github.marckuku.listentime.core.book.model.BookSourceImportResult
import io.github.marckuku.listentime.core.book.model.HttpTtsSource
import io.github.marckuku.listentime.core.book.model.ReaderSettings
import io.github.marckuku.listentime.core.book.model.SearchBook
import io.github.marckuku.listentime.core.data.AppDirectories
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** Progressive aggregated book search state shared across platforms. */
data class SharedBookSearchProgress(
    val results: List<AggregatedSearchBook>,
    val completedSources: Int,
    val totalSources: Int,
    val done: Boolean,
)

/** Outcome of testing one Legado book source. */
data class SharedBookSourceTestResult(
    val ok: Boolean,
    val hitCount: Int = 0,
    val sampleTitle: String? = null,
    val error: String? = null,
)

/** Outcome of importing a local `.txt` or `.epub` book. */
data class SharedLocalBookImportResult(
    val book: Book,
    val chapters: List<BookChapter>,
    val alreadyOnShelf: Boolean,
)

/** Chapter text after applying configured purification & duplicate-title stripping. */
data class SharedChapterText(
    val title: String,
    val body: String,
    val raw: String,
)

/** Audio payload synthesized by a Legado-compatible HTTP TTS source. */
data class SharedHttpTtsAudio(
    val bytes: ByteArray,
    val contentType: String?,
)

/** Cross-platform text cleanup rule mirrored from Legado `ReplaceRule`. */
data class SharedPurifyRule(
    val id: Long = 0L,
    val name: String = "",
    val pattern: String = "",
    val replacement: String = "",
    val scope: String? = null,
    val isEnabled: Boolean = true,
    val isRegex: Boolean = true,
)

/**
 * Cross-platform reading & Legado v3 book-source facade consumed by `:sharedUI`.
 * Backed by full `BookManager` on JVM/Android/Desktop and a compile-safe lightweight adapter on iOS.
 */
interface SharedBookGateway {
    val sources: StateFlow<List<BookSource>>
    val httpTtsSources: StateFlow<List<HttpTtsSource>>
    val shelf: StateFlow<List<Book>>
    val readerSettings: StateFlow<ReaderSettings>
    val searchHistory: StateFlow<List<String>>
    val chapterCacheVersion: StateFlow<Int>
    val purificationEnabled: StateFlow<Boolean>
    val purificationRuleCount: StateFlow<Int>
    val removeDuplicateTitle: StateFlow<Boolean>
    val purificationRules: StateFlow<List<SharedPurifyRule>>

    fun enabledTextSourcesCount(): Int = sources.value.count { it.enabled && it.isTextSource() }

    fun importSourcesFromText(rawJson: String): BookSourceImportResult
    suspend fun importSourcesFromUrl(url: String): Result<BookSourceImportResult>
    fun setSourceEnabled(sourceUrl: String, enabled: Boolean)
    fun removeSource(sourceUrl: String)
    suspend fun testSource(source: BookSource, keyword: String? = null): SharedBookSourceTestResult

    suspend fun importLocalBook(
        bytes: ByteArray,
        displayName: String,
        prefaceTitle: String = "Preface",
        partTitle: (Int) -> String = { "Part $it" },
    ): Result<SharedLocalBookImportResult>

    fun searchBooks(keyword: String): Flow<SharedBookSearchProgress>
    fun clearSearchHistory()

    suspend fun loadBookInfo(book: Book): Result<Book>
    suspend fun loadChapters(book: Book, forceRefresh: Boolean = false): Result<List<BookChapter>>
    suspend fun loadChapterText(
        book: Book,
        chapter: BookChapter,
        chapters: List<BookChapter>,
        forceRefresh: Boolean = false,
    ): Result<SharedChapterText>

    fun cachedChapterIndices(bookUrl: String, chapters: List<BookChapter>): Set<Int>
    suspend fun chapterCacheTotalBytes(): Long
    fun clearChapterCache()

    fun getSavedSwitchSources(book: Book): List<SearchBook>
    fun saveSwitchSources(book: Book, origins: List<SearchBook>)
    fun findSwitchSources(book: Book): Flow<List<SearchBook>>
    suspend fun switchSource(
        currentBook: Book,
        target: SearchBook,
        currentChapterTitle: String?,
    ): Result<Pair<Book, List<BookChapter>>>

    fun isOnShelf(bookUrl: String): Boolean = shelf.value.any { it.bookUrl == bookUrl }
    fun addToShelf(book: Book)
    fun removeFromShelf(bookUrl: String)
    fun markBookOpened(bookUrl: String)
    fun updateReadingProgress(
        bookUrl: String,
        chapterIndex: Int,
        chapterPos: Int,
        chapterTitle: String?,
        totalChapters: Int,
    )

    fun updateReaderSettings(transform: (ReaderSettings) -> ReaderSettings)
    fun setPurificationEnabled(enabled: Boolean)
    fun setRemoveDuplicateTitle(enabled: Boolean)
    fun savePurifyRule(rule: SharedPurifyRule)
    fun togglePurifyRule(id: Long, enabled: Boolean)
    fun deletePurifyRule(id: Long)

    suspend fun synthesizeHttpTts(
        source: HttpTtsSource,
        text: String,
        rateMultiplier: Float,
    ): Result<SharedHttpTtsAudio>
}

expect fun createSharedBookGateway(
    directories: AppDirectories,
    aiSettings: AiSettingsStore,
    aiClient: LlmClient,
): SharedBookGateway
