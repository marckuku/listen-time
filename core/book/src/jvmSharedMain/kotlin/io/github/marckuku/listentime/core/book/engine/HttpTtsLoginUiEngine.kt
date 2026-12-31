package io.github.marckuku.listentime.core.book.engine

import com.script.buildScriptBindings
import com.script.rhino.RhinoScriptEngine
import io.github.marckuku.listentime.core.book.model.BaseBookSource
import io.github.marckuku.listentime.core.book.model.BookJson
import io.github.marckuku.listentime.core.book.model.HttpTtsSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.floatOrNull
import kotlin.coroutines.EmptyCoroutineContext

/**
 * One resolved item in a Legado `loginUi` configuration form (buttons, text/password inputs,
 * dropdown selects, and toggles used by multi-voice HTTP TTS rules).
 */
data class LoginUiRow(
    val name: String,
    val label: String,
    val type: String,
    val action: String? = null,
    val chars: List<String> = emptyList(),
    val defaultValue: String? = null,
    val flexBasisPercent: Float = -1f,
)

data class LoginUiFormState(
    val rows: List<LoginUiRow>,
    val values: Map<String, String>,
    val toastMessage: String? = null,
)

data class LoginUiActionOutcome(
    val ok: Boolean,
    val toastMessage: String? = null,
    val errorMessage: String? = null,
)

/**
 * Executes Legado-compatible `loginUi` / `loginUrl` rules for [HttpTtsSource] (and any [BaseBookSource]).
 * Supports static JSON arrays, `@js:` / `<js>...</js>` dynamic UI generators, `viewName` expressions,
 * `button`/`select`/`toggle`/`text`/`password` controls, `action` scripts, `login()`, and `java.toast(...)`.
 */
object HttpTtsLoginUiEngine {

    private class LoginJsBridge(
        private val src: BaseBookSource,
        private val onToast: (String) -> Unit,
    ) : JsExtensions {
        override fun getSource(): BaseBookSource = src
        override fun getTag(): String = src.getTag()
        override fun toast(msg: Any?) {
            val text = msg?.toString()?.trim().orEmpty()
            if (text.isNotEmpty()) onToast(text)
        }
        override fun longToast(msg: Any?) = toast(msg)
    }

    suspend fun loadForm(source: HttpTtsSource): Result<LoginUiFormState> = withContext(Dispatchers.IO) {
        runCatching {
            val messages = ArrayList<String>()
            val infoMap = LinkedHashMap<String, String>(source.getLoginInfoMap())
            val rawUi = source.loginUi?.trim().orEmpty()
            val jsonStr = when {
                rawUi.isEmpty() -> "[]"
                rawUi.startsWith("@js:", ignoreCase = true) -> {
                    evalWithLoginJs(source, rawUi.substring(4), infoMap, false) { messages.add(it) }
                        ?.toString().orEmpty()
                }
                rawUi.startsWith("<js>", ignoreCase = true) -> {
                    val end = rawUi.lastIndexOf('<').takeIf { it > 4 } ?: rawUi.length
                    evalWithLoginJs(source, rawUi.substring(4, end), infoMap, false) { messages.add(it) }
                        ?.toString().orEmpty()
                }
                else -> rawUi
            }
            val parsed = parseRows(jsonStr)
            var mutated = false
            val resolved = parsed.map { raw ->
                val label = resolveViewName(source, raw, infoMap) { messages.add(it) }
                if (raw.type in setOf("select", "toggle") && infoMap[raw.name].isNullOrEmpty()) {
                    val initVal = raw.defaultValue ?: raw.chars.firstOrNull().orEmpty()
                    if (initVal.isNotEmpty()) {
                        infoMap[raw.name] = initVal
                        mutated = true
                    }
                } else if (raw.type in setOf("text", "password") && infoMap[raw.name] == null && !raw.defaultValue.isNullOrEmpty()) {
                    infoMap[raw.name] = raw.defaultValue
                }
                raw.copy(label = label)
            }
            if (mutated) {
                source.putLoginInfo(encodeMap(infoMap))
            }
            LoginUiFormState(
                rows = resolved,
                values = infoMap,
                toastMessage = messages.lastOrNull(),
            )
        }
    }

    suspend fun runRowAction(
        source: HttpTtsSource,
        row: LoginUiRow,
        values: Map<String, String>,
        longClick: Boolean = false,
    ): LoginUiActionOutcome = withContext(Dispatchers.IO) {
        val action = row.action?.trim().orEmpty()
        if (action.isEmpty()) return@withContext LoginUiActionOutcome(ok = true)
        val messages = ArrayList<String>()
        val result = runCatching {
            val map = LinkedHashMap<String, String>(values)
            val beforeInfo = source.getLoginInfo()
            evalWithLoginJs(source, action, map, longClick) { messages.add(it) }
            if (source.getLoginInfo() == beforeInfo && map != values) {
                source.putLoginInfo(encodeMap(map))
            }
        }
        result.fold(
            onSuccess = {
                LoginUiActionOutcome(ok = true, toastMessage = messages.lastOrNull())
            },
            onFailure = { err ->
                LoginUiActionOutcome(
                    ok = false,
                    toastMessage = messages.lastOrNull(),
                    errorMessage = err.message ?: err.javaClass.simpleName,
                )
            },
        )
    }

