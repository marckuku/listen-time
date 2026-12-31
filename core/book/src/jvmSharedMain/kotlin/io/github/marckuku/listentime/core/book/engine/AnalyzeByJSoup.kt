package io.github.marckuku.listentime.core.book.engine

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import org.jsoup.select.Collector
import org.jsoup.select.Elements
import org.jsoup.select.Evaluator
import org.seimicrawler.xpath.JXNode

/**
 * Legado Jsoup / CSS rule evaluator.
 * Ported rule for rule from the reference implementation; see NOTICE.
 */
internal class AnalyzeByJSoup(doc: Any) {

    companion object {
        private val nullSet = setOf<Element?>(null)
    }

    private var element: Element = parse(doc)

    private fun parse(doc: Any): Element {
        if (doc is Element) return doc
        if (doc is JXNode) {
            return if (doc.isElement) doc.asElement() else Jsoup.parse(doc.toString())
        }
        val text = doc.toString()
        runCatching {
            if (text.trimStart().startsWith("<?xml", true)) {
                return Jsoup.parse(text, "", Parser.xmlParser())
            }
        }
        return Jsoup.parse(text)
    }

    fun getElements(rule: String): Elements = getElements(element, rule)

    fun getString(ruleStr: String): String? {
        if (ruleStr.isEmpty()) return null
        val list = getStringList(ruleStr)
        if (list.isEmpty()) return null
        return if (list.size == 1) list.first() else list.joinToString("\n")
    }

    fun getString0(ruleStr: String): String =
        getStringList(ruleStr).firstOrNull().orEmpty()

    fun getStringList(ruleStr: String): List<String> {
        val textS = ArrayList<String>()
        if (ruleStr.isEmpty()) return textS

        val sourceRule = SourceRule(ruleStr)
        if (sourceRule.elementsRule.isEmpty()) {
            textS.add(element.data())
        } else {
            val ruleAnalyzes = RuleAnalyzer(sourceRule.elementsRule)
            val ruleStrS = ruleAnalyzes.splitRule("&&", "||", "%%")
            val results = ArrayList<List<String>>()
            for (ruleStrX in ruleStrS) {
                val temp: ArrayList<String>? = if (sourceRule.isCss) {
                    val lastIndex = ruleStrX.lastIndexOf('@')
                    if (lastIndex > 0) {
                        getResultLast(
                            element.select(ruleStrX.substring(0, lastIndex)),
                            ruleStrX.substring(lastIndex + 1),
                        )
                    } else {
                        getResultLast(element.select(ruleStrX), "text")
                    }
                } else {
                    getResultList(ruleStrX)
                }
                if (!temp.isNullOrEmpty()) {
                    results.add(temp)
                    if (ruleAnalyzes.elementsType == "||") break
                }
            }
            if (results.isNotEmpty()) {
                if ("%%" == ruleAnalyzes.elementsType) {
                    for (i in results[0].indices) {
                        for (temp in results) {
                            if (i < temp.size) textS.add(temp[i])
                        }
                    }
                } else {
                    for (temp in results) textS.addAll(temp)
                }
            }
        }
        return textS
    }

    private fun getElements(temp: Element?, rule: String): Elements {
        if (temp == null || rule.isEmpty()) return Elements()
        val elements = Elements()
        val sourceRule = SourceRule(rule)
        val ruleAnalyzes = RuleAnalyzer(sourceRule.elementsRule)
        val ruleStrS = ruleAnalyzes.splitRule("&&", "||", "%%")
        val elementsList = ArrayList<Elements>()

        if (sourceRule.isCss) {
            for (ruleStr in ruleStrS) {
                val tempS = runCatching { temp.select(ruleStr) }.getOrElse { Elements() }
                elementsList.add(tempS)
                if (tempS.size > 0 && ruleAnalyzes.elementsType == "||") break
            }
        } else {
            for (ruleStr in ruleStrS) {
                val rsRule = RuleAnalyzer(ruleStr)
                rsRule.trim()
                val rs = rsRule.splitRule("@")
                val el = if (rs.size > 1) {
                    val acc = Elements()
                    acc.add(temp)
                    for (rl in rs) {
                        val es = Elements()
                        for (et in acc) es.addAll(getElements(et, rl))
                        acc.clear()
                        acc.addAll(es)
                    }
                    acc
                } else {
                    ElementsSingle().getElementsSingle(temp, ruleStr)
                }
                elementsList.add(el)
                if (el.size > 0 && ruleAnalyzes.elementsType == "||") break
            }
        }

        if (elementsList.isNotEmpty()) {
            if ("%%" == ruleAnalyzes.elementsType) {
                for (i in 0 until elementsList[0].size) {
                    for (es in elementsList) {
                        if (i < es.size) elements.add(es[i])
                    }
                }
            } else {
                for (es in elementsList) elements.addAll(es)
            }
        }
        return elements
    }

