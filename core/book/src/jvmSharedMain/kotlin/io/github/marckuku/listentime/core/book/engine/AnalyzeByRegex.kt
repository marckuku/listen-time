package io.github.marckuku.listentime.core.book.engine

import java.util.regex.Pattern

/**
 * Legado regex-chain rule evaluator (`:regex` / `@regex:`).
 * Ported rule for rule from the reference implementation; see NOTICE.
 */
internal object AnalyzeByRegex {

    fun getElement(res: String, regs: Array<String>, index: Int = 0): List<String>? {
        var vIndex = index
        val resM = Pattern.compile(regs[vIndex]).matcher(res)
        if (!resM.find()) return null
        if (vIndex + 1 == regs.size) {
            val info = ArrayList<String>()
            for (groupIndex in 0..resM.groupCount()) {
                info.add(resM.group(groupIndex) ?: "")
            }
            return info
        }
        val result = StringBuilder()
        do {
            result.append(resM.group())
        } while (resM.find())
        return getElement(result.toString(), regs, ++vIndex)
    }

    fun getElements(res: String, regs: Array<String>, index: Int = 0): List<List<String>> {
        var vIndex = index
        val resM = Pattern.compile(regs[vIndex]).matcher(res)
        if (!resM.find()) return emptyList()
        if (vIndex + 1 == regs.size) {
            val books = ArrayList<List<String>>()
            do {
                val info = ArrayList<String>()
                for (groupIndex in 0..resM.groupCount()) {
                    info.add(resM.group(groupIndex) ?: "")
                }
                books.add(info)
            } while (resM.find())
            return books
        }
        val result = StringBuilder()
        do {
            result.append(resM.group())
        } while (resM.find())
        return getElements(result.toString(), regs, ++vIndex)
    }
}
