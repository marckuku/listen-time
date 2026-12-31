package io.github.marckuku.listentime.core.book.local

import io.github.marckuku.listentime.core.book.model.BookChapter
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import org.jsoup.parser.Parser
import java.io.File
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.zip.ZipFile

data class LocalEpubMetadata(
    val title: String?,
    val author: String?,
    val intro: String?,
    val coverBytes: ByteArray?,
    val coverExtension: String?,
)

data class LocalEpubParseResult(
    val metadata: LocalEpubMetadata,
    val chapters: List<BookChapter>,
)

/**
 * Pure Kotlin + ZipFile + Jsoup parser for EPUB 2 and EPUB 3 books.
 * Extracts OPF metadata, embedded cover art, NAV/NCX/Spine TOC and on-demand chapter text
 * with fragment-anchor slicing and multi-file chapter spans.
 */
object LocalEpubParser {
    private const val EPUB_URL_PREFIX = "epub://"
    private val BLOCK_TAGS = setOf(
        "p", "div", "h1", "h2", "h3", "h4", "h5", "h6",
        "li", "blockquote", "pre", "section", "article", "tr", "dt", "dd",
    )

    private data class ManifestItem(
        val id: String,
        val path: String,
        val mediaType: String,
        val properties: String,
    )

    private data class TocEntry(
        val title: String,
        val path: String,
        val fragment: String,
        val hasChildren: Boolean,
    )

    private data class EpubLocator(
        val startPath: String,
        val startFrag: String,
        val endPath: String,
        val endFrag: String,
    )

    fun isEpubChapterUrl(url: String): Boolean = url.startsWith(EPUB_URL_PREFIX)

    fun parse(
        file: File,
        bookUrl: String,
        fallbackChapterTitle: (Int) -> String = { index -> "Chapter $index" },
    ): LocalEpubParseResult {
        ZipFile(file).use { zip ->
            val opfPath = findOpfPath(zip)
                ?: error("Missing OPF package in EPUB")
            val opfDir = parentDir(opfPath)
            val opfText = readZipText(zip, opfPath)
                ?: error("Unreadable OPF package in EPUB")
            val opfDoc = Jsoup.parse(opfText, "", Parser.xmlParser())

            val manifest = parseManifest(opfDoc, opfDir)
            val spinePaths = parseSpine(opfDoc, manifest)
            val metadata = parseMetadata(zip, opfDoc, manifest)

            val rawToc = parseNavToc(zip, manifest)
                .ifEmpty { parseNcxToc(zip, opfDoc, manifest) }
                .ifEmpty { buildSpineFallbackToc(zip, spinePaths, fallbackChapterTitle) }

            val chapters = buildChapters(bookUrl, rawToc, spinePaths)
            return LocalEpubParseResult(metadata = metadata, chapters = chapters)
        }
    }

    fun readChapter(file: File, chapter: BookChapter): String {
        val loc = decodeLocator(chapter.url) ?: return ""
        if (chapter.isVolume || loc.startPath.isBlank()) return ""
        ZipFile(file).use { zip ->
            val opfPath = findOpfPath(zip) ?: return ""
            val opfDir = parentDir(opfPath)
            val opfText = readZipText(zip, opfPath) ?: return ""
            val opfDoc = Jsoup.parse(opfText, "", Parser.xmlParser())
            val manifest = parseManifest(opfDoc, opfDir)
            val spinePaths = parseSpine(opfDoc, manifest)

            val startIdx = spinePaths.indexOf(loc.startPath)
            val filesToRead: List<String> = when {
                startIdx < 0 -> listOf(loc.startPath)
                loc.endPath.isBlank() -> spinePaths.subList(startIdx, spinePaths.size)
                loc.endPath == loc.startPath -> listOf(loc.startPath)
                else -> {
                    val endIdx = spinePaths.indexOf(loc.endPath)
                    if (endIdx < startIdx) {
                        listOf(loc.startPath)
                    } else if (loc.endFrag.isNotBlank()) {
                        spinePaths.subList(startIdx, endIdx + 1)
                    } else {
                        spinePaths.subList(startIdx, endIdx)
                    }
                }
            }

            val paragraphs = ArrayList<String>()
            filesToRead.forEachIndexed { i, path ->
                val html = readZipText(zip, path) ?: return@forEachIndexed
                val doc = Jsoup.parse(html)
                doc.select("script, style, title, svg").remove()
                val startFrag = if (i == 0) loc.startFrag else ""
                val endFrag = if (path == loc.endPath) loc.endFrag else ""
                extractDocumentText(doc, startFrag, endFrag, paragraphs)
            }

            val cleanTitle = chapter.title.trim()
            if (paragraphs.isNotEmpty() && cleanTitle.isNotEmpty() && paragraphs.first() == cleanTitle) {
                paragraphs.removeAt(0)
            }
            return paragraphs.joinToString("\n")
        }
    }

