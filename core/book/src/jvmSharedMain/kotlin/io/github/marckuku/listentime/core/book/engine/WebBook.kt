package io.github.marckuku.listentime.core.book.engine

import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import io.github.marckuku.listentime.core.book.model.BookSource
import io.github.marckuku.listentime.core.book.model.RuleData
import io.github.marckuku.listentime.core.book.model.SearchBook
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext

/**
 * High-level Legado WebBook pipeline: search -> book info -> chapter list -> chapter content.
 * Ported rule for rule from the reference implementation; see NOTICE.
 */
object WebBook {

    private const val MAX_TOC_PAGES = 40
    private const val MAX_CONTENT_PAGES = 20
    private val authorPrefixRegex = Regex("^\\s*(?:作者|著|文)\\s*[:：]?\\s*") // ui-text: data
    private val lineBreakRegex = Regex("\\r?\\n")

    suspend fun searchBook(
        source: BookSource,
        keyword: String,
        page: Int = 1,
        coverLookup: Boolean = false,
    ): List<SearchBook> {
        val searchUrl = source.searchUrl?.trim().orEmpty()
        if (searchUrl.isEmpty()) return emptyList()

        val ruleData = RuleData()
        val analyzeUrl = AnalyzeUrl(
            mUrl = searchUrl,
            key = keyword,
            coverLookup = coverLookup,
            page = page,
            baseUrl = source.bookSourceUrl,
            source = source,
            ruleData = ruleData,
            coroutineContext = coroutineContext,
        )
        var res = analyzeUrl.getStrResponseAwait()
        source.loginCheckJs?.takeIf { it.isNotBlank() }?.let { checkJs ->
            val checked = analyzeUrl.evalJS(checkJs, res)
            if (checked is StrResponse) res = checked
        }
        val body = res.body
        if (body.isNullOrBlank()) return emptyList()
        return parseSearchList(source, ruleData, res.url, body, res.isRedirect, coverLookup)
    }

    internal suspend fun parseSearchList(
        source: BookSource,
        ruleData: RuleData,
        responseUrl: String,
        body: String,
        isRedirect: Boolean,
        firstOnly: Boolean = false,
    ): List<SearchBook> {
        val analyzeRule = AnalyzeRule(ruleData, source)
            .setContent(body, responseUrl)
            .setRedirectUrl(responseUrl)
            .setCoroutineContext(coroutineContext)

        // Check if the search redirected directly to a book detail page.
        val bookUrlPattern = source.bookUrlPattern?.takeIf { it.isNotBlank() }
        val matchedBookPattern = bookUrlPattern != null && runCatching {
            Regex(bookUrlPattern).containsMatchIn(responseUrl)
        }.getOrDefault(false)

        val searchRule = source.ruleSearch
        val listRuleRaw = searchRule?.bookList?.trim().orEmpty()
        if (matchedBookPattern || (isRedirect && listRuleRaw.isEmpty())) {
            val single = parseSearchRedirectBook(source, responseUrl, body)
            return if (single != null) listOf(single) else emptyList()
        }
        if (searchRule == null || listRuleRaw.isEmpty()) return emptyList()

        val reverse = listRuleRaw.startsWith("-")
        val listRule = if (reverse) listRuleRaw.substring(1) else listRuleRaw
        val elements = analyzeRule.getElements(listRule)
        if (elements.isEmpty()) {
            // Some sites redirect on exact match without signaling priorResponse redirect.
            if (isRedirect) {
                parseSearchRedirectBook(source, responseUrl, body)?.let { return listOf(it) }
            }
            return emptyList()
        }

        val ruleName = searchRule.name
        val ruleAuthor = searchRule.author
        val ruleIntro = searchRule.intro
        val ruleKind = searchRule.kind
        val ruleLastChapter = searchRule.lastChapter
        val ruleWordCount = searchRule.wordCount
        val ruleBookUrl = searchRule.bookUrl
        val ruleCoverUrl = searchRule.coverUrl

        val items = ArrayList<SearchBook>(elements.size)
        val seenUrls = HashSet<String>()

        for (item in if (firstOnly && reverse) elements.asReversed() else elements) {
            coroutineContext.ensureActive()
            val itemRule = AnalyzeRule(RuleData(), source)
                .setContent(item, responseUrl)
                .setRedirectUrl(responseUrl)
                .setCoroutineContext(coroutineContext)

            val name = itemRule.getString(ruleName).trim()
            if (name.isEmpty()) continue
            val rawUrl = itemRule.getString(ruleBookUrl, isUrl = true).trim()
            val bookUrl = rawUrl.ifEmpty { responseUrl }
            if (!seenUrls.add(bookUrl)) continue

            val author = cleanAuthor(itemRule.getString(ruleAuthor))
            val intro = BookHtmlFormatter.formatPlain(itemRule.getString(ruleIntro)).ifBlank { null }
            val kind = itemRule.getStringList(ruleKind)?.map { it.trim() }?.filter { it.isNotEmpty() }
                ?.distinct()?.joinToString(",")?.ifBlank { null }
            val lastChapter = itemRule.getString(ruleLastChapter).trim().ifBlank { null }
            val wordCount = itemRule.getString(ruleWordCount).trim().ifBlank { null }
            val coverUrl = ruleCoverUrl?.takeIf { it.isNotBlank() }?.let {
                itemRule.getString(it, isUrl = true).trim().ifBlank { null }
            }

            items.add(
                SearchBook(
                    bookUrl = bookUrl,
                    origin = source.bookSourceUrl,
                    originName = source.bookSourceName,
                    name = name,
                    author = author,
                    kind = kind,
                    coverUrl = coverUrl,
                    intro = intro,
                    wordCount = wordCount,
                    latestChapterTitle = lastChapter,
                ),
            )
            if (firstOnly) break
        }
        return if (reverse) items.reversed() else items
    }

