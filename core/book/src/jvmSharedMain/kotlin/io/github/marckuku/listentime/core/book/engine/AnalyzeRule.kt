package io.github.marckuku.listentime.core.book.engine

import com.script.CompiledScript
import com.script.buildScriptBindings
import com.script.rhino.RhinoScriptEngine
import io.github.marckuku.listentime.core.book.model.BaseBookSource
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import io.github.marckuku.listentime.core.book.model.BookJson
import io.github.marckuku.listentime.core.book.model.RuleDataInterface
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.jsoup.nodes.Node
import org.jsoup.parser.Parser
import org.mozilla.javascript.NativeObject
import org.mozilla.javascript.Scriptable
import java.lang.ref.WeakReference
import java.net.URL
import java.util.Locale
import java.util.regex.Pattern
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

/**
 * Core Legado rule interpreter orchestrating Jsoup, JSONPath, XPath, Regex and Rhino JS chains.
 * Ported rule for rule from the reference implementation; see NOTICE.
 */
@Suppress("unused", "MemberVisibilityCanBePrivate")
class AnalyzeRule(
    private var ruleData: RuleDataInterface? = null,
    private val source: BaseBookSource? = null,
) : JsExtensions {

    private val book: Book? get() = ruleData as? Book
    private var chapter: BookChapter? = null
    private var nextChapterUrl: String? = null
    private var content: Any? = null
    private var baseUrl: String? = null
    private var redirectUrl: URL? = null
    private var isJSON: Boolean = false
    private var isRegex: Boolean = false

    private var analyzeByXPath: AnalyzeByXPath? = null
    private var analyzeByJSoup: AnalyzeByJSoup? = null
    private var analyzeByJSonPath: AnalyzeByJSonPath? = null

    private val stringRuleCache = HashMap<String, List<SourceRule>>()
    private val scriptCache = HashMap<String, CompiledScript>()
    private var topScopeRef: WeakReference<Scriptable>? = null
    private var evalJSCallCount = 0
    private var coroutineContext: CoroutineContext = EmptyCoroutineContext

    fun setCoroutineContext(context: CoroutineContext): AnalyzeRule {
        coroutineContext = context.minusKey(ContinuationInterceptor)
        return this
    }

    fun setRuleData(data: RuleDataInterface?): AnalyzeRule {
        ruleData = data
        return this
    }

    fun setChapter(ch: BookChapter?): AnalyzeRule {
        chapter = ch
        return this
    }

    fun setNextChapterUrl(url: String?): AnalyzeRule {
        nextChapterUrl = url
        return this
    }

    @JvmOverloads
    fun setContent(content: Any?, baseUrl: String? = null): AnalyzeRule {
        requireNotNull(content) { "Content cannot be null" }
        this.content = content
        isJSON = when (content) {
            is Node -> false
            else -> looksLikeJson(content.toString())
        }
        setBaseUrl(baseUrl)
        analyzeByXPath = null
        analyzeByJSoup = null
        analyzeByJSonPath = null
        return this
    }

    fun setBaseUrl(baseUrl: String?): AnalyzeRule {
        if (!baseUrl.isNullOrBlank()) this.baseUrl = baseUrl
        return this
    }

    fun setRedirectUrl(url: String): AnalyzeRule {
        if (BookNetworkUtils.isDataUrl(url)) return this
        runCatching { redirectUrl = URL(url) }
        return this
    }

    private fun getAnalyzeByXPath(o: Any): AnalyzeByXPath =
        if (o !== content) AnalyzeByXPath(o)
        else analyzeByXPath ?: AnalyzeByXPath(content!!).also { analyzeByXPath = it }

    private fun getAnalyzeByJSoup(o: Any): AnalyzeByJSoup =
        if (o !== content) AnalyzeByJSoup(o)
        else analyzeByJSoup ?: AnalyzeByJSoup(content!!).also { analyzeByJSoup = it }

    private fun getAnalyzeByJSonPath(o: Any): AnalyzeByJSonPath =
        if (o !== content) AnalyzeByJSonPath(o)
        else analyzeByJSonPath ?: AnalyzeByJSonPath(content!!).also { analyzeByJSonPath = it }

    @JvmOverloads
    fun getString(
        ruleStr: String?,
        mContent: Any? = null,
        isUrl: Boolean = false,
        unescape: Boolean = true,
    ): String {
        if (ruleStr.isNullOrEmpty()) return ""
        val ruleList = splitSourceRuleCacheString(ruleStr)
        return getString(ruleList, mContent, isUrl, unescape)
    }

    fun getString(ruleStr: String?, unescape: Boolean): String =
        getString(ruleStr, null, false, unescape)

    private fun getString(
        ruleList: List<SourceRule>,
        mContent: Any? = null,
        isUrl: Boolean = false,
        unescape: Boolean = true,
    ): String {
        var result: Any? = null
        val target = mContent ?: this.content
        if (target != null && ruleList.isNotEmpty()) {
            result = target
            if (result is Map<*, *> && ruleList.size == 1 && !looksLikeExpression(ruleList[0])) {
                val sr = ruleList[0]
                putRule(sr.putMap)
                sr.makeUpRule(result)
                result = when {
                    sr.mode == Mode.Js -> evalJS(sr.rule, result)
                    sr.mode == Mode.Json -> getAnalyzeByJSonPath(result).getString(sr.rule)
                    sr.getParamSize() > 1 -> sr.rule
                    else -> result[sr.rule]
                }
                if (sr.replaceRegex.isNotEmpty() && result != null) {
                    result = replaceRegex(result.toString(), sr)
                }
            } else {
                for (sr in ruleList) {
                    putRule(sr.putMap)
                    sr.makeUpRule(result)
                    val cur = result ?: continue
                    val rule = sr.rule
                    if (rule.isNotEmpty() || sr.replaceRegex.isEmpty()) {
                        result = when (sr.mode) {
                            Mode.Js -> evalJS(rule, cur)
                            Mode.Json -> getAnalyzeByJSonPath(cur).getString(rule)
                            Mode.XPath -> getAnalyzeByXPath(cur).getString(rule)
                            Mode.Default -> if (isUrl) {
                                getAnalyzeByJSoup(cur).getString0(rule)
                            } else {
                                getAnalyzeByJSoup(cur).getString(rule)
                            }
                            Mode.Regex -> rule
                        }
                    }
                    if (sr.replaceRegex.isNotEmpty() && result != null) {
                        result = replaceRegex(result.toString(), sr)
                    }
                }
            }
        }
        val raw = when (result) {
            null -> ""
            is String -> result
            is List<*> -> result.filterNotNull().joinToString("\n")
            else -> result.toString()
        }
        var str = raw
        if (unescape && str.contains('&')) {
            str = Parser.unescapeEntities(str, false)
        }
        if (isUrl) {
            return if (str.isBlank()) baseUrl.orEmpty()
            else BookNetworkUtils.getAbsoluteURL(redirectUrl ?: baseUrl?.let { runCatching { URL(it) }.getOrNull() }, str)
        }
        return str
    }

    @JvmOverloads
    fun getStringList(rule: String?, mContent: Any? = null, isUrl: Boolean = false): List<String>? {
        if (rule.isNullOrEmpty()) return null
        val ruleList = splitSourceRuleCacheString(rule)
        var result: Any? = null
        val target = mContent ?: this.content
        if (target != null && ruleList.isNotEmpty()) {
            result = target
            for (sr in ruleList) {
                putRule(sr.putMap)
                sr.makeUpRule(result)
                val cur = result ?: continue
                val r = sr.rule
                if (r.isNotEmpty()) {
                    result = when (sr.mode) {
                        Mode.Js -> evalJS(r, cur)
                        Mode.Json -> getAnalyzeByJSonPath(cur).getStringList(r)
                        Mode.XPath -> getAnalyzeByXPath(cur).getStringList(r)
                        Mode.Default -> getAnalyzeByJSoup(cur).getStringList(r)
                        Mode.Regex -> r
                    }
                }
                if (sr.replaceRegex.isNotEmpty() && result != null) {
                    result = if (result is List<*>) {
                        result.map { replaceRegex(it?.toString().orEmpty(), sr) }
                    } else {
                        replaceRegex(result.toString(), sr)
                    }
                }
            }
        }
        if (result == null) return null
        val list: List<String> = when (result) {
            is String -> result.split("\n").filter { it.isNotBlank() }
            is List<*> -> result.mapNotNull { it?.toString() }
            else -> listOf(result.toString())
        }
        if (isUrl) {
            val base = redirectUrl ?: baseUrl?.let { runCatching { URL(it) }.getOrNull() }
            val out = LinkedHashSet<String>()
            for (u in list) {
                val abs = BookNetworkUtils.getAbsoluteURL(base, u)
                if (abs.isNotEmpty()) out.add(abs)
            }
            return out.toList()
        }
        return list
    }

    fun getElement(ruleStr: String): Any? {
        if (ruleStr.isBlank()) return null
        var result: Any? = content
        val ruleList = splitSourceRule(ruleStr, allInOne = true)
        for (sr in ruleList) {
            putRule(sr.putMap)
            sr.makeUpRule(result)
            val cur = result ?: break
            val rule = sr.rule
            result = when (sr.mode) {
                Mode.Regex -> AnalyzeByRegex.getElement(cur.toString(), rule.splitNotBlank("&&").toTypedArray())
                Mode.Js -> evalJS(rule, cur)
                Mode.Json -> getAnalyzeByJSonPath(cur).getObject(rule)
                Mode.XPath -> getAnalyzeByXPath(cur).getElements(rule)
                Mode.Default -> getAnalyzeByJSoup(cur).getElements(rule)
            }
            if (sr.replaceRegex.isNotEmpty() && result != null) {
                result = replaceRegex(result.toString(), sr)
            }
        }
        return result
    }

    fun getElements(ruleStr: String): List<Any> {
        if (ruleStr.isBlank()) return emptyList()
        var result: Any? = content
        val ruleList = splitSourceRule(ruleStr, allInOne = true)
        for (sr in ruleList) {
            putRule(sr.putMap)
            sr.makeUpRule(result)
            val cur = result ?: break
            val rule = sr.rule
            result = when (sr.mode) {
                Mode.Regex -> AnalyzeByRegex.getElements(cur.toString(), rule.splitNotBlank("&&").toTypedArray())
                Mode.Js -> evalJS(rule, cur)
                Mode.Json -> getAnalyzeByJSonPath(cur).getList(rule)
                Mode.XPath -> getAnalyzeByXPath(cur).getElements(rule)
                Mode.Default -> getAnalyzeByJSoup(cur).getElements(rule)
            }
            if (sr.replaceRegex.isNotEmpty() && result != null) {
                result = replaceRegex(result.toString(), sr)
            }
        }
        return when (result) {
            is List<*> -> result.filterNotNull()
            is Array<*> -> result.filterNotNull()
            else -> emptyList()
        }
    }

    private fun looksLikeExpression(sr: SourceRule): Boolean {
        val r = sr.rule
        return sr.mode == Mode.Js || sr.mode == Mode.Json || r.contains("&&") || r.contains("||") || r.contains("@") || r.contains("{{")
    }

    private fun replaceRegex(result: String, sr: SourceRule): String {
        if (sr.replaceRegex.isEmpty()) return result
        return runCatching {
            val regex = Regex(sr.replaceRegex)
            if (sr.replaceFirst) {
                regex.find(result)?.let { match ->
                    regex.replaceFirst(match.value, sr.replacement)
                } ?: ""
            } else {
                regex.replace(result, sr.replacement)
            }
        }.getOrElse {
            if (sr.replaceFirst) result.replaceFirst(sr.replaceRegex, sr.replacement)
            else result.replace(sr.replaceRegex, sr.replacement)
        }
    }

    private fun splitSourceRuleCacheString(ruleStr: String?): List<SourceRule> {
        if (ruleStr.isNullOrEmpty()) return emptyList()
        return stringRuleCache.getOrPut(ruleStr) { splitSourceRule(ruleStr) }
    }

    fun splitSourceRule(ruleStr: String?, allInOne: Boolean = false): List<SourceRule> {
        if (ruleStr.isNullOrEmpty()) return emptyList()
        val ruleList = ArrayList<SourceRule>()
        var mMode = Mode.Default
        var start = 0
        if (allInOne && ruleStr.startsWith(":")) {
            mMode = Mode.Regex
            isRegex = true
            start = 1
        } else if (isRegex) {
            mMode = Mode.Regex
        }
        for (match in AnalyzeUrl.JS_PATTERN.findAll(ruleStr)) {
            if (match.range.first > start) {
                val tmp = ruleStr.substring(start, match.range.first).trim()
                if (tmp.isNotEmpty()) ruleList.add(SourceRule(tmp, mMode))
            }
            val jsBody = match.groupValues[2].ifEmpty { match.groupValues[1] }
            ruleList.add(SourceRule(jsBody, Mode.Js))
            start = match.range.last + 1
        }
        if (ruleStr.length > start) {
            val tmp = ruleStr.substring(start).trim()
            if (tmp.isNotEmpty()) ruleList.add(SourceRule(tmp, mMode))
        }
        return ruleList
    }

    private fun splitPutRule(ruleStr: String, putMap: HashMap<String, String>): String {
        var vRule = ruleStr
        for (match in putPattern.findAll(ruleStr)) {
            vRule = vRule.replace(match.value, "")
            val json = match.groupValues[1]
            runCatching {
                val obj = BookJson.parseToJsonElement(json) as? JsonObject ?: return@runCatching
                for ((k, v) in obj) {
                    putMap[k] = if (v is JsonPrimitive) v.content else v.toString()
                }
            }
        }
        return vRule
    }

    private fun putRule(map: Map<String, String>) {
        for ((k, v) in map) {
            put(k, getString(v))
        }
    }

    fun put(key: String, value: String): String {
        chapter?.putVariable(key, value)
            ?: book?.putVariable(key, value)
            ?: ruleData?.putVariable(key, value)
            ?: source?.put(key, value)
        return value
    }

    fun get(key: String): String {
        when (key) {
            "bookName" -> book?.let { return it.name }
            "title" -> chapter?.let { return it.title }
        }
        return chapter?.getVariable(key)?.takeIf { it.isNotEmpty() }
            ?: book?.getVariable(key)?.takeIf { it.isNotEmpty() }
            ?: ruleData?.getVariable(key)?.takeIf { it.isNotEmpty() }
            ?: source?.get(key)?.takeIf { it.isNotEmpty() }
            ?: ""
    }

    fun evalJS(jsStr: String, result: Any? = null): Any? {
        coroutineContext.ensureActive()
        val bindings = buildScriptBindings { b ->
            b["java"] = this
            b["cookie"] = BookCookieStore
            b["cache"] = BookMemoryCache
            b["source"] = source
            b["book"] = book
            b["result"] = result
            b["baseUrl"] = baseUrl
            b["chapter"] = chapter
            b["title"] = chapter?.title
            b["src"] = content
            b["nextChapterUrl"] = nextChapterUrl
        }
        val topScope = SourceJsScopeCache.scopeFor(source, coroutineContext) ?: topScopeRef?.get()
        val scope = if (topScope == null) {
            RhinoScriptEngine.getRuntimeScope(bindings).apply {
                if (evalJSCallCount++ > 16) topScopeRef = WeakReference(prototype)
            }
        } else {
            bindings.apply { prototype = topScope }
        }
        val compiled = scriptCache.getOrPut(jsStr) {
            if (scriptCache.size >= 24) scriptCache.clear()
            RhinoScriptEngine.compile(jsStr)
        }
        return compiled.eval(scope, coroutineContext)
    }

    override fun getSource(): BaseBookSource? = source
    override fun getTag(): String? = source?.getTag()

    override fun ajax(url: Any, callTimeout: Long?): String? {
        val urlStr = if (url is List<*>) url.firstOrNull()?.toString().orEmpty() else url.toString()
        if (urlStr.isBlank()) return ""
        val analyzeUrl = AnalyzeUrl(
            mUrl = urlStr,
            baseUrl = baseUrl.orEmpty(),
            source = source,
            ruleData = book ?: ruleData,
            chapter = chapter,
            callTimeout = callTimeout,
            coroutineContext = coroutineContext,
        )
        return runCatching { analyzeUrl.getStrResponse().body }
            .onFailure { coroutineContext.ensureActive() }
            .getOrElse { it.message ?: "" }
    }

    inner class SourceRule(ruleStr: String, var mode: Mode = Mode.Default) {
        var rule: String
        var replaceRegex: String = ""
        var replacement: String = ""
        var replaceFirst: Boolean = false
        val putMap = HashMap<String, String>()
        private val ruleParam = ArrayList<String>()
        private val ruleType = ArrayList<Int>()

        init {
            rule = when {
                mode == Mode.Js || mode == Mode.Regex -> ruleStr
                ruleStr.startsWith("@CSS:", true) -> {
                    mode = Mode.Default
                    ruleStr
                }
                ruleStr.startsWith("@@") -> {
                    mode = Mode.Default
                    ruleStr.substring(2)
                }
                ruleStr.startsWith("@XPath:", true) -> {
                    mode = Mode.XPath
                    ruleStr.substring(7)
                }
                ruleStr.startsWith("@Json:", true) -> {
                    mode = Mode.Json
                    ruleStr.substring(6)
                }
                isJSON || ruleStr.startsWith("$.") || ruleStr.startsWith("$[") -> {
                    mode = Mode.Json
                    ruleStr
                }
                ruleStr.startsWith("/") -> {
                    mode = Mode.XPath
                    ruleStr
                }
                else -> ruleStr
            }
            rule = splitPutRule(rule, putMap)

            var start = 0
            val firstMatch = evalPattern.find(rule)
            if (firstMatch != null) {
                val prefix = rule.substring(0, firstMatch.range.first)
                if (mode != Mode.Js && mode != Mode.Regex && (firstMatch.range.first == 0 || !prefix.contains("##"))) {
                    mode = Mode.Regex
                }
            }
            for (evalMatch in evalPattern.findAll(rule)) {
                if (evalMatch.range.first > start) {
                    splitRegex(rule.substring(start, evalMatch.range.first))
                }
                val token = evalMatch.value
                when {
                    token.startsWith("@get:", true) -> {
                        ruleType.add(GET_RULE_TYPE)
                        ruleParam.add(token.substring(6, token.lastIndex))
                    }
                    token.startsWith("{{") -> {
                        ruleType.add(JS_RULE_TYPE)
                        ruleParam.add(token.substring(2, token.length - 2))
                    }
                    else -> splitRegex(token)
                }
                start = evalMatch.range.last + 1
            }
            if (rule.length > start) {
                splitRegex(rule.substring(start))
            }
        }

        private fun splitRegex(segment: String) {
            var start = 0
            val beforeHash = segment.substringBefore("##")
            if (regexGroupPattern.find(beforeHash) != null && mode != Mode.Js && mode != Mode.Regex) {
                mode = Mode.Regex
            }
            for (m in regexGroupPattern.findAll(beforeHash)) {
                if (m.range.first > start) {
                    ruleType.add(DEFAULT_RULE_TYPE)
                    ruleParam.add(segment.substring(start, m.range.first))
                }
                ruleType.add(m.value.substring(1).toInt())
                ruleParam.add(m.value)
                start = m.range.last + 1
            }
            if (segment.length > start) {
                ruleType.add(DEFAULT_RULE_TYPE)
                ruleParam.add(segment.substring(start))
            }
        }

        fun makeUpRule(result: Any?) {
            if (ruleParam.isNotEmpty()) {
                val sb = StringBuilder()
                var idx = ruleParam.size
                while (idx-- > 0) {
                    val regType = ruleType[idx]
                    when {
                        regType > DEFAULT_RULE_TYPE -> {
                            @Suppress("UNCHECKED_CAST")
                            val groups = result as? List<String?>
                            if (groups != null && groups.size > regType) {
                                groups[regType]?.let { sb.insert(0, it) }
                            } else {
                                sb.insert(0, ruleParam[idx])
                            }
                        }
                        regType == JS_RULE_TYPE -> {
                            val expr = ruleParam[idx]
                            if (isEmbeddedRule(expr)) {
                                sb.insert(0, getString(splitSourceRule(expr)))
                            } else {
                                sb.insert(0, AnalyzeUrl.formatJsScalar(evalJS(expr, result)))
                            }
                        }
                        regType == GET_RULE_TYPE -> sb.insert(0, get(ruleParam[idx]))
                        else -> sb.insert(0, ruleParam[idx])
                    }
                }
                rule = sb.toString()
            }
            val parts = rule.split("##")
            rule = parts[0].trim()
            replaceRegex = parts.getOrNull(1).orEmpty()
            replacement = parts.getOrNull(2).orEmpty()
            replaceFirst = parts.size > 3
        }

        private fun isEmbeddedRule(expr: String): Boolean =
            expr.startsWith('@') || expr.startsWith("$.") || expr.startsWith("$[") || expr.startsWith("//")

        fun getParamSize(): Int = ruleParam.size
    }

    enum class Mode { XPath, Json, Default, Js, Regex }

    companion object {
        private const val GET_RULE_TYPE = -2
        private const val JS_RULE_TYPE = -1
        private const val DEFAULT_RULE_TYPE = 0

        private val putPattern = Regex("@put:(\\{[^}]+?\\})", RegexOption.IGNORE_CASE)
        private val evalPattern = Regex("@get:\\{[^}]+?\\}|\\{\\{[\\w\\W]*?\\}\\}", RegexOption.IGNORE_CASE)
        private val regexGroupPattern = Regex("\\$\\d{1,2}")

        private fun looksLikeJson(raw: String): Boolean {
            val t = raw.trim()
            return (t.startsWith("{") && t.endsWith("}")) || (t.startsWith("[") && t.endsWith("]"))
        }

        private fun String.splitNotBlank(delimiter: String): List<String> =
            split(delimiter).map { it.trim() }.filter { it.isNotEmpty() }
    }
}
