package io.github.marckuku.listentime.core.book.engine

import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import io.github.marckuku.listentime.core.book.model.BookSource
import io.github.marckuku.listentime.core.book.model.SearchBook

/** Runtime capabilities of the active platform's Legado book-source engine. */
data class BookEngineCapabilities(
    val supportsRhinoJavaPackages: Boolean,
    val supportsXPath: Boolean,
    val supportsStandardJs: Boolean,
    val engineName: String,
)

/** Raised on platforms (such as iOS) when a book source explicitly invokes JVM-only Java classes (`Packages.*`, `cn.hutool.*`). */
class UnsupportedBookSourceException(
    val code: String,
    val detectedApis: List<String> = emptyList(),
    message: String = code,
) : Exception(message)

/**
 * Dual-track Legado book-source execution engine:
 * - Android & Desktop JVM (`jvmSharedMain`): full Legado compatibility via Rhino + Jsoup + JsoupXpath + JsonPath + Hutool.
 * - iOS (`iosMain`): pure-rule (CSS/Regex/JSONPath) + standard ECMAScript `<js>`/`@js:` subset via `Ksoup + QuickJS + GB18030`.
 */
interface BookRuleEngine {
    val capabilities: BookEngineCapabilities

    suspend fun searchBooks(source: BookSource, key: String, page: Int = 1): List<SearchBook>

    suspend fun exploreBooks(source: BookSource, exploreUrl: String, page: Int = 1): List<SearchBook>

    suspend fun getBookInfo(source: BookSource, book: Book): Book

    suspend fun getChapterList(source: BookSource, book: Book): List<BookChapter>

    suspend fun getContent(source: BookSource, book: Book, chapter: BookChapter, nextChapterUrl: String? = null): String
}

/** Static detector identifying JVM-only Java/Rhino APIs inside a Legado [BookSource]. */
object BookScriptCompat {
    private val JavaPackagePatterns = listOf(
        "Packages." to Regex("""\bPackages\.[A-Za-z_]\w*"""),
        "java." to Regex("""\bjava\.(?:lang|io|net|nio|util|security|text|math)\.[A-Za-z_]\w*"""),
        "javax." to Regex("""\bjavax\.[A-Za-z_]\w*"""),
        "android." to Regex("""\bandroid\.[A-Za-z_]\w*"""),
        "cn.hutool." to Regex("""\bcn\.hutool\.[A-Za-z_]\w*"""),
        "org.jsoup." to Regex("""\borg\.jsoup\.[A-Za-z_]\w*"""),
    )

    fun detectUnsupportedJavaFeatures(source: BookSource): List<String> {
        val scripts = buildList {
            source.jsLib?.let(::add)
            source.header?.let(::add)
            source.searchUrl?.let(::add)
            source.exploreUrl?.let(::add)
            source.ruleSearch?.let { r ->
                listOf(r.bookList, r.name, r.author, r.intro, r.kind, r.lastChapter, r.coverUrl, r.bookUrl, r.wordCount)
                    .filterNotNull().forEach(::add)
            }
            source.ruleExplore?.let { r ->
                listOf(r.bookList, r.name, r.author, r.intro, r.kind, r.lastChapter, r.coverUrl, r.bookUrl, r.wordCount)
                    .filterNotNull().forEach(::add)
            }
            source.ruleBookInfo?.let { r ->
                listOf(r.init, r.name, r.author, r.intro, r.kind, r.lastChapter, r.coverUrl, r.tocUrl, r.wordCount)
                    .filterNotNull().forEach(::add)
            }
            source.ruleToc?.let { r ->
                listOf(r.preUpdateJs, r.chapterList, r.chapterName, r.chapterUrl, r.nextTocUrl, r.updateTime)
                    .filterNotNull().forEach(::add)
            }
            source.ruleContent?.let { r ->
                listOf(r.content, r.nextContentUrl, r.replaceRegex, r.sourceRegex)
                    .filterNotNull().forEach(::add)
            }
        }
        val hits = LinkedHashSet<String>()
        for (rule in scripts) {
            if (!rule.contains("<js>", ignoreCase = true) && !rule.contains("@js:", ignoreCase = true) && !rule.contains("Packages.")) {
                continue
            }
            for ((label, regex) in JavaPackagePatterns) {
                if (regex.containsMatchIn(rule)) hits.add(label)
            }
        }
        return hits.toList()
    }
}

expect fun createBookRuleEngine(): BookRuleEngine

internal expect fun invokeSourceLoginSync(source: io.github.marckuku.listentime.core.book.model.BaseBookSource)
