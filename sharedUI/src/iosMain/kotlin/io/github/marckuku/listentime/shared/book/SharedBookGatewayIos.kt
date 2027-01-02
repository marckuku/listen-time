package io.github.marckuku.listentime.shared.book

import io.github.marckuku.listentime.core.ai.AiSettingsStore
import io.github.marckuku.listentime.core.ai.LlmClient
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
    private val mutableRemoveDup = MutableStateFlow(true)
    private val mutablePurifyRules = MutableStateFlow<List<SharedPurifyRule>>(emptyList())
    private val mutableCacheTasks = MutableStateFlow<Map<String, SharedBookCacheTask>>(emptyMap())
    private val mutableRssFeeds = MutableStateFlow<List<RssSource>>(emptyList())
    private val mutableRssFavorites = MutableStateFlow<List<RssArticle>>(emptyList())

    override val sources: StateFlow<List<BookSource>> = mutableSources.asStateFlow()
    override val httpTtsSources: StateFlow<List<HttpTtsSource>> = mutableHttpTts.asStateFlow()
    override val shelf: StateFlow<List<Book>> = mutableShelf.asStateFlow()
    override val readerSettings: StateFlow<ReaderSettings> = mutableSettings.asStateFlow()
    override val searchHistory: StateFlow<List<String>> = mutableHistory.asStateFlow()
    override val chapterCacheVersion: StateFlow<Int> = mutableCacheVersion.asStateFlow()
    override val purificationEnabled: StateFlow<Boolean> = mutablePurify.asStateFlow()
    override val purificationRuleCount: StateFlow<Int> = mutablePurifyCount.asStateFlow()
    override val removeDuplicateTitle: StateFlow<Boolean> = mutableRemoveDup.asStateFlow()
    override val purificationRules: StateFlow<List<SharedPurifyRule>> = mutablePurifyRules.asStateFlow()
    override val cacheTasks: StateFlow<Map<String, SharedBookCacheTask>> = mutableCacheTasks.asStateFlow()
    override val rssFeeds: StateFlow<List<RssSource>> = mutableRssFeeds.asStateFlow()
    override val rssFavorites: StateFlow<List<RssArticle>> = mutableRssFavorites.asStateFlow()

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

    override suspend fun chapterCacheTotalBytes(): Long = 0L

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

    override fun removeBooksFromShelf(bookUrls: Set<String>) {
        mutableShelf.value = mutableShelf.value.filterNot { it.bookUrl in bookUrls }
    }

    override fun setBookCover(bookUrl: String, coverUrl: String?): Boolean {
        var found = false
        mutableShelf.value = mutableShelf.value.map {
            if (it.bookUrl == bookUrl) {
                found = true
                it.copy(customCoverUrl = coverUrl)
            } else {
                it
            }
        }
        return found
    }

    override fun markBookOpened(bookUrl: String) = Unit

    override fun startBookCache(book: Book, chapters: List<BookChapter>, startIndex: Int, endIndex: Int) = Unit
    override fun pauseBookCache(bookUrl: String) = Unit
    override fun resumeBookCache(bookUrl: String) = Unit
    override fun cancelBookCache(bookUrl: String) = Unit
    override fun retryFailedBookCache(book: Book, chapters: List<BookChapter>) = Unit

    override suspend fun exportBookToFile(
        book: Book,
        chapters: List<BookChapter>,
        asEpub: Boolean,
        outputPath: String,
    ): Result<Int> = Result.failure(UnsupportedOperationException("iOS book export pending Phase X5"))

    override suspend fun resplitLocalBook(book: Book, ruleId: String?): Result<Pair<Book, List<BookChapter>>> =
        Result.failure(UnsupportedOperationException("iOS local resplit pending Phase X5"))

    override suspend fun importRssFeeds(rawOrUrl: String): Result<Int> =
        Result.failure(UnsupportedOperationException("iOS RSS import pending Phase X5"))

    override suspend fun importSourceLink(rawUrl: String): Result<Int> =
        Result.failure(UnsupportedOperationException("iOS source link import pending Phase X5"))

    override fun setRssFeedEnabled(sourceUrl: String, enabled: Boolean) {
        mutableRssFeeds.value = mutableRssFeeds.value.map {
            if (it.sourceUrl == sourceUrl) it.copy(enabled = enabled) else it
        }
    }

    override fun updateRssFeed(sourceUrl: String, name: String, group: String?) {
        mutableRssFeeds.value = mutableRssFeeds.value.map {
            if (it.sourceUrl == sourceUrl) it.copy(sourceName = name.trim().ifBlank { it.sourceName }, sourceGroup = group) else it
        }
    }

    override fun removeRssFeed(sourceUrl: String) {
        mutableRssFeeds.value = mutableRssFeeds.value.filterNot { it.sourceUrl == sourceUrl }
    }

    override suspend fun loadRssCategories(source: RssSource): Result<List<Pair<String, String>>> =
        Result.success(listOf("" to source.sourceUrl))

    override suspend fun loadRssPage(
        source: RssSource,
        url: String?,
        page: Int,
        search: String,
    ): Result<SharedRssPage> = Result.success(SharedRssPage(emptyList(), null))

    override suspend fun loadRssWebSnapshot(source: RssSource): Result<SharedRssWebSnapshot> =
        Result.success(SharedRssWebSnapshot(source.sourceName, source.sourceUrl, emptyList(), emptyList()))

    override suspend fun loadRssArticleContent(source: RssSource, article: RssArticle): Result<String> =
        Result.success(article.body)

    override fun toggleRssFavorite(article: RssArticle) {
        val current = mutableRssFavorites.value
        mutableRssFavorites.value = if (current.any { it.id == article.id }) {
            current.filterNot { it.id == article.id }
        } else {
            listOf(article) + current
        }
    }

    override fun saveHttpTtsSource(source: HttpTtsSource) {
        val existing = mutableHttpTts.value
        mutableHttpTts.value = if (existing.any { it.id == source.id }) {
            existing.map { if (it.id == source.id) source else it }
        } else {
            existing + source
        }
    }

    override fun deleteHttpTtsSource(id: Long) {
        mutableHttpTts.value = mutableHttpTts.value.filterNot { it.id == id }
    }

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

    override fun setRemoveDuplicateTitle(enabled: Boolean) {
        mutableRemoveDup.value = enabled
    }

    override fun savePurifyRule(rule: SharedPurifyRule) {
        val nextId = if (rule.id == 0L) (mutablePurifyRules.value.maxOfOrNull { it.id } ?: 0L) + 1L else rule.id
        val normalized = rule.copy(id = nextId)
        val existing = mutablePurifyRules.value
        val updated = if (existing.any { it.id == nextId }) {
            existing.map { if (it.id == nextId) normalized else it }
        } else {
            existing + normalized
        }
        mutablePurifyRules.value = updated
        mutablePurifyCount.value = updated.count { it.isEnabled }
    }

    override fun togglePurifyRule(id: Long, enabled: Boolean) {
        val updated = mutablePurifyRules.value.map { if (it.id == id) it.copy(isEnabled = enabled) else it }
        mutablePurifyRules.value = updated
        mutablePurifyCount.value = updated.count { it.isEnabled }
    }

    override fun deletePurifyRule(id: Long) {
        val updated = mutablePurifyRules.value.filterNot { it.id == id }
        mutablePurifyRules.value = updated
        mutablePurifyCount.value = updated.count { it.isEnabled }
    }

    override suspend fun synthesizeHttpTts(
        source: HttpTtsSource,
        text: String,
        rateMultiplier: Float,
    ): Result<SharedHttpTtsAudio> = Result.failure(UnsupportedOperationException("iOS HTTP TTS pending Phase X5"))
}

internal actual fun transcodeCoverToJpeg(rawBytes: ByteArray): ByteArray = rawBytes

actual fun createSharedBookGateway(
    directories: AppDirectories,
    aiSettings: AiSettingsStore,
    aiClient: LlmClient,
): SharedBookGateway = IosSharedBookGateway()
