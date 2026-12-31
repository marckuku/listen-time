package io.github.marckuku.listentime.core.book.engine

import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.binding.asyncFunction
import com.dokar.quickjs.binding.function
import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Element
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import io.github.marckuku.listentime.core.book.model.BookSource
import io.github.marckuku.listentime.core.book.model.SearchBook
import io.github.marckuku.listentime.core.platform.HttpRequestSpec
import io.github.marckuku.listentime.core.platform.PlatformHttpClient
import io.github.marckuku.listentime.core.platform.createPlatformHttpClient
import io.github.marckuku.listentime.core.platform.decodeBase64Standard
import io.github.marckuku.listentime.core.platform.decodeCharset
import io.github.marckuku.listentime.core.platform.encodeBase64Standard
import io.github.marckuku.listentime.core.platform.md5Hex
import io.github.marckuku.listentime.core.platform.resolveRelativeUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

/**
 * iOS native Legado dual-track book-source engine powered by `Ksoup` + `QuickJS` + `GB18030`.
 *
 * Supports:
 * - Pure CSS / Legado DOM selectors (`@css:`, `tag.`, `class.`, `id.`, `text`, `ownText`, `html`, `href`, `src`, `@attr`, `||`, `&&`)
 * - Regex extraction & replacement (`##pattern##replacement`)
 * - Pure Kotlin JSONPath (`$.data.list[*]`, `$.name`, `$..chapter`)
 * - Standard ECMAScript `<js>...</js>` and `@js:` rules via `quickjs-kt` with Legado `java.*` helper bridge
 * - Automatic GB18030 / GBK / UTF-8 response decoding
 * - Pre-flight detection rejecting JVM-only `Packages.*` / `cn.hutool.*` sources with [UnsupportedBookSourceException].
 */
