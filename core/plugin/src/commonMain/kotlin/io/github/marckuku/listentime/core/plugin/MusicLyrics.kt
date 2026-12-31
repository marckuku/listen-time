package io.github.marckuku.listentime.core.plugin

import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.core.platform.HttpRequestSpec
import io.github.marckuku.listentime.core.platform.PlatformFiles
import io.github.marckuku.listentime.core.platform.PlatformHttpClient
import io.github.marckuku.listentime.core.platform.createPlatformHttpClient
import io.github.marckuku.listentime.core.platform.decodeBase64Standard
import io.github.marckuku.listentime.core.platform.md5Hex
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

/** Longest lyric accepted from a plugin, so a wrong link cannot exhaust memory. */
private const val MaxLyricBytes = 1024 * 1024

/** How deep replies are read, so a broken reply tree cannot overflow the stack. */
private const val MaxCommentDepth = 4

/** A song's lyric and its translation, as LRC text. */
data class LyricSource(val rawLrc: String?, val translation: String?) {
    val isEmpty: Boolean get() = rawLrc.isNullOrBlank() && translation.isNullOrBlank()
    val hasDisplayableLines: Boolean get() = parseLrc(rawLrc).isNotEmpty() || parseLrc(translation).isNotEmpty()
}

/** One comment of a song, with MusicFree's fields. */
data class MusicComment(
    val id: String?,
    val nickName: String,
    val avatar: String?,
    val comment: String,
    val like: Long?,
    /** Milliseconds since the epoch. */
    val createAt: Long?,
    val location: String?,
    val replies: List<MusicComment>,
)

/**
 * Universal lyrics and comments pipeline across MusicFree, Ceru v2/v3, LX, and arbitrary custom plugins:
 * user-chosen lyric → cached lyric → own plugin → active playback resolver → cross-source smart match.
 * Empty/unparseable lyrics are never cached.
 */
