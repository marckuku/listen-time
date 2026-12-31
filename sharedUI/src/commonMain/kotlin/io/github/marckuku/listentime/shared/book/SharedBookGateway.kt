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
import io.github.marckuku.listentime.core.book.model.RssArticle
import io.github.marckuku.listentime.core.book.model.RssSource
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

enum class SharedBookCacheStatus {
    Running,
    Paused,
    Completed,
    Cancelled,
    Failed,
}

data class SharedBookCacheTask(
    val bookUrl: String,
    val bookName: String,
    val startIndex: Int,
    val endIndex: Int,
    val totalTarget: Int,
    val completed: Int,
    val failedCount: Int,
    val status: SharedBookCacheStatus,
    val errorMessage: String? = null,
) {
    val progress: Float
        get() = if (totalTarget <= 0) 1f else (completed.toFloat() / totalTarget).coerceIn(0f, 1f)
    val isActive: Boolean
        get() = status == SharedBookCacheStatus.Running || status == SharedBookCacheStatus.Paused
}

data class SharedRssPage(
    val items: List<RssArticle>,
    val nextUrl: String? = null,
)

/** Importable Legado / JSON source link discovered inside a web RSS page. */
data class SharedRssDetectedLink(
    val label: String,
    val url: String,
)

/** Snapshot of a direct single-URL or startHtml web RSS source on desktop/shared platforms. */
data class SharedRssWebSnapshot(
    val title: String,
    val targetUrl: String,
    val sourceLinks: List<SharedRssDetectedLink>,
    val summaryParagraphs: List<String>,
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
    val cacheTasks: StateFlow<Map<String, SharedBookCacheTask>>
    val rssFeeds: StateFlow<List<RssSource>>
    val rssFavorites: StateFlow<List<RssArticle>>

    fun enabledTextSourcesCount(): Int = sources.value.count { it.enabled && it.isTextSource() }

    fun importSourcesFromText(rawJson: String): BookSourceImportResult
    suspend fun importSourcesFromUrl(url: String): Result<BookSourceImportResult>
    fun setSourceEnabled(sourceUrl: String, enabled: Boolean)
    fun setSourcesEnabled(sourceUrls: Set<String>, enabled: Boolean) {
        sourceUrls.forEach { setSourceEnabled(it, enabled) }
    }
    fun updateSourceDetails(sourceUrl: String, name: String, group: String?, comment: String?) = Unit
    fun removeSource(sourceUrl: String)
    fun removeSources(sourceUrls: Set<String>) {
        sourceUrls.forEach { removeSource(it) }
    }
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
    fun peekChapters(bookUrl: String): List<BookChapter> = emptyList()
    fun peekChapterText(book: Book, chapter: BookChapter): SharedChapterText? = null
    suspend fun readCachedChapterText(book: Book, chapter: BookChapter): SharedChapterText? = null
    suspend fun loadChapterText(
        book: Book,
        chapter: BookChapter,
        chapters: List<BookChapter>,
        forceRefresh: Boolean = false,
    ): Result<SharedChapterText>
    suspend fun warmCache(book: Book, chapterIndex: Int = -1) = Unit
    fun triggerPrefetch(book: Book, currentIndex: Int, chapters: List<BookChapter>) = Unit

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
    fun removeBooksFromShelf(bookUrls: Set<String>)
    fun setBookCover(bookUrl: String, coverUrl: String?)
    fun markBookOpened(bookUrl: String)
    fun updateReadingProgress(
        bookUrl: String,
        chapterIndex: Int,
        chapterPos: Int,
        chapterTitle: String?,
        totalChapters: Int,
    )

    fun startBookCache(book: Book, chapters: List<BookChapter>, startIndex: Int, endIndex: Int)
    fun pauseBookCache(bookUrl: String)
    fun resumeBookCache(bookUrl: String)
    fun cancelBookCache(bookUrl: String)
    fun retryFailedBookCache(book: Book, chapters: List<BookChapter>)

    suspend fun exportBookToFile(
        book: Book,
        chapters: List<BookChapter>,
        asEpub: Boolean,
        outputPath: String,
    ): Result<Int>

    suspend fun resplitLocalBook(book: Book, ruleId: String? = null): Result<Pair<Book, List<BookChapter>>>

    suspend fun importRssFeeds(rawOrUrl: String): Result<Int>
    suspend fun importSourceLink(rawUrl: String): Result<Int>
    fun setRssFeedEnabled(sourceUrl: String, enabled: Boolean)
    fun updateRssFeed(sourceUrl: String, name: String, group: String?)
    fun removeRssFeed(sourceUrl: String)
    suspend fun loadRssCategories(source: RssSource): Result<List<Pair<String, String>>>
    suspend fun loadRssPage(source: RssSource, url: String? = null, page: Int = 1, search: String = ""): Result<SharedRssPage>
    suspend fun loadRssWebSnapshot(source: RssSource): Result<SharedRssWebSnapshot>
    suspend fun loadRssArticleContent(source: RssSource, article: RssArticle): Result<String>
    fun toggleRssFavorite(article: RssArticle)

    fun saveHttpTtsSource(source: HttpTtsSource)
    fun deleteHttpTtsSource(id: Long)

    fun updateReaderSettings(transform: (ReaderSettings) -> ReaderSettings)
    fun setPurificationEnabled(enabled: Boolean)
    fun setRemoveDuplicateTitle(enabled: Boolean)
    fun savePurifyRule(rule: SharedPurifyRule)
    fun togglePurifyRule(id: Long, enabled: Boolean)
    fun deletePurifyRule(id: Long)
    fun importPurifyRules(rawJson: String): Int = 0
    fun exportPurifyRules(): String = "[]"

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