    private fun findOpfPath(zip: ZipFile): String? {
        val containerXml = readZipText(zip, "META-INF/container.xml")
        if (containerXml != null) {
            val doc = Jsoup.parse(containerXml, "", Parser.xmlParser())
            val fullPath = doc.selectFirst("rootfile[full-path]")?.attr("full-path")?.trim()
            if (!fullPath.isNullOrBlank()) return normalizePath(fullPath)
        }
        val entries = zip.entries()
        while (entries.hasMoreElements()) {
            val name = entries.nextElement().name
            if (name.endsWith(".opf", ignoreCase = true)) return normalizePath(name)
        }
        return null
    }

    private fun parseManifest(opfDoc: Document, opfDir: String): Map<String, ManifestItem> {
        val out = LinkedHashMap<String, ManifestItem>()
        for (el in opfDoc.select("manifest > item")) {
            val id = el.attr("id").trim()
            val href = el.attr("href").trim()
            if (id.isEmpty() || href.isEmpty()) continue
            val path = resolvePath(opfDir, href)
            out[id] = ManifestItem(
                id = id,
                path = path,
                mediaType = el.attr("media-type").trim(),
                properties = el.attr("properties").trim(),
            )
        }
        return out
    }

    private fun parseSpine(opfDoc: Document, manifest: Map<String, ManifestItem>): List<String> {
        val out = ArrayList<String>()
        for (ref in opfDoc.select("spine > itemref")) {
            val idref = ref.attr("idref").trim()
            val item = manifest[idref] ?: continue
            if (item.path !in out) out.add(item.path)
        }
        if (out.isEmpty()) {
            manifest.values
                .filter { it.mediaType.contains("html", ignoreCase = true) || it.path.endsWith(".xhtml", true) || it.path.endsWith(".html", true) }
                .forEach { out.add(it.path) }
        }
        return out
    }

    private fun parseMetadata(
        zip: ZipFile,
        opfDoc: Document,
        manifest: Map<String, ManifestItem>,
    ): LocalEpubMetadata {
        val title = opfDoc.selectFirst("metadata > title, metadata > dc|title")
            ?.text()?.trim()?.takeIf { it.isNotBlank() }
        val author = opfDoc.select("metadata > creator, metadata > dc|creator")
            .mapNotNull { it.text().trim().takeIf(String::isNotBlank) }
            .distinct()
            .joinToString(" / ")
            .takeIf { it.isNotBlank() }
        val introRaw = opfDoc.selectFirst("metadata > description, metadata > dc|description")
            ?.text()?.trim()?.takeIf { it.isNotBlank() }
        val intro = introRaw?.let { Jsoup.parse(it).text().trim().takeIf(String::isNotBlank) }

        val coverItem = findCoverItem(opfDoc, manifest)
        val coverBytes = coverItem?.let { readZipBytes(zip, it.path) }?.takeIf { it.size in 64..(12 * 1024 * 1024) }
        val coverExt = coverItem?.let { item ->
            when {
                item.mediaType.contains("png", true) || item.path.endsWith(".png", true) -> "png"
                item.mediaType.contains("webp", true) || item.path.endsWith(".webp", true) -> "webp"
                else -> "jpg"
            }
        }
        return LocalEpubMetadata(
            title = title,
            author = author,
            intro = intro,
            coverBytes = coverBytes,
            coverExtension = coverExt,
        )
    }

