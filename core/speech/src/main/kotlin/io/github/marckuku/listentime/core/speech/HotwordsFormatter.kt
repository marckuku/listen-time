package io.github.marckuku.listentime.core.speech

import java.io.File
import java.util.Locale

/**
 * Formats an album's [GlossaryEntry] list into a pretokenized hotwords string accepted by
 * sherpa-onnx's `OfflineRecognizer.createStream(hotwords)` for SentencePiece-tokenized
 * Zipformer Transducer models (e.g. X-ASR zh-en-punct).
 *
 * Every emitted line starts with the SentencePiece word-start marker (`\u2581`) and only uses
 * tokens verified present in the model's `tokens.txt`, guaranteeing sherpa-onnx takes its
 * pretokenized fast path with zero `<unk>` failures and without requiring a separate BPE vocab.
 */
internal class HotwordsFormatter(
    private val vocab: Set<String>,
) {
    fun format(entries: List<GlossaryEntry>): String {
        if (entries.isEmpty() || vocab.isEmpty()) return ""

        val deduped = LinkedHashMap<String, GlossaryEntry>()
        for (entry in entries) {
            val term = entry.term.trim()
            if (term.length !in MinTermLength..MaxTermLength) continue
            val existing = deduped[term]
            if (existing == null || (entry.strict && !existing.strict)) {
                deduped[term] = entry.copy(term = term)
            }
        }
        if (deduped.isEmpty()) return ""

        // Keep longer / strict proper nouns first when truncating very large glossaries.
        val prioritized = deduped.values
            .sortedByDescending { priorityOf(it) }

        val lines = ArrayList<String>(minOf(prioritized.size, MaxHotwords))
        for (entry in prioritized) {
            if (lines.size >= MaxHotwords) break
            val tokens = tokenize(entry.term) ?: continue
            if (tokens.isEmpty() || !tokens.first().startsWith(WordStart)) continue
            if (tokens.any { !isSafeToken(it) }) continue
            val boost = if (entry.term.length >= 3 || entry.strict) StrongBoost else GentleBoost
            lines += "${tokens.joinToString(" ")} $boost"
        }
        return lines.joinToString("/")
    }

    internal fun tokenize(term: String): List<String>? {
        val result = ArrayList<String>(term.length)
        var i = 0
        while (i < term.length) {
            val ch = term[i]
            if (ch.isWhitespace()) {
                i++
                continue
            }
            if (isAsciiLetter(ch)) {
                val start = i
                while (i < term.length && isAsciiLetter(term[i])) i++
                val word = term.substring(start, i)
                val pieces = tokenizeAsciiWord(word) ?: return null
                result.addAll(pieces)
            } else {
                val withMarker = "$WordStart$ch"
                val token = when {
                    withMarker in vocab -> withMarker
                    ch.toString() in vocab -> ch.toString()
                    else -> return null
                }
                result += token
                i++
            }
        }
        return result.takeIf { it.isNotEmpty() }
    }

    private fun tokenizeAsciiWord(word: String): List<String>? {
        val pieces = ArrayList<String>(word.length)
        var pos = 0

        val startMatch = longestPiece(word, start = 0, prefix = WordStart.toString())
        if (startMatch != null) {
            pieces += startMatch.first
            pos = startMatch.second
        } else if (WordStartString in vocab) {
            pieces += WordStartString
        } else {
            return null
        }

        while (pos < word.length) {
            val next = longestPiece(word, start = pos, prefix = "") ?: return null
            pieces += next.first
            pos = next.second
        }
        return pieces
    }

    private fun longestPiece(word: String, start: Int, prefix: String): Pair<String, Int>? {
        for (end in word.length downTo start + 1) {
            val slice = word.substring(start, end)
            val exact = "$prefix$slice"
            if (exact in vocab) return exact to end
            val lower = "$prefix${slice.lowercase(Locale.ROOT)}"
            if (lower != exact && lower in vocab) return lower to end
        }
        return null
    }

    private fun priorityOf(entry: GlossaryEntry): Int = when {
        entry.term.length >= 3 -> 2
        entry.strict -> 1
        else -> 0
    }

    private fun isSafeToken(token: String): Boolean {
        if (token.isEmpty() || token !in vocab) return false
        val first = token[0]
        if (first == ':' || first == '#' || first == '@') return false
        return token.none { it == '/' || it.isWhitespace() }
    }

    private fun isAsciiLetter(ch: Char): Boolean = ch in 'A'..'Z' || ch in 'a'..'z'

    companion object {
        private const val WordStart = '\u2581'
        private const val WordStartString = "\u2581"
        private const val MinTermLength = 2
        private const val MaxTermLength = 20
        private const val MaxHotwords = 100
        private const val GentleBoost = ":1.5"
        private const val StrongBoost = ":2.0"

        fun fromTokensFile(file: File): HotwordsFormatter {
            val vocab = HashSet<String>(6000)
            file.forEachLine(Charsets.UTF_8) { line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty()) return@forEachLine
                val space = trimmed.indexOfAny(charArrayOf(' ', '\t'))
                val token = if (space > 0) trimmed.substring(0, space) else trimmed
                if (token.isNotEmpty()) vocab += token
            }
            return HotwordsFormatter(vocab)
        }
    }
}