    private suspend fun parseSearchRedirectBook(
        source: BookSource,
        url: String,
        body: String,
    ): SearchBook? {
        val temp = Book(
            bookUrl = url,
            origin = source.bookSourceUrl,
            originName = source.bookSourceName,
            name = "",
        )
        val populated = parseBookInfo(source, temp, url, body)
        if (populated.name.isBlank()) return null
        return SearchBook(
            bookUrl = populated.bookUrl,
            origin = populated.origin,
            originName = populated.originName,
            name = populated.name,
            author = populated.author,
            kind = populated.kind,
            coverUrl = populated.coverUrl,
            intro = populated.intro,
            wordCount = populated.wordCount,
            latestChapterTitle = populated.latestChapterTitle,
            tocUrl = populated.tocUrl,
            variable = populated.variableJson,
        )
    }

    suspend fun getBookInfo(
        source: BookSource,
        book: Book,
    ): Book {
        val analyzeUrl = AnalyzeUrl(
            mUrl = book.bookUrl,
            baseUrl = source.bookSourceUrl,
            source = source,
            ruleData = book,
            coroutineContext = coroutineContext,
        )
        val res = analyzeUrl.getStrResponseAwait()
        val body = res.body ?: return book
        return parseBookInfo(source, book, res.url, body)
    }

    internal suspend fun parseBookInfo(
        source: BookSource,
        book: Book,
        responseUrl: String,
        body: String,
    ): Book {
        val updated = book.snapshot()
        val infoRule = source.ruleBookInfo ?: return updated
        val analyzeRule = AnalyzeRule(updated, source)
            .setContent(body, responseUrl)
            .setRedirectUrl(responseUrl)
            .setCoroutineContext(coroutineContext)

        infoRule.init?.takeIf { it.isNotBlank() }?.let { initRule ->
            analyzeRule.getElement(initRule)?.let { initRes ->
                analyzeRule.setContent(initRes, responseUrl)
            }
        }

        val parsedName = analyzeRule.getString(infoRule.name).trim()
        if (parsedName.isNotEmpty() && (updated.name.isBlank() || infoRule.canReName?.isNotBlank() == true)) {
            updated.name = parsedName
        }
        val parsedAuthor = cleanAuthor(analyzeRule.getString(infoRule.author))
        if (parsedAuthor.isNotEmpty()) updated.author = parsedAuthor

        val parsedIntro = BookHtmlFormatter.formatPlain(analyzeRule.getString(infoRule.intro))
        if (parsedIntro.isNotEmpty()) updated.intro = parsedIntro

        val parsedKind = analyzeRule.getStringList(infoRule.kind)
            ?.map { it.trim() }?.filter { it.isNotEmpty() }?.distinct()?.joinToString(",")
        if (!parsedKind.isNullOrBlank()) updated.kind = parsedKind

        val parsedWordCount = analyzeRule.getString(infoRule.wordCount).trim()
        if (parsedWordCount.isNotEmpty()) updated.wordCount = parsedWordCount

        val parsedLastChapter = analyzeRule.getString(infoRule.lastChapter).trim()
        if (parsedLastChapter.isNotEmpty()) updated.latestChapterTitle = parsedLastChapter

        infoRule.coverUrl?.takeIf { it.isNotBlank() }?.let { rule ->
            val cover = analyzeRule.getString(rule, isUrl = true).trim()
            if (cover.isNotEmpty()) updated.coverUrl = cover
        }

        val tocUrl = infoRule.tocUrl?.takeIf { it.isNotBlank() }?.let { rule ->
            analyzeRule.getString(rule, isUrl = true).trim()
        }.orEmpty()
        updated.tocUrl = tocUrl.ifEmpty { responseUrl }

        return updated
    }

