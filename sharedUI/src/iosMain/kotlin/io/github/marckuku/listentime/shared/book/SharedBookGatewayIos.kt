package io.github.marckuku.listentime.shared.book

import io.github.marckuku.listentime.core.ai.AiSettingsStore
import io.github.marckuku.listentime.core.ai.LlmClient
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import io.github.marckuku.listentime.core.book.model.BookSource
import io.github.marckuku.listentime.core.book.model.BookSourceImportResult
import io.github.marckuku.listentime.core.book.model.HttpTtsSource
import io.github.marckuku.listentime.core.book.model.ReaderSettings
import io.github.marckuku.listentime.core.book.model.SearchBook
import io.github.marckuku.listentime.core.data.AppDirectories
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf

private class IosSharedBookGateway : SharedBookGateway {
    private val mutableSources = MutableStateFlow<List<BookSource>>(emptyList())
    private val mutableHttpTts = MutableStateFlow<List<HttpTtsSource>>(emptyList())
    private val mutableShelf = MutableStateFlow<List<Book>>(emptyList())
    private val mutableSettings = MutableStateFlow(ReaderSettings())
    private val mutableHistory = MutableStateFlow<List<String>>(emptyList())
    private val mutableCacheVersion = MutableStateFlow(0)
    private val mutablePurify = MutableStateFlow(true)
    private val mutablePurifyCount = MutableStateFlow(0)

    override val sources: StateFlow<List<BookSource>> = mutableSources.asStateFlow()
    override val httpTtsSources: StateFlow<List<HttpTtsSource>> = mutableHttpTts.asStateFlow()
    override val shelf: StateFlow<List<Book>> = mutableShelf.asStateFlow()
    override val readerSettings: StateFlow<ReaderSettings> = mutableSettings.asStateFlow()
    override val searchHistory: StateFlow<List<String>> = mutableHistory.asStateFlow()
    override val chapterCacheVersion: StateFlow<Int> = mutableCacheVersion.asStateFlow()
    override val purificationEnabled: StateFlow<Boolean> = mutablePurify.asStateFlow()
    override val purificationRuleCount: StateFlow<Int> = mutablePurifyCount.asStateFlow()

    override fun importSourcesFromText(rawJson: String): BookSourceImportResult {
        val parsed = runCatching { BookSource.parseList(rawJson) }.getOrDefault(emptyList())
        if (parsed.isEmpty()) return BookSourceImportResult(0, 0, 0)
        val byUrl = mutableSources.value.associateByTo(LinkedHashMap()) { it.bookSourceUrl }
        var added = 0
        var updated = 0
        parsed.forEach { src ->
            if (byUrl.containsKey(src.bookSourceUrl)) updated++ else added++
            byUrl[src.bookSourceUrl] = src
        }
        mutableSources.value = byUrl.values.toList()
        return BookSourceImportResult(added, updated, 0)
    }

    override suspend fun importSourcesFromUrl(url: String): Result<BookSourceImportResult> =
        Result.failure(UnsupportedOperationException("iOS book source network import pending Phase X5"))

    override fun setSourceEnabled(sourceUrl: String, enabled: Boolean) {
        mutableSources.value = mutableSources.value.map {
            if (it.bookSourceUrl == sourceUrl) it.copy(enabled = enabled) else it
        }
    }

    override fun removeSource(sourceUrl: String) {
        mutableSources.value = mutableSources.value.filterNot { it.bookSourceUrl == sourceUrl }
    }

    override suspend fun testSource(source: BookSource, keyword: String?): SharedBookSourceTestResult =
        SharedBookSourceTestResult(ok = false, error = "unsupported")

    override suspend fun importLocalBook(
        bytes: ByteArray,
        displayName: String,
        prefaceTitle: String,
        partTitle: (Int) -> String,
    ): Result<SharedLocalBookImportResult> =
        Result.failure(UnsupportedOperationException("iOS local book import pending Phase X5"))

    override fun searchBooks(keyword: String): Flow<SharedBookSearchProgress> =
        flowOf(SharedBookSearchProgress(emptyList(), 0, 0, done = true))

    override fun clearSearchHistory() {
        mutableHistory.value = emptyList()
    }

    override suspend fun loadBookInfo(book: Book): Result<Book> = Result.success(book)

    override suspend fun loadChapters(book: Book, forceRefresh: Boolean): Result<List<BookChapter>> =
        Result.success(emptyList())

    override suspend fun loadChapterText(
        book: Book,
        chapter: BookChapter,
        chapters: List<BookChapter>,
        forceRefresh: Boolean,
    ): Result<SharedChapterText> = Result.failure(UnsupportedOperationException("iOS chapter fetch pending Phase X5"))

    override fun cachedChapterIndices(bookUrl: String, chapters: List<BookChapter>): Set<Int> = emptySet()

    override fun clearChapterCache() {
        mutableCacheVersion.value++
    }

    override fun getSavedSwitchSources(book: Book): List<SearchBook> = emptyList()
    override fun saveSwitchSources(book: Book, origins: List<SearchBook>) = Unit
    override fun findSwitchSources(book: Book): Flow<List<SearchBook>> = flowOf(emptyList())
    override suspend fun switchSource(
        currentBook: Book,
        target: SearchBook,
        currentChapterTitle: String?,
    ): Result<Pair<Book, List<BookChapter>>> = Result.failure(UnsupportedOperationException("iOS switch pending Phase X5"))

    override fun addToShelf(book: Book) {
        if (mutableShelf.value.none { it.bookUrl == book.bookUrl }) {
            mutableShelf.value = listOf(book) + mutableShelf.value
        }
    }

    override fun removeFromShelf(bookUrl: String) {
        mutableShelf.value = mutableShelf.value.filterNot { it.bookUrl == bookUrl }
    }

    override fun markBookOpened(bookUrl: String) = Unit

    override fun updateReadingProgress(
        bookUrl: String,
        chapterIndex: Int,
        chapterPos: Int,
        chapterTitle: String?,
        totalChapters: Int,
    ) {
        mutableShelf.value = mutableShelf.value.map {
            if (it.bookUrl == bookUrl) {
                it.copy(
                    durChapterIndex = chapterIndex,
                    durChapterPos = chapterPos,
                    durChapterTitle = chapterTitle,
                    totalChapterNum = totalChapters,
                )
            } else it
        }
    }

    override fun updateReaderSettings(transform: (ReaderSettings) -> ReaderSettings) {
        mutableSettings.value = transform(mutableSettings.value)
    }

    override fun setPurificationEnabled(enabled: Boolean) {
        mutablePurify.value = enabled
    }

    override suspend fun synthesizeHttpTts(
        source: HttpTtsSource,
        text: String,
        rateMultiplier: Float,
    ): Result<SharedHttpTtsAudio> = Result.failure(UnsupportedOperationException("iOS HTTP TTS pending Phase X5"))
}

actual fun createSharedBookGateway(
    directories: AppDirectories,
    aiSettings: AiSettingsStore,
    aiClient: LlmClient,
): SharedBookGateway = IosSharedBookGateway()