    private fun findCoverItem(opfDoc: Document, manifest: Map<String, ManifestItem>): ManifestItem? {
        // 1. EPUB 3 `properties="cover-image"`
        manifest.values.firstOrNull { item ->
            item.properties.split(Regex("\\s+")).any { it.equals("cover-image", ignoreCase = true) }
        }?.let { return it }

        // 2. EPUB 2 `<meta name="cover" content="cover-id" />`
        val metaCoverId = opfDoc.select("metadata > meta[name=cover]")
            .firstOrNull()?.attr("content")?.trim()
        if (!metaCoverId.isNullOrBlank()) {
            manifest[metaCoverId]?.takeIf { it.mediaType.startsWith("image/", true) }?.let { return it }
            manifest.values.firstOrNull { it.path.endsWith(metaCoverId, true) && it.mediaType.startsWith("image/", true) }
                ?.let { return it }
        }

        // 3. Heuristic fallback: image item with "cover" in id or path
        return manifest.values.firstOrNull { item ->
            item.mediaType.startsWith("image/", true) &&
                (item.id.contains("cover", true) || item.path.substringAfterLast('/').contains("cover", true))
        }
    }

    private fun parseNavToc(zip: ZipFile, manifest: Map<String, ManifestItem>): List<TocEntry> {
        val navItem = manifest.values.firstOrNull { item ->
            item.properties.split(Regex("\\s+")).any { it.equals("nav", ignoreCase = true) }
        } ?: return emptyList()
        val navText = readZipText(zip, navItem.path) ?: return emptyList()
        val navDir = parentDir(navItem.path)
        val doc = Jsoup.parse(navText)
        val tocNav = doc.selectFirst("nav[epub|type=toc], nav[type=toc], nav#toc")
            ?: doc.selectFirst("nav")
            ?: return emptyList()
        val listRoot = tocNav.selectFirst("ol, ul") ?: return emptyList()
        val entries = ArrayList<TocEntry>()
        collectNavItems(listRoot, navDir, entries)
        return entries
    }

    private fun collectNavItems(listEl: Element, baseDir: String, out: MutableList<TocEntry>) {
        for (li in listEl.children()) {
            if (!li.tagName().equals("li", ignoreCase = true)) continue
            val link = li.children().firstOrNull { it.tagName().equals("a", ignoreCase = true) }
            val span = li.children().firstOrNull { it.tagName().equals("span", ignoreCase = true) }
            val subList = li.children().firstOrNull {
                it.tagName().equals("ol", ignoreCase = true) || it.tagName().equals("ul", ignoreCase = true)
            }
            val title = (link?.text() ?: span?.text()).orEmpty().trim()
            val href = link?.attr("href").orEmpty().trim()
            if (title.isNotEmpty() && (href.isNotEmpty() || subList != null)) {
                val (relPath, frag) = splitHref(href)
                val fullPath = if (relPath.isNotEmpty()) resolvePath(baseDir, relPath) else ""
                out.add(TocEntry(title = title, path = fullPath, fragment = frag, hasChildren = subList != null))
            }
            if (subList != null) {
                collectNavItems(subList, baseDir, out)
            }
        }
    }

