package io.github.marckuku.listentime.core.book

import io.github.marckuku.listentime.core.book.engine.BookHttpClient
import io.github.marckuku.listentime.core.book.engine.BookNetworkUtils
import io.github.marckuku.listentime.core.book.engine.DEFAULT_BOOK_USER_AGENT
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import io.github.marckuku.listentime.core.book.store.ChapterCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.OutputStream
import java.nio.charset.StandardCharsets.UTF_8
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class BookExportFormat(val extension: String, val mimeType: String) {
    Epub("epub", "application/epub+zip"),
    Txt("txt", "text/plain"),
}

data class BookExportResult(
    val format: BookExportFormat,
    val exportedChapters: Int,
    val skippedUncached: Int,
)

/**
 * Zero-dependency streaming TXT and standards-compliant EPUB 3 (+ EPUB 2 NCX compatibility) exporter.
 * Reads cached chapters directly from [ChapterCache] and streams into any SAF [OutputStream].
 */
object BookExporter {

    private data class CoverAsset(
        val bytes: ByteArray,
        val extension: String,
        val mimeType: String,
    )

    private data class ExportedChapterEntry(
        val fileName: String,
        val id: String,
        val title: String,
    )

    fun suggestedFileName(book: Book, format: BookExportFormat): String {
        val cleanName = sanitizeFileName(book.name).ifBlank { "book" }
        val cleanAuthor = sanitizeFileName(book.author)
        val stem = if (cleanAuthor.isNotBlank()) "$cleanName - $cleanAuthor" else cleanName
        return "$stem.${format.extension}"
    }

    suspend fun export(
        book: Book,
        chapters: List<BookChapter>,
        chapterCache: ChapterCache,
        format: BookExportFormat,
        outputStream: OutputStream,
        chapterReader: ((BookChapter) -> String?)? = null,
        transform: (suspend (BookChapter, String) -> ProcessedChapter)? = null,
        onProgress: (processed: Int, total: Int) -> Unit = { _, _ -> },
    ): BookExportResult = withContext(Dispatchers.IO) {
        val readChapter = chapterReader ?: { chapter -> chapterCache.read(book.bookUrl, chapter) }
        when (format) {
            BookExportFormat.Txt -> exportTxt(book, chapters, readChapter, outputStream, transform, onProgress)
            BookExportFormat.Epub -> exportEpub(book, chapters, chapterCache, readChapter, outputStream, transform, onProgress)
        }
    }

    private suspend fun exportTxt(
        book: Book,
        chapters: List<BookChapter>,
        readChapter: (BookChapter) -> String?,
        outputStream: OutputStream,
        transform: (suspend (BookChapter, String) -> ProcessedChapter)?,
        onProgress: (Int, Int) -> Unit,
    ): BookExportResult {
        val readableTotal = chapters.count { !it.isVolume }
        var processed = 0
        var exported = 0
        var skipped = 0

        outputStream.bufferedWriter(UTF_8).use { writer ->
            writer.write(book.name.trim())
            writer.write("\n")
            if (book.author.isNotBlank()) {
                writer.write(book.author.trim())
                writer.write("\n")
            }
            book.intro?.trim()?.takeIf { it.isNotEmpty() }?.let { intro ->
                writer.write("\n")
                writer.write(intro)
                writer.write("\n")
            }
            writer.write("\n")

            var pendingVolume: String? = null
            for (chapter in chapters) {
                currentCoroutineContext().ensureActive()
                if (chapter.isVolume) {
                    pendingVolume = chapter.title.trim()
                    continue
                }
                processed++
                val raw = readChapter(chapter)
                val result = if (raw.isNullOrBlank()) null else transform?.invoke(chapter, raw)
                val body = result?.text ?: raw
                if (body.isNullOrBlank()) {
                    skipped++
                } else {
                    if (!pendingVolume.isNullOrBlank()) {
                        writer.write("\n=== ")
                        writer.write(pendingVolume)
                        writer.write(" ===\n\n")
                        pendingVolume = null
                    }
                    writer.write((result?.title ?: chapter.title).trim())
                    writer.write("\n\n")
                    for (para in splitCleanParagraphs(body)) {
                        writer.write("\u3000\u3000")
                        writer.write(para)
                        writer.write("\n")
                    }
                    writer.write("\n")
                    exported++
                }
                if (processed % 8 == 0 || processed == readableTotal) {
                    onProgress(processed, readableTotal)
                }
            }
            writer.flush()
        }

        if (exported == 0) {
            throw IllegalStateException("no_cached_chapters")
        }
        return BookExportResult(
            format = BookExportFormat.Txt,
            exportedChapters = exported,
            skippedUncached = skipped,
        )
    }

