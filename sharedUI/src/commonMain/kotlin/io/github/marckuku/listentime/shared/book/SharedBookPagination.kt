package io.github.marckuku.listentime.shared.book

import kotlin.math.max
import kotlin.math.roundToInt

/** One rendered paragraph slice inside a reader page. */
data class ReaderPageParagraph(
    val paragraphIndex: Int,
    val text: String,
    val isParagraphStart: Boolean,
)

/** One single page computed for paged / two-page spread reading. */
data class ReaderTextPage(
    val pageIndex: Int,
    val showChapterTitle: Boolean,
    val paragraphs: List<ReaderPageParagraph>,
    val firstParagraphIndex: Int,
    val lastParagraphIndex: Int,
)

/** Normalizes raw or purified chapter text into clean non-empty paragraphs. */
fun splitChapterParagraphs(body: String): List<String> = body
    .replace("\r\n", "\n")
    .split('\n')
    .map { line ->
        line.trim { ch ->
            ch <= ' ' || ch == '\u3000' || ch == '\u200B' || ch == '\uFEFF'
        }
    }
    .filter { it.isNotEmpty() }

/**
 * Deterministic viewport-aware paginator shared across compact single-page and desktop/tablet two-page spreads.
 * Computes stable visual-unit line budgets for CJK & Latin mixed text so pages never overflow or clip,
 * and allows exact page lookup from a reading progress or narration paragraph index.
 */
fun paginateChapterParagraphs(
    paragraphs: List<String>,
    columnWidthDp: Float,
    columnHeightDp: Float,
    fontSizeSp: Float,
    lineHeightMultiplier: Float,
    paragraphSpacingDp: Float,
    paragraphIndent: Int,
): List<ReaderTextPage> {
    if (paragraphs.isEmpty()) {
        return listOf(
            ReaderTextPage(
                pageIndex = 0,
                showChapterTitle = true,
                paragraphs = emptyList(),
                firstParagraphIndex = 0,
                lastParagraphIndex = 0,
            ),
        )
    }

    val safeWidth = columnWidthDp.coerceAtLeast(180f)
    val safeHeight = columnHeightDp.coerceAtLeast(220f)
    val safeFont = fontSizeSp.coerceIn(12f, 36f)
    val lineHeightDp = (safeFont * lineHeightMultiplier.coerceIn(1.2f, 2.5f)).coerceAtLeast(safeFont * 1.25f)
    // Reserve ~4% safety margin for kerning/wrapping variance across fonts.
    val unitsPerLine = ((safeWidth * 0.94f) / safeFont).coerceAtLeast(10f)
    val maxLinesNormal = max(4, (safeHeight / lineHeightDp).toInt())
    val titleReserveLines = 2.6f
    val paragraphGapLines = (paragraphSpacingDp / lineHeightDp).coerceIn(0.2f, 2.0f)

    val pages = ArrayList<ReaderTextPage>()
    var currentItems = ArrayList<ReaderPageParagraph>()
    var usedLines = titleReserveLines
    var isFirstPage = true

    fun flushPage() {
        val firstIdx = currentItems.firstOrNull()?.paragraphIndex ?: 0
        val lastIdx = currentItems.lastOrNull()?.paragraphIndex ?: firstIdx
        pages.add(
            ReaderTextPage(
                pageIndex = pages.size,
                showChapterTitle = isFirstPage,
                paragraphs = currentItems,
                firstParagraphIndex = firstIdx,
                lastParagraphIndex = lastIdx,
            ),
        )
        currentItems = ArrayList()
        usedLines = 0f
        isFirstPage = false
    }

    for ((paraIndex, rawParagraph) in paragraphs.withIndex()) {
        var remaining = rawParagraph
        var isStart = true
        while (remaining.isNotEmpty()) {
            val gapBefore = if (currentItems.isEmpty()) 0f else paragraphGapLines
            val availableLines = (maxLinesNormal - usedLines - gapBefore).toInt()
            if (availableLines < 1 && currentItems.isNotEmpty()) {
                flushPage()
                continue
            }
            val effectiveLines = max(1, availableLines)
            val indentUnits = if (isStart) paragraphIndent.coerceIn(0, 4).toFloat() else 0f
            val cut = findFittingPrefixLength(
                text = remaining,
                maxLines = effectiveLines,
                unitsPerLine = unitsPerLine,
                firstLineIndentUnits = indentUnits,
            )
            val slice = remaining.substring(0, cut).trimEnd()
            if (slice.isNotEmpty()) {
                val linesTaken = estimateWrappedLines(slice, unitsPerLine, indentUnits)
                usedLines += gapBefore + linesTaken
                currentItems.add(
                    ReaderPageParagraph(
                        paragraphIndex = paraIndex,
                        text = slice,
                        isParagraphStart = isStart,
                    ),
                )
            }
            remaining = remaining.substring(cut).trimStart()
            isStart = false
            if (remaining.isNotEmpty()) {
                flushPage()
            }
        }
    }

    if (currentItems.isNotEmpty() || pages.isEmpty()) {
        flushPage()
    }
    return pages
}

