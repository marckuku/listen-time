package io.github.marckuku.listentime.shared.book

import io.github.marckuku.listentime.core.ai.AiSettingsStore
import io.github.marckuku.listentime.core.ai.LlmClient
import io.github.marckuku.listentime.core.book.model.AggregatedSearchBook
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
import io.github.marckuku.listentime.core.book.narration.RoleGender
import io.github.marckuku.listentime.core.book.narration.RoleTier
import io.github.marckuku.listentime.core.book.narration.SegmentKind
import io.github.marckuku.listentime.core.book.narration.VoicePoolConfig
import io.github.marckuku.listentime.core.book.narration.VoiceRef
import io.github.marckuku.listentime.core.data.AppDirectories
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow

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

/** Summary returned when refreshing one or all linked HTTP TTS subscription URLs. */
data class SharedHttpTtsRefreshSummary(
    val addedSources: Int = 0,
    val updatedSources: Int = 0,
    val removedSources: Int = 0,
    val addedVoices: Int = 0,
    val removedVoices: Int = 0,
    val resetBindings: Int = 0,
) {
    val changed: Boolean
        get() = addedSources > 0 || updatedSources > 0 || removedSources > 0 || addedVoices > 0 || removedVoices > 0
}

/** One speakable chunk produced by chapter narration splitting. */
data class SharedNarrationUtterance(
    val index: Int,
    val paragraphIndex: Int,
    val charOffset: Int = 0,
    val text: String,
    val kind: SegmentKind = SegmentKind.Narration,
)

/** Speaker/emotion assignment for one dialogue utterance during AI multi-role narration. */
data class SharedNarrationLineRole(
    val segmentIndex: Int,
    val speaker: String? = null,
    val emotion: String? = null,
    val manualOverride: Boolean = false,
)

/** Speaker badge displayed above a dialogue paragraph in multi-role narration. */
data class SharedParagraphSpeakerChip(
    val utteranceIndex: Int,
    val speaker: String,
    val isExtra: Boolean,
    val gender: RoleGender,
)

/** Cross-platform mirror of a Legado HTTP TTS `loginUi` form row. */
data class SharedLoginUiRow(
    val name: String,
    val label: String,
    val type: String,
    val action: String? = null,
    val chars: List<String> = emptyList(),
    val defaultValue: String? = null,
    val flexBasisPercent: Float = -1f,
)

/** Resolved Legado HTTP TTS `loginUi` form state. */
data class SharedLoginUiFormState(
    val rows: List<SharedLoginUiRow>,
    val values: Map<String, String>,
    val toastMessage: String? = null,
)