    private suspend fun exportEpub(
        book: Book,
        chapters: List<BookChapter>,
        chapterCache: ChapterCache,
        readChapter: (BookChapter) -> String?,
        outputStream: OutputStream,
        transform: (suspend (BookChapter, String) -> ProcessedChapter)?,
        onProgress: (Int, Int) -> Unit,
    ): BookExportResult {
        val readableTotal = chapters.count { !it.isVolume }
        val cover = fetchCoverAsset(book.displayCoverUrl, chapterCache)
        val bookUid = "urn:uuid:${UUID.randomUUID()}"
        val language = detectLanguageTag(book)
        val exportedEntries = ArrayList<ExportedChapterEntry>(readableTotal.coerceAtLeast(16))

        var processed = 0
        var skipped = 0

        ZipOutputStream(outputStream.buffered()).use { zip ->
            // 1. Uncompressed mimetype MUST be the first entry in any valid EPUB container.
            val mimeBytes = BookExportFormat.Epub.mimeType.toByteArray(UTF_8)
            zip.putNextEntry(
                ZipEntry("mimetype").apply {
                    method = ZipEntry.STORED
                    size = mimeBytes.size.toLong()
                    compressedSize = mimeBytes.size.toLong()
                    crc = CRC32().apply { update(mimeBytes) }.value
                },
            )
            zip.write(mimeBytes)
            zip.closeEntry()

            // 2. META-INF/container.xml
            zip.writeTextEntry(
                "META-INF/container.xml",
                """<?xml version="1.0" encoding="UTF-8"?>
<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
  <rootfiles>
    <rootfile full-path="EPUB/book.opf" media-type="application/oebps-package+xml"/>
  </rootfiles>
</container>""",
            )

            // 3. Clean responsive stylesheet (respects target reader's light/dark/sepia themes).
            zip.writeTextEntry("EPUB/style.css", EpubStylesheet)

            // 4. Optional cover asset + cover page.
            if (cover != null) {
                zip.writeBytesEntry("EPUB/cover.${cover.extension}", cover.bytes)
                zip.writeTextEntry(
                    "EPUB/cover.xhtml",
                    xhtmlDocument(
                        title = book.name,
                        language = language,
                        body = """<div class="cover"><img src="cover.${cover.extension}" alt="${xmlEscape(book.name)}"/></div>""",
                    ),
                )
            }

            // 5. Title & synopsis page.
            val titleBody = buildString {
                append("""<div class="title-page">""")
                append("""<h1 class="book-title">${xmlEscape(book.name.trim())}</h1>""")
                if (book.author.isNotBlank()) {
                    append("""<p class="book-author">${xmlEscape(book.author.trim())}</p>""")
                }
                val introParagraphs = book.intro?.let(::splitCleanParagraphs).orEmpty()
                if (introParagraphs.isNotEmpty()) {
                    append("""<div class="book-intro">""")
                    for (p in introParagraphs) {
                        append("<p>").append(xmlEscape(p)).append("</p>")
                    }
                    append("</div>")
                }
                append("</div>")
            }
            zip.writeTextEntry(
                "EPUB/title.xhtml",
                xhtmlDocument(title = book.name, language = language, body = titleBody),
            )

            // 6. Cached chapter XHTML pages.
            var chapterOrdinal = 0
            var pendingVolume: String? = null
            for (chapter in chapters) {
                currentCoroutineContext().ensureActive()
                if (chapter.isVolume) {
                    pendingVolume = chapter.title.trim()
                    continue
                }
                processed++
                val raw = readChapter(chapter)
                val result = if (raw.isNullOrBlank()) null else transform?.invoke(chapter, raw)
                val body = result?.text ?: raw
                if (body.isNullOrBlank()) {
                    skipped++
                } else {
                    chapterOrdinal++
                    val fileName = "chapter-$chapterOrdinal.xhtml"
                    val itemId = "ch$chapterOrdinal"
                    val cleanTitle = (result?.title ?: chapter.title).trim().ifEmpty { "$chapterOrdinal" }
                    val chapterHtml = buildString(body.length + 256) {
                        if (!pendingVolume.isNullOrBlank()) {
                            append("""<p class="volume-label">${xmlEscape(pendingVolume)}</p>""")
                            pendingVolume = null
                        }
                        append("""<h1 class="chapter-title">${xmlEscape(cleanTitle)}</h1>""")
                        for (para in splitCleanParagraphs(body)) {
                            append("<p>").append(xmlEscape(para)).append("</p>")
                        }
                    }
                    zip.writeTextEntry(
                        "EPUB/$fileName",
                        xhtmlDocument(title = cleanTitle, language = language, body = chapterHtml),
                    )
                    exportedEntries.add(ExportedChapterEntry(fileName = fileName, id = itemId, title = cleanTitle))
                }
                if (processed % 8 == 0 || processed == readableTotal) {
                    onProgress(processed, readableTotal)
                }
            }

            if (exportedEntries.isEmpty()) {
                throw IllegalStateException("no_cached_chapters")
            }

            // 7. EPUB 3 nav.xhtml
            val navItems = buildString {
                append("""<li><a href="title.xhtml">${xmlEscape(book.name.trim())}</a></li>""")
                for (entry in exportedEntries) {
                    append("""<li><a href="${entry.fileName}">${xmlEscape(entry.title)}</a></li>""")
                }
            }
            zip.writeTextEntry(
                "EPUB/nav.xhtml",
                xhtmlDocument(
                    title = book.name,
                    language = language,
                    body = """<nav epub:type="toc" id="toc"><h1>${xmlEscape(book.name.trim())}</h1><ol>$navItems</ol></nav>""",
                ),
            )

            // 8. EPUB 2 toc.ncx for legacy e-ink & Kindle compatibility.
            val ncxPoints = buildString {
                var playOrder = 1
                append(
                    """<navPoint id="nav-title" playOrder="${playOrder++}"><navLabel><text>${xmlEscape(book.name.trim())}</text></navLabel><content src="title.xhtml"/></navPoint>""",
                )
                for (entry in exportedEntries) {
                    append(
                        """<navPoint id="nav-${entry.id}" playOrder="${playOrder++}"><navLabel><text>${xmlEscape(entry.title)}</text></navLabel><content src="${entry.fileName}"/></navPoint>""",
                    )
                }
            }
            zip.writeTextEntry(
                "EPUB/toc.ncx",
                """<?xml version="1.0" encoding="UTF-8"?>
<ncx xmlns="http://www.daisy.org/z3986/2005/ncx/" version="2005-1">
  <head>
    <meta name="dtb:uid" content="$bookUid"/>
    <meta name="dtb:depth" content="1"/>
    <meta name="dtb:totalPageCount" content="0"/>
    <meta name="dtb:maxPageNumber" content="0"/>
  </head>
  <docTitle><text>${xmlEscape(book.name.trim())}</text></docTitle>
  <navMap>$ncxPoints</navMap>
</ncx>""",
            )

            // 9. EPUB 3.0 package document (book.opf).
            val modified = Instant.now().truncatedTo(ChronoUnit.SECONDS).toString()
            val manifest = buildString {
                append("""<item id="style" href="style.css" media-type="text/css"/>""")
                append("""<item id="nav" href="nav.xhtml" properties="nav" media-type="application/xhtml+xml"/>""")
                append("""<item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>""")
                if (cover != null) {
                    append("""<item id="cover-img" href="cover.${cover.extension}" media-type="${cover.mimeType}" properties="cover-image"/>""")
                    append("""<item id="cover-page" href="cover.xhtml" media-type="application/xhtml+xml"/>""")
                }
                append("""<item id="title-page" href="title.xhtml" media-type="application/xhtml+xml"/>""")
                for (entry in exportedEntries) {
                    append("""<item id="${entry.id}" href="${entry.fileName}" media-type="application/xhtml+xml"/>""")
                }
            }
            val spine = buildString {
                if (cover != null) append("""<itemref idref="cover-page"/>""")
                append("""<itemref idref="title-page"/>""")
                for (entry in exportedEntries) {
                    append("""<itemref idref="${entry.id}"/>""")
                }
            }
            val creatorXml = book.author.trim().takeIf { it.isNotEmpty() }
                ?.let { """<dc:creator>${xmlEscape(it)}</dc:creator>""" }.orEmpty()
            val descXml = book.intro?.trim()?.takeIf { it.isNotEmpty() }
                ?.let { """<dc:description>${xmlEscape(it)}</dc:description>""" }.orEmpty()
            val coverMetaXml = if (cover != null) """<meta name="cover" content="cover-img"/>""" else ""

            zip.writeTextEntry(
                "EPUB/book.opf",
                """<?xml version="1.0" encoding="UTF-8"?>
<package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="book-id" xml:lang="$language">
  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
    <dc:identifier id="book-id">$bookUid</dc:identifier>
    <dc:title>${xmlEscape(book.name.trim())}</dc:title>
    <dc:language>$language</dc:language>
    $creatorXml
    $descXml
    <meta property="dcterms:modified">$modified</meta>
    $coverMetaXml
  </metadata>
  <manifest>$manifest</manifest>
  <spine toc="ncx">$spine</spine>
</package>""",
            )
            zip.finish()
        }

        return BookExportResult(
            format = BookExportFormat.Epub,
            exportedChapters = exportedEntries.size,
            skippedUncached = skipped,
        )
    }

