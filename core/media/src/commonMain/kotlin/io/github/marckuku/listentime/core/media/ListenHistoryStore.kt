package io.github.marckuku.listentime.core.media

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import io.github.marckuku.listentime.core.data.SqliteDatabase
import io.github.marckuku.listentime.core.data.bindTextOrNull
import io.github.marckuku.listentime.core.data.getTextOrNull
import io.github.marckuku.listentime.core.model.Album
import io.github.marckuku.listentime.core.model.ContentKind
import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.core.model.PlaybackItem
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.core.platform.PlatformFiles
import io.github.marckuku.listentime.core.platform.currentTimeMillis
import io.github.marckuku.listentime.core.platform.monotonicNanos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

/** An album's latest episode and where playback stopped in it. The fields are those of a cloud history row. */
data class ListenRecord(
    val albumId: String,
    val albumTitle: String,
    val anchor: String,
    val coverUrl: String?,
    val trackId: String,
    val trackTitle: String,
    val durationMs: Long,
    val positionMs: Long,
    val playedAtMs: Long,
    /** 听书 rows are one per album; songs (from M4) one per song, with [albumId] holding the song's key. */
    val kind: ContentKind = ContentKind.Episode,
    /** Plugin song JSON or the chapter locator for a narrated book. */
    val item: String? = null,
    /** The list a song was played from, when it was played from one. */
    val source: MusicPlaySource? = null,
    /** The saved queue the song was played in, read back by [ListenHistoryStore.resume]. */
    val queue: String? = null,
) {
    /** The song of a song row; null for 听书 rows and for rows whose object no longer parses. */
    val song: MusicItem? get() = if (kind == ContentKind.Song) songOf(item) else null
}

/**
 * Local listening history: one row per album for 听书, one row per song for music, and one row per narrated book,
 * backed by `listen-history.db` (schema v5, zero-migration in place on Android).
 */
