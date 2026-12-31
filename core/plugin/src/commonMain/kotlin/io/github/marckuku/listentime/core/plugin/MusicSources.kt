package io.github.marckuku.listentime.core.plugin

import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.core.platform.ConcurrentMap
import io.github.marckuku.listentime.core.platform.PlatformFiles
import io.github.marckuku.listentime.core.platform.encodeBase64Standard
import io.github.marckuku.listentime.core.platform.parseHttpUrl
import io.github.marckuku.listentime.core.platform.urlDecodePercent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

/** Outcome of one source resolution attempt inside [MusicSources]. */
enum class SourceAttemptOutcome {
    Success,
    NoLink,
    Timeout,
    NetworkError,
    Error,
}

/** Live progress reported while resolving a song's playback URL. */
data class SourceResolveProgress(
    val sourceName: String,
    val isCrossSource: Boolean = false,
)

/** One completed candidate attempt in the current song's resolve trace. */
data class SourceAttemptTrace(
    val sourceName: String,
    val sourcePlatform: String? = null,
    val outcome: SourceAttemptOutcome,
    val quality: String? = null,
    val isCrossSource: Boolean = false,
)

/**
 * Universal, platform-agnostic song source resolver:
 * 1. Downloaded local file (plays offline without calling any plugin)
 * 2. Same-source external resolver chain (session override → per-source route → default resolver → backup resolvers)
 * 3. Song's own catalog plugin (primary for independent/self-hosted platforms; fallback when enabled)
 * 4. Cross-source smart match (when enabled, matches title + artist + duration across other enabled catalogs)
 *
 * URLs are only committed to persistent [MediaSourceCache] after playback actually succeeds ([confirmPlayback]),
 * preventing broken links or VIP trial clips from poisoning the cache.
 */