    private fun parseNcxToc(
        zip: ZipFile,
        opfDoc: Document,
        manifest: Map<String, ManifestItem>,
    ): List<TocEntry> {
        val tocId = opfDoc.selectFirst("spine")?.attr("toc")?.trim()
        val ncxItem = tocId?.let { manifest[it] }
            ?: manifest.values.firstOrNull {
                it.mediaType.equals("application/x-dtbncx+xml", ignoreCase = true) ||
                    it.path.endsWith(".ncx", ignoreCase = true)
            }
            ?: return emptyList()
        val ncxText = readZipText(zip, ncxItem.path) ?: return emptyList()
        val ncxDir = parentDir(ncxItem.path)
        val doc = Jsoup.parse(ncxText, "", Parser.xmlParser())
        val navMap = doc.selectFirst("navMap") ?: return emptyList()
        val out = ArrayList<TocEntry>()
        collectNcxPoints(navMap, ncxDir, out)
        return out
    }

    private fun collectNcxPoints(parent: Element, baseDir: String, out: MutableList<TocEntry>) {
        for (el in parent.children()) {
            if (!el.tagName().equals("navPoint", ignoreCase = true)) continue
            val title = el.selectFirst("> navLabel > text")?.text()?.trim().orEmpty()
            val src = el.selectFirst("> content")?.attr("src")?.trim().orEmpty()
            val childPoints = el.children().filter { it.tagName().equals("navPoint", ignoreCase = true) }
            if (title.isNotEmpty() && src.isNotEmpty()) {
                val (relPath, frag) = splitHref(src)
                val fullPath = resolvePath(baseDir, relPath)
                out.add(TocEntry(title = title, path = fullPath, fragment = frag, hasChildren = childPoints.isNotEmpty()))
            }
            if (childPoints.isNotEmpty()) {
                collectNcxPoints(el, baseDir, out)
            }
        }
    }

    private fun buildSpineFallbackToc(
        zip: ZipFile,
        spinePaths: List<String>,
        fallbackTitle: (Int) -> String,
    ): List<TocEntry> {
        val out = ArrayList<TocEntry>(spinePaths.size)
        spinePaths.forEachIndexed { idx, path ->
            val html = readZipText(zip, path)
            val title = html?.let { raw ->
                val doc = Jsoup.parse(raw)
                doc.selectFirst("h1, h2, title")?.text()?.trim()?.takeIf { it.isNotBlank() && it.length <= 60 }
            } ?: fallbackTitle(idx + 1)
            out.add(TocEntry(title = title, path = path, fragment = "", hasChildren = false))
        }
        return out
    }

    private fun buildChapters(
        bookUrl: String,
        entries: List<TocEntry>,
        spinePaths: List<String>,
    ): List<BookChapter> {
        if (entries.isEmpty()) return emptyList()
        val spineIndex = spinePaths.withIndex().associate { it.value to it.index }
        val result = ArrayList<BookChapter>(entries.size)

        for (i in entries.indices) {
            val cur = entries[i]
            val nextReadable = entries.drop(i + 1).firstOrNull { it.path.isNotBlank() }
            val sameTargetAsNext = cur.hasChildren && nextReadable != null &&
                cur.path == nextReadable.path && cur.fragment == nextReadable.fragment
            val isVolume = cur.path.isBlank() || sameTargetAsNext

            val endPath: String
            val endFrag: String
            if (isVolume) {
                endPath = ""
                endFrag = ""
            } else if (nextReadable != null) {
                val curIdx = spineIndex[cur.path] ?: -1
                val nextIdx = spineIndex[nextReadable.path] ?: -1
                if (cur.path == nextReadable.path || (curIdx >= 0 && nextIdx >= curIdx)) {
                    endPath = nextReadable.path
                    endFrag = nextReadable.fragment
                } else {
                    // Out-of-order TOC link: read just this single XHTML file.
                    endPath = cur.path
                    endFrag = ""
                }
            } else {
                endPath = ""
                endFrag = ""
            }

            result.add(
                BookChapter(
                    url = encodeLocator(EpubLocator(cur.path, cur.fragment, endPath, endFrag)),
                    title = cur.title,
                    index = i,
                    bookUrl = bookUrl,
                    isVolume = isVolume,
                ),
            )
        }
        return result
    }