    private fun getResultList(ruleStr: String): ArrayList<String>? {
        if (ruleStr.isEmpty()) return null
        var elements = Elements()
        elements.add(element)
        val rule = RuleAnalyzer(ruleStr)
        rule.trim()
        val rules = rule.splitRule("@")
        val last = rules.size - 1
        for (i in 0 until last) {
            val es = Elements()
            for (elt in elements) {
                es.addAll(ElementsSingle().getElementsSingle(elt, rules[i]))
            }
            elements.clear()
            elements = es
        }
        return if (elements.isEmpty()) null else getResultLast(elements, rules[last])
    }

    private fun getResultLast(elements: Elements, lastRule: String): ArrayList<String> {
        val textS = ArrayList<String>()
        when (lastRule.trim()) {
            "text" -> for (el in elements) {
                val text = el.text()
                if (text.isNotEmpty()) textS.add(text)
            }

            "textNodes" -> for (el in elements) {
                val tn = ArrayList<String>()
                for (item in el.textNodes()) {
                    val text = item.text().trim { it <= ' ' }
                    if (text.isNotEmpty()) tn.add(text)
                }
                if (tn.isNotEmpty()) textS.add(tn.joinToString("\n"))
            }

            "ownText" -> for (el in elements) {
                val text = el.ownText()
                if (text.isNotEmpty()) textS.add(text)
            }

            "html" -> {
                val clone = elements.clone()
                clone.select("script").remove()
                clone.select("style").remove()
                val html = clone.outerHtml()
                if (html.isNotEmpty()) textS.add(html)
            }

            "all" -> textS.add(elements.outerHtml())

            else -> {
                val attr = lastRule.trim()
                for (el in elements) {
                    val value = el.attr(attr)
                    if (value.isBlank() || textS.contains(value)) continue
                    textS.add(value)
                }
            }
        }
        return textS
    }