class IosBookRuleEngine(
    private val http: PlatformHttpClient = createPlatformHttpClient(),
) : BookRuleEngine {

    override val capabilities: BookEngineCapabilities = BookEngineCapabilities(
        supportsRhinoJavaPackages = false,
        supportsXPath = false,
        supportsStandardJs = true,
        engineName = "legado-ksoup-quickjs-ios",
    )

    override suspend fun searchBooks(source: BookSource, key: String, page: Int): List<SearchBook> {
        ensureSupported(source)
        val searchUrl = source.searchUrl?.takeIf { it.isNotBlank() } ?: return emptyList()
        val rule = source.ruleSearch ?: return emptyList()
        val (body, finalUrl) = fetchRuleUrl(source, searchUrl, key = key, page = page)
        val items = extractElements(body, rule.bookList.orEmpty(), finalUrl, source, key, page)
        return items.mapNotNull { item ->
            val name = extractString(item, rule.name, finalUrl, source, key, page).trim()
            val bookUrl = resolveUrl(finalUrl, extractString(item, rule.bookUrl, finalUrl, source, key, page))
            if (name.isBlank() || bookUrl.isBlank()) return@mapNotNull null
            SearchBook(
                bookUrl = bookUrl,
                origin = source.bookSourceUrl,
                originName = source.bookSourceName,
                name = name,
                author = extractString(item, rule.author, finalUrl, source, key, page).trim(),
                kind = extractString(item, rule.kind, finalUrl, source, key, page).trim().ifEmpty { null },
                coverUrl = resolveUrl(finalUrl, extractString(item, rule.coverUrl, finalUrl, source, key, page)).ifEmpty { null },
                intro = extractString(item, rule.intro, finalUrl, source, key, page).trim().ifEmpty { null },
                wordCount = extractString(item, rule.wordCount, finalUrl, source, key, page).trim().ifEmpty { null },
                latestChapterTitle = extractString(item, rule.lastChapter, finalUrl, source, key, page).trim().ifEmpty { null },
            )
        }
    }

    override suspend fun exploreBooks(source: BookSource, exploreUrl: String, page: Int): List<SearchBook> {
        ensureSupported(source)
        val exploreRule = source.ruleExplore
        val searchRule = source.ruleSearch
        if (exploreRule == null && searchRule == null) return emptyList()
        val (body, finalUrl) = fetchRuleUrl(source, exploreUrl, key = "", page = page)
        val listRule = exploreRule?.bookList ?: searchRule?.bookList.orEmpty()
        val nameRule = exploreRule?.name ?: searchRule?.name
        val bookUrlRule = exploreRule?.bookUrl ?: searchRule?.bookUrl
        val authorRule = exploreRule?.author ?: searchRule?.author
        val kindRule = exploreRule?.kind ?: searchRule?.kind
        val coverRule = exploreRule?.coverUrl ?: searchRule?.coverUrl
        val introRule = exploreRule?.intro ?: searchRule?.intro
        val wordCountRule = exploreRule?.wordCount ?: searchRule?.wordCount
        val lastChapterRule = exploreRule?.lastChapter ?: searchRule?.lastChapter
        val items = extractElements(body, listRule, finalUrl, source, "", page)
        return items.mapNotNull { item ->
            val name = extractString(item, nameRule, finalUrl, source, "", page).trim()
            val bookUrl = resolveUrl(finalUrl, extractString(item, bookUrlRule, finalUrl, source, "", page))
            if (name.isBlank() || bookUrl.isBlank()) return@mapNotNull null
            SearchBook(
                bookUrl = bookUrl,
                origin = source.bookSourceUrl,
                originName = source.bookSourceName,
                name = name,
                author = extractString(item, authorRule, finalUrl, source, "", page).trim(),
                kind = extractString(item, kindRule, finalUrl, source, "", page).trim().ifEmpty { null },
                coverUrl = resolveUrl(finalUrl, extractString(item, coverRule, finalUrl, source, "", page)).ifEmpty { null },
                intro = extractString(item, introRule, finalUrl, source, "", page).trim().ifEmpty { null },
                wordCount = extractString(item, wordCountRule, finalUrl, source, "", page).trim().ifEmpty { null },
                latestChapterTitle = extractString(item, lastChapterRule, finalUrl, source, "", page).trim().ifEmpty { null },
            )
        }
    }

    override suspend fun getBookInfo(source: BookSource, book: Book): Book {
        ensureSupported(source)
        val rule = source.ruleBookInfo ?: return book
        val (body, finalUrl) = fetchRuleUrl(source, book.bookUrl, key = book.name, page = 1)
        val name = extractString(body, rule.name, finalUrl, source).trim().ifEmpty { book.name }
        val author = extractString(body, rule.author, finalUrl, source).trim().ifEmpty { book.author }
        val intro = extractString(body, rule.intro, finalUrl, source).trim().ifEmpty { book.intro.orEmpty() }
        val kind = extractString(body, rule.kind, finalUrl, source).trim().ifEmpty { book.kind.orEmpty() }
        val cover = resolveUrl(finalUrl, extractString(body, rule.coverUrl, finalUrl, source)).ifEmpty { book.coverUrl.orEmpty() }
        val lastChapter = extractString(body, rule.lastChapter, finalUrl, source).trim().ifEmpty { book.latestChapterTitle.orEmpty() }
        val tocUrl = resolveUrl(finalUrl, extractString(body, rule.tocUrl, finalUrl, source)).ifEmpty { book.tocUrl.ifEmpty { finalUrl } }
        return book.copy(
            name = name,
            author = author,
            intro = intro.ifEmpty { null },
            kind = kind.ifEmpty { null },
            coverUrl = cover.ifEmpty { null },
            latestChapterTitle = lastChapter.ifEmpty { null },
            tocUrl = tocUrl,
        )
    }

    override suspend fun getChapterList(source: BookSource, book: Book): List<BookChapter> {
        ensureSupported(source)
        val rule = source.ruleToc ?: return emptyList()
        val tocStartUrl = book.tocUrl.ifBlank { book.bookUrl }
        val (body, finalUrl) = fetchRuleUrl(source, tocStartUrl, key = book.name, page = 1)
        val rawListRule = rule.chapterList.orEmpty().trim()
        val reverse = rawListRule.startsWith("-")
        val cleanListRule = if (reverse || rawListRule.startsWith("+")) rawListRule.substring(1) else rawListRule
        val items = extractElements(body, cleanListRule, finalUrl, source)
        val chapters = items.mapIndexedNotNull { idx, item ->
            val title = extractString(item, rule.chapterName, finalUrl, source).trim()
            val url = resolveUrl(finalUrl, extractString(item, rule.chapterUrl, finalUrl, source))
            if (title.isBlank() || url.isBlank()) return@mapIndexedNotNull null
            BookChapter(
                url = url,
                title = title,
                bookUrl = book.bookUrl,
                index = idx,
            )
        }
        val ordered = if (reverse) chapters.reversed() else chapters
        return ordered.mapIndexed { idx, ch -> ch.copy(index = idx) }
    }

    override suspend fun getContent(source: BookSource, book: Book, chapter: BookChapter, nextChapterUrl: String?): String {
        ensureSupported(source)
        val rule = source.ruleContent ?: return ""
        val (body, finalUrl) = fetchRuleUrl(source, chapter.url, key = chapter.title, page = 1)
        var text = extractString(body, rule.content, finalUrl, source)
        val replaceRule = rule.replaceRegex?.trim().orEmpty()
        if (replaceRule.isNotEmpty()) {
            text = applyReplaceRegex(text, replaceRule)
        }
        return formatHtmlText(text)
    }

    private fun ensureSupported(source: BookSource) {
        val unsupported = BookScriptCompat.detectUnsupportedJavaFeatures(source)
        if (unsupported.isNotEmpty()) {
            throw UnsupportedBookSourceException(
                code = "ios_java_source_unsupported",
                detectedApis = unsupported,
                message = "Book source '${source.bookSourceName}' uses JVM-only APIs: ${unsupported.joinToString(", ")}",
            )
        }
    }

    private suspend fun fetchRuleUrl(
        source: BookSource,
        rawRuleUrl: String,
        key: String,
        page: Int,
    ): Pair<String, String> {
        BookRateLimiter.acquire(source)
        var expanded = rawRuleUrl.trim()
        if (expanded.contains("{{") && expanded.contains("}}")) {
            expanded = expandTemplates(expanded, source, key, page)
        }
        expanded = expanded.replace("{{key}}", encodeUriComponent(key))
            .replace("{{page}}", page.toString())

        val commaIndex = expanded.indexOf(",{")
        val urlPart = if (commaIndex > 0) expanded.substring(0, commaIndex).trim() else expanded
        val optionsJson = if (commaIndex > 0) expanded.substring(commaIndex + 1).trim() else null
        val options = optionsJson?.let { runCatching { Json.parseToJsonElement(it).jsonObject }.getOrNull() }

        val method = (options?.get("method") as? JsonPrimitive)?.contentOrNull?.uppercase() ?: "GET"
        val charset = (options?.get("charset") as? JsonPrimitive)?.contentOrNull
        val bodyStr = (options?.get("body") as? JsonPrimitive)?.contentOrNull
            ?.replace("{{key}}", encodeUriComponent(key))
            ?.replace("{{page}}", page.toString())
        val resolvedUrl = resolveUrl(source.bookSourceUrl, urlPart)

        val headers = mutableListOf<Pair<String, String>>()
        headers += "User-Agent" to DefaultUserAgent
        parseHeaderMap(source.header).forEach { (k, v) -> headers += k to v }
        val optHeaders = options?.get("headers") as? JsonObject
        optHeaders?.forEach { (k, v) ->
            (v as? JsonPrimitive)?.contentOrNull?.let { headers += k to it }
        }

        val response = http.execute(
            HttpRequestSpec(
                method = method,
                url = resolvedUrl,
                headers = headers,
                body = bodyStr?.encodeToByteArray(),
                contentType = if (method == "POST") "application/x-www-form-urlencoded; charset=${charset ?: "UTF-8"}" else null,
                connectTimeoutMs = 15_000L,
                readTimeoutMs = 25_000L,
                callTimeoutMs = 30_000L,
                followRedirects = true,
            ),
            maxBytes = MaxPageBytes,
        )
        val rawBytes = response.body ?: ByteArray(0)
        val detectedCharset = charset ?: extractCharsetFromHeader(response.header("Content-Type")) ?: sniffHtmlCharset(rawBytes)
        return decodeCharset(rawBytes, detectedCharset) to response.url
    }

    private suspend fun extractElements(
        content: Any,
        rule: String,
        baseUrl: String,
        source: BookSource,
        key: String = "",
        page: Int = 1,
    ): List<Any> {
        val trimmed = rule.trim()
        if (trimmed.isEmpty()) return emptyList()
        if (trimmed.contains("||")) {
            for (alt in trimmed.split("||")) {
                val found = extractElements(content, alt, baseUrl, source, key, page)
                if (found.isNotEmpty()) return found
            }
            return emptyList()
        }
        val (selectorPart, jsParts) = splitJsRules(trimmed)
        var current: Any = content
        val list: List<Any> = when {
            selectorPart.isEmpty() -> listOf(content)
            selectorPart.startsWith("$.") || selectorPart.startsWith("$[") -> {
                val json = toJsonElement(current) ?: return emptyList()
                evalJsonPath(json, selectorPart)
            }
            else -> {
                val root = toKsoupElement(current, baseUrl) ?: return emptyList()
                selectKsoupElements(root, selectorPart)
            }
        }
        if (jsParts.isEmpty()) return list
        val transformed = evalJsChain(list.joinToString("\n") { elementToString(it) }, jsParts, baseUrl, source, key, page)
        return if (transformed.isBlank()) emptyList() else listOf(transformed)
    }

    private suspend fun extractString(
        content: Any,
        rule: String?,
        baseUrl: String,
        source: BookSource,
        key: String = "",
        page: Int = 1,
    ): String {
        val trimmed = rule?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        if (trimmed.contains("||")) {
            for (alt in trimmed.split("||")) {
                val found = extractString(content, alt, baseUrl, source, key, page)
                if (found.isNotBlank()) return found
            }
            return ""
        }
        if (trimmed.contains("&&")) {
            return trimmed.split("&&")
                .map { extractString(content, it, baseUrl, source, key, page) }
                .filter { it.isNotBlank() }
                .joinToString("\n")
        }
        val (rawSelector, jsParts) = splitJsRules(trimmed)
        val (selectorPart, regexReplace) = splitRegexSuffix(rawSelector)
        var result = when {
            selectorPart.isEmpty() -> elementToString(content)
            selectorPart.startsWith("$.") || selectorPart.startsWith("$[") -> {
                val json = toJsonElement(content)
                if (json == null) "" else evalJsonPath(json, selectorPart).joinToString("\n") { jsonToString(it) }
            }
            else -> {
                val root = toKsoupElement(content, baseUrl)
                if (root == null) "" else extractKsoupString(root, selectorPart)
            }
        }
        if (regexReplace != null) {
            result = applyReplaceRegex(result, regexReplace)
        }
        if (jsParts.isNotEmpty()) {
            result = evalJsChain(result, jsParts, baseUrl, source, key, page)
        }
        return result
    }

    private fun toKsoupElement(content: Any, baseUrl: String): Element? = when (content) {
        is Element -> content
        is String -> Ksoup.parse(content, baseUrl)
        else -> Ksoup.parse(content.toString(), baseUrl)
    }

    private fun selectKsoupElements(root: Element, rule: String): List<Element> {
        val clean = rule.removePrefix("@css:").trim()
        val steps = clean.split("@").map { it.trim() }.filter { it.isNotEmpty() }
        var current = listOf(root)
        for (step in steps) {
            val next = ArrayList<Element>()
            for (el in current) {
                next.addAll(selectSingleStep(el, step))
            }
            current = next
            if (current.isEmpty()) break
        }
        return current
    }

    private fun selectSingleStep(el: Element, step: String): List<Element> {
        val (baseStep, indexSpec) = splitIndexSpec(step)
        val css = legadoStepToCss(baseStep)
        val matched = runCatching { el.select(css) }.getOrDefault(emptyList())
        if (indexSpec == null) return matched
        return applyIndexFilter(matched, indexSpec)
    }

    private fun extractKsoupString(root: Element, rule: String): String {
        val clean = rule.removePrefix("@css:").trim()
        val steps = clean.split("@").map { it.trim() }.filter { it.isNotEmpty() }
        if (steps.isEmpty()) return root.text()
        val last = steps.last()
        val isAttrOrText = last in setOf("text", "textNodes", "ownText", "html", "all", "href", "src", "data-src", "content", "title", "alt")
        val elementSteps = if (isAttrOrText) steps.dropLast(1) else steps
        var nodes = listOf(root)
        for (step in elementSteps) {
            val next = ArrayList<Element>()
            for (el in nodes) next.addAll(selectSingleStep(el, step))
            nodes = next
            if (nodes.isEmpty()) return ""
        }
        if (!isAttrOrText) {
            return nodes.joinToString("\n") { it.text() }
        }
        return nodes.mapNotNull { el ->
            when (last) {
                "text" -> el.text()
                "ownText" -> el.ownText()
                "textNodes" -> el.textNodes().joinToString("\n") { it.text().trim() }.trim()
                "html" -> el.html()
                "all" -> el.outerHtml()
                "href", "src" -> el.absUrl(last).ifEmpty { el.attr(last) }
                else -> el.attr(last)
            }.takeIf { it.isNotEmpty() }
        }.joinToString("\n")
    }

    private fun legadoStepToCss(step: String): String {
        val parts = step.split(".")
        return when (parts.firstOrNull()) {
            "class" -> parts.getOrNull(1)?.split(Regex("\\s+"))?.filter { it.isNotEmpty() }?.joinToString("") { ".$it" } ?: step
            "id" -> parts.getOrNull(1)?.let { "#$it" } ?: step
            "tag" -> parts.getOrNull(1) ?: step
            "children" -> ":scope > *"
            else -> step
        }
    }

    private fun splitIndexSpec(step: String): Pair<String, String?> {
        val excl = step.indexOf('!')
        if (excl > 0) return step.substring(0, excl) to step.substring(excl)
        val parts = step.split(".")
        if (parts.size >= 3 && (parts[0] == "class" || parts[0] == "tag" || parts[0] == "id")) {
            val idx = parts[2].toIntOrNull()
            if (idx != null) return "${parts[0]}.${parts[1]}" to idx.toString()
        }
        if (parts.size == 2 && parts[1].toIntOrNull() != null && parts[0] !in setOf("class", "tag", "id")) {
            return parts[0] to parts[1]
        }
        return step to null
    }

    private fun applyIndexFilter(items: List<Element>, spec: String): List<Element> {
        if (items.isEmpty()) return emptyList()
        if (spec.startsWith("!")) {
            val excluded = spec.removePrefix("!").split(":").mapNotNull { it.trim().toIntOrNull() }
                .map { if (it < 0) items.size + it else it }.toSet()
            return items.filterIndexed { i, _ -> i !in excluded }
        }
        val idx = spec.toIntOrNull() ?: return items
        val resolved = if (idx < 0) items.size + idx else idx
        return items.getOrNull(resolved)?.let(::listOf) ?: emptyList()
    }

    private fun toJsonElement(content: Any): JsonElement? = when (content) {
        is JsonElement -> content
        is String -> runCatching { Json.parseToJsonElement(content) }.getOrNull()
        else -> runCatching { Json.parseToJsonElement(content.toString()) }.getOrNull()
    }

    private fun evalJsonPath(root: JsonElement, path: String): List<JsonElement> {
        val clean = path.trim().removePrefix("$").removePrefix(".")
        if (clean.isEmpty()) return listOf(root)
        var current = listOf(root)
        val segments = clean.split('.')
        for (rawSeg in segments) {
            if (rawSeg.isEmpty()) continue
            val next = ArrayList<JsonElement>()
            val bracketIdx = rawSeg.indexOf('[')
            val field = if (bracketIdx >= 0) rawSeg.substring(0, bracketIdx) else rawSeg
            val bracket = if (bracketIdx >= 0) rawSeg.substring(bracketIdx + 1, rawSeg.lastIndexOf(']').coerceAtLeast(bracketIdx + 1)) else null
            for (node in current) {
                val stepped = if (field.isEmpty()) node else (node as? JsonObject)?.get(field)
                if (stepped == null || stepped is JsonNull) continue
                when {
                    bracket == null -> next.add(stepped)
                    bracket == "*" && stepped is JsonArray -> next.addAll(stepped)
                    bracket.toIntOrNull() != null && stepped is JsonArray -> {
                        val idx = bracket.toInt()
                        val resolved = if (idx < 0) stepped.size + idx else idx
                        stepped.getOrNull(resolved)?.let(next::add)
                    }
                    else -> next.add(stepped)
                }
            }
            current = next
            if (current.isEmpty()) break
        }
        return current
    }

    private fun jsonToString(element: JsonElement): String = when (element) {
        is JsonPrimitive -> element.contentOrNull.orEmpty()
        is JsonNull -> ""
        else -> element.toString()
    }

    private fun elementToString(content: Any): String = when (content) {
        is String -> content
        is Element -> content.outerHtml()
        is JsonElement -> jsonToString(content)
        else -> content.toString()
    }

    private fun splitJsRules(rule: String): Pair<String, List<String>> {
        val scripts = ArrayList<String>()
        var remaining = rule
        val tagRegex = Regex("""<js>([\s\S]*?)</js>""", RegexOption.IGNORE_CASE)
        remaining = tagRegex.replace(remaining) { m ->
            scripts.add(m.groupValues[1])
            ""
        }
        val atJsIdx = remaining.indexOf("@js:", ignoreCase = true)
        if (atJsIdx >= 0) {
            scripts.add(remaining.substring(atJsIdx + 4))
            remaining = remaining.substring(0, atJsIdx)
        }
        return remaining.trim() to scripts
    }

    private fun splitRegexSuffix(rule: String): Pair<String, String?> {
        val idx = rule.indexOf("##")
        if (idx < 0) return rule to null
        return rule.substring(0, idx).trim() to rule.substring(idx + 2)
    }

    private fun applyReplaceRegex(text: String, spec: String): String {
        val parts = spec.split("##")
        val pattern = parts.getOrNull(0)?.takeIf { it.isNotEmpty() } ?: return text
        val replacement = parts.getOrNull(1).orEmpty()
        return runCatching { Regex(pattern).replace(text, replacement) }.getOrDefault(text)
    }

    private suspend fun expandTemplates(template: String, source: BookSource, key: String, page: Int): String {
        val regex = Regex("""\{\{([\s\S]*?)\}\}""")
        var result = template
        for (match in regex.findAll(template).toList()) {
            val expr = match.groupValues[1].trim()
            if (expr == "key" || expr == "page") continue
            val evaluated = evalJsChain("", listOf(expr), source.bookSourceUrl, source, key, page)
            result = result.replace(match.value, evaluated)
        }
        return result
    }

    private suspend fun evalJsChain(
        initialResult: String,
        scripts: List<String>,
        baseUrl: String,
        source: BookSource,
        key: String,
        page: Int,
    ): String {
        var current = initialResult
        val js = QuickJs.create(Dispatchers.Default)
        try {
            val kv = HashMap<String, String>()
            js.function("__b64Encode") { args -> encodeBase64Standard((args.getOrNull(0) as? String).orEmpty().encodeToByteArray()) }
            js.function("__b64Decode") { args ->
                runCatching { decodeBase64Standard((args.getOrNull(0) as? String).orEmpty()).decodeToString() }.getOrDefault("")
            }
            js.function("__md5") { args -> md5Hex((args.getOrNull(0) as? String).orEmpty()) }
            js.function("__kvPut") { args ->
                val k = args.getOrNull(0) as? String ?: ""
                val v = args.getOrNull(1) as? String ?: ""
                kv[k] = v
                v
            }
            js.function("__kvGet") { args -> kv[args.getOrNull(0) as? String ?: ""] ?: "" }
            js.asyncFunction("__ajax") { args ->
                val url = resolveUrl(baseUrl, (args.getOrNull(0) as? String).orEmpty())
                runCatching {
                    val res = http.execute(
                        HttpRequestSpec(method = "GET", url = url, followRedirects = true),
                        maxBytes = MaxPageBytes,
                    )
                    res.body?.decodeToString().orEmpty()
                }.getOrDefault("")
            }
            val prelude = """
                globalThis.baseUrl = ${JsonPrimitive(baseUrl)};
                globalThis.key = ${JsonPrimitive(key)};
                globalThis.page = $page;
                globalThis.source = {
                    bookSourceUrl: ${JsonPrimitive(source.bookSourceUrl)},
                    bookSourceName: ${JsonPrimitive(source.bookSourceName)},
                    getKey: function() { return ${JsonPrimitive(source.bookSourceUrl)}; },
                    getVariable: function() { return ${JsonPrimitive(source.getVariable().orEmpty())}; }
                };
                globalThis.java = {
                    base64Encode: function(s) { return __b64Encode(String(s ?? "")); },
                    base64Decode: function(s) { return __b64Decode(String(s ?? "")); },
                    md5Encode: function(s) { return __md5(String(s ?? "")); },
                    md5Encode16: function(s) { return __md5(String(s ?? "")).slice(8, 24); },
                    encodeURI: function(s) { return encodeURIComponent(String(s ?? "")); },
                    put: function(k, v) { return __kvPut(String(k ?? ""), String(v ?? "")); },
                    get: function(k) { return __kvGet(String(k ?? "")); },
                    ajax: function(u) { return __ajax(String(u ?? "")); }
                };
            """.trimIndent()
            js.evaluate<Any?>(prelude)
            for (script in scripts) {
                val trimmed = script.trim()
                if (trimmed.isEmpty()) continue
                val wrapped = """
                    globalThis.result = ${JsonPrimitive(current)};
                    var __r = (function() {
                        $trimmed
                    })();
                    String(__r !== undefined && __r !== null ? __r : globalThis.result ?? "");
                """.trimIndent()
                val out = withTimeoutOrNull(JsTimeoutMs) {
                    runCatching { js.evaluate<String>(wrapped) }.getOrNull()
                }
                if (out != null) current = out
            }
        } finally {
            js.close()
        }
        return current
    }

    private fun parseHeaderMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        val obj = runCatching { Json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return emptyMap()
        return obj.mapNotNull { (k, v) -> (v as? JsonPrimitive)?.contentOrNull?.let { k to it } }.toMap()
    }

    private fun extractCharsetFromHeader(contentType: String?): String? {
        if (contentType.isNullOrBlank()) return null
        val match = Regex("""charset\s*=\s*["']?([A-Za-z0-9._-]+)""", RegexOption.IGNORE_CASE).find(contentType)
        return match?.groupValues?.getOrNull(1)
    }

    private fun sniffHtmlCharset(bytes: ByteArray): String? {
        val head = bytes.copyOf(minOf(bytes.size, 2048)).decodeToString()
        val match = Regex("""charset\s*=\s*["']?([A-Za-z0-9._-]+)""", RegexOption.IGNORE_CASE).find(head)
        return match?.groupValues?.getOrNull(1)
    }

    private fun resolveUrl(baseUrl: String, candidate: String): String {
        val trimmed = candidate.trim()
        if (trimmed.isEmpty()) return ""
        return resolveRelativeUrl(baseUrl, trimmed) ?: trimmed
    }

    private fun encodeUriComponent(value: String): String = buildString {
        for (b in value.encodeToByteArray()) {
            val c = b.toInt() and 0xFF
            if (c in 'a'.code..'z'.code || c in 'A'.code..'Z'.code || c in '0'.code..'9'.code || c == '-'.code || c == '_'.code || c == '.'.code || c == '~'.code) {
                append(c.toChar())
            } else {
                append('%')
                append("0123456789ABCDEF"[c ushr 4])
                append("0123456789ABCDEF"[c and 0x0F])
            }
        }
    }

    private fun formatHtmlText(raw: String): String {
        val withBreaks = raw
            .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("""</p>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("""<[^>]+>"""), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
        return withBreaks.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
    }

    private companion object {
        const val MaxPageBytes = 8 * 1024 * 1024
        const val JsTimeoutMs = 10_000L
        const val DefaultUserAgent = "Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Mobile/15E148 Safari/604.1"
    }
}

actual fun createBookRuleEngine(): BookRuleEngine = IosBookRuleEngine()

internal actual fun invokeSourceLoginSync(source: io.github.marckuku.listentime.core.book.model.BaseBookSource) = Unit
