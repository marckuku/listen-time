package io.github.marckuku.listentime.shared.book

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import kotlin.math.abs
import kotlin.math.roundToInt

/** One rendered paragraph slice inside an exact [TextMeasurer]-computed reader page. */
data class ReaderPageParagraph(
    val paragraphIndex: Int,
    val text: String,
    val isParagraphStart: Boolean,
    val startCharOffset: Int = 0,
    val endCharOffset: Int = 0,
)

/** One single exact page computed for paged or two-page spread reading. */
data class ReaderTextPage(
    val pageIndex: Int,
    val showChapterTitle: Boolean,
    val paragraphs: List<ReaderPageParagraph>,
    val firstParagraphIndex: Int,
    val lastParagraphIndex: Int,
    val startCharOffset: Int = 0,
    val endCharOffset: Int = 0,
)

/** A single page or left/right book spread shown in [HorizontalPager]. */
data class ReaderSpread(
    val left: ReaderTextPage,
    val right: ReaderTextPage? = null,
) {
    val startCharOffset: Int get() = left.startCharOffset
    val firstParagraphIndex: Int get() = left.firstParagraphIndex
}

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

/** Computes chapter-relative character start offsets for each cleaned paragraph (compatible with `durChapterPos`). */
fun computeParagraphCharOffsets(paragraphs: List<String>): IntArray {
    val out = IntArray(paragraphs.size)
    var acc = 0
    for (i in paragraphs.indices) {
        out[i] = acc
        acc += paragraphs[i].length + 1
    }
    return out
}

/** Finds the nearest non-volume neighbor chapter in direction [delta] (-1 or +1). */
fun findReadableNeighborChapter(
    chapters: List<BookChapter>,
    fromIndex: Int,
    delta: Int,
): BookChapter? {
    if (chapters.isEmpty() || delta == 0) return null
    var idx = fromIndex + delta
    while (idx in chapters.indices && chapters[idx].isVolume) {
        idx += delta
    }
    return chapters.getOrNull(idx)
}

/**
 * Exact Compose [TextMeasurer]-based paginator shared across Android, Desktop, and iOS.
 * Measures every paragraph with the exact [titleStyle] and [bodyStyle] used during rendering so
 * pages fill the viewport cleanly with zero clipping or oversized bottom gaps, while grouping
 * consecutive lines of each paragraph back into selectable paragraph slices for crisp native text selection.
 */
