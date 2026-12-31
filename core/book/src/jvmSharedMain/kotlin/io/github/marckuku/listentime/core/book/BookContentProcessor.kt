package io.github.marckuku.listentime.core.book

import com.script.buildScriptBindings
import com.script.rhino.RhinoScriptEngine
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import io.github.marckuku.listentime.core.book.store.Purification
import io.github.marckuku.listentime.core.book.store.ReplaceRule
import io.github.marckuku.listentime.core.book.store.ReplaceRuleStore
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.Executors
import java.util.regex.Matcher
import java.util.regex.Pattern
import kotlin.coroutines.CoroutineContext

/** Offsets are UTF-16 indices in unindented paragraphs separated by one LF, like TTS. */
class ProcessedChapter internal constructor(
    val index: Int,
    val title: String,
    val text: String,
    val original: String,
    val hits: Map<Long, Int>,
    val failed: Set<Long>,
    private val origins: IntArray?,
) {
    fun originalOffset(display: Int): Int {
        val i = display.coerceIn(0, text.length)
        return origins?.get(i) ?: i
    }

    fun displayOffset(originalOffset: Int): Int {
        if (originalOffset <= 0) return 0
        val map = origins ?: return originalOffset.coerceAtMost(text.length)
        var lo = 0
        var hi = text.length
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (map[mid] < originalOffset) lo = mid + 1 else hi = mid
        }
        return lo
    }
}

private data class Edit(val start: Int, val end: Int, val length: Int)
private data class Change(val text: String, val edits: List<Edit>)

/** Compose each operation with the previous mapping so chained rules remain reversible. */
private class Projection(var text: String) {
    var origins: IntArray? = null

    fun apply(change: Change) {
        val before = origins
        val after = IntArray(change.text.length + 1)
        var old = 0
        var new = 0
        fun copyUntil(end: Int) {
            while (old < end) {
                after[new++] = before?.get(old) ?: old
                old++
            }
        }
        for (edit in change.edits) {
            copyUntil(edit.start)
            repeat(edit.length) { i ->
                val source = edit.start + (i.toLong() * (edit.end - edit.start) / edit.length).toInt()
                after[new++] = before?.get(source) ?: source
            }
            old = edit.end
        }
        copyUntil(text.length + 1)
        text = change.text
        origins = after
    }
}

private class RuleTimeout : Exception()

// A matcher may ignore thread interrupts on Android. Keep its worker pool bounded and
// release the caller on timeout even when the platform matcher hasn't returned yet.
private val workers = Executors.newFixedThreadPool(3) { r -> Thread(r, "BookReplace").apply { isDaemon = true } }
private val slots = Semaphore(3)
private val patterns = object : LinkedHashMap<String, Pattern>(64, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pattern>?) = size > 256
}

private fun replace(
    text: String, rule: ReplaceRule, book: Book?, chapter: BookChapter?, context: CoroutineContext,
): Change? {
    val pattern = if (rule.isRegex) rule.pattern else Pattern.quote(rule.pattern)
    val matcher = synchronized(patterns) {
        patterns.getOrPut(pattern) { Pattern.compile(pattern, Pattern.MULTILINE) }
    }.matcher(text)
    if (!matcher.find()) return null
    val js = if (rule.isRegex && rule.replacement.startsWith("@js:"))
        RhinoScriptEngine.compile(rule.replacement.drop(4)) else null
    val output = StringBuffer()
    val edits = mutableListOf<Edit>()
    var last = 0
    do {
        context.ensureActive()
        val replacement = when {
            js != null -> {
                val bindings = buildScriptBindings {
                    it["result"] = matcher.group()
                    it["book"] = book
                    it["chapter"] = chapter
                }
                Matcher.quoteReplacement(js.eval(RhinoScriptEngine.getRuntimeScope(bindings), context).toString())
            }
            rule.isRegex -> rule.replacement
            else -> Matcher.quoteReplacement(rule.replacement)
        }
        val start = output.length + matcher.start() - last
        matcher.appendReplacement(output, replacement)
        require(output.length <= maxOf(1_048_576L, text.length * 8L)) // bound accidental expansion
        val count = output.length - start
        if (count != matcher.end() - matcher.start() || !text.regionMatches(matcher.start(), output.substring(start), 0, count)) {
            edits += Edit(matcher.start(), matcher.end(), count)
        }
        last = matcher.end()
    } while (matcher.find())
    if (edits.isEmpty()) return null
    return Change(matcher.appendTail(output).toString(), edits)
}

private suspend fun runRule(
    input: String, rule: ReplaceRule, book: Book?, chapter: BookChapter?,
): Change? {
    if (!rule.isRegex) {
        if (!input.contains(rule.pattern)) return null
        return replace(input, rule, book, chapter, currentCoroutineContext())
    }
    val timeout = rule.timeoutMillisecond.takeIf { it > 0 } ?: 3000L
    return slots.withPermit {
        val result = withTimeoutOrNull(timeout) {
            suspendCancellableCoroutine<Result<Change?>> { continuation ->
                val task = workers.submit {
                    val result = runCatching { replace(input, rule, book, chapter, continuation.context) }
                    continuation.resumeWith(Result.success(result))
                }
                continuation.invokeOnCancellation { task.cancel(true) }
            }
        } ?: throw RuleTimeout()
        result.getOrThrow()
    }
}