class ListenHistoryStore internal constructor(
    databasesDir: String,
    private val clock: () -> Long,
    private val elapsed: () -> Long,
) {
    constructor(databasesDir: String) : this(databasesDir, ::currentTimeMillis, { monotonicNanos() / 1_000_000L })

    private val database by lazy {
        SqliteDatabase(
            dbPath = PlatformFiles.join(databasesDir, "listen-history.db"),
            version = 5,
            onCreate = ::createTables,
            onUpgrade = { db, oldVersion, _ ->
                if (oldVersion < 2) {
                    db.execSQL("DROP TABLE IF EXISTS $Table")
                    db.execSQL("DROP TABLE IF EXISTS $QueueTable")
                    createTables(db)
                    return@SqliteDatabase
                }
                if (oldVersion < 3) {
                    db.execSQL("ALTER TABLE $Table ADD COLUMN kind TEXT NOT NULL DEFAULT 'episode'")
                    db.execSQL("ALTER TABLE $Table ADD COLUMN item TEXT")
                }
                if (oldVersion < 4) {
                    db.execSQL("ALTER TABLE $Table ADD COLUMN source TEXT")
                    db.execSQL("ALTER TABLE $Table ADD COLUMN queue TEXT")
                    createQueues(db)
                }
                if (oldVersion < 5) {
                    dedupeNarrationRows(db)
                }
            },
        )
    }

    private val lock = Mutex()
    private val writes = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val version = MutableStateFlow(0)
    private var pending: ListenRecord? = null
    private var lastEpisode: String? = null
    private var lastWriteAt: Long? = null

    /** Every album and song, most recently played first. Emits again after each change. */
    fun records(): Flow<List<ListenRecord>> = version.map { read() }

    /** Latest local listen record for audiobook [albumId], if any, regardless of what currently plays. */
    fun albumRecord(albumId: String): Flow<ListenRecord?> =
        version.map { readAlbum(albumId) }

    fun observe(album: Album, track: Track, positionMs: Long, durationMs: Long) {
        observe(
            ListenRecord(
                albumId = album.id,
                albumTitle = album.title,
                anchor = album.artist,
                coverUrl = album.coverUrl,
                trackId = track.id,
                trackTitle = track.title.ifBlank { album.title },
                durationMs = durationMs.coerceAtLeast(0),
                positionMs = positionMs.coerceAtLeast(0),
                playedAtMs = clock(),
            ),
        )
    }

    fun observeSong(song: MusicItem, queue: SongQueue?, source: MusicPlaySource?, positionMs: Long, durationMs: Long) {
        observe(
            ListenRecord(
                albumId = song.key,
                albumTitle = song.album,
                anchor = song.artist,
                coverUrl = song.artwork,
                trackId = song.key,
                trackTitle = song.title,
                durationMs = durationMs.coerceAtLeast(0),
                positionMs = positionMs.coerceAtLeast(0),
                playedAtMs = clock(),
                kind = ContentKind.Song,
                item = song.raw.toString(),
                source = queue?.source ?: source,
                queue = queue?.token,
            ),
        )
    }

    fun observeNarration(
        bookKey: String,
        author: String,
        chapter: PlaybackItem,
        locator: String,
        positionMs: Long,
        durationMs: Long,
    ) {
        observe(
            ListenRecord(
                albumId = "tts:$bookKey",
                albumTitle = chapter.subtitle,
                anchor = author,
                coverUrl = chapter.coverUrl,
                trackId = chapter.key,
                trackTitle = chapter.title,
                durationMs = durationMs,
                positionMs = positionMs,
                playedAtMs = clock(),
                kind = ContentKind.Narration,
                item = locator,
            ),
        )
    }

    private fun observe(record: ListenRecord) {
        pending = record
        val last = lastWriteAt
        if (lastEpisode != episodeKey(record) || last == null || elapsed() - last >= SaveIntervalMs) write()
    }

    /** Writes the newest observation now; called when playback pauses, stops or moves to another episode or song. */
    fun flush() {
        if (pending != null) write()
    }

    private fun write() {
        val record = pending ?: return
        pending = null
        lastEpisode = episodeKey(record)
        lastWriteAt = elapsed()
        writes.launch {
            lock.withLock { store(record) }
            version.update { it + 1 }
        }
    }

    /** Keeps the list a queue was played from, so songs played in it can bring it back. Saving it again updates it. */
    fun saveQueue(queue: SongQueue) {
        val songsJson = JsonArray(queue.songs.map { it.raw }).toString()
        val sourceJson = queue.source?.toJson()
        val savedMs = clock()
        writes.launch {
            lock.withLock {
                database.transaction { db ->
                    db.prepare("INSERT OR REPLACE INTO $QueueTable (token, source, songs, saved_ms) VALUES (?, ?, ?, ?)").use { stmt ->
                        stmt.bindText(1, queue.token)
                        stmt.bindTextOrNull(2, sourceJson)
                        stmt.bindText(3, songsJson)
                        stmt.bindLong(4, savedMs)
                        stmt.step()
                    }
                    db.execSQL(
                        "DELETE FROM $QueueTable WHERE token NOT IN " +
                            "(SELECT token FROM $QueueTable ORDER BY saved_ms DESC LIMIT $MaxQueues)",
                    )
                }
            }
        }
    }

    /** A saved queue, or null when it was never saved or has been dropped since. */
    suspend fun queue(token: String): SongQueue? = lock.withLock {
        withContext(Dispatchers.IO) {
            database.read { db ->
                db.prepare("SELECT source, songs FROM $QueueTable WHERE token = ?").use { stmt ->
                    stmt.bindText(1, token)
                    if (!stmt.step()) return@use null
                    val songs = songsOf(stmt.getText(1))
                    if (songs.isEmpty()) null else SongQueue(token, MusicPlaySource.fromJson(stmt.getTextOrNull(0)), songs)
                }
            }
        }
    }

    /**
     * How to play a song row again: the queue it was played in with the song's place in it, or the song alone when that
     * queue is no longer kept or no longer holds it. Null for 听书 rows.
     */
    suspend fun resume(record: ListenRecord): SongResume? {
        val song = record.song ?: return null
        val queue = record.queue?.let { queue(it) }
        val index = queue?.songs?.indexOfFirst { it.isSame(song) } ?: -1
        return if (queue != null && index != -1) {
            SongResume(queue.songs, index, record.positionMs, queue.source, queue)
        } else {
            SongResume(listOf(song), 0, record.positionMs, record.source, null)
        }
    }

    suspend fun remove(record: ListenRecord) = change {
        database.write { db ->
            db.prepare("DELETE FROM $Table WHERE album = ?").use { stmt ->
                stmt.bindText(1, record.albumId)
                stmt.step()
            }
        }
    }

    /** Puts back an album removed by mistake, unless it has been played again since; then the newer row stays. */
    suspend fun restore(record: ListenRecord) = change { store(record, replace = false) }

    /** Reads all device listen history rows for backup export. */
    suspend fun exportAll(): List<ListenRecord> {
        flush()
        return lock.withLock { read() }
    }

    /** Replaces all device listen history rows atomically from a backup archive. */
    suspend fun replaceAll(records: List<ListenRecord>) {
        flush()
        change {
            database.transaction { db ->
                db.execSQL("DELETE FROM $Table")
                db.execSQL("DELETE FROM $QueueTable")
                for (record in records.take(MaxRecords)) {
                    if (record.albumId.isBlank() || record.trackId.isBlank()) continue
                    insertRecord(db, record, replace = true, dedupeNarrations = false)
                }
                dedupeNarrationRows(db)
            }
        }
    }

    private suspend fun change(action: () -> Unit) {
        lock.withLock { withContext(Dispatchers.IO) { action() } }
        version.update { it + 1 }
    }

    private fun store(record: ListenRecord, replace: Boolean = true, dedupeNarrations: Boolean = true) {
        database.transaction { db ->
            insertRecord(db, record, replace = replace, dedupeNarrations = dedupeNarrations)
        }
    }

    private fun insertRecord(
        db: SQLiteConnection,
        record: ListenRecord,
        replace: Boolean,
        dedupeNarrations: Boolean,
    ) {
        if (dedupeNarrations && record.kind == ContentKind.Narration && replace) {
            deleteDuplicateNarrations(db, record)
        }
        val verb = if (replace) "INSERT OR REPLACE" else "INSERT OR IGNORE"
        db.prepare(
            "$verb INTO $Table (album, album_title, anchor, cover, track, track_title, duration_ms, position_ms, played_ms, kind, item, source, queue) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
        ).use { stmt ->
            stmt.bindText(1, record.albumId)
            stmt.bindText(2, record.albumTitle)
            stmt.bindText(3, record.anchor)
            stmt.bindTextOrNull(4, record.coverUrl)
            stmt.bindText(5, record.trackId)
            stmt.bindText(6, record.trackTitle)
            stmt.bindLong(7, record.durationMs)
            stmt.bindLong(8, record.positionMs)
            stmt.bindLong(9, record.playedAtMs)
            stmt.bindText(10, record.kind.key)
            stmt.bindTextOrNull(11, record.item)
            stmt.bindTextOrNull(12, record.source?.toJson())
            stmt.bindTextOrNull(13, record.queue)
            stmt.step()
        }
        db.execSQL(
            "DELETE FROM $Table WHERE rowid IN (SELECT rowid FROM $Table ORDER BY played_ms ASC " +
                "LIMIT MAX(0, (SELECT COUNT(*) FROM $Table) - $MaxRecords))",
        )
    }

    private suspend fun readAlbum(albumId: String): ListenRecord? = withContext(Dispatchers.IO) {
        database.read { db ->
            db.prepare(
                "SELECT album, album_title, anchor, cover, track, track_title, duration_ms, position_ms, played_ms, kind, item, " +
                    "source, queue FROM $Table WHERE album = ? AND kind = ? LIMIT 1",
            ).use { stmt ->
                stmt.bindText(1, albumId)
                stmt.bindText(2, ContentKind.Episode.key)
                if (!stmt.step()) null
                else ListenRecord(
                    albumId = stmt.getText(0),
                    albumTitle = stmt.getText(1),
                    anchor = stmt.getText(2),
                    coverUrl = stmt.getTextOrNull(3),
                    trackId = stmt.getText(4),
                    trackTitle = stmt.getText(5),
                    durationMs = stmt.getLong(6),
                    positionMs = stmt.getLong(7),
                    playedAtMs = stmt.getLong(8),
                    kind = ContentKind.fromKey(stmt.getText(9)),
                    item = stmt.getTextOrNull(10),
                    source = MusicPlaySource.fromJson(stmt.getTextOrNull(11)),
                    queue = stmt.getTextOrNull(12),
                )
            }
        }
    }

    private suspend fun read(): List<ListenRecord> = withContext(Dispatchers.IO) {
        database.read { db ->
            db.prepare(
                "SELECT album, album_title, anchor, cover, track, track_title, duration_ms, position_ms, played_ms, kind, item, " +
                    "source, queue FROM $Table ORDER BY played_ms DESC, rowid DESC",
            ).use { stmt ->
                buildList {
                    while (stmt.step()) {
                        add(
                            ListenRecord(
                                albumId = stmt.getText(0),
                                albumTitle = stmt.getText(1),
                                anchor = stmt.getText(2),
                                coverUrl = stmt.getTextOrNull(3),
                                trackId = stmt.getText(4),
                                trackTitle = stmt.getText(5),
                                durationMs = stmt.getLong(6),
                                positionMs = stmt.getLong(7),
                                playedAtMs = stmt.getLong(8),
                                kind = ContentKind.fromKey(stmt.getText(9)),
                                item = stmt.getTextOrNull(10),
                                source = MusicPlaySource.fromJson(stmt.getTextOrNull(11)),
                                queue = stmt.getTextOrNull(12),
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun episodeKey(record: ListenRecord) = "${record.albumId}/${record.trackId}"

    private fun createTables(db: SQLiteConnection) {
        db.execSQL(
            """
            CREATE TABLE listens (
                album TEXT NOT NULL,
                album_title TEXT NOT NULL,
                anchor TEXT NOT NULL,
                cover TEXT,
                track TEXT NOT NULL,
                track_title TEXT NOT NULL,
                duration_ms INTEGER NOT NULL,
                position_ms INTEGER NOT NULL,
                played_ms INTEGER NOT NULL,
                kind TEXT NOT NULL DEFAULT 'episode',
                item TEXT,
                source TEXT,
                queue TEXT,
                PRIMARY KEY (album)
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX listens_by_time ON listens(played_ms)")
        createQueues(db)
    }

    private fun createQueues(db: SQLiteConnection) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS song_queues (
                token TEXT NOT NULL PRIMARY KEY,
                source TEXT,
                songs TEXT NOT NULL,
                saved_ms INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }

    private companion object {
        const val Table = "listens"
        const val QueueTable = "song_queues"
        const val MaxRecords = 5_000
        const val MaxQueues = 50
        const val SaveIntervalMs = 5_000L
    }
}

private val TitleNoise = Regex("[\\s\\p{P}《》【】()（）]")
private val AuthorPrefix = Regex("^(作者[:：]?|著[:：]?)") // ui-text: data
private val AuthorNoise = Regex("[\\s\\p{P}]")

private fun normalizeNarrationTitle(title: String): String =
    title.trim().lowercase().replace(TitleNoise, "")

private fun normalizeNarrationAuthor(author: String): String =
    author.trim().lowercase().replace(AuthorPrefix, "").replace(AuthorNoise, "")

private fun sameNarrationBook(titleA: String, authorA: String, titleB: String, authorB: String): Boolean =
    titleA.isNotEmpty() && titleA == titleB && (authorA == authorB || authorA.isEmpty() || authorB.isEmpty())

private fun deleteDuplicateNarrations(db: SQLiteConnection, keep: ListenRecord) {
    val targetTitle = normalizeNarrationTitle(keep.albumTitle)
    if (targetTitle.isEmpty()) return
    val targetAuthor = normalizeNarrationAuthor(keep.anchor)
    val toDelete = ArrayList<String>()
    db.prepare("SELECT album, album_title, anchor FROM listens WHERE kind = ? AND album != ?").use { stmt ->
        stmt.bindText(1, ContentKind.Narration.key)
        stmt.bindText(2, keep.albumId)
        while (stmt.step()) {
            val title = normalizeNarrationTitle(stmt.getText(1))
            val author = normalizeNarrationAuthor(stmt.getText(2))
            if (sameNarrationBook(targetTitle, targetAuthor, title, author)) {
                toDelete.add(stmt.getText(0))
            }
        }
    }
    for (album in toDelete) {
        db.prepare("DELETE FROM listens WHERE album = ?").use { stmt ->
            stmt.bindText(1, album)
            stmt.step()
        }
    }
}

private fun dedupeNarrationRows(db: SQLiteConnection) {
    val seen = ArrayList<Pair<String, String>>()
    val toDelete = ArrayList<String>()
    db.prepare("SELECT album, album_title, anchor FROM listens WHERE kind = ? ORDER BY played_ms DESC, rowid DESC").use { stmt ->
        stmt.bindText(1, ContentKind.Narration.key)
        while (stmt.step()) {
            val title = normalizeNarrationTitle(stmt.getText(1))
            if (title.isEmpty()) continue
            val author = normalizeNarrationAuthor(stmt.getText(2))
            if (seen.any { (seenTitle, seenAuthor) -> sameNarrationBook(seenTitle, seenAuthor, title, author) }) {
                toDelete.add(stmt.getText(0))
            } else {
                seen.add(title to author)
            }
        }
    }
    for (album in toDelete) {
        db.prepare("DELETE FROM listens WHERE album = ?").use { stmt ->
            stmt.bindText(1, album)
            stmt.step()
        }
    }
}

private fun songOf(text: String?): MusicItem? {
    if (text.isNullOrEmpty()) return null
    return try {
        val raw = Json.parseToJsonElement(text).jsonObject
        MusicItem.from(raw, (raw["platform"] as? JsonPrimitive)?.contentOrNull ?: return null)
    } catch (_: Exception) {
        null
    }
}

private fun songsOf(text: String?): List<MusicItem> {
    if (text.isNullOrEmpty()) return emptyList()
    return try {
        (Json.parseToJsonElement(text) as? JsonArray).orEmpty().mapNotNull { element ->
            val raw = element as? JsonObject ?: return@mapNotNull null
            MusicItem.from(raw, (raw["platform"] as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null)
        }
    } catch (_: Exception) {
        emptyList()
    }
}