/** Finds the page index that contains [paragraphIndex], falling back to the nearest valid page. */
fun findPageForParagraph(pages: List<ReaderTextPage>, paragraphIndex: Int): Int {
    if (pages.isEmpty()) return 0
    val exact = pages.indexOfFirst { page ->
        page.paragraphs.any { it.paragraphIndex == paragraphIndex }
    }
    if (exact >= 0) return exact
    val nearest = pages.indexOfLast { it.firstParagraphIndex <= paragraphIndex }
    return nearest.coerceIn(0, pages.lastIndex)
}

/** Splits a paragraph into speakable chunks bounded by [maxChars] along natural sentence punctuation. */
fun splitSpeakableChunks(paragraph: String, maxChars: Int = 260): List<String> {
    val clean = paragraph.trim()
    if (clean.isEmpty()) return emptyList()
    if (clean.length <= maxChars) return listOf(clean)
    val result = ArrayList<String>()
    var start = 0
    while (start < clean.length) {
        val rem = clean.length - start
        if (rem <= maxChars) {
            val tail = clean.substring(start).trim()
            if (tail.isNotEmpty()) result.add(tail)
            break
        }
        val limit = start + maxChars
        var cut = -1
        for (i in limit downTo (start + maxChars / 2)) {
            val c = clean[i - 1]
            if (c == '。' || c == '！' || c == '？' || c == '!' || c == '?' || c == '；' || c == ';') {
                cut = i
                break
            }
        }
        if (cut < 0) {
            for (i in limit downTo (start + maxChars / 2)) {
                val c = clean[i - 1]
                if (c == '，' || c == ',' || c == '、' || c == '：' || c == ':' || c == ' ') {
                    cut = i
                    break
                }
            }
        }
        if (cut < 0) cut = limit
        val piece = clean.substring(start, cut).trim()
        if (piece.isNotEmpty()) result.add(piece)
        start = cut
    }
    return result
}

private fun charVisualWidth(ch: Char): Float = when {
    ch.code in 0x20..0x7E -> 0.56f
    ch == ' ' || ch == '\t' -> 0.35f
    else -> 1.0f
}

private fun estimateWrappedLines(
    text: String,
    unitsPerLine: Float,
    firstLineIndentUnits: Float,
): Int {
    var lines = 1
    var cursor = firstLineIndentUnits
    for (ch in text) {
        val w = charVisualWidth(ch)
        if (cursor + w > unitsPerLine) {
            lines++
            cursor = w
        } else {
            cursor += w
        }
    }
    return lines
}

private fun findFittingPrefixLength(
    text: String,
    maxLines: Int,
    unitsPerLine: Float,
    firstLineIndentUnits: Float,
): Int {
    var lines = 1
    var cursor = firstLineIndentUnits
    var lastWordBreak = -1
    for (i in text.indices) {
        val ch = text[i]
        val w = charVisualWidth(ch)
        if (cursor + w > unitsPerLine) {
            if (lines >= maxLines) {
                // Avoid splitting an ASCII word mid-token when a clean space break is close by.
                return if (lastWordBreak > i - 16 && lastWordBreak > 0) lastWordBreak else i.coerceAtLeast(1)
            }
            lines++
            cursor = w
        } else {
            cursor += w
        }
        if (ch == ' ' || ch == '，' || ch == '。' || ch == '！' || ch == '？' || ch == '；') {
            lastWordBreak = i + 1
        }
    }
    return text.length
}

/** Computes a human-friendly integer reading percentage (`0..100`) for shelf cards. */
fun computeBookProgressPercent(book: io.github.marckuku.listentime.core.book.model.Book): Int {
    val total = book.totalChapterNum
    if (total <= 0) return 0
    if (book.durChapterIndex <= 0 && book.durChapterPos <= 0 && book.lastOpenedAt <= 0L) return 0
    val ratio = ((book.durChapterIndex + 1).toFloat() / total.toFloat()).coerceIn(0f, 1f)
    return (ratio * 100f).roundToInt().coerceIn(0, 100)
}
