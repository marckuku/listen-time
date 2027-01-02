package io.github.marckuku.listentime.shared.backup

import io.github.marckuku.listentime.core.account.AccountSnapshot
import io.github.marckuku.listentime.core.account.AccountSnapshotCodec
import io.github.marckuku.listentime.core.ai.AiConfig
import io.github.marckuku.listentime.core.book.BookBackupData
import io.github.marckuku.listentime.core.book.ZIP_ASSET_BG_PREFIX
import io.github.marckuku.listentime.core.book.ZIP_ASSET_COVER_PREFIX
import io.github.marckuku.listentime.core.book.ZIP_ASSET_LOCAL_PREFIX
import io.github.marckuku.listentime.core.download.DownloadTask
import io.github.marckuku.listentime.core.media.AlbumAudio
import io.github.marckuku.listentime.core.media.BookmarkEntry
import io.github.marckuku.listentime.core.media.BookmarkSource
import io.github.marckuku.listentime.core.media.ListenRecord
import io.github.marckuku.listentime.core.media.MusicPlaySource
import io.github.marckuku.listentime.core.media.MusicQuality
import io.github.marckuku.listentime.core.model.AlbumSkip
import io.github.marckuku.listentime.core.model.ContentKind
import io.github.marckuku.listentime.core.plugin.files
import io.github.marckuku.listentime.core.speech.AlbumGlossary
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.book.JvmSharedBookGateway
import io.github.marckuku.listentime.shared.settings.SharedAggregateSearchSource
import io.github.marckuku.listentime.shared.settings.SharedContentModule
import io.github.marckuku.listentime.shared.settings.SharedContentModules
import io.github.marckuku.listentime.shared.settings.SharedMusicBrowsePrefsSnapshot
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.time.Instant
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlinx.serialization.builtins.ListSerializer

private data class JvmBackupSettings(
    val appearanceThemeMode: String? = null,
    val appearanceSeedColor: Long? = null,
    val appearanceOledBlack: Boolean? = null,
    val appearanceTextScale: Float? = null,
    val musicPlayQuality: MusicQuality? = null,
    val musicDownloadQuality: MusicQuality? = null,
    val musicBrowsePrefs: SharedMusicBrowsePrefsSnapshot? = null,
    val episodeCacheLimit: Long? = null,
    val musicCacheLimit: Long? = null,
    val albumSkips: Map<String, AlbumSkip>? = null,
    val albumAudio: Map<String, AlbumAudio>? = null,
    val aiConfig: AiConfig? = null,
    val glossaries: List<AlbumGlossary>? = null,
    val autoTranscribe: Boolean? = null,
    val contentModules: Set<SharedContentModule>? = null,
    val firstContentModule: SharedContentModule? = null,
)

private class JvmSharedBackupDraft(
    override val preview: SharedBackupPreview,
    val settings: JvmBackupSettings?,
    val listens: List<ListenRecord>?,
    val bookmarks: List<BookmarkEntry>?,
    val musicLibrary: JsonObject?,
    val downloads: List<DownloadTask>?,
    val accounts: AccountSnapshot?,
    val pluginsIndexJson: String?,
    val pluginScripts: Map<String, ByteArray>,
    val books: BookBackupData?,
    val tempArchiveFile: File?,
) : SharedBackupDraft {
    override fun cleanup() {
        tempArchiveFile?.let { runCatching { it.delete() } }
    }
}

/**
 * JVM/Android/Desktop `.zip` backup gateway producing and consuming archives 100% compatible with
 * Android `BackupArchive` (`type = "listen_time_backup"`, `formatVersion = 2`, backward-compatible with `1`).
 */
