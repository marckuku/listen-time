package io.github.marckuku.listentime.core.book

import io.github.marckuku.listentime.core.book.engine.*
import io.github.marckuku.listentime.core.book.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import okhttp3.Request
import java.net.URLDecoder

enum class SourceKind { BOOK, RSS, AUTO }

data class SourceLink(val kind: SourceKind, val target: String) {
    companion object {
        fun parse(raw: String): SourceLink? {
            val path = raw.substringBefore('?').lowercase()
            if (path.substringBefore("://") !in setOf("legado", "yuedu")) return null
            val kind = when (path.substringAfter("://").trimEnd('/')) {
                "import/booksource", "booksource/importonline" -> SourceKind.BOOK
                "import/rsssource", "rsssource/importonline" -> SourceKind.RSS
                else -> return null
            }
            val query = raw.substringAfter('?', "")
            // Some catalogues put a complete unescaped URL (including its query) after src=.
            val plain = query.removePrefix("src=")
            if (query.startsWith("src=") && (plain.startsWith("https://", true) || plain.startsWith("http://", true))) {
                return SourceLink(kind, plain)
            }
            val src = query.substringBefore('#').split('&').firstOrNull { it.startsWith("src=") }?.drop(4) ?: return null
            val decoded = runCatching { URLDecoder.decode(src.replace("+", "%2B"), "UTF-8") }.getOrNull()
            return decoded?.trim()?.takeIf { it.isNotEmpty() }?.let { SourceLink(kind, it) }
        }
    }
}

data class SourcePreview(
    val books: List<BookSource> = emptyList(),
    val feeds: List<RssSource> = emptyList(),
    val skipped: Int = 0,
)

object SourceImport {
    // Import is data only. Never evaluate an incoming URL as a scripted source rule.
    private suspend fun download(url: String): String {
        val ua = if (url.endsWith("#requestWithoutUA")) "null" else DEFAULT_BOOK_USER_AGENT
        val request = Request.Builder().url(url).header("User-Agent", ua).build()
        return suspendCancellableCoroutine { continuation ->
            val call = BookHttpClient.defaultClient.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            continuation.resumeWith(runCatching {
                call.execute().use { response ->
                    check(response.isSuccessful)
                    BookNetworkUtils.decodeResponse(response, "UTF-8")
                }
            })
        }
    }

    suspend fun preview(link: SourceLink): SourcePreview = withContext(Dispatchers.IO) {
        val visited = hashSetOf<String>()
        val books = linkedMapOf<String, BookSource>()
        val feeds = linkedMapOf<String, RssSource>()
        var skipped = 0
        var kind = link.kind
        val pending = ArrayDeque<String>()
        suspend fun collect(target: String) {
            ensureActive()
            val remote = target.startsWith("https://", true) || target.startsWith("http://", true)
            if (remote && !visited.add(target)) return
            val text = (if (remote) download(target) else target).trim().removePrefix("\uFEFF").trim()
            if (link.kind == SourceKind.RSS && remote && text.startsWith("<")) {
                feeds[target] = RssReader.fromWebsite(target, text)
                return
            }
            val root = BookJson.parseToJsonElement(text)
            val urls = (root as? JsonObject)?.get("sourceUrls") as? JsonArray
            if (urls != null) {
                for (url in urls) {
                    val child = (url as? JsonPrimitive)?.content.orEmpty().trim()
                    if (child.startsWith("http://", true) || child.startsWith("https://", true)) {
                        pending.addLast(child)
                    } else skipped++
                }
                return
            }
            for (entry in if (root is JsonArray) root else listOf(root)) {
                ensureActive()
                if (kind == SourceKind.AUTO && entry is JsonObject) {
                    kind = when {
                        "bookSourceUrl" in entry -> SourceKind.BOOK
                        "sourceUrl" in entry -> SourceKind.RSS
                        else -> SourceKind.AUTO
                    }
                }
                if (kind == SourceKind.BOOK) {
                    val book = runCatching { BookJson.decodeFromJsonElement<BookSource>(entry) }.getOrNull()
                    if (book == null || !book.isTextSource() || book.bookSourceUrl.isBlank() || book.bookSourceName.isBlank()) {
                        skipped++
                    } else if (books.put(book.bookSourceUrl, book) != null) skipped++
                } else {
                    val feed = runCatching { BookJson.decodeFromJsonElement<RssSource>(entry) }.getOrNull()
                    if (feed == null || feed.sourceName.isBlank() || feed.sourceUrl.isBlank()) {
                        skipped++
                    } else if (feeds.put(feed.sourceUrl, feed) != null) skipped++
                }
            }
        }
        collect(link.target.trim())
        while (pending.isNotEmpty()) {
            try { collect(pending.removeFirst()) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { skipped++ }
        }
        SourcePreview(books.values.toList(), feeds.values.toList(), skipped)
    }
}
