package io.github.marckuku.listentime.shared.book

import io.github.marckuku.listentime.core.ai.AiSettingsStore
import io.github.marckuku.listentime.core.ai.LlmClient
import io.github.marckuku.listentime.core.book.BookCacheStatus
import io.github.marckuku.listentime.core.book.BookExportFormat
import io.github.marckuku.listentime.core.book.BookExporter
import io.github.marckuku.listentime.core.book.BookManager
import io.github.marckuku.listentime.core.book.ProcessedChapter
import io.github.marckuku.listentime.core.book.RssReader
import io.github.marckuku.listentime.core.book.SourceImport
import io.github.marckuku.listentime.core.book.SourceKind
import io.github.marckuku.listentime.core.book.SourceLink
import io.github.marckuku.listentime.core.book.ai.CandidatePurifyRule
import io.github.marckuku.listentime.core.book.ai.SmartPurifyEngine
import io.github.marckuku.listentime.core.book.engine.HttpTtsLoginUiEngine
import io.github.marckuku.listentime.core.book.engine.HttpTtsSynthesizer
import io.github.marckuku.listentime.core.book.engine.LoginUiRow
import io.github.marckuku.listentime.core.book.engine.ReadAloudTextSplitter
import io.github.marckuku.listentime.core.book.engine.ReadAloudUtterance
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import io.github.marckuku.listentime.core.book.model.BookSource
import io.github.marckuku.listentime.core.book.model.BookSourceImportResult
import io.github.marckuku.listentime.core.book.model.HttpTtsEmotion
import io.github.marckuku.listentime.core.book.model.HttpTtsSource
import io.github.marckuku.listentime.core.book.model.HttpTtsSpeaker
import io.github.marckuku.listentime.core.book.model.ReaderSettings
import io.github.marckuku.listentime.core.book.model.RssArticle
import io.github.marckuku.listentime.core.book.model.RssSource
import io.github.marckuku.listentime.core.book.model.SearchBook
import io.github.marckuku.listentime.core.book.narration.BookCast
import io.github.marckuku.listentime.core.book.narration.ChapterRoleScript
import io.github.marckuku.listentime.core.book.narration.MultiRoleAssigner
import io.github.marckuku.listentime.core.book.narration.RoleGender
import io.github.marckuku.listentime.core.book.narration.RoleTier
import io.github.marckuku.listentime.core.book.narration.ScriptLineRole
import io.github.marckuku.listentime.core.book.narration.SegmentKind
import io.github.marckuku.listentime.core.book.narration.VoicePoolConfig
import io.github.marckuku.listentime.core.book.narration.VoiceRef
import io.github.marckuku.listentime.core.book.store.CoverScope
import io.github.marckuku.listentime.core.book.store.ReplaceRule
import io.github.marckuku.listentime.core.book.store.SourceStateStore
import io.github.marckuku.listentime.core.data.AppDirectories
import java.io.ByteArrayInputStream
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_TTS_DISK_CACHE_BYTES = 64L * 1024L * 1024L