private class JvmSharedBackupGateway(
    private val graph: AppGraph,
) : SharedBackupGateway {

    private val bookManager get() = (graph.books as? JvmSharedBookGateway)?.manager

    override suspend fun localBooksStats(): SharedLocalBooksStats = withContext(Dispatchers.IO) {
        val stats = bookManager?.localBooksStats()
        SharedLocalBooksStats(count = stats?.count ?: 0, totalBytes = stats?.totalBytes ?: 0L)
    }

    override suspend fun exportToFile(
        targetPath: String,
        versionName: String,
        includeAccounts: Boolean,
        includeLocalBooks: Boolean,
    ) = withContext(Dispatchers.IO) {
        val target = File(targetPath)
        target.parentFile?.mkdirs()

        val settingsObj = buildJsonObject {
            putJsonObject("appearance") {
                put("themeMode", graph.kvFactory.open("desktop-window").getString("theme_mode", "system"))
                val desktopPrefs = graph.kvFactory.open("desktop-window")
                if (desktopPrefs.contains("seed_color")) put("seedColor", desktopPrefs.getLong("seed_color", 0L)) else put("seedColor", JsonNull)
                put("oledBlack", desktopPrefs.getBoolean("oled_black", false))
                put("textScale", desktopPrefs.getString("text_scale", "1")?.toFloatOrNull() ?: 1f)
            }
            putJsonObject("musicQuality") {
                put("play", graph.musicQuality.play.value.key)
                put("download", graph.musicQuality.download.value.key)
            }
            val browsePrefs = graph.musicBrowsePrefs.exportSnapshot()
            putJsonObject("musicBrowsePrefs") {
                if (browsePrefs.source != null) put("source", browsePrefs.source) else put("source", JsonNull)
                put("searchSource", browsePrefs.searchSource)
                if (browsePrefs.aggregateScope != null) {
                    putJsonArray("aggregateScope") {
                        browsePrefs.aggregateScope.forEach { add(JsonPrimitive(it)) }
                    }
                } else {
                    put("aggregateScope", JsonNull)
                }
            }
            put("episodeCacheLimit", graph.cacheLimits.episodeLimitBytes.value)
            put("musicCacheLimit", graph.cacheLimits.musicLimitBytes.value)
            val skips = graph.albumSkips.exportAll()
            if (skips.isNotEmpty()) {
                putJsonObject("albumSkips") {
                    skips.forEach { (id, skip) ->
                        putJsonObject(id) {
                            put("intro", skip.introSeconds)
                            put("outro", skip.outroSeconds)
                        }
                    }
                }
            }
            val audio = graph.albumAudio.exportAll()
            if (audio.isNotEmpty()) {
                putJsonObject("albumAudio") {
                    audio.forEach { (id, item) ->
                        putJsonObject(id) {
                            put("speed", item.speed)
                            put("volume", item.volume)
                        }
                    }
                }
            }
            val aiConfig = graph.aiSettings.exportForBackup(includeApiKey = includeAccounts)
            put("aiConfig", BackupJson.encodeToJsonElement(AiConfig.serializer(), aiConfig))
            put("autoTranscribe", graph.speech.autoTranscribe.value)
            putJsonArray("contentModules") {
                graph.contentModules.state.value.enabled.forEach { add(JsonPrimitive(it.id)) }
            }
            put("firstContentModule", graph.contentModules.state.value.first.id)
            put(
                "glossaries",
                BackupJson.encodeToJsonElement(
                    ListSerializer(AlbumGlossary.serializer()),
                    graph.speech.exportGlossaries(),
                ),
            )
        }

        val listens = graph.listens.exportAll()
        val bookmarks = graph.bookmarks.all()
        val musicLibrary = graph.musicLibrary.exportJson()
        val downloads = graph.downloads.exportTasksJson()
        val libraryObj = encodeLibrary(listens, bookmarks, musicLibrary, downloads)

        val pluginsExport = graph.plugins.exportBackup()
        val booksExport = bookManager?.exportBackup(includeLocalBooks = includeLocalBooks)
        val accounts = if (includeAccounts) {
            graph.accounts.load()
            graph.accounts.exportSnapshot()
        } else null

        val memoryEntries = LinkedHashMap<String, ByteArray>()
        memoryEntries[SettingFile] = settingsObj.toString().toByteArray(Charsets.UTF_8)
        memoryEntries[LibraryFile] = libraryObj.toString().toByteArray(Charsets.UTF_8)
        memoryEntries[PluginsFile] = pluginsExport.indexJson.toByteArray(Charsets.UTF_8)
        if (booksExport != null) {
            memoryEntries[BooksFile] = booksExport.json.toByteArray(Charsets.UTF_8)
        }
        if (accounts != null) {
            memoryEntries[AccountFile] = AccountSnapshotCodec.encode(accounts)
        }

        val streamEntries = LinkedHashMap<String, File>()
        for ((name, file) in pluginsExport.files) {
            val entryPath = "$PluginsPrefix$name"
            if (isAllowedEntryName(entryPath) && file.isFile) {
                streamEntries[entryPath] = file
            }
        }
        booksExport?.assets?.forEach { asset ->
            if (isAllowedEntryName(asset.entryPath) && asset.file.isFile) {
                streamEntries[asset.entryPath] = asset.file
            }
        }

        val meta = buildJsonObject {
            put("type", ArchiveType)
            put("formatVersion", FormatVersion)
            put("appName", "Listen Time")
            put("versionName", versionName)
            put("exportTime", Instant.now().toString())
            put("downloadRoot", graph.downloads.downloadDirectoryPath)
            putJsonArray("files") {
                memoryEntries.keys.forEach { add(JsonPrimitive(it)) }
                streamEntries.keys.forEach { add(JsonPrimitive(it)) }
            }
        }
        val metaBytes = meta.toString().toByteArray(Charsets.UTF_8)

        var jsonTotal = metaBytes.size.toLong() + memoryEntries.values.sumOf { it.size.toLong() }
        var totalRaw = jsonTotal
        for ((entryPath, file) in streamEntries) {
            val len = file.length()
            if (entryPath.startsWith(PluginsPrefix)) jsonTotal += len
            totalRaw += len
            if (jsonTotal > MaxJsonBytes || totalRaw > MaxArchiveBytes) {
                throw SharedBackupException(SharedBackupError.TooLarge)
            }
        }

        val buffer = ByteArray(64 * 1024)
        try {
            FileOutputStream(target).use { fos ->
                ZipOutputStream(BufferedOutputStream(fos, 64 * 1024)).use { zip ->
                    zip.putNextEntry(ZipEntry(MetaFile))
                    zip.write(metaBytes)
                    zip.closeEntry()

                    for ((name, bytes) in memoryEntries) {
                        zip.putNextEntry(ZipEntry(name))
                        zip.write(bytes)
                        zip.closeEntry()
                    }

                    for ((name, file) in streamEntries) {
                        zip.putNextEntry(ZipEntry(name))
                        BufferedInputStream(FileInputStream(file), 64 * 1024).use { input ->
                            while (true) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                zip.write(buffer, 0, read)
                            }
                        }
                        zip.closeEntry()
                    }
                }
            }
        } catch (e: SharedBackupException) {
            runCatching { target.delete() }
            throw e
        } catch (t: Throwable) {
            runCatching { target.delete() }
            throw SharedBackupException(SharedBackupError.WriteFailed, t)
        }
    }

    override suspend fun inspectFile(sourcePath: String): SharedBackupDraft = withContext(Dispatchers.IO) {
        val srcFile = File(sourcePath)
        if (!srcFile.isFile) throw SharedBackupException(SharedBackupError.ReadFailed)
        if (srcFile.length() > MaxArchiveBytes) throw SharedBackupException(SharedBackupError.TooLarge)

        val cacheDir = File(graph.directories.cacheDir).apply { mkdirs() }
        val tempFile = File.createTempFile(TempPrefix, ".zip", cacheDir)
        try {
            srcFile.copyTo(tempFile, overwrite = true)
            parseTempArchive(tempFile)
        } catch (t: Throwable) {
            runCatching { tempFile.delete() }
            if (t is SharedBackupException) throw t
            throw SharedBackupException(SharedBackupError.InvalidArchive, t)
        }
    }

    override suspend fun restore(
        draft: SharedBackupDraft,
        onBeforeRestore: suspend () -> Unit,
    ): Unit = withContext(Dispatchers.IO) {
        val jvmDraft = draft as? JvmSharedBackupDraft
            ?: throw SharedBackupException(SharedBackupError.RestoreFailed)
        try {
            onBeforeRestore()
            graph.downloads.pauseAll()
            bookManager?.cacheDownloader?.cancelAll()

            jvmDraft.settings?.let { s ->
                s.musicPlayQuality?.let(graph.musicQuality::setPlay)
                val desktopPrefs = graph.kvFactory.open("desktop-window")
                if (s.appearanceThemeMode != null || s.appearanceSeedColor != null || s.appearanceOledBlack != null || s.appearanceTextScale != null) {
                    desktopPrefs.edit {
                        s.appearanceThemeMode?.let { putString("theme_mode", it) }
                        if (s.appearanceSeedColor == null) remove("seed_color") else putLong("seed_color", s.appearanceSeedColor)
                        s.appearanceOledBlack?.let { putBoolean("oled_black", it) }
                        s.appearanceTextScale?.let { putString("text_scale", it.toString()) }
                    }
                }
                s.musicDownloadQuality?.let(graph.musicQuality::setDownload)
                s.musicBrowsePrefs?.let(graph.musicBrowsePrefs::restoreSnapshot)
                s.episodeCacheLimit?.let { limit ->
                    graph.cacheLimits.setEpisodeLimitBytes(limit)
                    graph.episodeStreamCache.setLimitBytes(limit)
                }
                s.musicCacheLimit?.let { limit ->
                    graph.cacheLimits.setMusicLimitBytes(limit)
                    graph.musicStreamCache.setLimitBytes(limit)
                }
                s.albumSkips?.let(graph.albumSkips::replaceAll)
                s.albumAudio?.let(graph.albumAudio::replaceAll)
                s.aiConfig?.let(graph.aiSettings::restoreFromBackup)
                s.autoTranscribe?.let(graph.speech::setAutoTranscribe)
                s.glossaries?.let(graph.speech::replaceGlossaries)
                if (s.contentModules != null && s.firstContentModule != null) {
                    graph.contentModules.set(
                        SharedContentModules(
                            enabled = s.contentModules,
                            first = s.firstContentModule,
                        ),
                    )
                }
            }

            jvmDraft.listens?.let { graph.listens.replaceAll(it) }
            jvmDraft.bookmarks?.let { graph.bookmarks.replaceAll(it) }
            jvmDraft.musicLibrary?.let { graph.musicLibrary.replaceFromJson(it) }
            jvmDraft.downloads?.let {
                graph.downloads.replaceFromBackup(it, jvmDraft.preview.downloadRoot)
            }
            jvmDraft.pluginsIndexJson?.let { indexJson ->
                graph.plugins.restoreBackup(indexJson, jvmDraft.pluginScripts)
            }
            jvmDraft.books?.let { bookData ->
                val bm = bookManager
                val archive = jvmDraft.tempArchiveFile
                if (bm != null) {
                    if (archive != null && archive.isFile) {
                        ZipFile(archive).use { zip ->
                            bm.restoreBackup(bookData) { entryPath ->
                                zip.getEntry(entryPath)?.let { zip.getInputStream(it) }
                            }
                        }
                    } else {
                        bm.restoreBackup(bookData) { null }
                    }
                }
            }
            jvmDraft.accounts?.let { incoming ->
                graph.accounts.load()
                graph.accounts.restoreSnapshot(incoming)
            }
        } catch (t: Throwable) {
            if (t is SharedBackupException) throw t
            throw SharedBackupException(SharedBackupError.RestoreFailed, t)
        } finally {
            jvmDraft.cleanup()
        }
    }

    private fun parseTempArchive(archiveFile: File): JvmSharedBackupDraft {
        val jsonMembers = LinkedHashMap<String, ByteArray>()
        val pluginScripts = LinkedHashMap<String, ByteArray>()
        var jsonTotal = 0L
        var totalInflated = 0L
        val buffer = ByteArray(16 * 1024)

        ZipInputStream(BufferedInputStream(FileInputStream(archiveFile), 64 * 1024)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.isDirectory) {
                    entry = zip.nextEntry
                    continue
                }
                val name = entry.name
                if (!isAllowedEntryName(name)) {
                    throw SharedBackupException(SharedBackupError.InvalidArchive)
                }
                val captureMemory = name in AllowedJsonMembers || name.startsWith(PluginsPrefix)
                val out = if (captureMemory) ByteArrayOutputStream() else null
                while (true) {
                    val read = zip.read(buffer)
                    if (read <= 0) break
                    totalInflated += read
                    if (totalInflated > MaxArchiveBytes) {
                        throw SharedBackupException(SharedBackupError.TooLarge)
                    }
                    if (out != null) {
                        jsonTotal += read
                        if (jsonTotal > MaxJsonBytes) {
                            throw SharedBackupException(SharedBackupError.TooLarge)
                        }
                        out.write(buffer, 0, read)
                    }
                }
                if (out != null) {
                    if (name.startsWith(PluginsPrefix)) {
                        pluginScripts[name.removePrefix(PluginsPrefix)] = out.toByteArray()
                    } else {
                        jsonMembers[name] = out.toByteArray()
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val metaBytes = jsonMembers[MetaFile] ?: throw SharedBackupException(SharedBackupError.InvalidArchive)
        val meta = parseObject(metaBytes)
        if (meta.str("type") != ArchiveType) throw SharedBackupException(SharedBackupError.InvalidArchive)
        val formatVersion = meta.int("formatVersion") ?: throw SharedBackupException(SharedBackupError.InvalidArchive)
        if (formatVersion !in 1..FormatVersion) {
            throw SharedBackupException(SharedBackupError.UnsupportedVersion)
        }
        val versionName = meta.str("versionName").orEmpty()
        val exportTime = meta.str("exportTime").orEmpty()
        val downloadRoot = meta.str("downloadRoot")

        val settings = jsonMembers[SettingFile]?.let { decodeSettings(parseObject(it)) }
        val libraryObj = jsonMembers[LibraryFile]?.let(::parseObject)
        val listens = (libraryObj?.get("listens") as? JsonArray)?.let(::decodeListens)
        val bookmarks = (libraryObj?.get("bookmarks") as? JsonArray)?.let(::decodeBookmarks)
        val musicLibrary = libraryObj?.get("music") as? JsonObject
        val downloads = (libraryObj?.get("downloads") as? JsonArray)?.let(graph.downloads::decodeTasksJson)

        val pluginsIndexJson = jsonMembers[PluginsFile]?.decodeToString(throwOnInvalidSequence = true)
        val pluginsRoot = pluginsIndexJson?.let { runCatching { Json.parseToJsonElement(it).jsonObject }.getOrNull() }
        val pluginCount = (pluginsRoot?.get("plugins") as? JsonArray)?.size ?: 0
        val pluginSubCount = (pluginsRoot?.get("subscriptions") as? JsonArray)?.size ?: 0

        val booksData = jsonMembers[BooksFile]?.let { bytes ->
            runCatching { BookBackupData.decode(bytes.decodeToString(throwOnInvalidSequence = true)) }.getOrNull()
        }

        val accounts = jsonMembers[AccountFile]?.let { bytes ->
            runCatching { AccountSnapshotCodec.decode(bytes) }.getOrElse {
                throw SharedBackupException(SharedBackupError.InvalidArchive, it)
            }
        }

        val likedCount = (musicLibrary?.get("liked") as? JsonArray)?.size ?: 0
        val sheetCount = (musicLibrary?.get("sheets") as? JsonArray)?.size ?: 0
        val starredCount = (musicLibrary?.get("starred") as? JsonArray)?.size ?: 0
        val currentRoot = graph.downloads.downloadDirectoryPath.replace('\\', '/').trimEnd('/')
        val backupRoot = downloadRoot?.replace('\\', '/')?.trimEnd('/')
        val remaps = backupRoot != null && backupRoot.isNotEmpty() && backupRoot != currentRoot

        val preview = SharedBackupPreview(
            exportTime = exportTime,
            versionName = versionName,
            hasSettings = settings != null,
            bookmarkCount = bookmarks?.size ?: 0,
            historyCount = listens?.size ?: 0,
            likedSongCount = likedCount,
            sheetCount = sheetCount,
            starredSheetCount = starredCount,
            downloadCount = downloads?.size ?: 0,
            accountCount = accounts?.records?.size ?: 0,
            includeLogins = accounts != null,
            downloadRoot = downloadRoot,
            remapsDownloadFolder = remaps,
            hasPluginsSection = pluginsRoot != null,
            pluginCount = pluginCount,
            pluginSubscriptionCount = pluginSubCount,
            hasBooksSection = booksData != null,
            bookCount = booksData?.shelf?.size ?: 0,
            bookSourceCount = booksData?.sources?.size ?: 0,
            bookRssCount = booksData?.rssFeeds?.size ?: 0,
            bookReplaceRuleCount = booksData?.purification?.rules?.size ?: 0,
            bookHttpTtsCount = booksData?.httpTts?.size ?: 0,
            localBookCount = booksData?.localBookCount ?: 0,
        )

        return JvmSharedBackupDraft(
            preview = preview,
            settings = settings,
            listens = listens,
            bookmarks = bookmarks,
            musicLibrary = musicLibrary,
            downloads = downloads,
            accounts = accounts,
            pluginsIndexJson = pluginsIndexJson,
            pluginScripts = pluginScripts,
            books = booksData,
            tempArchiveFile = archiveFile,
        )
    }

    private fun decodeSettings(root: JsonObject): JvmBackupSettings {
        val appearance = root["appearance"] as? JsonObject
        val mq = root["musicQuality"] as? JsonObject
        val musicBrowsePrefs = (root["musicBrowsePrefs"] as? JsonObject)?.let { obj ->
            val scopeEl = obj["aggregateScope"]
            val scope = if (scopeEl is JsonArray) {
                scopeEl.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.toSet()
            } else {
                null
            }
            SharedMusicBrowsePrefsSnapshot(
                source = obj.str("source"),
                searchSource = obj.str("searchSource") ?: SharedAggregateSearchSource,
                aggregateScope = scope,
            )
        }
        val skips = (root["albumSkips"] as? JsonObject)?.entries?.mapNotNull { (id, el) ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            id to AlbumSkip(obj.int("intro") ?: 0, obj.int("outro") ?: 0).coerced()
        }?.toMap()
        val audio = (root["albumAudio"] as? JsonObject)?.entries?.mapNotNull { (id, el) ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            id to AlbumAudio(obj.float("speed") ?: 1f, obj.float("volume") ?: 1f)
        }?.toMap()
        val ai = (root["aiConfig"] as? JsonObject)?.let { obj ->
            runCatching { BackupJson.decodeFromJsonElement(AiConfig.serializer(), obj) }.getOrNull()
        }
        val glossaries = (root["glossaries"] as? JsonArray)?.let {
            runCatching {
                BackupJson.decodeFromJsonElement(ListSerializer(AlbumGlossary.serializer()), it)
            }.getOrNull()
        }
        val autoTranscribe = (root["autoTranscribe"] as? JsonPrimitive)?.booleanOrNull
        val contentModules = (root["contentModules"] as? JsonArray)?.mapNotNull {
            SharedContentModule.fromId((it as? JsonPrimitive)?.contentOrNull)
        }?.toSet()
        val firstContentModule = SharedContentModule.fromId(
            (root["firstContentModule"] as? JsonPrimitive)?.contentOrNull,
        )
        return JvmBackupSettings(
            appearanceThemeMode = (appearance?.get("themeMode") as? JsonPrimitive)?.contentOrNull,
            appearanceSeedColor = (appearance?.get("seedColor") as? JsonPrimitive)?.longOrNull,
            appearanceOledBlack = (appearance?.get("oledBlack") as? JsonPrimitive)?.booleanOrNull,
            appearanceTextScale = (appearance?.get("textScale") as? JsonPrimitive)?.floatOrNull,
            musicPlayQuality = mq?.str("play")?.let(MusicQuality::fromKey),
            musicDownloadQuality = mq?.str("download")?.let(MusicQuality::fromKey),
            musicBrowsePrefs = musicBrowsePrefs,
            episodeCacheLimit = root.long("episodeCacheLimit")?.takeIf { it > 0L },
            musicCacheLimit = root.long("musicCacheLimit")?.takeIf { it > 0L },
            albumSkips = skips,
            albumAudio = audio,
            aiConfig = ai,
            glossaries = glossaries,
            autoTranscribe = autoTranscribe,
            contentModules = contentModules,
            firstContentModule = firstContentModule,
        )
    }

    private fun encodeLibrary(
        listens: List<ListenRecord>,
        bookmarks: List<BookmarkEntry>,
        musicLibrary: JsonObject,
        downloads: JsonArray,
    ): JsonObject = buildJsonObject {
        putJsonArray("listens") {
            listens.forEach { rec ->
                add(
                    buildJsonObject {
                        put("albumId", rec.albumId)
                        put("albumTitle", rec.albumTitle)
                        put("anchor", rec.anchor)
                        put("coverUrl", rec.coverUrl?.let(::JsonPrimitive) ?: JsonNull)
                        put("trackId", rec.trackId)
                        put("trackTitle", rec.trackTitle)
                        put("durationMs", rec.durationMs)
                        put("positionMs", rec.positionMs)
                        put("playedAtMs", rec.playedAtMs)
                        put("kind", rec.kind.key)
                        put("item", rec.item?.let(::JsonPrimitive) ?: JsonNull)
                        put("source", rec.source?.toJson()?.let(::JsonPrimitive) ?: JsonNull)
                    },
                )
            }
        }
        putJsonArray("bookmarks") {
            bookmarks.forEach { bm ->
                add(
                    buildJsonObject {
                        put("albumId", bm.albumId)
                        put("trackId", bm.trackId)
                        put("positionMs", bm.positionMs)
                        put("createdAtMs", bm.createdAtMs)
                        put("note", bm.note)
                        put("albumTitle", bm.source.albumTitle)
                        put("trackTitle", bm.source.trackTitle)
                        put("anchor", bm.source.anchor)
                        put("coverUrl", bm.source.coverUrl?.let(::JsonPrimitive) ?: JsonNull)
                        put("named", bm.named)
                    },
                )
            }
        }
        put("music", musicLibrary)
        put("downloads", downloads)
    }

    private fun decodeListens(array: JsonArray): List<ListenRecord> = array.mapNotNull { el ->
        val obj = el as? JsonObject ?: return@mapNotNull null
        val albumId = obj.str("albumId") ?: return@mapNotNull null
        val trackId = obj.str("trackId") ?: return@mapNotNull null
        ListenRecord(
            albumId = albumId,
            albumTitle = obj.str("albumTitle").orEmpty(),
            anchor = obj.str("anchor").orEmpty(),
            coverUrl = obj.str("coverUrl"),
            trackId = trackId,
            trackTitle = obj.str("trackTitle").orEmpty(),
            durationMs = obj.long("durationMs") ?: 0L,
            positionMs = obj.long("positionMs") ?: 0L,
            playedAtMs = obj.long("playedAtMs") ?: 0L,
            kind = ContentKind.fromKey(obj.str("kind")),
            item = obj.str("item"),
            source = MusicPlaySource.fromJson(obj.str("source")),
            queue = null,
        )
    }

    private fun decodeBookmarks(array: JsonArray): List<BookmarkEntry> = array.mapNotNull { el ->
        val obj = el as? JsonObject ?: return@mapNotNull null
        val albumId = obj.str("albumId") ?: return@mapNotNull null
        val trackId = obj.str("trackId") ?: return@mapNotNull null
        BookmarkEntry(
            albumId = albumId,
            trackId = trackId,
            positionMs = obj.long("positionMs") ?: 0L,
            createdAtMs = obj.long("createdAtMs") ?: 0L,
            note = obj.str("note").orEmpty(),
            source = BookmarkSource(
                albumTitle = obj.str("albumTitle").orEmpty(),
                trackTitle = obj.str("trackTitle").orEmpty(),
                anchor = obj.str("anchor").orEmpty(),
                coverUrl = obj.str("coverUrl"),
            ),
            named = obj.bool("named") ?: true,
        )
    }

    private fun parseObject(bytes: ByteArray): JsonObject = try {
        Json.parseToJsonElement(bytes.decodeToString(throwOnInvalidSequence = true)).jsonObject
    } catch (error: Exception) {
        throw SharedBackupException(SharedBackupError.InvalidArchive, error)
    }

    private fun isAllowedEntryName(name: String): Boolean {
        if (name in AllowedJsonMembers) return true
        if (name.startsWith(PluginsPrefix)) return isSafeFlatFileName(name.removePrefix(PluginsPrefix))
        return AllowedAssetPrefixes.any { prefix ->
            name.startsWith(prefix) && isSafeFlatFileName(name.removePrefix(prefix))
        }
    }

    private fun isSafeFlatFileName(name: String): Boolean =
        name.isNotBlank() && !name.startsWith(".") && '/' !in name && '\\' !in name && ".." !in name

    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull
    private fun JsonObject.bool(key: String): Boolean? = (this[key] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull
    private fun JsonObject.int(key: String): Int? = (this[key] as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull
    private fun JsonObject.long(key: String): Long? = (this[key] as? JsonPrimitive)?.takeIf { !it.isString }?.longOrNull
    private fun JsonObject.float(key: String): Float? = (this[key] as? JsonPrimitive)?.takeIf { !it.isString }?.floatOrNull

    private companion object {
        const val MaxJsonBytes = 64L * 1024L * 1024L
        const val MaxArchiveBytes = 512L * 1024L * 1024L
        const val ArchiveType = "listen_time_backup"
        const val FormatVersion = 2
        const val MetaFile = "meta.json"
        const val SettingFile = "setting.json"
        const val LibraryFile = "library.json"
        const val PluginsFile = "plugins.json"
        const val BooksFile = "books.json"
        const val AccountFile = "account.json"
        const val PluginsPrefix = "plugins/"
        const val TempPrefix = "shared_backup_inspect_"
        val AllowedJsonMembers = setOf(MetaFile, SettingFile, LibraryFile, PluginsFile, BooksFile, AccountFile)
        val AllowedAssetPrefixes = listOf(ZIP_ASSET_BG_PREFIX, ZIP_ASSET_COVER_PREFIX, ZIP_ASSET_LOCAL_PREFIX)
        val BackupJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    }
}

actual fun createSharedBackupGateway(graph: AppGraph): SharedBackupGateway = JvmSharedBackupGateway(graph)