    private fun extractDocumentText(
        doc: Document,
        startFrag: String,
        endFrag: String,
        out: MutableList<String>,
    ) {
        val body = doc.body() ?: return
        val startNode: Element? = startFrag.takeIf { it.isNotBlank() }?.let { body.getElementById(it) }
        val endNode: Element? = endFrag.takeIf { it.isNotBlank() }?.let { body.getElementById(it) }

        var started = startNode == null
        var stopped = false
        val currentLine = StringBuilder()

        fun flushLine() {
            val text = currentLine.toString()
                .replace('\u00A0', ' ')
                .replace(Regex("[ \\t]+"), " ")
                .trim()
                .trim('\u3000')
            if (text.isNotEmpty()) out.add(text)
            currentLine.setLength(0)
        }

        fun walk(node: Node) {
            if (stopped) return
            if (endNode != null && node === endNode) {
                flushLine()
                stopped = true
                return
            }
            if (!started && startNode != null && node === startNode) {
                started = true
            }
            when (node) {
                is TextNode -> {
                    if (started) {
                        val txt = node.text()
                        if (txt.isNotEmpty()) currentLine.append(txt)
                    }
                }
                is Element -> {
                    val tag = node.tagName().lowercase()
                    if (tag == "br") {
                        if (started) flushLine()
                        return
                    }
                    val isBlock = tag in BLOCK_TAGS
                    if (started && isBlock) flushLine()
                    for (child in node.childNodes()) {
                        walk(child)
                        if (stopped) return
                    }
                    if (started && isBlock) flushLine()
                }
            }
        }

        walk(body)
        flushLine()
    }

    private fun encodeLocator(loc: EpubLocator): String =
        "$EPUB_URL_PREFIX${loc.startPath}|${loc.startFrag}|${loc.endPath}|${loc.endFrag}"

    private fun decodeLocator(url: String): EpubLocator? {
        if (!url.startsWith(EPUB_URL_PREFIX)) return null
        val parts = url.removePrefix(EPUB_URL_PREFIX).split('|')
        if (parts.size < 4) return null
        return EpubLocator(parts[0], parts[1], parts[2], parts[3])
    }

    private fun splitHref(href: String): Pair<String, String> {
        val hashIdx = href.indexOf('#')
        val rawPath = if (hashIdx >= 0) href.substring(0, hashIdx) else href
        val rawFrag = if (hashIdx >= 0) href.substring(hashIdx + 1) else ""
        val decodedPath = decodePercent(rawPath)
        val decodedFrag = decodePercent(rawFrag)
        return decodedPath to decodedFrag
    }

    private fun decodePercent(raw: String): String {
        if ('%' !in raw) return raw
        return runCatching {
            URLDecoder.decode(raw.replace("+", "%2B"), StandardCharsets.UTF_8.name())
        }.getOrDefault(raw)
    }

    private fun parentDir(path: String): String {
        val idx = path.lastIndexOf('/')
        return if (idx > 0) path.substring(0, idx) else ""
    }

    private fun resolvePath(baseDir: String, relative: String): String {
        val combined = if (baseDir.isEmpty() || relative.startsWith("/")) relative else "$baseDir/$relative"
        return normalizePath(combined)
    }

    private fun normalizePath(path: String): String {
        val parts = ArrayDeque<String>()
        for (seg in path.replace('\\', '/').split('/')) {
            when {
                seg.isEmpty() || seg == "." -> Unit
                seg == ".." -> if (parts.isNotEmpty()) parts.removeLast()
                else -> parts.addLast(seg)
            }
        }
        return parts.joinToString("/")
    }

    private fun readZipBytes(zip: ZipFile, path: String): ByteArray? {
        val entry = zip.getEntry(path)
            ?: zip.getEntry(path.removePrefix("/"))
            ?: return null
        return zip.getInputStream(entry).use { it.readBytes() }
    }

    private fun readZipText(zip: ZipFile, path: String): String? {
        val bytes = readZipBytes(zip, path) ?: return null
        return String(bytes, StandardCharsets.UTF_8).removePrefix("\uFEFF")
    }
}
