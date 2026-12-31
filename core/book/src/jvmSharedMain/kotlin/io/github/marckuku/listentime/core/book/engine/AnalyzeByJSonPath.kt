package io.github.marckuku.listentime.core.book.engine

import com.jayway.jsonpath.JsonPath
import com.jayway.jsonpath.ReadContext

/**
 * Legado JSONPath rule evaluator.
 * Ported rule for rule from the reference implementation; see NOTICE.
 */
internal class AnalyzeByJSonPath(json: Any) {

    companion object {
        fun parse(json: Any): ReadContext = when (json) {
            is ReadContext -> json
            is String -> JsonPath.parse(json)
            else -> JsonPath.parse(json)
        }
    }

    private val ctx: ReadContext = parse(json)

    fun getString(rule: String): String? {
        if (rule.isEmpty()) return null
        val ruleAnalyzes = RuleAnalyzer(rule, true)
        val rules = ruleAnalyzes.splitRule("&&", "||")

        if (rules.size == 1) {
            ruleAnalyzes.reSetPos()
            var result = ruleAnalyzes.innerRule("{$.") { getString(it) }
            if (result.isEmpty()) {
                runCatching {
                    val ob = ctx.read<Any>(rule)
                    result = if (ob is List<*>) ob.joinToString("\n") else ob?.toString().orEmpty()
                }
            }
            return result
        } else {
            val textList = ArrayList<String>()
            for (rl in rules) {
                val temp = getString(rl)
                if (!temp.isNullOrEmpty()) {
                    textList.add(temp)
                    if (ruleAnalyzes.elementsType == "||") break
                }
            }
            return textList.joinToString("\n")
        }
    }

    fun getStringList(rule: String): List<String> {
        val result = ArrayList<String>()
        if (rule.isEmpty()) return result
        val ruleAnalyzes = RuleAnalyzer(rule, true)
        val rules = ruleAnalyzes.splitRule("&&", "||", "%%")

        if (rules.size == 1) {
            ruleAnalyzes.reSetPos()
            val st = ruleAnalyzes.innerRule("{$.") { getString(it) }
            if (st.isEmpty()) {
                runCatching {
                    val obj = ctx.read<Any>(rule)
                    if (obj is List<*>) {
                        for (o in obj) if (o != null) result.add(o.toString())
                    } else if (obj != null) {
                        result.add(obj.toString())
                    }
                }
            } else {
                result.add(st)
            }
            return result
        } else {
            val results = ArrayList<List<String>>()
            for (rl in rules) {
                val temp = getStringList(rl)
                if (temp.isNotEmpty()) {
                    results.add(temp)
                    if (ruleAnalyzes.elementsType == "||") break
                }
            }
            if (results.isNotEmpty()) {
                if ("%%" == ruleAnalyzes.elementsType) {
                    for (i in results[0].indices) {
                        for (temp in results) {
                            if (i < temp.size) result.add(temp[i])
                        }
                    }
                } else {
                    for (temp in results) result.addAll(temp)
                }
            }
            return result
        }
    }

    fun getObject(rule: String): Any? = runCatching { ctx.read<Any>(rule) }.getOrNull()

    fun getList(rule: String): ArrayList<Any>? {
        val result = ArrayList<Any>()
        if (rule.isEmpty()) return result
        val ruleAnalyzes = RuleAnalyzer(rule, true)
        val rules = ruleAnalyzes.splitRule("&&", "||", "%%")
        if (rules.size == 1) {
            return runCatching {
                val raw = ctx.read<Any>(rules[0])
                when (raw) {
                    is ArrayList<*> -> ArrayList(raw.filterNotNull())
                    is List<*> -> ArrayList(raw.filterNotNull())
                    null -> null
                    else -> arrayListOf(raw)
                }
            }.getOrNull()
        } else {
            val results = ArrayList<ArrayList<*>>()
            for (rl in rules) {
                val temp = getList(rl)
                if (!temp.isNullOrEmpty()) {
                    results.add(temp)
                    if (ruleAnalyzes.elementsType == "||") break
                }
            }
            if (results.isNotEmpty()) {
                if ("%%" == ruleAnalyzes.elementsType) {
                    for (i in 0 until results[0].size) {
                        for (temp in results) {
                            if (i < temp.size) temp[i]?.let { result.add(it) }
                        }
                    }
                } else {
                    for (temp in results) {
                        temp.filterNotNullTo(result)
                    }
                }
            }
        }
        return result
    }
}