    @Suppress("UNCHECKED_CAST")
    private data class ElementsSingle(
        var split: Char = '.',
        var beforeRule: String = "",
        val indexDefault: MutableList<Int> = mutableListOf(),
        val indexes: MutableList<Any> = mutableListOf(),
    ) {
        fun getElementsSingle(temp: Element, rule: String): Elements {
            findIndexSet(rule)
            var elements = if (beforeRule.isEmpty()) {
                temp.children()
            } else {
                val rules = beforeRule.split(".")
                runCatching {
                    when (rules[0]) {
                        "children" -> temp.children()
                        "class" -> if (rules.size > 1) temp.getElementsByClass(rules[1]) else Elements()
                        "tag" -> if (rules.size > 1) temp.getElementsByTag(rules[1]) else Elements()
                        "id" -> if (rules.size > 1) Collector.collect(Evaluator.Id(rules[1]), temp) else Elements()
                        "text" -> if (rules.size > 1) temp.getElementsContainingOwnText(rules[1]) else Elements()
                        else -> temp.select(beforeRule)
                    }
                }.getOrElse { Elements() }
            }

            val len = elements.size
            val lastIndexes = (indexDefault.size - 1).takeIf { it != -1 } ?: (indexes.size - 1)
            val indexSet = LinkedHashSet<Int>()

            if (indexes.isEmpty()) {
                for (ix in lastIndexes downTo 0) {
                    val it = indexDefault[ix]
                    if (it in 0 until len) indexSet.add(it)
                    else if (it < 0 && len >= -it) indexSet.add(it + len)
                }
            } else {
                for (ix in lastIndexes downTo 0) {
                    if (indexes[ix] is Triple<*, *, *>) {
                        val (startX, endX, stepX) = indexes[ix] as Triple<Int?, Int?, Int>
                        var start = startX ?: 0
                        if (start < 0) start += len
                        var end = endX ?: (len - 1)
                        if (end < 0) end += len
                        if ((start < 0 && end < 0) || (start >= len && end >= len)) continue
                        start = start.coerceIn(0, (len - 1).coerceAtLeast(0))
                        end = end.coerceIn(0, (len - 1).coerceAtLeast(0))
                        if (start == end || stepX >= len) {
                            indexSet.add(start)
                            continue
                        }
                        val step = if (stepX > 0) stepX else if (-stepX < len) stepX + len else 1
                        indexSet.addAll(if (end > start) start..end step step else start downTo end step step)
                    } else {
                        val it = indexes[ix] as Int
                        if (it in 0 until len) indexSet.add(it)
                        else if (it < 0 && len >= -it) indexSet.add(it + len)
                    }
                }
            }

            if (split == '!') {
                for (pcInt in indexSet) elements[pcInt] = null
                elements.removeAll(nullSet)
            } else if (split == '.') {
                val es = Elements()
                for (pcInt in indexSet) es.add(elements[pcInt])
                elements = es
            }
            return elements
        }

        private fun findIndexSet(rule: String) {
            val rus = rule.trim { it <= ' ' }
            if (rus.isEmpty()) {
                split = ' '
                beforeRule = ""
                return
            }
            var len = rus.length
            var curInt: Int?
            var curMinus = false
            val curList = mutableListOf<Int?>()
            var l = ""

            val head = rus.last() == ']'
            if (head) {
                len--
                while (len-- >= 0) {
                    var rl = rus[len]
                    if (rl == ' ') continue
                    if (rl in '0'..'9') l = rl + l
                    else if (rl == '-') curMinus = true
                    else {
                        curInt = if (l.isEmpty()) null else if (curMinus) -l.toInt() else l.toInt()
                        when (rl) {
                            ':' -> curList.add(curInt)
                            else -> {
                                if (curList.isEmpty()) {
                                    if (curInt == null) break
                                    indexes.add(curInt)
                                } else {
                                    indexes.add(
                                        Triple(
                                            curInt,
                                            curList.last(),
                                            if (curList.size == 2) curList.first() ?: 1 else 1,
                                        ),
                                    )
                                    curList.clear()
                                }
                                if (rl == '!') {
                                    split = '!'
                                    do {
                                        if (len <= 0) break
                                        rl = rus[--len]
                                    } while (len > 0 && rl == ' ')
                                }
                                if (rl == '[') {
                                    beforeRule = rus.substring(0, len)
                                    return
                                }
                                if (rl != ',') break
                            }
                        }
                        l = ""
                        curMinus = false
                    }
                }
            } else {
                while (len-- >= 0) {
                    val rl = rus[len]
                    if (rl == ' ') continue
                    if (rl in '0'..'9') l = rl + l
                    else if (rl == '-') curMinus = true
                    else {
                        if ((rl == '!' || rl == '.' || rl == ':') && l.isNotEmpty()) {
                            indexDefault.add(if (curMinus) -l.toInt() else l.toInt())
                            if (rl != ':') {
                                split = rl
                                beforeRule = rus.substring(0, len)
                                return
                            }
                        } else break
                        l = ""
                        curMinus = false
                    }
                }
            }
            split = ' '
            beforeRule = rus
        }
    }

    private inner class SourceRule(ruleStr: String) {
        var isCss = false
        var elementsRule: String = if (ruleStr.startsWith("@CSS:", true)) {
            isCss = true
            ruleStr.substring(5).trim { it <= ' ' }
        } else {
            ruleStr
        }
    }
}