    suspend fun getChapterList(
        source: BookSource,
        book: Book,
    ): List<BookChapter> {
        val tocRule = source.ruleToc ?: return emptyList()
        val initialTocUrl = book.tocUrl.ifBlank { book.bookUrl }
        val analyzeUrl = AnalyzeUrl(
            mUrl = initialTocUrl,
            baseUrl = book.bookUrl.ifBlank { source.bookSourceUrl },
            source = source,
            ruleData = book,
            coroutineContext = coroutineContext,
        )
        val res = analyzeUrl.getStrResponseAwait()
        val firstBody = res.body ?: return emptyList()
        return parseChapterList(source, book, res.url, firstBody)
    }

    internal suspend fun parseChapterList(
        source: BookSource,
        book: Book,
        firstResponseUrl: String,
        firstBody: String,
    ): List<BookChapter> {
        val tocRule = source.ruleToc ?: return emptyList()
        val rawListRule = tocRule.chapterList?.trim().orEmpty()
        if (rawListRule.isEmpty()) return emptyList()

        val reverse = rawListRule.startsWith("-")
        val listRule = if (reverse) rawListRule.substring(1) else rawListRule

        val chapters = ArrayList<BookChapter>()
        val seenChapterUrls = HashSet<String>()
        val visitedPages = HashSet<String>().apply { add(firstResponseUrl) }
        val ctx = coroutineContext

        fun parseSinglePage(pageUrl: String, body: String): List<String> {
            val analyzeRule = AnalyzeRule(book, source)
                .setContent(body, pageUrl)
                .setRedirectUrl(pageUrl)
                .setCoroutineContext(ctx)

            val elements = analyzeRule.getElements(listRule)
            for (elem in elements) {
                val itemRule = AnalyzeRule(book, source)
                    .setContent(elem, pageUrl)
                    .setRedirectUrl(pageUrl)
                    .setCoroutineContext(ctx)

                val title = itemRule.getString(tocRule.chapterName).trim()
                if (title.isEmpty()) continue
                val isVolume = tocRule.isVolume?.takeIf { it.isNotBlank() }?.let { rule ->
                    val v = itemRule.getString(rule).trim()
                    v.isNotEmpty() && !v.equals("false", true) && v != "0"
                } ?: false
                val url = tocRule.chapterUrl?.takeIf { it.isNotBlank() }?.let { rule ->
                    itemRule.getString(rule, isUrl = true).trim()
                }.orEmpty().ifEmpty {
                    if (isVolume) "volume://${chapters.size}" else pageUrl
                }
                if (!isVolume && !seenChapterUrls.add(url)) continue

                val isVip = tocRule.isVip?.takeIf { it.isNotBlank() }?.let { rule ->
                    val v = itemRule.getString(rule).trim()
                    v.isNotEmpty() && !v.equals("false", true) && v != "0"
                } ?: false

                chapters.add(
                    BookChapter(
                        url = url,
                        title = title,
                        index = chapters.size,
                        bookUrl = book.bookUrl,
                        baseUrl = pageUrl,
                        isVolume = isVolume,
                        isVip = isVip,
                    ),
                )
            }

            val nextRule = tocRule.nextTocUrl?.trim().orEmpty()
            if (nextRule.isEmpty()) return emptyList()
            return analyzeRule.getStringList(nextRule, isUrl = true)
                .orEmpty()
                .filter { it.isNotBlank() && it !in visitedPages }
        }

        var pendingNext = parseSinglePage(firstResponseUrl, firstBody)
        var pageCount = 1
        while (pendingNext.isNotEmpty() && pageCount < MAX_TOC_PAGES) {
            coroutineContext.ensureActive()
            val nextUrl = pendingNext.first()
            visitedPages.add(nextUrl)
            val nextRes = runCatching {
                AnalyzeUrl(
                    mUrl = nextUrl,
                    baseUrl = firstResponseUrl,
                    source = source,
                    ruleData = book,
                    coroutineContext = coroutineContext,
                ).getStrResponseAwait()
            }.getOrNull() ?: break
            val nextBody = nextRes.body ?: break
            pageCount++
            val discovered = parseSinglePage(nextRes.url, nextBody)
            pendingNext = if (pendingNext.size > 1) {
                pendingNext.drop(1).filter { it !in visitedPages }
            } else {
                discovered
            }
        }

        val ordered = if (reverse) chapters.reversed() else chapters
        return ordered.mapIndexed { idx, ch -> ch.copy(index = idx) }
    }