/** Result of running a `loginUi` row action or saving & running `login()`. */
data class SharedLoginUiActionOutcome(
    val ok: Boolean,
    val toastMessage: String? = null,
    val errorMessage: String? = null,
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

/** Verified AI-generated cleanup rule candidate (mirrors `SmartPurifyEngine.CandidatePurifyRule`). */
data class SharedSmartPurifyCandidate(
    val rule: SharedPurifyRule,
    val hitCount: Int,
    val sampleMatch: String,
    val previewBefore: String,
    val previewAfter: String,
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

/** Request to open an RSS web source or article in a platform-native WebView / browser bridge. */
data class SharedRssWebRequest(
    val source: RssSource,
    val article: RssArticle? = null,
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
data class SharedCoverScope(
    val byGroup: Boolean = false,
    val selected: Set<String> = emptySet(),
) {
    fun includes(source: BookSource): Boolean = selected.isEmpty() ||
        if (byGroup) source.groups().any { it in selected } else source.bookSourceUrl in selected
}

data class SharedCoverAlbum(
    val id: String,
    val name: String,
    val imagePaths: List<String>,
)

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
    val httpTtsConfigVersion: StateFlow<Int>
        get() = DefaultZeroFlow
    val purificationVersion: StateFlow<Int>
        get() = DefaultZeroFlow
    val voicePool: StateFlow<VoicePoolConfig>
        get() = DefaultVoicePoolFlow
    val casts: StateFlow<Map<String, BookCast>>
        get() = DefaultCastsFlow

    fun bookKeyFor(bookUrl: String): String = bookUrl
    fun findShelfBook(bookUrl: String): Book? = shelf.value.firstOrNull { it.bookUrl == bookUrl }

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
    fun setBookCover(bookUrl: String, coverUrl: String?): Boolean
    fun coverSources(): List<BookSource> = emptyList()
    suspend fun loadCoverScope(): SharedCoverScope = SharedCoverScope()
    suspend fun saveCoverScope(scope: SharedCoverScope) = Unit
    fun coverOptions(book: Book, scope: SharedCoverScope, refresh: Boolean): Flow<List<SearchBook>> = emptyFlow()
    suspend fun listCoverAlbums(): List<SharedCoverAlbum> = emptyList()
    suspend fun saveCoverAlbumName(id: String?, name: String): String? = null
    suspend fun removeCoverAlbum(id: String): Boolean = false
    suspend fun removeCoverAlbumImage(albumId: String, imagePath: String): Boolean = false
    suspend fun addCoverAlbumImages(albumId: String, images: List<Pair<ByteArray, String>>): Int = images.size
    suspend fun pinCoverImageBytes(bytes: ByteArray, ext: String = "jpg"): String? = null
    suspend fun pinCoverAlbumImage(albumId: String, imagePath: String): String? = null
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
    fun recordRssRead(article: RssArticle) = Unit
    fun toggleRssFavorite(article: RssArticle)

    fun saveHttpTtsSource(source: HttpTtsSource)
    fun deleteHttpTtsSource(id: Long)
    fun clearHttpTtsSources() = Unit
    fun importHttpTtsFromText(rawJson: String): BookSourceImportResult = BookSourceImportResult(0, 0, 0)
    suspend fun importHttpTtsFromUrl(url: String): Result<BookSourceImportResult> =
        Result.failure(UnsupportedOperationException("unsupported"))
    suspend fun refreshHttpTtsSource(sourceId: Long): Result<SharedHttpTtsRefreshSummary> =
        Result.failure(UnsupportedOperationException("unsupported"))
    suspend fun refreshAllHttpTtsUrls(): Result<SharedHttpTtsRefreshSummary> =
        Result.failure(UnsupportedOperationException("unsupported"))
    fun exportHttpTtsSources(ids: Set<Long>? = null): String = "[]"
    fun isHttpTtsSourceUsedByMultiRole(sourceId: Long): Boolean = false
    fun selectHttpTtsSpeaker(source: HttpTtsSource, toneId: String?) = Unit
    fun selectHttpTtsEmotion(source: HttpTtsSource, emotionTag: String?) = Unit

    fun updateVoicePool(
        syncGenderHint: RoleGender? = null,
        transform: (VoicePoolConfig) -> VoicePoolConfig,
    ) = Unit
    fun clearForcedNarratorFallback() = Unit

    fun castFor(bookUrl: String): BookCast = casts.value[bookKeyFor(bookUrl)] ?: BookCast(bookKey = bookKeyFor(bookUrl))
    fun upsertManualCharacter(
        bookUrl: String,
        bookName: String,
        name: String,
        gender: RoleGender = RoleGender.Unknown,
        tier: RoleTier = RoleTier.Main,
    ) = Unit
    fun setCharacterTier(bookUrl: String, bookName: String, characterName: String, tier: RoleTier) = Unit
    fun pinCharacterVoice(bookUrl: String, bookName: String, characterName: String, voice: VoiceRef?) = Unit
    fun removeCharacter(bookUrl: String, characterName: String) = Unit
    fun saveManualChapterRoles(
        bookUrl: String,
        chapterIndex: Int,
        chapterTitle: String,
        utterances: List<SharedNarrationUtterance>,
        assignments: Map<Int, SharedNarrationLineRole>,
    ) = Unit

    suspend fun loadHttpTtsLoginForm(source: HttpTtsSource): Result<SharedLoginUiFormState> =
        Result.failure(UnsupportedOperationException("unsupported"))
    suspend fun runHttpTtsLoginAction(
        source: HttpTtsSource,
        row: SharedLoginUiRow,
        values: Map<String, String>,
        longClick: Boolean = false,
    ): SharedLoginUiActionOutcome = SharedLoginUiActionOutcome(ok = false, errorMessage = "unsupported")
    suspend fun saveHttpTtsLoginAndRun(
        source: HttpTtsSource,
        values: Map<String, String>,
    ): SharedLoginUiActionOutcome = SharedLoginUiActionOutcome(ok = false, errorMessage = "unsupported")

    fun readCachedHttpTtsAudio(cacheKey: String): SharedHttpTtsAudio? = null
    fun writeCachedHttpTtsAudio(cacheKey: String, audio: SharedHttpTtsAudio) = Unit

    fun splitChapterForNarration(
        title: String,
        body: String,
        multiRole: Boolean,
    ): List<SharedNarrationUtterance> {
        val out = ArrayList<SharedNarrationUtterance>()
        var seq = 0
        if (title.isNotBlank()) {
            out += SharedNarrationUtterance(index = seq++, paragraphIndex = -1, charOffset = 0, text = title.trim())
        }
        var offset = 0
        splitChapterParagraphs(body).forEachIndexed { idx, para ->
            var localOffset = 0
            splitSpeakableChunks(para).forEach { chunk ->
                out += SharedNarrationUtterance(
                    index = seq++,
                    paragraphIndex = idx,
                    charOffset = offset + localOffset,
                    text = chunk,
                )
                localOffset += chunk.length
            }
            offset += para.length + 1
        }
        return out
    }

    fun heuristicAssignMultiRole(
        bookUrl: String,
        utterances: List<SharedNarrationUtterance>,
    ): Map<Int, SharedNarrationLineRole> = emptyMap()

    suspend fun assignMultiRoleForChapter(
        book: Book,
        chapterIndex: Int,
        chapterTitle: String,
        utterances: List<SharedNarrationUtterance>,
        startIndex: Int = 0,
        availableEmotions: List<String> = emptyList(),
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
        onPartialUpdate: (Map<Int, SharedNarrationLineRole>) -> Unit = {},
    ): Result<Map<Int, SharedNarrationLineRole>> = Result.success(emptyMap())

    fun resolveVoiceForUtterance(
        bookUrl: String,
        kind: SegmentKind,
        speaker: String?,
        avoidVoiceKeys: Set<String> = emptySet(),
    ): VoiceRef? = null

    fun updateReaderSettings(transform: (ReaderSettings) -> ReaderSettings)
    fun saveThemeBackgroundImage(bytes: ByteArray, extension: String = "jpg"): String? = null
    fun deleteThemeBackgroundImage(path: String?) {}
    fun setPurificationEnabled(enabled: Boolean)
    fun setRemoveDuplicateTitle(enabled: Boolean)
    fun savePurifyRule(rule: SharedPurifyRule)
    fun togglePurifyRule(id: Long, enabled: Boolean)
    fun deletePurifyRule(id: Long)
    fun importPurifyRules(rawJson: String): Int = 0
    fun exportPurifyRules(): String = "[]"

    /** AI-powered generalization of a selected ad/watermark snippet into a locally verified regex rule. */
    suspend fun smartGeneralizePurifyRule(
        book: Book,
        chapter: BookChapter,
        rawChapterBody: String,
        selectedText: String,
    ): Result<SharedSmartPurifyCandidate> = Result.failure(UnsupportedOperationException("unsupported"))

    /** AI-powered scan of a chapter for ads/watermarks, returning locally verified candidate rules. */
    suspend fun smartScanChapterPurify(
        book: Book,
        chapter: BookChapter,
        rawChapterBody: String,
    ): Result<List<SharedSmartPurifyCandidate>> = Result.failure(UnsupportedOperationException("unsupported"))

    suspend fun synthesizeHttpTts(
        source: HttpTtsSource,
        text: String,
        rateMultiplier: Float,
    ): Result<SharedHttpTtsAudio>

    suspend fun synthesizeHttpTts(
        source: HttpTtsSource,
        text: String,
        rateMultiplier: Float,
        speakerOverride: HttpTtsSpeaker?,
        emotionOverride: HttpTtsEmotion?,
    ): Result<SharedHttpTtsAudio> = synthesizeHttpTts(source, text, rateMultiplier)
}

private val DefaultZeroFlow: StateFlow<Int> = MutableStateFlow(0)
private val DefaultVoicePoolFlow: StateFlow<VoicePoolConfig> = MutableStateFlow(VoicePoolConfig())
private val DefaultCastsFlow: StateFlow<Map<String, BookCast>> = MutableStateFlow(emptyMap())

internal expect fun transcodeCoverToJpeg(rawBytes: ByteArray): ByteArray

expect fun createSharedBookGateway(
    directories: AppDirectories,
    aiSettings: AiSettingsStore,
    aiClient: LlmClient,
): SharedBookGateway