/** Full Legado v3 JVM/Android/Desktop gateway delegating directly to [BookManager]. */
class JvmSharedBookGateway(
    val manager: BookManager,
    cacheDir: File? = null,
) : SharedBookGateway {
    private val stateScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val ttsCacheDir: File? = cacheDir?.let { File(it, "book_tts").apply { mkdirs() } }

    override val sources: StateFlow<List<BookSource>> = manager.sources
    override val httpTtsSources: StateFlow<List<HttpTtsSource>> = manager.httpTtsSources
    override val shelf: StateFlow<List<Book>> = manager.shelf
    override val readerSettings: StateFlow<ReaderSettings> = manager.readerSettings
    override val searchHistory: StateFlow<List<String>> = manager.searchHistory
    override val chapterCacheVersion: StateFlow<Int> = manager.chapterCacheVersion

    override val purificationEnabled: StateFlow<Boolean> = manager.replaceRules.state
        .map { it.enabled }
        .stateIn(stateScope, SharingStarted.Eagerly, manager.replaceRules.state.value.enabled)

    override val purificationRuleCount: StateFlow<Int> = manager.replaceRules.state
        .map { it.rules.count { rule -> rule.isEnabled } }
        .stateIn(
            stateScope,
            SharingStarted.Eagerly,
            manager.replaceRules.state.value.rules.count { it.isEnabled },
        )

    override val removeDuplicateTitle: StateFlow<Boolean> = manager.replaceRules.state
        .map { it.removeDuplicateTitle }
        .stateIn(stateScope, SharingStarted.Eagerly, manager.replaceRules.state.value.removeDuplicateTitle)

    override val purificationRules: StateFlow<List<SharedPurifyRule>> = manager.replaceRules.state
        .map { state ->
            state.rules.map { r ->
                SharedPurifyRule(
                    id = r.id,
                    name = r.name,
                    pattern = r.pattern,
                    replacement = r.replacement,
                    scope = r.scope,
                    isEnabled = r.isEnabled,
                    isRegex = r.isRegex,
                )
            }
        }
        .stateIn(
            stateScope,
            SharingStarted.Eagerly,
            manager.replaceRules.state.value.rules.map { r ->
                SharedPurifyRule(
                    id = r.id,
                    name = r.name,
                    pattern = r.pattern,
                    replacement = r.replacement,
                    scope = r.scope,
                    isEnabled = r.isEnabled,
                    isRegex = r.isRegex,
                )
            },
        )

    override val cacheTasks: StateFlow<Map<String, SharedBookCacheTask>> = manager.cacheTasks
        .map { map ->
            map.mapValues { (_, task) ->
                SharedBookCacheTask(
                    bookUrl = task.bookUrl,
                    bookName = task.bookName,
                    startIndex = task.startIndex,
                    endIndex = task.endIndex,
                    totalTarget = task.totalTarget,
                    completed = task.completed,
                    failedCount = task.failedIndices.size,
                    status = when (task.status) {
                        BookCacheStatus.Running -> SharedBookCacheStatus.Running
                        BookCacheStatus.Paused -> SharedBookCacheStatus.Paused
                        BookCacheStatus.Completed -> SharedBookCacheStatus.Completed
                        BookCacheStatus.Cancelled -> SharedBookCacheStatus.Cancelled
                        BookCacheStatus.Failed -> SharedBookCacheStatus.Failed
                    },
                    errorMessage = task.errorMessage,
                )
            }
        }
        .stateIn(stateScope, SharingStarted.Eagerly, emptyMap())

    override val rssFeeds: StateFlow<List<RssSource>> = manager.subscriptions.feeds

    override val rssFavorites: StateFlow<List<RssArticle>> = manager.subscriptions.reading
        .map { it.favorites }
        .stateIn(stateScope, SharingStarted.Eagerly, manager.subscriptions.reading.value.favorites)

    private val mutableHttpTtsConfigVersion = MutableStateFlow(0)
    override val httpTtsConfigVersion: StateFlow<Int> = mutableHttpTtsConfigVersion.asStateFlow()
    private val mutablePurificationVersion = MutableStateFlow(0)
    override val purificationVersion: StateFlow<Int> = mutablePurificationVersion.asStateFlow()
    override val voicePool: StateFlow<VoicePoolConfig> = manager.multiRoleStore.voicePool
    override val casts: StateFlow<Map<String, BookCast>> = manager.multiRoleStore.casts

    init {
        stateScope.launch {
            manager.replaceRules.state.drop(1).collect {
                mutablePurificationVersion.value++
            }
        }
    }

    override fun bookKeyFor(bookUrl: String): String = sha256Hex(bookUrl)

    override fun findShelfBook(bookUrl: String): Book? =
        manager.shelfStore.find(bookUrl) ?: manager.shelf.value.firstOrNull { it.bookUrl == bookUrl }

    override fun importSourcesFromText(rawJson: String): BookSourceImportResult =
        manager.importSourcesFromText(rawJson)

    override suspend fun importSourcesFromUrl(url: String): Result<BookSourceImportResult> =
        manager.importSourcesFromUrl(url)

    override fun setSourceEnabled(sourceUrl: String, enabled: Boolean) =
        manager.setSourceEnabled(sourceUrl, enabled)

    override fun setSourcesEnabled(sourceUrls: Set<String>, enabled: Boolean) =
        manager.setSourcesEnabled(sourceUrls, enabled)

    override fun updateSourceDetails(sourceUrl: String, name: String, group: String?, comment: String?) =
        manager.updateSourceDetails(sourceUrl, name, group, comment)

    override fun removeSource(sourceUrl: String) = manager.removeSource(sourceUrl)

    override fun removeSources(sourceUrls: Set<String>) = manager.removeSources(sourceUrls)

    override suspend fun testSource(source: BookSource, keyword: String?): SharedBookSourceTestResult {
        val result = manager.testSource(source, keyword)
        return SharedBookSourceTestResult(
            ok = result.ok,
            hitCount = result.hitCount,
            sampleTitle = result.sampleTitle,
            error = result.error,
        )
    }

    override suspend fun importLocalBook(
        bytes: ByteArray,
        displayName: String,
        prefaceTitle: String,
        partTitle: (Int) -> String,
    ): Result<SharedLocalBookImportResult> = manager.importLocalBook(
        input = ByteArrayInputStream(bytes),
        displayName = displayName,
        prefaceTitle = prefaceTitle,
        partTitle = partTitle,
    ).map {
        SharedLocalBookImportResult(
            book = it.book,
            chapters = it.chapters,
            alreadyOnShelf = it.alreadyOnShelf,
        )
    }

    override fun searchBooks(keyword: String): Flow<SharedBookSearchProgress> =
        manager.searchBooks(keyword).map { progress ->
            SharedBookSearchProgress(
                results = progress.results,
                completedSources = progress.completedSources,
                totalSources = progress.totalSources,
                done = progress.done,
            )
        }

    override fun clearSearchHistory() = manager.searchHistoryStore.clear()

    override suspend fun loadBookInfo(book: Book): Result<Book> = manager.loadBookInfo(book)

    override suspend fun loadChapters(book: Book, forceRefresh: Boolean): Result<List<BookChapter>> =
        manager.loadChapters(book, forceRefresh)

    override fun peekChapters(bookUrl: String): List<BookChapter> = manager.peekChapters(bookUrl)

    override fun peekChapterText(book: Book, chapter: BookChapter): SharedChapterText? {
        val raw = manager.peekChapterContent(book.bookUrl, chapter) ?: return null
        val config = manager.replaceRules.state.value
        val processed = manager.contentProcessor.peek(book, chapter, raw, config)
        return if (processed != null) {
            SharedChapterText(
                title = processed.title.ifBlank { chapter.title },
                body = processed.text.ifBlank { raw },
                raw = raw,
            )
        } else {
            null
        }
    }

    override suspend fun readCachedChapterText(book: Book, chapter: BookChapter): SharedChapterText? =
        withContext(Dispatchers.IO) {
            val raw = manager.readCachedChapterContent(book.bookUrl, chapter) ?: return@withContext null
            val processed = manager.contentProcessor.process(book, chapter, raw)
            SharedChapterText(
                title = processed.title.ifBlank { chapter.title },
                body = processed.text.ifBlank { raw },
                raw = raw,
            )
        }

    override suspend fun loadChapterText(
        book: Book,
        chapter: BookChapter,
        chapters: List<BookChapter>,
        forceRefresh: Boolean,
    ): Result<SharedChapterText> = manager.loadChapterContent(book, chapter, chapters, forceRefresh).map { raw ->
        val processed = manager.contentProcessor.process(book, chapter, raw)
        SharedChapterText(
            title = processed.title.ifBlank { chapter.title },
            body = processed.text.ifBlank { raw },
            raw = raw,
        )
    }

    override suspend fun warmCache(book: Book, chapterIndex: Int) {
        withContext(Dispatchers.IO) {
            manager.warmCacheSync(book, chapterIndex)
        }
    }

    override fun triggerPrefetch(book: Book, currentIndex: Int, chapters: List<BookChapter>) {
        manager.triggerPrefetch(book, currentIndex, chapters)
    }

    override fun cachedChapterIndices(bookUrl: String, chapters: List<BookChapter>): Set<Int> =
        manager.cachedChapterIndices(bookUrl, chapters)

    override suspend fun chapterCacheTotalBytes(): Long = withContext(Dispatchers.IO) {
        manager.chapterCache.totalSizeBytes()
    }

    override fun clearChapterCache() = manager.chapterCache.clearAll()

    override fun getSavedSwitchSources(book: Book): List<SearchBook> = manager.getSavedSwitchSources(book)

    override fun saveSwitchSources(book: Book, origins: List<SearchBook>) = manager.saveSwitchSources(book, origins)

    override fun findSwitchSources(book: Book): Flow<List<SearchBook>> = manager.findSwitchSources(book)

    override suspend fun switchSource(
        currentBook: Book,
        target: SearchBook,
        currentChapterTitle: String?,
    ): Result<Pair<Book, List<BookChapter>>> = manager.switchSource(currentBook, target, currentChapterTitle)

    override fun addToShelf(book: Book) = manager.addToShelf(book)

    override fun removeFromShelf(bookUrl: String) = manager.removeFromShelf(bookUrl)

    override fun removeBooksFromShelf(bookUrls: Set<String>) = manager.shelfStore.removeAll(bookUrls)

    override fun setBookCover(bookUrl: String, coverUrl: String?): Boolean {
        return manager.shelfStore.setCover(bookUrl, coverUrl?.takeIf { it.isNotBlank() })
    }

    override fun coverSources(): List<BookSource> = manager.coverSources()

    override suspend fun loadCoverScope(): SharedCoverScope = withContext(Dispatchers.IO) {
        val stored = manager.covers.scope()
        SharedCoverScope(byGroup = stored.byGroup, selected = stored.selected)
    }

    override suspend fun saveCoverScope(scope: SharedCoverScope) = withContext(Dispatchers.IO) {
        manager.covers.saveScope(CoverScope(byGroup = scope.byGroup, selected = scope.selected))
    }

    override fun coverOptions(book: Book, scope: SharedCoverScope, refresh: Boolean): Flow<List<SearchBook>> =
        manager.coverOptions(book, CoverScope(byGroup = scope.byGroup, selected = scope.selected), refresh)

    override suspend fun listCoverAlbums(): List<SharedCoverAlbum> = withContext(Dispatchers.IO) {
        manager.covers.listAlbums().map { album ->
            SharedCoverAlbum(
                id = album.id,
                name = album.name,
                imagePaths = album.images.map { it.absolutePath },
            )
        }
    }

    override suspend fun saveCoverAlbumName(id: String?, name: String): String? = withContext(Dispatchers.IO) {
        runCatching { manager.covers.nameAlbum(id, name) }.getOrNull()
    }

    override suspend fun removeCoverAlbum(id: String): Boolean = withContext(Dispatchers.IO) {
        runCatching { manager.covers.removeAlbum(id); true }.getOrDefault(false)
    }

    override suspend fun removeCoverAlbumImage(albumId: String, imagePath: String): Boolean = withContext(Dispatchers.IO) {
        runCatching { manager.covers.removeImage(albumId, File(imagePath)); true }.getOrDefault(false)
    }

    override suspend fun addCoverAlbumImages(albumId: String, images: List<Pair<ByteArray, String>>): Int =
        withContext(Dispatchers.IO) {
            images.count { (bytes, _) ->
                runCatching {
                    val jpeg = transcodeCoverToJpeg(bytes)
                    manager.covers.addImageBytes(albumId, jpeg)
                }.isFailure
            }
        }

    override suspend fun pinCoverImageBytes(bytes: ByteArray, ext: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val jpeg = transcodeCoverToJpeg(bytes)
            manager.covers.pinBytes(jpeg)
        }.getOrNull()
    }

    override suspend fun pinCoverAlbumImage(albumId: String, imagePath: String): String? = withContext(Dispatchers.IO) {
        runCatching { manager.covers.pin(albumId, File(imagePath)) }.getOrNull()
    }

    override fun markBookOpened(bookUrl: String) = manager.markBookOpened(bookUrl)

    override fun updateReadingProgress(
        bookUrl: String,
        chapterIndex: Int,
        chapterPos: Int,
        chapterTitle: String?,
        totalChapters: Int,
    ) = manager.updateReadingProgress(bookUrl, chapterIndex, chapterPos, chapterTitle, totalChapters)

    override fun startBookCache(book: Book, chapters: List<BookChapter>, startIndex: Int, endIndex: Int) {
        manager.cacheDownloader.start(book, chapters, startIndex, endIndex)
    }

    override fun pauseBookCache(bookUrl: String) = manager.cacheDownloader.pause(bookUrl)

    override fun resumeBookCache(bookUrl: String) = manager.cacheDownloader.resume(bookUrl)

    override fun cancelBookCache(bookUrl: String) = manager.cacheDownloader.cancel(bookUrl)

    override fun retryFailedBookCache(book: Book, chapters: List<BookChapter>) {
        manager.cacheDownloader.retryFailed(book, chapters)
    }

    override suspend fun exportBookToFile(
        book: Book,
        chapters: List<BookChapter>,
        asEpub: Boolean,
        outputPath: String,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val outFile = File(outputPath)
            outFile.parentFile?.mkdirs()
            val format = if (asEpub) BookExportFormat.Epub else BookExportFormat.Txt
            outFile.outputStream().use { stream ->
                val res = BookExporter.export(
                    book = book,
                    chapters = chapters,
                    chapterCache = manager.chapterCache,
                    format = format,
                    outputStream = stream,
                    chapterReader = { ch -> manager.readCachedChapterContent(book.bookUrl, ch) },
                )
                res.exportedChapters
            }
        }
    }

    override suspend fun resplitLocalBook(book: Book, ruleId: String?): Result<Pair<Book, List<BookChapter>>> =
        manager.resplitLocalBook(book = book, ruleId = ruleId ?: book.localTocRuleId)

    override suspend fun importRssFeeds(rawOrUrl: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = rawOrUrl.trim()
            val link = SourceLink.parse(trimmed) ?: SourceLink(SourceKind.RSS, trimmed)
            val preview = SourceImport.preview(link)
            require(preview.feeds.isNotEmpty() || preview.books.isNotEmpty()) { "no_feeds" }
            if (preview.feeds.isNotEmpty()) manager.subscriptions.importFeeds(preview.feeds)
            if (preview.books.isNotEmpty()) manager.sourceStore.importSources(preview.books)
            preview.feeds.size + preview.books.size
        }
    }

    override suspend fun importSourceLink(rawUrl: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = rawUrl.trim()
            val link = SourceLink.parse(trimmed) ?: SourceLink(SourceKind.AUTO, trimmed)
            val preview = SourceImport.preview(link)
            require(preview.books.isNotEmpty() || preview.feeds.isNotEmpty()) { "empty_import" }
            if (preview.books.isNotEmpty()) manager.sourceStore.importSources(preview.books)
            if (preview.feeds.isNotEmpty()) manager.subscriptions.importFeeds(preview.feeds)
            preview.books.size + preview.feeds.size
        }
    }

    override fun setRssFeedEnabled(sourceUrl: String, enabled: Boolean) {
        manager.subscriptions.edit(sourceUrl) { it.copy(enabled = enabled) }
    }

    override fun updateRssFeed(sourceUrl: String, name: String, group: String?) {
        manager.subscriptions.edit(sourceUrl) {
            it.copy(
                sourceName = name.trim().ifBlank { it.sourceName },
                sourceGroup = group?.trim()?.takeIf { g -> g.isNotEmpty() },
            )
        }
    }

    override fun removeRssFeed(sourceUrl: String) {
        manager.subscriptions.edit(sourceUrl) { null }
    }

    override suspend fun loadRssCategories(source: RssSource): Result<List<Pair<String, String>>> =
        withContext(Dispatchers.IO) {
            runCatching { RssReader.categories(source) }
        }

    override suspend fun loadRssPage(
        source: RssSource,
        url: String?,
        page: Int,
        search: String,
    ): Result<SharedRssPage> = withContext(Dispatchers.IO) {
        runCatching {
            val targetUrl = url ?: RssReader.categories(source).firstOrNull()?.second ?: source.sourceUrl
            val res = RssReader.page(source, targetUrl, page, search)
            SharedRssPage(items = res.items, nextUrl = res.next)
        }
    }

    override suspend fun loadRssWebSnapshot(source: RssSource): Result<SharedRssWebSnapshot> =
        withContext(Dispatchers.IO) {
            runCatching {
                val snap = RssReader.webSnapshot(source)
                SharedRssWebSnapshot(
                    title = snap.title,
                    targetUrl = snap.targetUrl,
                    sourceLinks = snap.sourceLinks.map { SharedRssDetectedLink(label = it.label, url = it.url) },
                    summaryParagraphs = snap.summaryParagraphs,
                )
            }
        }

    override suspend fun loadRssArticleContent(source: RssSource, article: RssArticle): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                manager.subscriptions.record(article, toggleFavorite = false)
                RssReader.content(source, article)?.takeIf { it.isNotBlank() } ?: article.body
            }
        }

    override fun recordRssRead(article: RssArticle) {
        manager.subscriptions.record(article, toggleFavorite = false)
    }

    override fun toggleRssFavorite(article: RssArticle) {
        manager.subscriptions.record(article, toggleFavorite = true)
    }

    override fun saveHttpTtsSource(source: HttpTtsSource) {
        manager.saveHttpTts(source)
        mutableHttpTtsConfigVersion.value++
    }

    override fun deleteHttpTtsSource(id: Long) {
        manager.removeHttpTts(id)
        mutableHttpTtsConfigVersion.value++
    }

    override fun clearHttpTtsSources() {
        manager.clearHttpTts()
        mutableHttpTtsConfigVersion.value++
    }

    override fun importHttpTtsFromText(rawJson: String): BookSourceImportResult {
        val result = manager.importHttpTtsFromText(rawJson)
        mutableHttpTtsConfigVersion.value++
        return result
    }

    override suspend fun importHttpTtsFromUrl(url: String): Result<BookSourceImportResult> =
        manager.importHttpTtsFromUrl(url).also {
            if (it.isSuccess) mutableHttpTtsConfigVersion.value++
        }

    override suspend fun refreshHttpTtsSource(sourceId: Long): Result<SharedHttpTtsRefreshSummary> =
        manager.refreshHttpTtsSource(sourceId).map { outcome ->
            mutableHttpTtsConfigVersion.value++
            SharedHttpTtsRefreshSummary(
                addedSources = outcome.refreshDiff?.addedSources ?: outcome.importResult.added,
                updatedSources = outcome.refreshDiff?.updatedSources ?: outcome.importResult.updated,
                removedSources = outcome.refreshDiff?.removedSources ?: 0,
                addedVoices = outcome.refreshDiff?.addedVoices ?: 0,
                removedVoices = outcome.refreshDiff?.removedVoices ?: 0,
                resetBindings = outcome.reconcile.totalResetCount,
            )
        }

    override suspend fun refreshAllHttpTtsUrls(): Result<SharedHttpTtsRefreshSummary> =
        manager.refreshAllHttpTtsUrls().map { outcome ->
            mutableHttpTtsConfigVersion.value++
            SharedHttpTtsRefreshSummary(
                addedSources = outcome.refreshDiff?.addedSources ?: outcome.importResult.added,
                updatedSources = outcome.refreshDiff?.updatedSources ?: outcome.importResult.updated,
                removedSources = outcome.refreshDiff?.removedSources ?: 0,
                addedVoices = outcome.refreshDiff?.addedVoices ?: 0,
                removedVoices = outcome.refreshDiff?.removedVoices ?: 0,
                resetBindings = outcome.reconcile.totalResetCount,
            )
        }

    override fun exportHttpTtsSources(ids: Set<Long>?): String {
        val items = if (ids == null) {
            manager.httpTtsSources.value
        } else {
            manager.httpTtsSources.value.filter { it.id in ids }
        }
        return manager.httpTtsStore.exportJson(items)
    }

    override fun isHttpTtsSourceUsedByMultiRole(sourceId: Long): Boolean =
        manager.multiRoleStore.countHttpSourceUsage(setOf(sourceId)).isUsed

    override fun selectHttpTtsSpeaker(source: HttpTtsSource, toneId: String?) {
        SourceStateStore.setSelectedToneId(source.getKey(), toneId?.takeIf { it.isNotBlank() })
        mutableHttpTtsConfigVersion.value++
    }

    override fun selectHttpTtsEmotion(source: HttpTtsSource, emotionTag: String?) {
        SourceStateStore.setSelectedEmotionTag(source.getKey(), emotionTag?.takeIf { it.isNotBlank() })
        mutableHttpTtsConfigVersion.value++
    }

    override fun updateVoicePool(
        syncGenderHint: RoleGender?,
        transform: (VoicePoolConfig) -> VoicePoolConfig,
    ) {
        manager.multiRoleStore.updateVoicePool(syncGenderHint = syncGenderHint, transform = transform)
    }

    override fun clearForcedNarratorFallback() {
        manager.multiRoleStore.clearForcedNarratorFallback()
    }

    private fun resolveCastBookKey(bookUrl: String): String {
        val hashed = sha256Hex(bookUrl)
        // Seamless lookup for any legacy desktop cast saved under raw bookUrl before sha256 alignment.
        val all = manager.multiRoleStore.casts.value
        if (all[hashed] == null && all[bookUrl] != null) return bookUrl
        return hashed
    }

    override fun castFor(bookUrl: String): BookCast =
        manager.multiRoleStore.castFor(resolveCastBookKey(bookUrl))

    override fun upsertManualCharacter(
        bookUrl: String,
        bookName: String,
        name: String,
        gender: RoleGender,
        tier: RoleTier,
    ) {
        manager.multiRoleStore.upsertManualCharacter(
            bookKey = resolveCastBookKey(bookUrl),
            bookName = bookName,
            name = name,
            gender = gender,
            tier = tier,
        )
    }

    override fun setCharacterTier(bookUrl: String, bookName: String, characterName: String, tier: RoleTier) {
        manager.multiRoleStore.setCharacterTier(
            bookKey = resolveCastBookKey(bookUrl),
            bookName = bookName,
            characterName = characterName,
            tier = tier,
        )
    }

    override fun pinCharacterVoice(bookUrl: String, bookName: String, characterName: String, voice: VoiceRef?) {
        manager.multiRoleStore.pinCharacterVoice(
            bookKey = resolveCastBookKey(bookUrl),
            bookName = bookName,
            characterName = characterName,
            voice = voice,
        )
    }

    override fun removeCharacter(bookUrl: String, characterName: String) {
        manager.multiRoleStore.removeCharacter(
            bookKey = resolveCastBookKey(bookUrl),
            characterName = characterName,
        )
    }

    override fun saveManualChapterRoles(
        bookUrl: String,
        chapterIndex: Int,
        chapterTitle: String,
        utterances: List<SharedNarrationUtterance>,
        assignments: Map<Int, SharedNarrationLineRole>,
    ) {
        if (utterances.isEmpty()) return
        val coreUtterances = utterances.map {
            ReadAloudUtterance(index = it.index, paraIndex = it.paragraphIndex, charOffset = it.charOffset, text = it.text, kind = it.kind)
        }
        val chapterHash = hashChapterForScript(resolveCastBookKey(bookUrl), chapterIndex, chapterTitle, coreUtterances)
        val mapped = assignments.mapValues { (_, r) ->
            ScriptLineRole(
                segmentIndex = r.segmentIndex,
                speaker = r.speaker,
                emotion = r.emotion,
                manualOverride = r.manualOverride,
            )
        }
        manager.multiRoleStore.saveScript(
            ChapterRoleScript(
                chapterHash = chapterHash,
                assignments = mapped,
                complete = true,
            ),
        )
    }

    override suspend fun loadHttpTtsLoginForm(source: HttpTtsSource): Result<SharedLoginUiFormState> =
        HttpTtsLoginUiEngine.loadForm(source).map { state ->
            SharedLoginUiFormState(
                rows = state.rows.map { r ->
                    SharedLoginUiRow(
                        name = r.name,
                        label = r.label,
                        type = r.type,
                        action = r.action,
                        chars = r.chars,
                        defaultValue = r.defaultValue,
                        flexBasisPercent = r.flexBasisPercent,
                    )
                },
                values = state.values,
                toastMessage = state.toastMessage,
            )
        }

    override suspend fun runHttpTtsLoginAction(
        source: HttpTtsSource,
        row: SharedLoginUiRow,
        values: Map<String, String>,
        longClick: Boolean,
    ): SharedLoginUiActionOutcome {
        val coreRow = LoginUiRow(
            name = row.name,
            label = row.label,
            type = row.type,
            action = row.action,
            chars = row.chars,
            defaultValue = row.defaultValue,
            flexBasisPercent = row.flexBasisPercent,
        )
        val out = HttpTtsLoginUiEngine.runRowAction(source, coreRow, values, longClick)
        mutableHttpTtsConfigVersion.value++
        return SharedLoginUiActionOutcome(ok = out.ok, toastMessage = out.toastMessage, errorMessage = out.errorMessage)
    }

    override suspend fun saveHttpTtsLoginAndRun(
        source: HttpTtsSource,
        values: Map<String, String>,
    ): SharedLoginUiActionOutcome {
        val out = HttpTtsLoginUiEngine.saveAndLogin(source, values)
        mutableHttpTtsConfigVersion.value++
        return SharedLoginUiActionOutcome(ok = out.ok, toastMessage = out.toastMessage, errorMessage = out.errorMessage)
    }

    override fun readCachedHttpTtsAudio(cacheKey: String): SharedHttpTtsAudio? {
        val dir = ttsCacheDir ?: return null
        val hash = sha256Hex(cacheKey)
        val dataFile = File(dir, "$hash.bin")
        if (!dataFile.exists() || dataFile.length() <= 0L) return null
        val bytes = runCatching { dataFile.readBytes() }.getOrNull() ?: return null
        if (bytes.isEmpty()) return null
        val ctFile = File(dir, "$hash.ct")
        val ct = if (ctFile.exists()) runCatching { ctFile.readText().trim().takeIf { it.isNotEmpty() } }.getOrNull() else null
        runCatching { dataFile.setLastModified(System.currentTimeMillis()) }
        return SharedHttpTtsAudio(bytes = bytes, contentType = ct)
    }

    override fun writeCachedHttpTtsAudio(cacheKey: String, audio: SharedHttpTtsAudio) {
        val dir = ttsCacheDir ?: return
        if (audio.bytes.isEmpty()) return
        runCatching {
            dir.mkdirs()
            val hash = sha256Hex(cacheKey)
            val tmp = File(dir, "$hash.tmp")
            val target = File(dir, "$hash.bin")
            tmp.writeBytes(audio.bytes)
            if (!tmp.renameTo(target)) {
                target.writeBytes(audio.bytes)
                tmp.delete()
            }
            val ctFile = File(dir, "$hash.ct")
            val ct = audio.contentType?.trim().orEmpty()
            if (ct.isNotEmpty()) ctFile.writeText(ct) else ctFile.delete()
            trimTtsDiskCacheIfNeeded(dir)
        }
    }

    private fun trimTtsDiskCacheIfNeeded(dir: File) {
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".bin") } ?: return
        var total = files.sumOf { it.length() }
        if (total <= MAX_TTS_DISK_CACHE_BYTES) return
        val sorted = files.sortedBy { it.lastModified() }
        val limit = MAX_TTS_DISK_CACHE_BYTES * 3L / 4L
        for (f in sorted) {
            if (total <= limit) break
            val len = f.length()
            if (f.delete()) {
                total -= len
                File(dir, f.name.removeSuffix(".bin") + ".ct").delete()
            }
        }
    }

    override fun splitChapterForNarration(
        title: String,
        body: String,
        multiRole: Boolean,
    ): List<SharedNarrationUtterance> {
        val items = if (multiRole) {
            ReadAloudTextSplitter.splitChapterForMultiRole(title = title, body = body, includeTitle = true)
        } else {
            ReadAloudTextSplitter.splitChapter(title = title, body = body, includeTitle = true)
        }
        return items.map { u ->
            SharedNarrationUtterance(
                index = u.index,
                paragraphIndex = u.paraIndex,
                charOffset = u.charOffset,
                text = u.text,
                kind = u.kind,
            )
        }
    }

    override fun heuristicAssignMultiRole(
        bookUrl: String,
        utterances: List<SharedNarrationUtterance>,
    ): Map<Int, SharedNarrationLineRole> {
        if (utterances.isEmpty()) return emptyMap()
        val cast = manager.multiRoleStore.castFor(resolveCastBookKey(bookUrl))
        if (cast.characters.isEmpty()) return emptyMap()
        val coreUtterances = utterances.map {
            ReadAloudUtterance(index = it.index, paraIndex = it.paragraphIndex, charOffset = it.charOffset, text = it.text, kind = it.kind)
        }
        return MultiRoleAssigner.heuristicAssign(coreUtterances, 0..coreUtterances.lastIndex, cast)
            .mapValues { (_, role) ->
                SharedNarrationLineRole(
                    segmentIndex = role.segmentIndex,
                    speaker = role.speaker,
                    emotion = role.emotion,
                    manualOverride = role.manualOverride,
                )
            }
    }

    override suspend fun assignMultiRoleForChapter(
        book: Book,
        chapterIndex: Int,
        chapterTitle: String,
        utterances: List<SharedNarrationUtterance>,
        startIndex: Int,
        availableEmotions: List<String>,
        onProgress: (done: Int, total: Int) -> Unit,
        onPartialUpdate: (Map<Int, SharedNarrationLineRole>) -> Unit,
    ): Result<Map<Int, SharedNarrationLineRole>> = withContext(Dispatchers.IO) {
        val client = manager.aiClient ?: return@withContext Result.failure(IllegalStateException("ai_not_configured"))
        val coreUtterances = utterances.map {
            ReadAloudUtterance(index = it.index, paraIndex = it.paragraphIndex, charOffset = it.charOffset, text = it.text, kind = it.kind)
        }
        val allDialogues = coreUtterances.filter { it.kind == SegmentKind.Dialogue }
        if (allDialogues.isEmpty()) return@withContext Result.success(emptyMap())

        val bookKey = resolveCastBookKey(book.bookUrl)
        val chapterHash = hashChapterForScript(bookKey, chapterIndex, chapterTitle, coreUtterances)
        val cached = manager.multiRoleStore.readScript(chapterHash)
        val merged = LinkedHashMap<Int, ScriptLineRole>()
        val llmAssigned = HashSet<Int>()
        if (cached != null) {
            merged.putAll(cached.assignments)
            llmAssigned.addAll(cached.assignments.keys)
            val cachedMap = merged.mapValues { (_, r) ->
                SharedNarrationLineRole(r.segmentIndex, r.speaker, r.emotion, r.manualOverride)
            }
            if (cachedMap.isNotEmpty()) onPartialUpdate(cachedMap)
            if (cached.complete && allDialogues.all { it.index in llmAssigned }) {
                onProgress(allDialogues.size, allDialogues.size)
                return@withContext Result.success(cachedMap)
            }
        }

        // Hierarchical windowing centered on playback startIndex (matches Android BookReadAloudController):
        // Stage 1: fast 25-utterance window from startIndex for immediate multi-role payoff.
        // Stage 2: remainder of chapter in large chunks (up to 220).
        // Stage 3: backfill earlier utterances if started mid-chapter.
        val safeStart = startIndex.coerceIn(0, coreUtterances.lastIndex)
        val remainingCount = coreUtterances.size - safeStart
        val stage1End = if (remainingCount <= MultiRoleAssigner.SingleShotMaxUtterances || allDialogues.size <= 20) {
            coreUtterances.lastIndex
        } else {
            minOf(safeStart + MultiRoleAssigner.FirstWindowSize - 1, coreUtterances.lastIndex)
        }
        val ranges = buildList {
            add(safeStart..stage1End)
            if (stage1End + 1 <= coreUtterances.lastIndex) {
                addAll(MultiRoleAssigner.buildLargeChunks(coreUtterances, stage1End + 1, coreUtterances.lastIndex))
            }
            if (safeStart > 0) {
                addAll(MultiRoleAssigner.buildLargeChunks(coreUtterances, 0, safeStart - 1))
            }
        }

        val totalDialogues = allDialogues.size
        onProgress(allDialogues.count { it.index in llmAssigned }, totalDialogues)

        var lastError: Throwable? = null
        var anySucceeded = false
        for (range in ranges) {
            val windowDialogues = coreUtterances.subList(range.first, range.last + 1)
                .filter { it.kind == SegmentKind.Dialogue }
            if (windowDialogues.isEmpty() || windowDialogues.all { it.index in llmAssigned }) {
                continue
            }
            val currentCast = manager.multiRoleStore.castFor(bookKey)
            val res = MultiRoleAssigner.assignWindow(
                client = client,
                bookName = book.name,
                bookIntro = book.intro,
                utterances = coreUtterances,
                range = range,
                existingCast = currentCast,
                availableEmotions = availableEmotions,
                previousAssignments = merged,
            )
            res.onSuccess { windowRes ->
                anySucceeded = true
                if (windowRes.discoveredCharacters.isNotEmpty()) {
                    manager.multiRoleStore.mergeDiscoveredCharacters(bookKey, book.name, windowRes.discoveredCharacters)
                }
                val speakers = windowRes.lineRoles.values.mapNotNull { it.speaker }
                if (speakers.isNotEmpty()) {
                    manager.multiRoleStore.ensureSpeakersRegistered(bookKey, book.name, speakers)
                }
                windowRes.lineRoles.forEach { (idx, role) ->
                    if (merged[idx]?.manualOverride != true) {
                        merged[idx] = role
                    }
                    llmAssigned.add(idx)
                }
                windowDialogues.forEach { d ->
                    merged.putIfAbsent(d.index, ScriptLineRole(segmentIndex = d.index, speaker = null))
                    llmAssigned.add(d.index)
                }
                onPartialUpdate(
                    merged.mapValues { (_, r) ->
                        SharedNarrationLineRole(r.segmentIndex, r.speaker, r.emotion, r.manualOverride)
                    },
                )
            }.onFailure { err ->
                lastError = err
            }
            onProgress(allDialogues.count { it.index in llmAssigned }, totalDialogues)
        }

        if (!anySucceeded && lastError != null) {
            return@withContext Result.failure(lastError)
        }
        manager.multiRoleStore.saveScript(
            ChapterRoleScript(
                chapterHash = chapterHash,
                assignments = merged,
                complete = lastError == null,
            ),
        )
        Result.success(
            merged.mapValues { (_, r) ->
                SharedNarrationLineRole(r.segmentIndex, r.speaker, r.emotion, r.manualOverride)
            },
        )
    }

    override fun resolveVoiceForUtterance(
        bookUrl: String,
        kind: SegmentKind,
        speaker: String?,
        avoidVoiceKeys: Set<String>,
    ): VoiceRef? = manager.multiRoleStore.resolveVoiceForSegment(
        kind = kind,
        speakerName = speaker,
        bookKey = resolveCastBookKey(bookUrl),
        avoidVoiceKeys = avoidVoiceKeys,
    )

    private fun sha256Hex(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun hashChapterForScript(
        bookKey: String,
        chapterIndex: Int,
        chapterTitle: String,
        utterances: List<ReadAloudUtterance>,
    ): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update("$bookKey|$chapterIndex|$chapterTitle|${utterances.size}|".toByteArray())
        utterances.take(12).forEach { digest.update(it.text.take(40).toByteArray()) }
        return digest.digest().take(12).joinToString("") { "%02x".format(it) }
    }

    override fun updateReaderSettings(transform: (ReaderSettings) -> ReaderSettings) =
        manager.updateReaderSettings(transform)

    override fun saveThemeBackgroundImage(bytes: ByteArray, extension: String): String? =
        runCatching { manager.readerSettingsStore.saveBackgroundImage(bytes, extension) }.getOrNull()

    override fun deleteThemeBackgroundImage(path: String?) {
        if (!path.isNullOrBlank()) {
            runCatching { manager.readerSettingsStore.deleteBackgroundImage(path) }
        }
    }

    override fun setPurificationEnabled(enabled: Boolean) {
        manager.replaceRules.update { it.copy(enabled = enabled) }
    }

    override fun setRemoveDuplicateTitle(enabled: Boolean) {
        manager.replaceRules.update { it.copy(removeDuplicateTitle = enabled) }
    }

    override fun savePurifyRule(rule: SharedPurifyRule) {
        manager.replaceRules.update { current ->
            val target = if (rule.id != 0L) {
                ReplaceRule(
                    id = rule.id,
                    name = rule.name,
                    pattern = rule.pattern,
                    replacement = rule.replacement,
                    scope = rule.scope?.takeIf { it.isNotBlank() },
                    isEnabled = rule.isEnabled,
                    isRegex = rule.isRegex,
                )
            } else {
                ReplaceRule(
                    name = rule.name,
                    pattern = rule.pattern,
                    replacement = rule.replacement,
                    scope = rule.scope?.takeIf { it.isNotBlank() },
                    isEnabled = rule.isEnabled,
                    isRegex = rule.isRegex,
                )
            }
            val exists = current.rules.any { it.id == target.id }
            val nextRules = if (exists) {
                current.rules.map { if (it.id == target.id) target else it }
            } else {
                current.rules + target
            }
            current.ordered(nextRules)
        }
    }

    override fun togglePurifyRule(id: Long, enabled: Boolean) {
        manager.replaceRules.update { current ->
            current.copy(rules = current.rules.map { if (it.id == id) it.copy(isEnabled = enabled) else it })
        }
    }

    override fun deletePurifyRule(id: Long) {
        manager.replaceRules.update { current ->
            current.ordered(current.rules.filterNot { it.id == id })
        }
    }

    override fun importPurifyRules(rawJson: String): Int {
        val parsed = runCatching {
            io.github.marckuku.listentime.core.book.store.ReplaceRuleStore.parse(rawJson)
        }.getOrNull() ?: return 0
        if (parsed.items.isEmpty()) return 0
        manager.replaceRules.update { current -> current.merge(parsed.items) }
        return parsed.items.size
    }

    override fun exportPurifyRules(): String =
        io.github.marckuku.listentime.core.book.store.ReplaceRuleStore.export(manager.replaceRules.state.value.rules)

    private fun CandidatePurifyRule.toShared(): SharedSmartPurifyCandidate = SharedSmartPurifyCandidate(
        rule = SharedPurifyRule(
            id = rule.id,
            name = rule.name,
            pattern = rule.pattern,
            replacement = rule.replacement,
            scope = rule.scope,
            isEnabled = rule.isEnabled,
            isRegex = rule.isRegex,
        ),
        hitCount = hitCount,
        sampleMatch = sampleMatch,
        previewBefore = preview.original,
        previewAfter = preview.text,
    )

    override suspend fun smartGeneralizePurifyRule(
        book: Book,
        chapter: BookChapter,
        rawChapterBody: String,
        selectedText: String,
    ): Result<SharedSmartPurifyCandidate> = withContext(Dispatchers.IO) {
        val client = manager.aiClient ?: return@withContext Result.failure(IllegalStateException("ai_unconfigured"))
        val baseConfig = manager.replaceRules.state.value
        val originalBody = runCatching { manager.readCachedChapterContent(book.bookUrl, chapter) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: rawChapterBody
        val processed = manager.contentProcessor.process(book, chapter, originalBody, baseConfig)
        SmartPurifyEngine.generalizeSelection(
            client = client,
            processor = manager.contentProcessor,
            book = book,
            chapter = chapter,
            content = processed,
            selectedText = selectedText,
            baseConfig = baseConfig,
        ).map { it.toShared() }
    }

    override suspend fun smartScanChapterPurify(
        book: Book,
        chapter: BookChapter,
        rawChapterBody: String,
    ): Result<List<SharedSmartPurifyCandidate>> = withContext(Dispatchers.IO) {
        val client = manager.aiClient ?: return@withContext Result.failure(IllegalStateException("ai_unconfigured"))
        val baseConfig = manager.replaceRules.state.value
        val originalBody = runCatching { manager.readCachedChapterContent(book.bookUrl, chapter) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: rawChapterBody
        val processed = manager.contentProcessor.process(book, chapter, originalBody, baseConfig)
        SmartPurifyEngine.scanChapter(
            client = client,
            processor = manager.contentProcessor,
            book = book,
            chapter = chapter,
            content = processed,
            baseConfig = baseConfig,
        ).map { list -> list.map { it.toShared() } }
    }

    override suspend fun synthesizeHttpTts(
        source: HttpTtsSource,
        text: String,
        rateMultiplier: Float,
    ): Result<SharedHttpTtsAudio> = synthesizeHttpTts(
        source = source,
        text = text,
        rateMultiplier = rateMultiplier,
        speakerOverride = null,
        emotionOverride = null,
    )

    override suspend fun synthesizeHttpTts(
        source: HttpTtsSource,
        text: String,
        rateMultiplier: Float,
        speakerOverride: HttpTtsSpeaker?,
        emotionOverride: HttpTtsEmotion?,
    ): Result<SharedHttpTtsAudio> = runCatching {
        val result = HttpTtsSynthesizer.synthesize(
            source = source,
            text = text,
            rateMultiplier = rateMultiplier,
            speakerOverride = speakerOverride,
            emotionOverride = emotionOverride,
        )
        SharedHttpTtsAudio(bytes = result.bytes, contentType = result.contentType)
    }
}

actual fun createSharedBookGateway(
    directories: AppDirectories,
    aiSettings: AiSettingsStore,
    aiClient: LlmClient,
): SharedBookGateway = JvmSharedBookGateway(
    manager = BookManager(
        rootDir = File(directories.dataDir),
        aiSettings = aiSettings,
        aiClient = aiClient,
    ),
    cacheDir = File(directories.cacheDir),
)