    suspend fun getChapterContent(
        source: BookSource,
        book: Book,
        chapter: BookChapter,
        nextChapterUrl: String? = null,
    ): String {
        if (chapter.isVolume) return chapter.title
        val analyzeUrl = AnalyzeUrl(
            mUrl = chapter.url,
            baseUrl = chapter.baseUrl.ifBlank { book.tocUrl.ifBlank { book.bookUrl } },
            source = source,
            ruleData = book,
            chapter = chapter,
            coroutineContext = coroutineContext,
        )
        val res = analyzeUrl.getStrResponseAwait()
        val body = res.body ?: throw IllegalStateException("Empty chapter response")
        return parseChapterContent(source, book, chapter, res.url, body, nextChapterUrl)
    }

    internal suspend fun parseChapterContent(
        source: BookSource,
        book: Book,
        chapter: BookChapter,
        firstResponseUrl: String,
        firstBody: String,
        nextChapterUrl: String? = null,
    ): String {
        val contentRule = source.ruleContent ?: return BookHtmlFormatter.format(firstBody)
        val visited = HashSet<String>().apply { add(firstResponseUrl) }
        val normalizedNextChapter = nextChapterUrl?.takeIf { it.isNotBlank() }?.let {
            BookNetworkUtils.getAbsoluteURL(firstResponseUrl, it)
        }

        val sb = StringBuilder()
        val ctx = coroutineContext

        fun extractOnePage(pageUrl: String, body: String, fetchNext: Boolean): List<String> {
            val analyzeRule = AnalyzeRule(book, source)
                .setContent(body, pageUrl)
                .setRedirectUrl(pageUrl)
                .setChapter(chapter)
                .setNextChapterUrl(normalizedNextChapter)
                .setCoroutineContext(ctx)

            val raw = analyzeRule.getString(contentRule.content, unescape = false)
            val formatted = BookHtmlFormatter.format(raw)
            if (formatted.isNotBlank()) {
                if (sb.isNotEmpty()) sb.append('\n')
                sb.append(formatted)
            }
            if (!fetchNext) return emptyList()
            val nextRule = contentRule.nextContentUrl?.trim().orEmpty()
            if (nextRule.isEmpty()) return emptyList()
            return analyzeRule.getStringList(nextRule, isUrl = true)
                .orEmpty()
                .filter { candidate ->
                    candidate.isNotBlank() &&
                        candidate !in visited &&
                        (normalizedNextChapter == null || candidate != normalizedNextChapter)
                }
        }

        var nextPages = extractOnePage(firstResponseUrl, firstBody, fetchNext = true)
        var pageCount = 1
        while (nextPages.isNotEmpty() && pageCount < MAX_CONTENT_PAGES) {
            currentCoroutineContext().ensureActive()
            val nextUrl = nextPages.first()
            visited.add(nextUrl)
            val nextRes = runCatching {
                AnalyzeUrl(
                    mUrl = nextUrl,
                    baseUrl = firstResponseUrl,
                    source = source,
                    ruleData = book,
                    chapter = chapter,
                    coroutineContext = coroutineContext,
                ).getStrResponseAwait()
            }.getOrNull() ?: break
            val nextBody = nextRes.body ?: break
            pageCount++
            val discovered = extractOnePage(nextRes.url, nextBody, fetchNext = nextPages.size == 1)
            nextPages = if (nextPages.size > 1) {
                nextPages.drop(1).filter { it !in visited && it != normalizedNextChapter }
            } else {
                discovered
            }
        }

        var contentStr = sb.toString()
        val replaceRule = contentRule.replaceRegex
        if (!replaceRule.isNullOrBlank() && contentStr.isNotBlank()) {
            val replaceAnalyzer = AnalyzeRule(book, source)
                .setContent(firstBody, firstResponseUrl)
                .setChapter(chapter)
                .setCoroutineContext(coroutineContext)
            val stripped = contentStr.split(lineBreakRegex).joinToString("\n") { it.trim { ch -> ch <= ' ' || ch == '\u3000' } }
            val replaced = replaceAnalyzer.getString(replaceRule, stripped)
            contentStr = replaced.split(lineBreakRegex)
                .map { it.trim { ch -> ch <= ' ' || ch == '\u3000' } }
                .filter { it.isNotEmpty() }
                .joinToString("\n") { "\u3000\u3000$it" }
        }
        return contentStr
    }

    private fun cleanAuthor(raw: String): String =
        raw.replace(authorPrefixRegex, "").trim()
}
