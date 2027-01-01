package io.github.marckuku.listentime.core.speech

/** Shared HTML-to-plain-text cleaner used by both LLM transcript refinement and album glossary extraction. */
internal object SpeechHtmlCleaner {
    private val ScriptStyleRegex = Regex("""<(script|style)[^>]*>[\s\S]*?</\1>""", RegexOption.IGNORE_CASE)
    private val BreakTagRegex = Regex("""</?(?:p|div|br|li|h\d|tr)[^>]*>""", RegexOption.IGNORE_CASE)
    private val AnyTagRegex = Regex("""<[^>]+>""")
    private val MultiSpaceRegex = Regex("""[ \t]+""")
    private val MultiNewlineRegex = Regex("""\n{3,}""")

    fun stripHtml(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw
            .replace(ScriptStyleRegex, " ")
            .replace(BreakTagRegex, "\n")
            .replace(AnyTagRegex, " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace(MultiSpaceRegex, " ")
            .replace(MultiNewlineRegex, "\n\n")
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
    }
}