class MusicSources(
    filesDirPath: String,
    private val manager: PluginManager,
    private val catalog: MusicCatalog = MusicCatalog(manager),
    private val isOffline: () -> Boolean = { false },
    /** A finished download of the song, which plays without asking a plugin (MP-01). */
    private val localFilePath: (MusicItem) -> String? = { null },
) {
    private val cache = MediaSourceCache(PlatformFiles.join(filesDirPath, "music-media-cache.json"))
    /** Per-song session override set from the player ("own" or a resolver's `platform` ID). */
    private val sessionOverrides = ConcurrentMap<String, String>()

    fun setSongResolverOverride(songKey: String, resolverPlatform: String?) {
        if (resolverPlatform.isNullOrBlank()) sessionOverrides.remove(songKey)
        else sessionOverrides[songKey] = resolverPlatform
    }

    fun songResolverOverride(songKey: String): String? = sessionOverrides[songKey]

    /**
     * The primary resolver scope currently expected for [song] (`"own"` or an external resolver's `platform` ID).
     * Used by [MusicPlayback] so cached audio from a previous resolver is never replayed after switching resolvers.
     */
    fun expectedResolverScope(song: MusicItem): String {
        val installed = manager.plugins.value.orEmpty()
        val own = installed.firstOrNull { it.platform == song.platform }?.takeIf { it.enabled }
        val platformKey = inferMusicPlatformKey(song, own)
        val candidates = buildCandidates(song, own, installed, platformKey, manager.resolverConfig.value, sessionOverrides[song.key])
        val primary = candidates.firstOrNull() ?: return ResolverConfig.RouteOwn
        return if (primary.platform == song.platform) ResolverConfig.RouteOwn else primary.platform
    }

    /** Display name of an external resolver scope, or null for `"own"`. */
    fun resolverDisplayName(scope: String): String? {
        if (scope == ResolverConfig.RouteOwn) return null
        return manager.plugins.value.orEmpty().firstOrNull { it.platform == scope }?.displayName
    }

    /** Enabled resolver or same-platform playable plugins that can resolve [song]. */
    fun availableResolversFor(song: MusicItem): List<InstalledPlugin> {
        val installed = manager.plugins.value.orEmpty()
        val own = installed.firstOrNull { it.platform == song.platform }
        val platformKey = inferMusicPlatformKey(song, own) ?: return emptyList()
        return installed.filter { plugin ->
            plugin.platform != song.platform && plugin.canResolvePlatform(platformKey)
        }.sortedBy { if (it.role == PluginRole.Resolver) 0 else 1 }
    }

    /** True when another enabled searchable catalog can be tried for cross-source matching on [song]. */
    fun hasCrossSourceCandidates(song: MusicItem): Boolean {
        if (isPrivateOrDirectTrack(song) || song.title.isBlank()) return false
        return manager.plugins.value.orEmpty().any { plugin ->
            plugin.enabled &&
                plugin.isCatalog &&
                plugin.platform != song.platform &&
                SearchMethod in plugin.info.methods
        }
    }

    /** Whether [actualDurationSec] should be rejected as a VIP preview clip according to user settings. */
    fun shouldRejectPreviewClip(song: MusicItem, actualDurationSec: Double): Boolean =
        manager.resolverConfig.value.rejectPreviewClips && isLikelyPreviewClip(song, actualDurationSec)

    /** Commits a verified playable link into the persistent URL cache (skipped for cross-source and `no-store` plugins). */
    suspend fun confirmPlayback(song: MusicItem, quality: String, source: MediaSource) {
        if (source.localPath != null || source.isCrossSource) return
        val own = manager.plugins.value.orEmpty().firstOrNull { it.platform == song.platform }
        val cacheControl = (own?.info?.declared?.get("cacheControl") as? JsonPrimitive)?.contentOrNull ?: NoCache
        if (cacheControl == NoStore) return
        val scopePlatform = source.resolverPlatform ?: song.platform
        cache.put("${song.key}::$scopePlatform", quality, source)
    }

    /** Removes a failed or preview-clip URL from the persistent URL cache so future attempts re-resolve cleanly. */
    suspend fun invalidateCachedUrl(song: MusicItem, quality: String, resolverPlatform: String?) {
        val scopePlatform = resolverPlatform ?: song.platform
        cache.remove("${song.key}::$scopePlatform", quality)
    }

    /**
     * Resolves one playable attempt for [song] across [qualities], skipping any URLs in [failedUrls] and any scopes
     * in [failedScopes]. Supports fast-failover, live progress reporting, and universal cross-source matching.
     */
    suspend fun resolveAttempt(
        song: MusicItem,
        qualities: List<String>,
        failedUrls: Set<String> = emptySet(),
        failedScopes: Set<String> = emptySet(),
        commitImmediately: Boolean = false,
        onProgress: (SourceResolveProgress) -> Unit = {},
        onAttempt: (SourceAttemptTrace) -> Unit = {},
    ): Pair<String, MediaSource>? {
        localFilePath(song)?.takeIf { withContext(Dispatchers.IO) { PlatformFiles.isRegularFile(it) } }?.let { path ->
            val fileUrl = pathToFileUri(path)
            if (fileUrl !in failedUrls) {
                val q = qualities.firstOrNull() ?: DefaultQuality
                return q to MediaSource(fileUrl, emptyMap(), q, path)
            }
        }
        val installed = manager.plugins.value.orEmpty()
        val own = installed.firstOrNull { it.platform == song.platform }?.takeIf { it.enabled }
        val platformKey = inferMusicPlatformKey(song, own)
        val config = manager.resolverConfig.value
        val override = sessionOverrides[song.key]
        val forceCrossSource = override == ResolverConfig.RouteCrossSource
        val candidates = if (forceCrossSource) {
            emptyList()
        } else {
            buildCandidates(song, own, installed, platformKey, config, override)
        }

        val cacheControl = (own?.info?.declared?.get("cacheControl") as? JsonPrimitive)?.contentOrNull ?: NoCache
        val hasBackups = candidates.size > 1 || (config.crossSourceFallback && !isPrivateOrDirectTrack(song))
        for (candidate in candidates) {
            val isExternal = candidate.platform != song.platform
            val scopeKey = if (isExternal) candidate.platform else ResolverConfig.RouteOwn
            if (scopeKey in failedScopes || candidate.platform in failedScopes) continue
            onProgress(SourceResolveProgress(candidate.displayName, isCrossSource = false))
            var candidateOutcome = SourceAttemptOutcome.NoLink
            for (quality in qualities) {
                val outcome = resolveCandidate(
                    candidate = candidate,
                    song = song,
                    quality = quality,
                    platformKey = platformKey,
                    isExternal = isExternal,
                    allowRetry = !isExternal && !hasBackups,
                    cacheControl = cacheControl,
                    failedUrls = failedUrls,
                    commitImmediately = commitImmediately,
                )
                when (outcome) {
                    is ResolveCallResult.Found -> {
                        onAttempt(
                            SourceAttemptTrace(
                                sourceName = candidate.displayName,
                                sourcePlatform = candidate.platform,
                                outcome = SourceAttemptOutcome.Success,
                                quality = quality,
                                isCrossSource = false,
                            ),
                        )
                        return quality to outcome.source
                    }
                    ResolveCallResult.Timeout -> {
                        candidateOutcome = SourceAttemptOutcome.Timeout
                        // Avoid stalling across all 4 qualities when the upstream host timed out.
                        break
                    }
                    ResolveCallResult.NetworkError -> {
                        candidateOutcome = SourceAttemptOutcome.NetworkError
                        break
                    }
                    ResolveCallResult.Error -> {
                        if (candidateOutcome == SourceAttemptOutcome.NoLink) candidateOutcome = SourceAttemptOutcome.Error
                    }
                    ResolveCallResult.NoLink -> Unit
                }
            }
            onAttempt(
                SourceAttemptTrace(
                    sourceName = candidate.displayName,
                    sourcePlatform = candidate.platform,
                    outcome = candidateOutcome,
                    isCrossSource = false,
                ),
            )
        }

        // Tier 3: Universal cross-source smart match across other enabled searchable catalogs.
        val allowCrossSource = forceCrossSource || (override == null && config.crossSourceFallback)
        if (allowCrossSource && !isPrivateOrDirectTrack(song) && song.title.isNotBlank()) {
            onProgress(SourceResolveProgress("", isCrossSource = true))
            resolveCrossSource(
                original = song,
                qualities = qualities,
                installed = installed,
                config = config,
                failedUrls = failedUrls,
                failedScopes = failedScopes,
                onProgress = onProgress,
                onAttempt = onAttempt,
            )?.let { return it }
        }
        return null
    }

    /** Convenience entry for downloads & one-shot callers (commits URLs immediately). */
    suspend fun mediaSourceAcrossQualities(song: MusicItem, qualities: List<String>): Pair<String, MediaSource>? =
        resolveAttempt(song, qualities, commitImmediately = true)

    suspend fun mediaSource(song: MusicItem, quality: String = DefaultQuality): MediaSource? =
        resolveAttempt(song, listOf(quality), commitImmediately = true)?.second

    private suspend fun resolveCrossSource(
        original: MusicItem,
        qualities: List<String>,
        installed: List<InstalledPlugin>,
        config: ResolverConfig,
        failedUrls: Set<String>,
        failedScopes: Set<String>,
        onProgress: (SourceResolveProgress) -> Unit = {},
        onAttempt: (SourceAttemptTrace) -> Unit = {},
    ): Pair<String, MediaSource>? {
        val originalSourceKey = inferMusicPlatformKey(original, installed.firstOrNull { it.platform == original.platform })
        val searchableCatalogs = installed.filter { plugin ->
            plugin.enabled &&
                plugin.isCatalog &&
                plugin.platform != original.platform &&
                SearchMethod in plugin.info.methods &&
                plugin.platform !in failedScopes
        }.sortedBy { plugin ->
            // Prefer other platforms first when same platform already failed, while still allowing alternate-protocol catalogs of the same platform.
            if (inferPluginPlatformKey(plugin) == originalSourceKey) 1 else 0
        }.take(MaxCrossSourceCatalogs)
        if (searchableCatalogs.isEmpty()) return null

        val firstArtist = splitArtists(original.artist).firstOrNull().orEmpty()
        val query = listOf(original.title.trim(), firstArtist).filter { it.isNotEmpty() }.joinToString(" ")
        if (query.isBlank()) return null

        val rankedMatches = withTimeoutOrNull(CrossSourceSearchTimeoutMs) {
            coroutineScope {
                searchableCatalogs.map { plugin ->
                    async {
                        try {
                            val page = catalog.search(plugin.platform, query, 1, SearchType.Music)
                            page.items.filterIsInstance<MusicItem>()
                                .map { cand -> cand to scoreTrackMatch(original, cand) }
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
        }.orEmpty().sortedByDescending { it.second }.take(MaxCrossSourceCandidates)

        if (rankedMatches.isEmpty()) {
            onAttempt(
                SourceAttemptTrace(
                    sourceName = "",
                    outcome = SourceAttemptOutcome.NoLink,
                    isCrossSource = true,
                ),
            )
            return null
        }

        for ((matchedSong, _) in rankedMatches) {
            val matchedOwn = installed.firstOrNull { it.platform == matchedSong.platform }?.takeIf { it.enabled } ?: continue
            val matchedKey = inferMusicPlatformKey(matchedSong, matchedOwn)
            val matchedCandidates = buildCandidates(
                song = matchedSong,
                own = matchedOwn,
                installed = installed,
                platformKey = matchedKey,
                config = config,
                override = null,
            )
            for (candidate in matchedCandidates) {
                val isExternal = candidate.platform != matchedSong.platform
                val displayLabel = if (isExternal) {
                    "${matchedOwn.displayName} · ${candidate.displayName}"
                } else {
                    matchedOwn.displayName
                }
                onProgress(SourceResolveProgress(displayLabel, isCrossSource = true))
                var outcomeKind = SourceAttemptOutcome.NoLink
                for (quality in qualities) {
                    when (val result = resolveWith(candidate, matchedSong, quality, matchedKey, isExternal, allowRetry = false)) {
                        is ResolveCallResult.Found -> {
                            val resolved = result.source
                            if (resolved.url in failedUrls) continue
                            onAttempt(
                                SourceAttemptTrace(
                                    sourceName = displayLabel,
                                    sourcePlatform = "cross:${matchedSong.platform}:${candidate.platform}",
                                    outcome = SourceAttemptOutcome.Success,
                                    quality = quality,
                                    isCrossSource = true,
                                ),
                            )
                            return quality to resolved.copy(
                                resolverPlatform = "cross:${matchedSong.platform}:${candidate.platform}",
                                resolverName = displayLabel,
                                isCrossSource = true,
                            )
                        }
                        ResolveCallResult.Timeout -> {
                            outcomeKind = SourceAttemptOutcome.Timeout
                            break
                        }
                        ResolveCallResult.NetworkError -> {
                            outcomeKind = SourceAttemptOutcome.NetworkError
                            break
                        }
                        ResolveCallResult.Error -> {
                            if (outcomeKind == SourceAttemptOutcome.NoLink) outcomeKind = SourceAttemptOutcome.Error
                        }
                        ResolveCallResult.NoLink -> Unit
                    }
                }
                onAttempt(
                    SourceAttemptTrace(
                        sourceName = displayLabel,
                        sourcePlatform = "cross:${matchedSong.platform}:${candidate.platform}",
                        outcome = outcomeKind,
                        isCrossSource = true,
                    ),
                )
            }
        }
        return null
    }

    private suspend fun resolveCandidate(
        candidate: InstalledPlugin,
        song: MusicItem,
        quality: String,
        platformKey: String?,
        isExternal: Boolean,
        allowRetry: Boolean,
        cacheControl: String,
        failedUrls: Set<String>,
        commitImmediately: Boolean,
    ): ResolveCallResult {
        val cacheKey = "${song.key}::${candidate.platform}"
        val cached = cache.get(cacheKey, quality)?.takeIf { it.url !in failedUrls }
        if (cached != null && (cacheControl == Cache || (cacheControl == NoCache && offline()))) {
            return ResolveCallResult.Found(
                cached.copy(
                    resolverPlatform = if (isExternal) candidate.platform else null,
                    resolverName = if (isExternal) candidate.displayName else null,
                ),
            )
        }
        val result = resolveWith(candidate, song, quality, platformKey, isExternal, allowRetry)
        if (result !is ResolveCallResult.Found) return result
        if (result.source.url in failedUrls) return ResolveCallResult.NoLink
        if (commitImmediately && cacheControl != NoStore) cache.put(cacheKey, quality, result.source)
        return result
    }

    private fun buildCandidates(
        song: MusicItem,
        own: InstalledPlugin?,
        installed: List<InstalledPlugin>,
        platformKey: String?,
        config: ResolverConfig,
        override: String?,
    ): List<InstalledPlugin> {
        val list = mutableListOf<InstalledPlugin>()
        fun appendUnique(plugin: InstalledPlugin) {
            if (list.none { it.platform == plugin.platform }) list += plugin
        }

        // 1. Explicit in-player per-song override wins (strictly single target; no silent hijack)
        if (override != null) {
            if (override == ResolverConfig.RouteOwn) {
                if (own != null) appendUnique(own)
                return list
            }
            installed.firstOrNull { it.platform == override && it.enabled && GetMediaSource in it.info.methods }?.let {
                appendUnique(it)
            }
            return list
        }

        // 2. Global default resolver & per-source route (supports dedicated resolvers AND same-platform MusicFree/Ceru plugins)
        val samePlatformCatalogBackups = mutableListOf<InstalledPlugin>()
        if (platformKey != null && !isPrivateOrDirectTrack(song)) {
            val perPlatform = config.platformRoutes[platformKey]
            val route = when {
                perPlatform == null || perPlatform == ResolverConfig.RouteDefault -> config.effectiveDefault
                else -> perPlatform
            }
            val dedicatedResolvers = installed.filter { plugin ->
                plugin.platform != song.platform &&
                    plugin.role == PluginRole.Resolver &&
                    plugin.canResolvePlatform(platformKey)
            }
            val catalogResolvers = installed.filter { plugin ->
                plugin.platform != song.platform &&
                    plugin.role != PluginRole.Resolver &&
                    plugin.canResolvePlatform(platformKey)
            }
            when (route) {
                ResolverConfig.RouteOwn -> Unit // Skip external resolvers
                ResolverConfig.RouteAuto -> {
                    dedicatedResolvers.forEach(::appendUnique)
                    if (config.fallbackOwn) samePlatformCatalogBackups += catalogResolvers
                }
                else -> {
                    installed.firstOrNull {
                        it.platform == route &&
                            it.platform != song.platform &&
                            it.canResolvePlatform(platformKey)
                    }?.let(::appendUnique)
                    if (config.fallbackOwn) {
                        dedicatedResolvers.filter { it.platform != route }.forEach(::appendUnique)
                        samePlatformCatalogBackups += catalogResolvers.filter { it.platform != route }
                    }
                }
            }
        }

        // 3. Song's own catalog plugin (primary when no dedicated/explicit resolver matched, or fallback when enabled)
        if (own != null && (list.isEmpty() || config.fallbackOwn)) {
            appendUnique(own)
        }
        // 4. Same-platform backup catalog plugins (e.g. single-platform MusicFree plugins with getMediaSource)
        if (config.fallbackOwn) {
            samePlatformCatalogBackups.forEach(::appendUnique)
        }
        return list
    }

    private sealed interface ResolveCallResult {
        data class Found(val source: MediaSource) : ResolveCallResult
        data object NoLink : ResolveCallResult
        data object Timeout : ResolveCallResult
        data object NetworkError : ResolveCallResult
        data object Error : ResolveCallResult
    }

    private suspend fun resolveWith(
        parser: InstalledPlugin,
        song: MusicItem,
        quality: String,
        platformKey: String?,
        isExternal: Boolean,
        allowRetry: Boolean = !isExternal,
    ): ResolveCallResult {
        if (GetMediaSource !in parser.info.methods) {
            if (isExternal) return ResolveCallResult.NoLink
            val fallback = (song.qualityUrl(quality) ?: song.raw.string("url"))
                ?.takeIf { it.isNotEmpty() }
                ?.let { authorized(it, emptyMap(), quality, null, null) }
            return if (fallback != null) ResolveCallResult.Found(fallback) else ResolveCallResult.NoLink
        }
        val args = buildList<JsonElement> {
            add(song.raw)
            add(JsonPrimitive(quality))
            if (parser.protocol == PluginProtocol.Lx && platformKey != null) {
                val exactKey = parser.info.resolverSources.keys.firstOrNull {
                    normalizePlatformKey(it) == platformKey || it.equals(platformKey, true)
                } ?: platformKey
                add(JsonPrimitive(exactKey))
            }
        }
        var attempts = if (allowRetry) 2 else 1
        while (true) {
            try {
                val host = manager.host(parser.platform) ?: throw PluginCallException("unavailable")
                val root = host.call(GetMediaSource, args)?.takeUnless { it is JsonNull }
                val url = (if (root == null && !isExternal) song.qualityUrl(quality) else (root as? JsonObject)?.string("url"))
                    ?.takeIf { it.isNotEmpty() } ?: return ResolveCallResult.NoLink
                return ResolveCallResult.Found(
                    authorized(
                        url = url,
                        headers = ((root as? JsonObject)?.get("headers") as? JsonObject).strings(),
                        quality = quality,
                        resolverPlatform = if (isExternal) parser.platform else null,
                        resolverName = if (isExternal) parser.displayName else null,
                    ),
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                val classified = classifyResolveError(e)
                if (classified == ResolveCallResult.Timeout || classified == ResolveCallResult.NetworkError || --attempts == 0) {
                    return classified
                }
                delay(RetryDelayMs)
            }
        }
    }

    private fun classifyResolveError(e: Exception): ResolveCallResult {
        val msg = e.message.orEmpty().lowercase()
        return when {
            "timeout" in msg || "econnaborted" in msg -> ResolveCallResult.Timeout
            "network" in msg || "err_network" in msg || "unavailable" in msg -> ResolveCallResult.NetworkError
            else -> ResolveCallResult.Error
        }
    }

    private fun InstalledPlugin.matchesPlatformKey(platformKey: String): Boolean =
        info.resolverSources.keys.any { key -> normalizePlatformKey(key) == platformKey || key.equals(platformKey, true) }

    /** True when this enabled plugin can resolve playback URLs for [platformKey] (LX, Ceru, or same-platform MusicFree). */
    private fun InstalledPlugin.canResolvePlatform(platformKey: String): Boolean {
        if (!enabled || GetMediaSource !in info.methods) return false
        if (info.resolverSources.isNotEmpty()) return matchesPlatformKey(platformKey)
        return inferPluginPlatformKey(this) == platformKey
    }

    /** MusicFree's `formatAuthUrl`: `user:pass@` in a link becomes a Basic `Authorization` header. */
    private fun authorized(
        url: String,
        headers: Map<String, String>,
        quality: String,
        resolverPlatform: String?,
        resolverName: String?,
    ): MediaSource {
        val parsed = parseHttpUrl(url)
        val userInfo = parsed?.userInfo
        val colon = userInfo?.indexOf(':') ?: -1
        if (parsed == null || userInfo == null || colon <= 0 || colon == userInfo.lastIndex) {
            return MediaSource(url, headers, quality, null, resolverPlatform, resolverName)
        }
        val user = urlDecodePercent(userInfo.substring(0, colon))
        val pass = urlDecodePercent(userInfo.substring(colon + 1))
        if (user.isEmpty() || pass.isEmpty()) {
            return MediaSource(url, headers, quality, null, resolverPlatform, resolverName)
        }
        val token = encodeBase64Standard("$user:$pass".encodeToByteArray())
        val strippedUrl = buildString {
            append(parsed.scheme).append("://").append(parsed.host)
            val defaultPort = if (parsed.scheme == "https") 443 else 80
            if (parsed.port != null && parsed.port != defaultPort) append(':').append(parsed.port)
            append(parsed.rawPath)
            if (parsed.rawQuery != null) append('?').append(parsed.rawQuery)
            if (parsed.rawFragment != null) append('#').append(parsed.rawFragment)
        }
        return MediaSource(
            strippedUrl,
            headers + ("Authorization" to "Basic $token"),
            quality,
            null,
            resolverPlatform,
            resolverName,
        )
    }

    private fun offline(): Boolean = isOffline()

    private fun pathToFileUri(path: String): String {
        val normalized = path.replace('\\', '/')
        val prefix = if (normalized.startsWith("/")) "file://" else "file:///"
        val encoded = buildString(normalized.length) {
            for (ch in normalized) {
                when {
                    ch in 'A'..'Z' || ch in 'a'..'z' || ch in '0'..'9' || ch in "/-_.~!$&'()*+,;=:@" -> append(ch)
                    else -> {
                        for (b in ch.toString().encodeToByteArray()) {
                            val v = b.toInt() and 0xFF
                            append('%').append("0123456789ABCDEF"[v ushr 4]).append("0123456789ABCDEF"[v and 0x0F])
                        }
                    }
                }
            }
        }
        return prefix + encoded
    }

    private companion object {
        const val DefaultQuality = "standard"
        const val GetMediaSource = "getMediaSource"
        const val SearchMethod = "search"
        const val Cache = "cache"
        const val NoCache = "no-cache"
        const val NoStore = "no-store"
        const val RetryDelayMs = 150L
        const val MaxCrossSourceCatalogs = 5
        const val MaxCrossSourceCandidates = 4
        const val CrossSourceSearchTimeoutMs = 6_000L
    }
}

/**
 * Media link cache: the links plugins gave, per song+resolver and quality, kept across launches.
 * When it holds 800 entries the oldest half is dropped.
 */
private class MediaSourceCache(private val filePath: String) {
    private val lock = Mutex()
    private var songs: LinkedHashMap<String, JsonObject>? = null

    suspend fun get(key: String, quality: String): MediaSource? = lock.withLock {
        val entry = load()[key]?.get(quality) as? JsonObject ?: return@withLock null
        val url = entry.string("url")?.takeIf { it.isNotEmpty() } ?: return@withLock null
        val headers = (entry["headers"] as? JsonObject).strings()
        val agent = entry.string("userAgent")?.takeIf { agent -> agent.isNotEmpty() && headers.keys.none { it.equals(UserAgent, true) } }
        MediaSource(url, if (agent == null) headers else headers + (UserAgent to agent), quality)
    }

    suspend fun put(key: String, quality: String, source: MediaSource) = lock.withLock {
        val all = load()
        if (all.size >= MaxSongs) all.keys.take(MaxSongs / 2).forEach { all.remove(it) }
        val previous = all.remove(key) ?: JsonObject(emptyMap())
        all[key] = JsonObject(previous + (quality to buildJsonObject {
            put("url", source.url)
            put("headers", JsonObject(source.headers.mapValues { JsonPrimitive(it.value) }))
            source.headers[UserAgent]?.let { put("userAgent", it) }
        }))
        persistLocked(all)
    }

    suspend fun remove(key: String, quality: String) = lock.withLock {
        val all = load()
        val previous = all[key] ?: return@withLock
        if (quality !in previous) return@withLock
        val updated = JsonObject(previous - quality)
        if (updated.isEmpty()) all.remove(key) else all[key] = updated
        persistLocked(all)
    }

    private suspend fun persistLocked(all: LinkedHashMap<String, JsonObject>) {
        withContext(Dispatchers.IO) {
            runCatching { PlatformFiles.writeTextAtomic(filePath, JsonObject(all).toString()) }
        }
    }

    private suspend fun load(): LinkedHashMap<String, JsonObject> = songs ?: withContext(Dispatchers.IO) {
        val read = LinkedHashMap<String, JsonObject>()
        try {
            val raw = PlatformFiles.readTextOrNull(filePath)
            if (raw != null) Json.parseToJsonElement(raw).jsonObject.forEach { (key, value) ->
                if (value is JsonObject) read[key] = value
            }
        } catch (_: Exception) {
            // A damaged cache only means the links are asked again.
        }
        read
    }.also { songs = it }

    private companion object {
        const val MaxSongs = 800
        const val UserAgent = "user-agent"
    }
}

private fun MusicItem.qualityUrl(quality: String): String? = ((raw["qualities"] as? JsonObject)?.get(quality) as? JsonObject)?.string("url")

private fun JsonObject?.strings(): Map<String, String> =
    this?.mapNotNull { (key, value) -> (value as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content?.let { key to it } }?.toMap().orEmpty()

private fun JsonObject.string(name: String): String? {
    val value: JsonElement = this[name] ?: return null
    return (value as? JsonPrimitive)?.takeUnless { it is JsonNull }?.contentOrNull
}