fun paginateChapterExact(
    measurer: TextMeasurer,
    chapterTitle: String,
    paragraphs: List<String>,
    titleStyle: TextStyle,
    bodyStyle: TextStyle,
    widthPx: Int,
    heightPx: Int,
    paragraphGapPx: Float,
    titleBottomGapPx: Float,
    paragraphIndent: Int,
): List<ReaderTextPage> {
    val safeWidth = widthPx.coerceAtLeast(160)
    val safeHeight = heightPx.coerceAtLeast(160)
    val constraints = Constraints(maxWidth = safeWidth)
    val indentPrefix = "\u3000".repeat(paragraphIndent.coerceIn(0, 4))
    val indentLen = indentPrefix.length

    val pages = ArrayList<ReaderTextPage>()
    var currentItems = ArrayList<ReaderPageParagraph>()
    var curY = 0f
    var isFirstPage = true

    if (chapterTitle.isNotBlank()) {
        val titleLayout = measurer.measure(
            text = chapterTitle,
            style = titleStyle,
            constraints = constraints,
            maxLines = 3,
        )
        curY += titleLayout.size.height.toFloat() + titleBottomGapPx
    }

    if (paragraphs.isEmpty()) {
        return listOf(
            ReaderTextPage(
                pageIndex = 0,
                showChapterTitle = true,
                paragraphs = emptyList(),
                firstParagraphIndex = 0,
                lastParagraphIndex = 0,
                startCharOffset = 0,
                endCharOffset = 0,
            ),
        )
    }

    fun flushPage() {
        val firstPara = currentItems.firstOrNull()
        val lastPara = currentItems.lastOrNull()
        pages.add(
            ReaderTextPage(
                pageIndex = pages.size,
                showChapterTitle = isFirstPage,
                paragraphs = currentItems,
                firstParagraphIndex = firstPara?.paragraphIndex ?: 0,
                lastParagraphIndex = lastPara?.paragraphIndex ?: 0,
                startCharOffset = firstPara?.startCharOffset ?: 0,
                endCharOffset = lastPara?.endCharOffset ?: 0,
            ),
        )
        currentItems = ArrayList()
        curY = 0f
        isFirstPage = false
    }

    val paraOffsets = computeParagraphCharOffsets(paragraphs)

    for (paraIndex in paragraphs.indices) {
        val cleanPara = paragraphs[paraIndex]
        val baseOffset = paraOffsets[paraIndex]
        var remaining = cleanPara
        var consumedClean = 0
        var isStart = true

        while (remaining.isNotEmpty()) {
            val gapBefore = if (currentItems.isEmpty()) 0f else paragraphGapPx
            val candidateText = if (isStart && indentLen > 0) indentPrefix + remaining else remaining
            val activeIndent = if (isStart) indentLen else 0
            val layout = measurer.measure(
                text = candidateText,
                style = bodyStyle,
                constraints = constraints,
            )
            val totalLines = layout.lineCount.coerceAtLeast(1)
            val availH = safeHeight.toFloat() - curY - gapBefore

            // Determine how many lines fit cleanly into the remaining vertical budget.
            var fittingLines = 0
            for (lineIdx in 0 until totalLines) {
                val lineBottom = layout.getLineBottom(lineIdx)
                if (lineBottom <= availH + 0.5f) {
                    fittingLines = lineIdx + 1
                } else {
                    break
                }
            }

            if (fittingLines == 0) {
                if (currentItems.isNotEmpty() || (isFirstPage && curY > 0f && layout.getLineBottom(0) <= safeHeight)) {
                    flushPage()
                    continue
                }
                // Extreme small viewport fallback: guarantee at least 1 line makes forward progress.
                fittingLines = 1
            }

            val endInCandidate = layout.getLineEnd(fittingLines - 1, visibleEnd = true)
                .coerceIn(activeIndent + 1, candidateText.length)
            val cleanCharsTaken = (endInCandidate - activeIndent).coerceIn(1, remaining.length)
            val sliceText = remaining.substring(0, cleanCharsTaken).trimEnd()
            val sliceHeight = layout.getLineBottom(fittingLines - 1)

            if (sliceText.isNotEmpty()) {
                currentItems.add(
                    ReaderPageParagraph(
                        paragraphIndex = paraIndex,
                        text = sliceText,
                        isParagraphStart = isStart,
                        startCharOffset = baseOffset + consumedClean,
                        endCharOffset = baseOffset + consumedClean + cleanCharsTaken,
                    ),
                )
                curY += gapBefore + sliceHeight
            }

            val nextRaw = remaining.substring(cleanCharsTaken)
            val trimmedNext = nextRaw.trimStart()
            val skippedWs = nextRaw.length - trimmedNext.length
            consumedClean += cleanCharsTaken + skippedWs
            remaining = trimmedNext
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

/** Pairs single pages into two-page spreads when [twoPage] is enabled. */
fun buildReaderSpreads(pages: List<ReaderTextPage>, twoPage: Boolean): List<ReaderSpread> {
    if (pages.isEmpty()) return emptyList()
    if (!twoPage) return pages.map { ReaderSpread(left = it, right = null) }
    val out = ArrayList<ReaderSpread>((pages.size + 1) / 2)
    var i = 0
    while (i < pages.size) {
        out.add(ReaderSpread(left = pages[i], right = pages.getOrNull(i + 1)))
        i += 2
    }
    return out
}

/** Finds the spread index covering [charOffset] so font/window reflows stay anchored to the exact sentence. */
fun findSpreadIndexForCharOffset(
    pages: List<ReaderTextPage>,
    charOffset: Int,
    twoPage: Boolean,
): Int {
    if (pages.isEmpty()) return 0
    val safeOffset = charOffset.coerceAtLeast(0)
    val pageIdx = pages.indexOfLast { it.startCharOffset <= safeOffset }.coerceIn(0, pages.lastIndex)
    return if (twoPage) pageIdx / 2 else pageIdx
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

/** Finds the spread index covering [paragraphIndex]. */
fun findSpreadIndexForParagraph(
    pages: List<ReaderTextPage>,
    paragraphIndex: Int,
    twoPage: Boolean,
): Int {
    val pageIdx = findPageForParagraph(pages, paragraphIndex)
    return if (twoPage) pageIdx / 2 else pageIdx
}

/** Formats exact book reading percentage (e.g. `12.4%`, clamping small non-zero progress to `0.1%`). */
fun formatBookReadingProgress(
    chapterIndex: Int,
    pageIndex: Int,
    pageCount: Int,
    totalChapters: Int,
): String {
    if (totalChapters <= 0) return "0.0%"
    val chapterFrac = (pageIndex + 1).toFloat() / pageCount.coerceAtLeast(1).toFloat()
    val pct = (((chapterIndex.coerceAtLeast(0) + chapterFrac) / totalChapters.toFloat()) * 100f).coerceIn(0f, 100f)
    if (pct > 0f && pct < 0.1f) return "0.1%"
    val tenths = (pct * 10f).roundToInt()
    val whole = tenths / 10
    val frac = abs(tenths % 10)
    return "$whole.$frac%"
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

/** Computes a human-friendly integer reading percentage (`0..100`) for shelf cards. */
fun computeBookProgressPercent(book: Book): Int {
    val total = book.totalChapterNum
    if (total <= 0) return 0
    if (book.durChapterIndex <= 0 && book.durChapterPos <= 0 && book.lastOpenedAt <= 0L) return 0
    val ratio = ((book.durChapterIndex + 1).toFloat() / total.toFloat()).coerceIn(0f, 1f)
    return (ratio * 100f).roundToInt().coerceIn(0, 100)
}
