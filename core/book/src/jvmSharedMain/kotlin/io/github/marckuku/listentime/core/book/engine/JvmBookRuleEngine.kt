package io.github.marckuku.listentime.core.book.engine

import io.github.marckuku.listentime.core.book.model.BaseBookSource
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import io.github.marckuku.listentime.core.book.model.BookSource
import io.github.marckuku.listentime.core.book.model.SearchBook

/** Blocking rate-limit helper for synchronous Rhino/OkHttp callbacks on Android and Desktop JVM. */
fun BookRateLimiter.acquireBlocking(source: BaseBookSource?) {
    val key = source?.getKey()?.takeIf { it.isNotBlank() } ?: return
    val rate = parseRate(source.concurrentRate) ?: return
    while (true) {
        val waitMs = tryAcquire(key, rate)
        if (waitMs <= 0L) return
        Thread.sleep(waitMs)
    }
}

/** Full-compatibility JVM Legado engine (Android & Desktop JVM) backed by Rhino + Jsoup + XPath + JsonPath + Hutool. */
class JvmBookRuleEngine : BookRuleEngine {
    override val capabilities: BookEngineCapabilities = BookEngineCapabilities(
        supportsRhinoJavaPackages = true,
        supportsXPath = true,
        supportsStandardJs = true,
        engineName = "legado-rhino-jvm",
    )

    override suspend fun searchBooks(source: BookSource, key: String, page: Int): List<SearchBook> =
        WebBook.searchBook(source, key, page)

    override suspend fun exploreBooks(source: BookSource, exploreUrl: String, page: Int): List<SearchBook> {
        val ruleData = io.github.marckuku.listentime.core.book.model.RuleData()
        val analyzeUrl = AnalyzeUrl(
            mUrl = exploreUrl,
            page = page,
            baseUrl = source.bookSourceUrl,
            source = source,
            ruleData = ruleData,
            coroutineContext = kotlin.coroutines.coroutineContext,
        )
        val res = analyzeUrl.getStrResponseAwait()
        val body = res.body ?: return emptyList()
        return WebBook.parseSearchList(source, ruleData, res.url, body, res.isRedirect)
    }

    override suspend fun getBookInfo(source: BookSource, book: Book): Book =
        WebBook.getBookInfo(source, book)

    override suspend fun getChapterList(source: BookSource, book: Book): List<BookChapter> =
        WebBook.getChapterList(source, book)

    override suspend fun getContent(source: BookSource, book: Book, chapter: BookChapter, nextChapterUrl: String?): String =
        WebBook.getChapterContent(source, book, chapter, nextChapterUrl)
}

actual fun createBookRuleEngine(): BookRuleEngine = JvmBookRuleEngine()

internal actual fun invokeSourceLoginSync(source: BaseBookSource) {
    HttpTtsLoginUiEngine.invokeLoginSync(source)
}