class BookContentProcessor(private val store: ReplaceRuleStore) {
    private data class Key(val bookUrl: String, val chapter: BookChapter, val raw: String, val config: Purification)
    private val cache = object : LinkedHashMap<Key, ProcessedChapter>(12, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Key, ProcessedChapter>?) = size > 8
    }
    private val lock = kotlinx.coroutines.sync.Mutex()

    fun peek(book: Book, chapter: BookChapter, raw: String, config: Purification): ProcessedChapter? =
        synchronized(cache) { cache[Key(book.bookUrl, chapter, raw, config)] }

    suspend fun process(
        book: Book, chapter: BookChapter, raw: String,
        config: Purification = store.state.value, preview: Boolean = false,
    ): ProcessedChapter = withContext(Dispatchers.Default) {
        if (preview) return@withContext compute(book, chapter, raw, config, true)
        val key = Key(book.bookUrl, chapter, raw, config)
        lock.lock()
        try {
            peek(book, chapter, raw, config) ?: compute(book, chapter, raw, config, false).also {
                synchronized(cache) { cache[key] = it }
            }
        } finally {
            lock.unlock()
        }
    }

    suspend fun titles(book: Book, chapters: List<BookChapter>, config: Purification): List<BookChapter> =
        withContext(Dispatchers.Default) {
            if (!config.active(book)) return@withContext chapters
            val rules = config.rules.filter { it.scopeTitle && it.applies(book) }
            if (rules.isEmpty()) return@withContext chapters
            val pass = Pass(false)
            chapters.map { ch ->
                ensureActive()
                val title = pass.title(ch.title, rules)
                if (title == ch.title) ch else ch.copy(title = title)
            }
        }

    private inner class Pass(val preview: Boolean) {
        val failed = mutableSetOf<Long>()
        val hits = mutableMapOf<Long, Int>()

        suspend fun apply(input: String, rule: ReplaceRule, book: Book? = null, chapter: BookChapter? = null): Change? {
            if (rule.id in failed || rule.pattern.isEmpty()) return null
            return try {
                val change = runRule(input, rule, book, chapter) ?: return null
                if (change.text.isBlank() || change.text == input) return null
                hits[rule.id] = hits.getOrDefault(rule.id, 0) + change.edits.size
                change
            } catch (e: CancellationException) {
                throw e
            } catch (e: RuleTimeout) {
                failed += rule.id
                if (!preview) withContext(Dispatchers.IO) {
                    store.update { config ->
                        config.copy(rules = config.rules.map { if (it.id == rule.id) it.copy(isEnabled = false) else it })
                    }
                }
                null
            } catch (_: Exception) {
                failed += rule.id
                null
            }
        }

        suspend fun title(original: String, rules: List<ReplaceRule>): String {
            var title = original
            for (rule in rules) if (rule.scopeTitle) title = apply(title, rule)?.text ?: title
            return title
        }
    }

    private suspend fun compute(
        book: Book, chapter: BookChapter, raw: String, config: Purification, preview: Boolean,
    ): ProcessedChapter {
        val original = raw.lineSequence()
            .map { line ->
                line.trim { ch ->
                    ch <= ' ' || ch.isWhitespace() ||
                        ch == '\u200B' || ch == '\u200C' || ch == '\u200D' || ch == '\uFEFF'
                }
            }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
        val enabled = config.active(book)
        val rules = if (enabled) config.rules.filter { it.applies(book) } else emptyList()
        val pass = Pass(preview)
        val title = pass.title(chapter.title, rules)
        val body = Projection(original)
        if (enabled && config.removeDuplicateTitle) {
            for (candidate in listOf(chapter.title, title).distinct().filter { it.isNotBlank() }) {
                val prefix = candidate.trim().split(Regex("\\s+")).joinToString("\\s*") { Regex.escape(it) }
                val name = if (book.name.isBlank()) "" else "(?:${Regex.escape(book.name)}[\\s\\u3000\\p{P}]*)?"
                val match = Regex("^[\\s\\u3000\\p{P}]*$name$prefix(?:[\\s\\u3000]+|$)").find(original) ?: continue
                val end = match.range.last + 1
                if (end < original.length) body.apply(Change(original.substring(end), listOf(Edit(0, end, 0))))
                break
            }
        }
        for (rule in rules) {
            currentCoroutineContext().ensureActive()
            if (rule.scopeContent) pass.apply(body.text, rule, book, chapter)?.let(body::apply)
        }
        // Removing an ad can leave empty lines. Include that final cleanup in the offset map.
        if (body.origins != null) {
            val clean = body.text.replace("\r", "\n")
            body.text = clean
            val gaps = Regex("(?m)^[\\p{Zs}\\t]+|[\\p{Zs}\\t]+$|\\n(?=\\n)|\\A\\n|\\n\\z")
            repeat(2) {
                val edits = gaps.findAll(body.text).map { Edit(it.range.first, it.range.last + 1, 0) }.toList()
                if (edits.isNotEmpty()) body.apply(Change(gaps.replace(body.text, ""), edits))
            }
        }
        return ProcessedChapter(chapter.index, title, body.text, original, pass.hits, pass.failed, body.origins)
    }
}
