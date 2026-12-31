package io.github.marckuku.listentime.core.book.local

import io.github.marckuku.listentime.core.book.model.BookChapter
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets

data class LocalTxtParseResult(
    val chapters: List<BookChapter>,
    val charsetName: String,
    val resolvedRuleId: String,
    val charCount: Int,
)

/**
 * Streaming, byte-offset-accurate parser and random-access reader for local TXT novels.
 * Handles UTF-8 / UTF-16 / GB18030(GBK) detection, smart chapter splitting and safe paragraph-boundary
 * chunking for oversized or untitled files without loading large files fully into memory.
 */
object LocalTxtParser {
    private const val TXT_URL_PREFIX = "txt://"
    private const val DETECT_SAMPLE_BYTES = 64 * 1024
    private const val AUTO_PROBE_BYTES = 512 * 1024
    private const val MAX_CHAPTER_BYTES = 100 * 1024
    private const val CHUNK_TARGET_BYTES = 32 * 1024
    private const val MAX_LINE_BYTES = 256 * 1024

    private val fileAuthorTag = Regex("""^(.*?)\s*(?:作者|著)\s*[:：]\s*(.+)$""") // ui-text: data
    private val bracketTitleAuthor = Regex("""^《([^》]+)》\s*(?:(?:作者|著)\s*[:：]?\s*)?(.*)$""") // ui-text: data
    private val dashTitleAuthor = Regex("""^(.+?)\s*[-—–_]\s*(.+)$""")

    fun isTxtChapterUrl(url: String): Boolean = url.startsWith(TXT_URL_PREFIX)

    fun parseRange(url: String): Pair<Long, Long>? {
        if (!url.startsWith(TXT_URL_PREFIX)) return null
        val parts = url.removePrefix(TXT_URL_PREFIX).split(':')
        if (parts.size != 2) return null
        val start = parts[0].toLongOrNull() ?: return null
        val end = parts[1].toLongOrNull() ?: return null
        if (start < 0L || end < start) return null
        return start to end
    }