class MusicLyrics(
    filesDirPath: String,
    cacheDirPath: String,
    private val manager: PluginManager,
    private val catalog: MusicCatalog = MusicCatalog(manager),
    private val httpClient: PlatformHttpClient = createPlatformHttpClient(),
) {
    /** Lyrics the user chose; kept until the app is removed. */
    private val chosen = PlatformFiles.join(filesDirPath, "lyrics")
    private val cache = PlatformFiles.join(cacheDirPath, "lyrics")

    suspend fun lyric(song: MusicItem, activeResolverPlatform: String? = null): LyricSource? = withContext(Dispatchers.IO) {
        read(chosen, song)?.takeIf { it.hasDisplayableLines }?.let { return@withContext it }
        read(cache, song)?.takeIf { it.hasDisplayableLines }?.let { return@withContext it }
        val found = resolveLyric(song, activeResolverPlatform)?.takeIf { it.hasDisplayableLines } ?: return@withContext null
        write(cache, song, found)
        found
    }

    /** Uses the lyric of [match], a result of a lyric search, for [song] from now on. False when it has none. */
    suspend fun choose(song: MusicItem, match: MusicItem): Boolean = withContext(Dispatchers.IO) {
        val found = read(cache, match)?.takeIf { it.hasDisplayableLines }
            ?: fetchFrom(match.platform, match)?.takeIf { it.hasDisplayableLines }
            ?: return@withContext false
        write(chosen, song, found)
        true
    }

    /**
     * Plugins and search types available for manual 歌词搜索: plugins supporting `lyric` search come first,
     * followed by all other enabled catalog plugins that have `getLyric` + `search(music)` (so pure Ceru setups work too).
     */
    fun lyricSearchTargets(): List<Pair<String, SearchType>> {
        val installed = manager.plugins.value.orEmpty().filter { it.enabled && Search in it.info.methods }
        val dedicated = installed.filter { plugin ->
            plugin.searchTypes().let { it == null || LyricType in it }
        }.map { it.platform to SearchType.Lyric }
        val dedicatedSet = dedicated.mapTo(HashSet()) { it.first }
        val musicFallback = installed.filter { plugin ->
            plugin.platform !in dedicatedSet &&
                GetLyric in plugin.info.methods &&
                plugin.searchTypes().let { it == null || MusicType in it }
        }.map { it.platform to SearchType.Music }
        return dedicated + musicFallback
    }

    /** Plugins that search lyrics, in the user's order. */
    fun lyricSearchPlatforms(): List<String> = lyricSearchTargets().map { it.first }

    fun supportsComments(platform: String): Boolean =
        manager.plugins.value.orEmpty().any { it.platform == platform && it.enabled && GetMusicComments in it.info.methods }

    /** One page of [song]'s comments. Throws when the plugin fails or returns nothing. */
    suspend fun comments(song: MusicItem, page: Int): PluginPage<MusicComment> {
        val host = manager.host(song.platform) ?: throw PluginCallException("unavailable")
        val reply = host.call(GetMusicComments, listOf(song.raw, JsonPrimitive(page)))
        val root = reply as? JsonObject ?: throw PluginCallException("empty")
        val data = (root["data"] as? JsonArray).orEmpty().mapNotNull { comment(it) }
        val isEnd = (root["isEnd"] as? JsonPrimitive)?.contentOrNull != "false"
        return PluginPage(data, isEnd)
    }

    private suspend fun resolveLyric(song: MusicItem, activeResolverPlatform: String?): LyricSource? {
        // 1. Song's own catalog plugin
        fetchFrom(song.platform, song)?.takeIf { it.hasDisplayableLines }?.let { return it }

        val installed = manager.plugins.value.orEmpty()
        val own = installed.firstOrNull { it.platform == song.platform }
        val sourceKey = inferMusicPlatformKey(song, own)

        // 2. Active playback resolver (e.g. LX script with `lyric` action)
        val resolverId = activeResolverPlatform?.takeIf { it.isNotBlank() && !it.startsWith("cross:") }
        if (resolverId != null && resolverId != song.platform) {
            val resolverPlugin = installed.firstOrNull { it.platform == resolverId && it.enabled && GetLyric in it.info.methods }
            if (resolverPlugin != null) {
                fetchFrom(resolverPlugin.platform, song, sourceKey)?.takeIf { it.hasDisplayableLines }?.let { return it }
            }
        }

        // 3. Universal cross-source lyric match (works for Bilibili, YouTube, WebDAV, Ceru, or any platform missing lyrics)
        if (!isPrivateOrDirectTrack(song) && song.title.isNotBlank()) {
            fetchCrossSourceLyric(song, sourceKey, installed)?.takeIf { it.hasDisplayableLines }?.let { return it }
        }
        return null
    }

    private suspend fun fetchCrossSourceLyric(
        song: MusicItem,
        sourceKey: String?,
        installed: List<InstalledPlugin>,
    ): LyricSource? {
        val searchers = installed.filter { plugin ->
            plugin.enabled &&
                plugin.isCatalog &&
                plugin.platform != song.platform &&
                GetLyric in plugin.info.methods &&
                Search in plugin.info.methods
        }.sortedBy { plugin ->
            if (sourceKey != null && inferPluginPlatformKey(plugin) == sourceKey) 0 else 1
        }.take(MaxCrossLyricCatalogs)
        if (searchers.isEmpty()) return null

        val firstArtist = splitArtists(song.artist).firstOrNull().orEmpty()
        val query = listOf(song.title.trim(), firstArtist).filter { it.isNotEmpty() }.joinToString(" ")
        if (query.isBlank()) return null

        val matches = withTimeoutOrNull(CrossLyricTimeoutMs) {
            coroutineScope {
                searchers.map { plugin ->
                    async {
                        try {
                            catalog.search(plugin.platform, query, 1, SearchType.Music).items
                                .filterIsInstance<MusicItem>()
                                .map { cand -> cand to scoreTrackMatch(song, cand) }
                                .filter { (_, score) -> score >= CrossSourceMatchThreshold }
                                .sortedByDescending { it.second }
                                .take(2)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            emptyList()
                        }
                    }
                }.awaitAll().flatten()
            }
        }.orEmpty().sortedByDescending { it.second }.take(MaxCrossLyricCandidates)

        for ((cand, _) in matches) {
            fetchFrom(cand.platform, cand)?.takeIf { it.hasDisplayableLines }?.let { return it }
        }
        return null
    }

    private suspend fun fetchFrom(platform: String, song: MusicItem, platformKey: String? = null): LyricSource? {
        val plugin = manager.plugins.value.orEmpty().firstOrNull { it.platform == platform && it.enabled } ?: return null
        val args = buildList<JsonElement> {
            add(song.raw)
            if (plugin.protocol == PluginProtocol.Lx && platformKey != null) {
                val exactKey = plugin.info.resolverSources.keys.firstOrNull {
                    normalizePlatformKey(it) == platformKey || it.equals(platformKey, true)
                } ?: platformKey
                add(JsonPrimitive(exactKey))
            }
        }
        val reply = try {
            manager.host(platform)?.call(GetLyric, args)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        val source = reply as? JsonObject ?: return fallbackEmbedded(song)
        var rawLrc = source.text("rawLrc") ?: source.text("lyric") ?: song.raw.text("rawLrc")
        val translation = source.text("translation") ?: source.text("tlyric")
        if (rawLrc == null && translation == null) {
            val link = source.text("lrc") ?: song.raw.text("lrc")
            rawLrc = if (link != null && link.startsWith("http", ignoreCase = true)) download(link) else link ?: song.raw.text("rawLrc")
        }
        return LyricSource(rawLrc, translation).takeUnless { it.isEmpty }
    }

    private suspend fun fallbackEmbedded(song: MusicItem): LyricSource? {
        val raw = song.raw.text("rawLrc")
        if (raw != null) return LyricSource(raw, null)
        val link = song.raw.text("lrc") ?: return null
        val text = if (link.startsWith("http", ignoreCase = true)) download(link) else link
        return LyricSource(text, null).takeUnless { it.isEmpty }
    }

    private suspend fun download(link: String): String? = try {
        val reply = httpClient.execute(
            HttpRequestSpec(
                method = "GET",
                url = link,
                connectTimeoutMs = 4_000L,
                readTimeoutMs = 4_000L,
                callTimeoutMs = 4_000L,
                followRedirects = true,
            ),
            maxBytes = MaxLyricBytes,
        )
        if (reply.status !in 200..299) null else reply.body?.decodeToString()
    } catch (_: Exception) {
        null
    }

    private fun read(folder: String, song: MusicItem): LyricSource? {
        val (lrc, tran) = files(folder, song)
        val lrcText = PlatformFiles.readTextOrNull(lrc)
        val tranText = PlatformFiles.readTextOrNull(tran)
        if (lrcText == null && tranText == null) return null
        return LyricSource(lrcText, tranText).takeUnless { it.isEmpty }
    }

    private fun write(folder: String, song: MusicItem, source: LyricSource) {
        val (lrc, tran) = files(folder, song)
        try {
            save(lrc, source.rawLrc)
            save(tran, source.translation)
        } catch (_: Exception) {
            // Without the file the lyric is only asked again next time.
        }
    }

    /** Writes through a temporary file, so a half written lyric is never read as a whole one. */
    private fun save(path: String, text: String?) {
        if (text.isNullOrBlank()) {
            PlatformFiles.deleteIfExists(path)
            return
        }
        PlatformFiles.writeTextAtomic(path, text)
    }

    /** MusicFree's file names: md5 of the platform as the folder, md5 of the id as the name. */
    private fun files(folder: String, song: MusicItem): Pair<String, String> {
        val dir = PlatformFiles.join(folder, md5Hex(song.platform))
        val name = md5Hex(song.id)
        return PlatformFiles.join(dir, "$name.lrc") to PlatformFiles.join(dir, "$name.tran.lrc")
    }

    private fun comment(element: JsonElement, depth: Int = 0): MusicComment? {
        val raw = element as? JsonObject ?: return null
        val text = raw.text("comment") ?: return null
        return MusicComment(
            id = raw.text("id"),
            nickName = raw.text("nickName").orEmpty(),
            avatar = raw.text("avatar"),
            comment = text,
            like = (raw["like"] as? JsonPrimitive)?.let { it.longOrNull ?: it.doubleOrNull?.toLong() },
            createAt = (raw["createAt"] as? JsonPrimitive)?.let { it.longOrNull ?: it.doubleOrNull?.toLong() },
            location = raw.text("location"),
            replies = if (depth >= MaxCommentDepth) emptyList()
            else (raw["replies"] as? JsonArray).orEmpty().mapNotNull { comment(it, depth + 1) },
        )
    }

    private fun InstalledPlugin.searchTypes(): List<String>? =
        (info.declared["supportedSearchType"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }

    private companion object {
        const val GetLyric = "getLyric"
        const val GetMusicComments = "getMusicComments"
        const val Search = "search"
        const val LyricType = "lyric"
        const val MusicType = "music"
        const val MaxCrossLyricCatalogs = 4
        const val MaxCrossLyricCandidates = 3
        const val CrossLyricTimeoutMs = 5_000L
    }
}

private fun JsonObject.text(name: String): String? {
    val value = this[name] as? JsonPrimitive ?: return null
    if (value is JsonNull) return null
    return value.contentOrNull?.takeIf { it.isNotEmpty() }
}

/** One line of a lyric. */
data class LyricLine(val timeMs: Long, val text: String)

/**
 * Parses standard LRC (`[mm:ss.xx]` with arbitrary fractional digits), word-timed YRC/QRC/KRC (`[startMs,durationMs]`),
 * Base64-encoded LRC, HTML-escaped lyrics, and plain untimed lyrics without dropping mixed-format lines.
 */
fun parseLrc(text: String?): List<LyricLine> {
    if (text.isNullOrBlank()) return emptyList()
    val decoded = decodeHtmlEntities(maybeDecodeBase64Lrc(text.removePrefix("\uFEFF")))
    val rows = decoded.lines()
    val offset = rows.firstNotNullOfOrNull { OffsetTag.find(it)?.groupValues?.get(1)?.trim()?.toLongOrNull() } ?: 0L
    val lines = mutableListOf<LyricLine>()
    var plain = 0
    for (row in rows) {
        val trimmed = row.trim()
        if (trimmed.isEmpty()) continue
        // 1. Standard LRC `[mm:ss.xxx]` (may carry multiple tags per row or inline word-timing tokens)
        val tags = TimeTag.findAll(row).toList()
        if (tags.isNotEmpty()) {
            val words = stripInlineWordTokens(row.substring(tags.last().range.last + 1))
            for (tag in tags) {
                val minutes = tag.groupValues[1].toLongOrNull() ?: continue
                val seconds = tag.groupValues[2].toLongOrNull() ?: continue
                val fraction = tag.groupValues[3]
                val millis = when (fraction.length) {
                    0 -> 0L
                    1 -> fraction.toLong() * 100
                    2 -> fraction.toLong() * 10
                    else -> fraction.take(3).toLong()
                }
                val time = (minutes * 60_000 + seconds * 1_000 + millis - offset).coerceAtLeast(0)
                lines += LyricLine(time, words)
            }
            continue
        }
        // 2. YRC / QRC / KRC line-level `[startMs,durationMs]...`
        val msMatch = MsLineTag.matchEntire(trimmed)
        if (msMatch != null) {
            val startMs = msMatch.groupValues[1].toLongOrNull() ?: continue
            val words = stripInlineWordTokens(msMatch.groupValues[3])
            if (words.isNotEmpty()) {
                lines += LyricLine((startMs - offset).coerceAtLeast(0), words)
            }
            continue
        }
        if (MetaTag.matches(trimmed)) continue
        plain++
    }
    if (lines.isEmpty() && plain > 0) {
        return rows.map { stripInlineWordTokens(it) }
            .filter { it.isNotEmpty() && !MetaTag.matches(it) }
            .map { LyricLine(0, it) }
    }
    return lines.sortedBy { it.timeMs }
}

private fun maybeDecodeBase64Lrc(input: String): String {
    val trimmed = input.trim()
    if (trimmed.length < 24 || '[' in trimmed || '\n' in trimmed && !trimmed.all { it.isWhitespace() || it.isLetterOrDigit() || it in "+/=" }) {
        return input
    }
    val compact = trimmed.filterNot { it.isWhitespace() }
    if (compact.length % 4 != 0 || !Base64Regex.matches(compact)) return input
    return try {
        val decoded = decodeBase64Standard(compact).decodeToString()
        if ('[' in decoded || '\n' in decoded) decoded else input
    } catch (_: Exception) {
        input
    }
}

private fun decodeHtmlEntities(text: String): String {
    if ('&' !in text) return text
    return text
        .replace("&apos;", "'")
        .replace("&#39;", "'")
        .replace("&#58;", ":")
        .replace("&quot;", "\"")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&#10;", "\n")
        .replace("&#13;", "")
        .replace("&amp;", "&")
}

private fun stripInlineWordTokens(raw: String): String =
    raw.replace(InlineWordTimingRegex, "")
        .replace(BareTimingLineRegex, "")
        .trim()

private val TimeTag = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,6}))?]""")
private val MsLineTag = Regex("""^\[(\d{1,9})\s*,\s*(\d{1,9})](.*)$""")
private val OffsetTag = Regex("""\[offset:\s*([+-]?\d+)\s*]""", RegexOption.IGNORE_CASE)
private val MetaTag = Regex("""^\[[a-zA-Z#]+:.*]$""")
private val InlineWordTimingRegex = Regex("""\(\s*-?\d+\s*,\s*-?\d+(?:\s*,\s*-?\d+)?\s*\)|<\s*-?\d+\s*,\s*-?\d+(?:\s*,\s*-?\d+)?\s*>""")
private val BareTimingLineRegex = Regex("""^\s*-?\d+\s*,\s*-?\d+(?:\s*,\s*-?\d+)?\s*$""")
private val Base64Regex = Regex("""^[A-Za-z0-9+/=]+$""")
