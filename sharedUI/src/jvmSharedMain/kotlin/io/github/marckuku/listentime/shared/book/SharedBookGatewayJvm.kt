package io.github.marckuku.listentime.shared.book

import io.github.marckuku.listentime.core.ai.AiSettingsStore
import io.github.marckuku.listentime.core.ai.LlmClient
import io.github.marckuku.listentime.core.book.BookCacheStatus
import io.github.marckuku.listentime.core.book.BookExportFormat
import io.github.marckuku.listentime.core.book.BookExporter
import io.github.marckuku.listentime.core.book.BookManager
import io.github.marckuku.listentime.core.book.RssReader
import io.github.marckuku.listentime.core.book.SourceImport
import io.github.marckuku.listentime.core.book.SourceKind
import io.github.marckuku.listentime.core.book.SourceLink
import io.github.marckuku.listentime.core.book.engine.HttpTtsSynthesizer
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
import io.github.marckuku.listentime.core.book.narration.ChapterRoleScript
import io.github.marckuku.listentime.core.book.narration.MultiRoleAssigner
import io.github.marckuku.listentime.core.book.narration.RoleGender
import io.github.marckuku.listentime.core.book.narration.ScriptLineRole
import io.github.marckuku.listentime.core.book.narration.SegmentKind
import io.github.marckuku.listentime.core.book.narration.VoicePoolConfig
import io.github.marckuku.listentime.core.book.narration.VoiceRef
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext

/** Full Legado v3 JVM/Android/Desktop gateway delegating directly to [BookManager]. */
class JvmSharedBookGateway(
    val manager: BookManager,
) : SharedBookGateway {
    private val stateScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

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
    override val voicePool: StateFlow<VoicePoolConfig> = manager.multiRoleStore.voicePool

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

    override fun setBookCover(bookUrl: String, coverUrl: String?) {
        manager.shelfStore.setCover(bookUrl, coverUrl?.takeIf { it.isNotBlank() })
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
        val cast = manager.multiRoleStore.castFor(bookUrl)
        if (cast.characters.isEmpty()) return emptyMap()
        val coreUtterances = utterances.map {
            ReadAloudUtterance(index = it.index, paraIndex = it.paragraphIndex, charOffset = 0, text = it.text, kind = it.kind)
        }
        return MultiRoleAssigner.heuristicAssign(coreUtterances, 0..coreUtterances.lastIndex, cast)
            .mapValues { (_, role) ->
                SharedNarrationLineRole(
                    segmentIndex = role.segmentIndex,
                    speaker = role.speaker,
                    emotion = role.emotion,
                )
            }
    }

    override suspend fun assignMultiRoleForChapter(
        book: Book,
        chapterIndex: Int,
        chapterTitle: String,
        utterances: List<SharedNarrationUtterance>,
        availableEmotions: List<String>,
        onProgress: (done: Int, total: Int) -> Unit,
        onPartialUpdate: (Map<Int, SharedNarrationLineRole>) -> Unit,
    ): Result<Map<Int, SharedNarrationLineRole>> = withContext(Dispatchers.IO) {
        val client = manager.aiClient ?: return@withContext Result.failure(IllegalStateException("ai_not_configured"))
        val coreUtterances = utterances.map {
            ReadAloudUtterance(index = it.index, paraIndex = it.paragraphIndex, charOffset = 0, text = it.text, kind = it.kind)
        }
        val dialogueCount = coreUtterances.count { it.kind == SegmentKind.Dialogue }
        if (dialogueCount == 0) return@withContext Result.success(emptyMap())

        val chapterHash = hashChapterForScript(book.bookUrl, chapterIndex, chapterTitle, coreUtterances)
        val cached = manager.multiRoleStore.readScript(chapterHash)
        val merged = LinkedHashMap<Int, ScriptLineRole>()
        if (cached != null) {
            merged.putAll(cached.assignments)
            val cachedMap = merged.mapValues { (_, r) ->
                SharedNarrationLineRole(r.segmentIndex, r.speaker, r.emotion)
            }
            if (cachedMap.isNotEmpty()) onPartialUpdate(cachedMap)
            if (cached.complete) {
                return@withContext Result.success(cachedMap)
            }
        }

        val ranges = if (coreUtterances.size <= MultiRoleAssigner.SingleShotMaxUtterances) {
            listOf(0..coreUtterances.lastIndex)
        } else {
            val leadEnd = (MultiRoleAssigner.FirstWindowSize - 1).coerceAtMost(coreUtterances.lastIndex)
            buildList {
                add(0..leadEnd)
                if (leadEnd + 1 <= coreUtterances.lastIndex) {
                    addAll(MultiRoleAssigner.buildLargeChunks(coreUtterances, leadEnd + 1, coreUtterances.lastIndex))
                }
            }
        }

        var completedWindows = 0
        val totalWindows = ranges.size
        onProgress(0, totalWindows)

        var lastError: Throwable? = null
        var anySucceeded = false
        for (range in ranges) {
            val windowHasDialogue = range.any { coreUtterances[it].kind == SegmentKind.Dialogue }
            if (!windowHasDialogue) {
                completedWindows++
                onProgress(completedWindows, totalWindows)
                continue
            }
            val currentCast = manager.multiRoleStore.castFor(book.bookUrl)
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
                    manager.multiRoleStore.mergeDiscoveredCharacters(book.bookUrl, book.name, windowRes.discoveredCharacters)
                }
                val speakers = windowRes.lineRoles.values.mapNotNull { it.speaker }
                if (speakers.isNotEmpty()) {
                    manager.multiRoleStore.ensureSpeakersRegistered(book.bookUrl, book.name, speakers)
                }
                windowRes.lineRoles.forEach { (idx, role) ->
                    if (merged[idx]?.manualOverride != true) {
                        merged[idx] = role
                    }
                }
                onPartialUpdate(
                    merged.mapValues { (_, r) ->
                        SharedNarrationLineRole(r.segmentIndex, r.speaker, r.emotion)
                    },
                )
            }.onFailure { err ->
                lastError = err
            }
            completedWindows++
            onProgress(completedWindows, totalWindows)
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
                SharedNarrationLineRole(r.segmentIndex, r.speaker, r.emotion)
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
        bookKey = bookUrl,
        avoidVoiceKeys = avoidVoiceKeys,
    )

    private fun hashChapterForScript(
        bookUrl: String,
        chapterIndex: Int,
        chapterTitle: String,
        utterances: List<ReadAloudUtterance>,
    ): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update("$bookUrl|$chapterIndex|$chapterTitle|${utterances.size}|".toByteArray())
        utterances.take(12).forEach { digest.update(it.text.take(40).toByteArray()) }
        return digest.digest().take(12).joinToString("") { "%02x".format(it) }
    }

    override fun updateReaderSettings(transform: (ReaderSettings) -> ReaderSettings) =
        manager.updateReaderSettings(transform)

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
    BookManager(
        rootDir = File(directories.dataDir),
        aiSettings = aiSettings,
        aiClient = aiClient,
    ),
)