    /** Extracts a clean `(bookTitle, author)` pair from a filename such as `《诡秘之主》作者：爱潜水的乌贼.txt`. */
    fun parseFileNameMeta(displayName: String): Pair<String, String> {
        val stem = displayName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("""\.(txt|epub)$""", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { "Untitled" }

        bracketTitleAuthor.matchEntire(stem)?.let { m ->
            val title = m.groupValues[1].trim()
            val author = cleanAuthor(m.groupValues[2])
            if (title.isNotBlank()) return title to author
        }
        fileAuthorTag.matchEntire(stem)?.let { m ->
            val title = m.groupValues[1].trim().trim('《', '》', '【', '】', '(', ')', '（', '）') // ui-text: data
            val author = cleanAuthor(m.groupValues[2])
            if (title.isNotBlank()) return title to author
        }
        dashTitleAuthor.matchEntire(stem)?.let { m ->
            val left = m.groupValues[1].trim()
            val right = cleanAuthor(m.groupValues[2])
            if (left.isNotBlank() && right.length in 1..20 && !right.all { it.isDigit() }) {
                return left to right
            }
        }
        return stem to ""
    }

    private fun cleanAuthor(raw: String): String = raw
        .trim()
        .replace(Regex("""^(?:作者|著)\s*[:：]?\s*"""), "") // ui-text: data
        .replace(Regex("""[\(\[（【].*?[\)\]）】]$"""), "") // ui-text: data
        .trim()

    /** Detects UTF-8 / UTF-16 BOM, validates strict UTF-8, and falls back to GB18030 for legacy Chinese TXT files. */
    fun detectCharset(file: File): String {
        val sample = ByteArray(DETECT_SAMPLE_BYTES)
        val read = FileInputStream(file).use { it.read(sample) }.coerceAtLeast(0)
        if (read == 0) return StandardCharsets.UTF_8.name()
        if (read >= 3 && sample[0] == 0xEF.toByte() && sample[1] == 0xBB.toByte() && sample[2] == 0xBF.toByte()) {
            return StandardCharsets.UTF_8.name()
        }
        if (read >= 2 && sample[0] == 0xFF.toByte() && sample[1] == 0xFE.toByte()) {
            return StandardCharsets.UTF_16LE.name()
        }
        if (read >= 2 && sample[0] == 0xFE.toByte() && sample[1] == 0xFF.toByte()) {
            return StandardCharsets.UTF_16BE.name()
        }
        // Trim up to 3 trailing bytes in case the fixed sample cut a multi-byte UTF-8 character in half.
        var usable = read
        if (read == DETECT_SAMPLE_BYTES) {
            var trim = 0
            while (usable > 0 && trim < 4 && (sample[usable - 1].toInt() and 0xC0) == 0x80) {
                usable--
                trim++
            }
            if (usable > 0 && (sample[usable - 1].toInt() and 0x80) != 0) {
                usable--
            }
        }
        return if (isValidUtf8(sample, usable)) StandardCharsets.UTF_8.name() else "GB18030"
    }

    private fun isValidUtf8(bytes: ByteArray, length: Int): Boolean {
        val decoder = StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        return runCatching {
            decoder.decode(ByteBuffer.wrap(bytes, 0, length))
            true
        }.getOrDefault(false)
    }

    private fun resolveCharset(name: String?): Charset =
        runCatching { if (name.isNullOrBlank()) StandardCharsets.UTF_8 else Charset.forName(name) }
            .getOrDefault(StandardCharsets.UTF_8)

    private data class HeadingHit(
        val title: String,
        val byteOffset: Long,
        val isVolume: Boolean,
    )

    private data class RawChapterSpan(
        val title: String,
        val start: Long,
        val end: Long,
        val isVolume: Boolean = false,
    )

    /**
     * Parses [file] into byte-indexed [BookChapter]s using [ruleId] (or [customRegex] when [ruleId] is
     * [LocalTxtTocRules.CUSTOM_ID]). [prefaceTitle] and [partTitle] provide localized titles for untitled
     * leading text and fallback chunked chapters.
     */
    fun parseChapters(
        file: File,
        bookUrl: String,
        charsetName: String? = null,
        ruleId: String = LocalTxtTocRules.AUTO_ID,
        customRegex: String? = null,
        prefaceTitle: String = "Preface",
        partTitle: (Int) -> String = { index -> "Part $index" },
    ): LocalTxtParseResult {
        val detectedCharset = charsetName?.takeIf { it.isNotBlank() } ?: detectCharset(file)
        val charset = resolveCharset(detectedCharset)
        val fileLength = file.length()
        if (fileLength <= 0L) {
            return LocalTxtParseResult(emptyList(), detectedCharset, ruleId, 0)
        }

        val (resolvedRuleId, regex, volumeRegex) = resolveRule(file, charset, ruleId, customRegex)
        val hits = ArrayList<HeadingHit>()
        var totalChars = 0

        if (regex != null) {
            scanLines(file, charset) { lineStart, _, text ->
                totalChars += text.length
                val trimmed = text.trim()
                if (trimmed.isNotEmpty() && trimmed.length <= 64 && regex.containsMatchIn(text)) {
                    val isVol = volumeRegex?.containsMatchIn(text) == true
                    hits.add(HeadingHit(trimmed, lineStart, isVol))
                }
            }
        } else {
            scanLines(file, charset) { _, _, text ->
                totalChars += text.length
            }
        }

        val rawSpans = if (hits.isEmpty()) {
            buildChunkSpans(file, charset, 0L, fileLength, partTitle)
        } else {
            val spans = ArrayList<RawChapterSpan>(hits.size + 4)
            val bomOffset = bomLength(file, charset)
            val firstOffset = hits.first().byteOffset
            if (firstOffset > bomOffset) {
                val leadText = readSlice(file, bomOffset, firstOffset, charset).trim()
                if (leadText.length >= 20) {
                    spans.addAll(splitOversizedSpan(file, charset, prefaceTitle, bomOffset, firstOffset))
                }
            }
            for (i in hits.indices) {
                val cur = hits[i]
                val nextOffset = if (i + 1 < hits.size) hits[i + 1].byteOffset else fileLength
                if (cur.isVolume) {
                    val bodyBetween = readSlice(file, cur.byteOffset, nextOffset, charset)
                        .substringAfter('\n', "")
                        .trim()
                    if (bodyBetween.length < 40) {
                        spans.add(RawChapterSpan(cur.title, cur.byteOffset, nextOffset, isVolume = true))
                        continue
                    }
                }
                spans.addAll(splitOversizedSpan(file, charset, cur.title, cur.byteOffset, nextOffset))
            }
            spans
        }

        val chapters = rawSpans.mapIndexed { idx, span ->
            BookChapter(
                url = "$TXT_URL_PREFIX${span.start}:${span.end}",
                title = span.title,
                index = idx,
                bookUrl = bookUrl,
                isVolume = span.isVolume,
            )
        }
        return LocalTxtParseResult(
            chapters = chapters,
            charsetName = detectedCharset,
            resolvedRuleId = if (hits.isEmpty() && ruleId == LocalTxtTocRules.AUTO_ID) LocalTxtTocRules.CHUNK_ID else resolvedRuleId,
            charCount = totalChars,
        )
    }

    /** Fast scan returning estimated chapter count for each preset rule, used by the re-split sheet. */
    fun previewRuleCounts(file: File, charsetName: String? = null): Map<String, Int> {
        val charset = resolveCharset(charsetName ?: detectCharset(file))
        val fileLength = file.length()
        if (fileLength <= 0L) return emptyMap()
        val compiled = LocalTxtTocRules.autoCandidates.map { it.id to Regex(it.regex) }
        val counts = LinkedHashMap<String, Int>()
        for ((id, _) in compiled) counts[id] = 0
        scanLines(file, charset) { _, _, text ->
            val trimmed = text.trim()
            if (trimmed.isNotEmpty() && trimmed.length <= 64) {
                for ((id, rx) in compiled) {
                    if (rx.containsMatchIn(text)) {
                        counts[id] = (counts[id] ?: 0) + 1
                    }
                }
            }
        }
        val chunkCount = ((fileLength + CHUNK_TARGET_BYTES - 1L) / CHUNK_TARGET_BYTES).toInt().coerceAtLeast(1)
        val bestAuto = compiled.maxByOrNull { counts[it.first] ?: 0 }?.let { counts[it.first] ?: 0 } ?: 0
        val out = LinkedHashMap<String, Int>()
        out[LocalTxtTocRules.AUTO_ID] = if (bestAuto > 0) bestAuto else chunkCount
        for ((id, _) in compiled) out[id] = counts[id] ?: 0
        out[LocalTxtTocRules.CHUNK_ID] = chunkCount
        return out
    }

    /** Reads one chapter slice directly from [file] by its encoded byte offset. */
    fun readChapter(file: File, chapter: BookChapter, charsetName: String? = null): String {
        val (start, end) = parseRange(chapter.url) ?: return ""
        val charset = resolveCharset(charsetName)
        val raw = readSlice(file, start, end, charset)
        return cleanChapterBody(raw, chapter.title)
    }

    private fun resolveRule(
        file: File,
        charset: Charset,
        ruleId: String,
        customRegex: String?,
    ): Triple<String, Regex?, Regex?> {
        if (ruleId == LocalTxtTocRules.CHUNK_ID) {
            return Triple(LocalTxtTocRules.CHUNK_ID, null, null)
        }
        if (ruleId == LocalTxtTocRules.CUSTOM_ID) {
            val pattern = customRegex?.trim().orEmpty()
            if (pattern.isEmpty()) return Triple(LocalTxtTocRules.CHUNK_ID, null, null)
            val compiled = runCatching { Regex(pattern) }.getOrNull()
                ?: return Triple(LocalTxtTocRules.CHUNK_ID, null, null)
            return Triple(LocalTxtTocRules.CUSTOM_ID, compiled, null)
        }
        if (ruleId != LocalTxtTocRules.AUTO_ID) {
            val preset = LocalTxtTocRules.byId(ruleId)
            if (preset != null) {
                return Triple(
                    preset.id,
                    Regex(preset.regex),
                    preset.volumeRegex?.let { Regex(it) },
                )
            }
        }
        // Auto-probe first 512 KB to pick the strongest chapter pattern.
        val probeCounts = IntArray(LocalTxtTocRules.autoCandidates.size)
        val compiled = LocalTxtTocRules.autoCandidates.map { Regex(it.regex) }
        scanLines(file, charset, maxBytes = AUTO_PROBE_BYTES.toLong()) { _, _, text ->
            val trimmed = text.trim()
            if (trimmed.isNotEmpty() && trimmed.length <= 64) {
                for (i in compiled.indices) {
                    if (compiled[i].containsMatchIn(text)) probeCounts[i]++
                }
            }
        }
        // Prefer cn_classic if it has reasonable hits (at least 2 hits, or >= half the top hit count).
        val bestIdx = probeCounts.indices.maxByOrNull { probeCounts[it] } ?: 0
        val chosenIdx = when {
            probeCounts[0] >= 2 && probeCounts[0] * 2 >= probeCounts[bestIdx] -> 0
            probeCounts[bestIdx] > 0 -> bestIdx
            else -> -1
        }
        return if (chosenIdx < 0) {
            Triple(LocalTxtTocRules.CHUNK_ID, null, null)
        } else {
            val preset = LocalTxtTocRules.autoCandidates[chosenIdx]
            Triple(
                preset.id,
                compiled[chosenIdx],
                preset.volumeRegex?.let { Regex(it) },
            )
        }
    }

    private fun buildChunkSpans(
        file: File,
        charset: Charset,
        start: Long,
        end: Long,
        partTitle: (Int) -> String,
    ): List<RawChapterSpan> {
        val result = ArrayList<RawChapterSpan>()
        val bom = if (start == 0L) bomLength(file, charset) else start
        var chunkStart = bom
        var lastGoodBreak = bom
        var partNum = 1
        scanLines(file, charset, startOffset = bom, endOffset = end) { _, lineEnd, _ ->
            if (lineEnd - chunkStart >= CHUNK_TARGET_BYTES) {
                val splitAt = if (lastGoodBreak > chunkStart) lastGoodBreak else lineEnd
                result.add(RawChapterSpan(partTitle(partNum++), chunkStart, splitAt))
                chunkStart = splitAt
            }
            lastGoodBreak = lineEnd
        }
        if (chunkStart < end) {
            result.add(RawChapterSpan(partTitle(partNum), chunkStart, end))
        }
        return result
    }

    private fun splitOversizedSpan(
        file: File,
        charset: Charset,
        title: String,
        start: Long,
        end: Long,
    ): List<RawChapterSpan> {
        if (end - start <= MAX_CHAPTER_BYTES) {
            return listOf(RawChapterSpan(title, start, end))
        }
        val parts = ArrayList<RawChapterSpan>()
        var chunkStart = start
        var lastBreak = start
        var partIdx = 1
        scanLines(file, charset, startOffset = start, endOffset = end) { _, lineEnd, _ ->
            if (lineEnd - chunkStart >= CHUNK_TARGET_BYTES) {
                val splitAt = if (lastBreak > chunkStart) lastBreak else lineEnd
                val label = if (partIdx == 1) title else "$title ($partIdx)"
                parts.add(RawChapterSpan(label, chunkStart, splitAt))
                partIdx++
                chunkStart = splitAt
            }
            lastBreak = lineEnd
        }
        if (chunkStart < end) {
            val label = if (partIdx == 1) title else "$title ($partIdx)"
            parts.add(RawChapterSpan(label, chunkStart, end))
        }
        return parts
    }

    private fun bomLength(file: File, charset: Charset): Long {
        val head = ByteArray(3)
        val n = FileInputStream(file).use { it.read(head) }
        return when {
            charset == StandardCharsets.UTF_8 && n >= 3 &&
                head[0] == 0xEF.toByte() && head[1] == 0xBB.toByte() && head[2] == 0xBF.toByte() -> 3L
            (charset == StandardCharsets.UTF_16LE && n >= 2 && head[0] == 0xFF.toByte() && head[1] == 0xFE.toByte()) ||
                (charset == StandardCharsets.UTF_16BE && n >= 2 && head[0] == 0xFE.toByte() && head[1] == 0xFF.toByte()) -> 2L
            else -> 0L
        }
    }

    /**
     * Streams lines directly from raw bytes so every reported `(lineStart, lineEnd)` offset is exact for
     * UTF-8, GB18030, UTF-16LE and UTF-16BE.
     */
    private fun scanLines(
        file: File,
        charset: Charset,
        startOffset: Long = 0L,
        endOffset: Long = file.length(),
        maxBytes: Long = Long.MAX_VALUE,
        onLine: (lineStart: Long, lineEnd: Long, text: String) -> Unit,
    ) {
        val isUtf16Le = charset == StandardCharsets.UTF_16LE
        val isUtf16Be = charset == StandardCharsets.UTF_16BE
        val twoByte = isUtf16Le || isUtf16Be
        val effectiveStart = if (startOffset == 0L) bomLength(file, charset) else startOffset
        val limit = minOf(endOffset, effectiveStart + maxBytes)
        if (effectiveStart >= limit) return

        BufferedInputStream(FileInputStream(file), 64 * 1024).use { bis ->
            var skipped = 0L
            while (skipped < effectiveStart) {
                val s = bis.skip(effectiveStart - skipped)
                if (s <= 0L) break
                skipped += s
            }
            var pos = effectiveStart
            var lineStart = effectiveStart
            val lineBuf = ByteArrayOutputStream(256)
            val ioBuf = ByteArray(64 * 1024)

            while (pos < limit) {
                val want = minOf(ioBuf.size.toLong(), limit - pos).toInt()
                val n = bis.read(ioBuf, 0, want)
                if (n <= 0) break
                var i = 0
                while (i < n) {
                    if (twoByte && i + 1 < n) {
                        val b0 = ioBuf[i]
                        val b1 = ioBuf[i + 1]
                        pos += 2
                        i += 2
                        val isLf = (isUtf16Le && b0 == 0x0A.toByte() && b1 == 0x00.toByte()) ||
                            (isUtf16Be && b0 == 0x00.toByte() && b1 == 0x0A.toByte())
                        if (isLf || lineBuf.size() >= MAX_LINE_BYTES) {
                            val text = String(lineBuf.toByteArray(), charset).trimEnd('\r')
                            onLine(lineStart, pos, text)
                            lineBuf.reset()
                            lineStart = pos
                        } else {
                            lineBuf.write(b0.toInt())
                            lineBuf.write(b1.toInt())
                        }
                    } else {
                        val b = ioBuf[i]
                        pos++
                        i++
                        if (b == 0x0A.toByte() || lineBuf.size() >= MAX_LINE_BYTES) {
                            val text = String(lineBuf.toByteArray(), charset).trimEnd('\r')
                            onLine(lineStart, pos, text)
                            lineBuf.reset()
                            lineStart = pos
                        } else {
                            lineBuf.write(b.toInt())
                        }
                    }
                }
            }
            if (lineBuf.size() > 0) {
                val text = String(lineBuf.toByteArray(), charset).trimEnd('\r')
                onLine(lineStart, pos, text)
            }
        }
    }

    private fun readSlice(file: File, start: Long, end: Long, charset: Charset): String {
        val safeStart = start.coerceAtLeast(0L)
        val safeEnd = end.coerceAtMost(file.length())
        val len = (safeEnd - safeStart).toInt()
        if (len <= 0) return ""
        val bytes = ByteArray(len)
        RandomAccessFile(file, "r").use { raf ->
            raf.seek(safeStart)
            raf.readFully(bytes)
        }
        return String(bytes, charset).removePrefix("\uFEFF")
    }

    private fun cleanChapterBody(raw: String, title: String): String {
        val lines = raw
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .split('\n')
        val out = ArrayList<String>(lines.size)
        val cleanTitle = title.trim()
        var skippedTitle = false
        for (line in lines) {
            val trimmed = line.trim().trim('\u3000')
            if (trimmed.isEmpty()) continue
            if (!skippedTitle && out.isEmpty() && cleanTitle.isNotEmpty() && trimmed == cleanTitle) {
                skippedTitle = true
                continue
            }
            out.add(trimmed)
        }
        return out.joinToString("\n")
    }
}