    private fun fetchCoverAsset(coverUrl: String?, cache: ChapterCache): CoverAsset? {
        coverUrl?.let(cache::localCover)?.let { file ->
            return runCatching {
                if (file.length() !in 32L..MaxCoverBytes.toLong()) return null
                val bytes = file.readBytes()
                val (ext, mime) = detectImageType(bytes) ?: ("jpg" to "image/jpeg")
                CoverAsset(bytes, ext, mime)
            }.getOrNull()
        }
        val url = coverUrl?.trim()?.takeIf { BookNetworkUtils.isAbsUrl(it) } ?: return null
        return runCatching {
            val client = BookHttpClient.defaultClient.newBuilder()
                .connectTimeout(6, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .build()
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", DEFAULT_BOOK_USER_AGENT)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val bytes = resp.body.bytes()
                if (bytes.size < 32 || bytes.size > MaxCoverBytes) return null
                detectImageType(bytes)?.let { (ext, mime) -> CoverAsset(bytes, ext, mime) }
            }
        }.getOrNull()
    }

    private fun detectImageType(bytes: ByteArray): Pair<String, String>? {
        if (bytes.size < 12) return null
        // JPEG: FF D8 FF
        if (bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()) {
            return "jpg" to "image/jpeg"
        }
        // PNG: 89 50 4E 47
        if (bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()) {
            return "png" to "image/png"
        }
        // WEBP: RIFF....WEBP
        if (bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() && bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()
        ) {
            return "webp" to "image/webp"
        }
        return null
    }