    suspend fun saveAndLogin(
        source: HttpTtsSource,
        values: Map<String, String>,
    ): LoginUiActionOutcome = withContext(Dispatchers.IO) {
        val messages = ArrayList<String>()
        val result = runCatching {
            val map = LinkedHashMap<String, String>(values)
            source.putLoginInfo(encodeMap(map))
            val loginJs = source.getLoginJs()
            if (!loginJs.isNullOrBlank()) {
                val script = """
                    $loginJs
                    if (typeof login === 'function') {
                        login.apply(this);
                    }
                """.trimIndent()
                evalRaw(source, script, map, false) { messages.add(it) }
            }
        }
        result.fold(
            onSuccess = {
                LoginUiActionOutcome(ok = true, toastMessage = messages.lastOrNull())
            },
            onFailure = { err ->
                LoginUiActionOutcome(
                    ok = false,
                    toastMessage = messages.lastOrNull(),
                    errorMessage = err.message ?: err.javaClass.simpleName,
                )
            },
        )
    }

    fun invokeLoginSync(source: BaseBookSource) {
        val loginJs = source.getLoginJs() ?: return
        val script = """
            $loginJs
            if (typeof login === 'function') {
                login.apply(this);
            }
        """.trimIndent()
        val infoMap = LinkedHashMap<String, String>(source.getLoginInfoMap())
        evalRaw(source, script, infoMap, false) {}
    }

    private fun resolveViewName(
        source: BaseBookSource,
        row: LoginUiRow,
        infoMap: MutableMap<String, String>,
        onToast: (String) -> Unit,
    ): String {
        val raw = row.label.trim()
        if (raw.isEmpty() || raw == row.name) return row.name
        if (raw.length >= 2 && ((raw.startsWith('\'') && raw.endsWith('\'')) || (raw.startsWith('"') && raw.endsWith('"')))) {
            return raw.substring(1, raw.lastIndex)
        }
        val evaluated = runCatching {
            evalWithLoginJs(source, raw, infoMap, false, onToast)?.toString()?.trim()
        }.getOrNull()
        return evaluated?.takeIf { it.isNotEmpty() && it != "undefined" && it != "null" } ?: row.name
    }

    private fun evalWithLoginJs(
        source: BaseBookSource,
        script: String,
        infoMap: MutableMap<String, String>,
        longClick: Boolean,
        onToast: (String) -> Unit,
    ): Any? {
        val loginJs = source.getLoginJs().orEmpty()
        val combined = if (loginJs.isNotEmpty()) "$loginJs\n$script" else script
        return evalRaw(source, combined, infoMap, longClick, onToast)
    }

    private fun evalRaw(
        source: BaseBookSource,
        script: String,
        infoMap: MutableMap<String, String>,
        longClick: Boolean,
        onToast: (String) -> Unit,
    ): Any? {
        val bridge = LoginJsBridge(source, onToast)
        val bindings = buildScriptBindings { b ->
            b["java"] = bridge
            b["source"] = source
            b["cookie"] = BookCookieStore
            b["cache"] = BookMemoryCache
            b["result"] = infoMap
            b["book"] = null
            b["chapter"] = null
            b["isLongClick"] = longClick
        }
        val sharedScope = SourceJsScopeCache.scopeFor(source, EmptyCoroutineContext)
        val scope = if (sharedScope != null) {
            bindings.apply { prototype = sharedScope }
        } else {
            RhinoScriptEngine.getRuntimeScope(bindings)
        }
        return RhinoScriptEngine.eval(script, scope, EmptyCoroutineContext)
    }

    private fun parseRows(rawJson: String): List<LoginUiRow> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyList()
        val arr = runCatching { BookJson.parseToJsonElement(trimmed) as? JsonArray }.getOrNull() ?: return emptyList()
        val out = ArrayList<LoginUiRow>(arr.size)
        for (elem in arr) {
            val obj = elem as? JsonObject ?: continue
            val name = obj.optStr("name")?.trim().orEmpty()
            if (name.isEmpty()) continue
            val type = obj.optStr("type")?.trim()?.lowercase().orEmpty().ifEmpty { "text" }
            val action = obj.optStr("action")
            val viewName = obj.optStr("viewName") ?: name
            val defaultVal = obj.optStr("default")
            val chars = (obj["chars"] as? JsonArray)
                ?.mapNotNull { (it as? JsonPrimitive)?.content }
                ?.filter { it.isNotEmpty() }
                .orEmpty()
            val basis = parseFlexBasis(obj["style"])
            out.add(
                LoginUiRow(
                    name = name,
                    label = viewName,
                    type = type,
                    action = action,
                    chars = chars,
                    defaultValue = defaultVal,
                    flexBasisPercent = basis,
                ),
            )
        }
        return out
    }

    private fun parseFlexBasis(elem: JsonElement?): Float {
        val obj = elem as? JsonObject ?: return -1f
        val prim = obj["layout_flexBasisPercent"] as? JsonPrimitive ?: return -1f
        val v = prim.floatOrNull ?: prim.doubleOrNull?.toFloat() ?: prim.content.toFloatOrNull() ?: return -1f
        return v
    }

    private fun encodeMap(map: Map<String, String>): String {
        val obj = JsonObject(map.mapValues { JsonPrimitive(it.value) })
        return obj.toString()
    }

    private fun JsonObject.optStr(key: String): String? {
        val prim = this[key] as? JsonPrimitive ?: return null
        return if (prim.isString) prim.content else prim.content.takeIf { it != "null" }
    }
}