    private fun splitCleanParagraphs(body: String): List<String> = body
        .replace("\r\n", "\n")
        .replace('\r', '\n')
        .split('\n')
        .map { it.trim { ch -> ch <= ' ' || ch == '\u3000' } }
        .filter { it.isNotEmpty() }

    private fun detectLanguageTag(book: Book): String {
        val sample = book.name + book.author
        val hasCjk = sample.any { Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HAN }
        return if (hasCjk) "zh-CN" else "en"
    }

    private fun sanitizeFileName(raw: String): String = raw
        .trim()
        .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
        .replace(Regex("\\s+"), " ")
        .take(80)
        .trim()

    private fun xhtmlDocument(title: String, language: String, body: String): String =
        """<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops" xml:lang="$language" lang="$language">
<head>
  <meta charset="UTF-8"/>
  <title>${xmlEscape(title.trim())}</title>
  <link rel="stylesheet" type="text/css" href="style.css"/>
</head>
<body>
$body
</body>
</html>"""

    internal fun xmlEscape(value: String): String = buildString(value.length + 16) {
        value.codePoints().forEach { c ->
            when (c) {
                38 -> append("&amp;")
                60 -> append("&lt;")
                62 -> append("&gt;")
                34 -> append("&quot;")
                39 -> append("&apos;")
                9, 10, 13, in 32..0xD7FF, in 0xE000..0xFFFD, in 0x10000..0x10FFFF -> appendCodePoint(c)
                else -> Unit
            }
        }
    }

    private fun ZipOutputStream.writeTextEntry(name: String, text: String) {
        writeBytesEntry(name, text.toByteArray(UTF_8))
    }

    private fun ZipOutputStream.writeBytesEntry(name: String, bytes: ByteArray) {
        putNextEntry(ZipEntry(name))
        write(bytes)
        closeEntry()
    }

    private const val MaxCoverBytes = 8 * 1024 * 1024

    private const val EpubStylesheet = """
body {
  margin: 0 1em;
  line-height: 1.75;
  text-align: justify;
}
h1.chapter-title {
  font-size: 1.35em;
  line-height: 1.4;
  margin: 1.4em 0 1em 0;
  text-align: left;
}
p.volume-label {
  font-size: 0.9em;
  opacity: 0.72;
  text-indent: 0;
  margin: 1.2em 0 0.2em 0;
}
p {
  text-indent: 2em;
  margin: 0.55em 0;
}
div.cover {
  text-align: center;
  margin: 0;
  padding: 0;
}
div.cover img {
  max-width: 100%;
  max-height: 96vh;
}
div.title-page {
  margin: 2.5em 0.5em 1em 0.5em;
}
h1.book-title {
  font-size: 1.65em;
  text-align: center;
  margin: 0 0 0.4em 0;
}
p.book-author {
  text-align: center;
  text-indent: 0;
  opacity: 0.75;
  margin: 0 0 1.8em 0;
}
div.book-intro p {
  text-indent: 2em;
  opacity: 0.88;
}
"""
}
