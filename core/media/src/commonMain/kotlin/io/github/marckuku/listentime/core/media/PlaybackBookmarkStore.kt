package io.github.marckuku.listentime.core.media

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import io.github.marckuku.listentime.core.data.SqliteDatabase
import io.github.marckuku.listentime.core.data.bindTextOrNull
import io.github.marckuku.listentime.core.data.getTextOrNull
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.core.model.dartTrim
import io.github.marckuku.listentime.core.platform.PlatformFiles
import io.github.marckuku.listentime.core.platform.countGraphemeClustersBounded
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

/** The album and episode a bookmark belongs to. Bookmarks belong to the device, so no account is part of them. */
data class BookmarkEpisode internal constructor(
    internal val albumId: String,
    internal val trackId: String,
)

data class BookmarkDraft internal constructor(
    internal val episode: BookmarkEpisode,
    val positionMs: Long,
    internal val createdAtMs: Long,
    internal val source: BookmarkSource,
)

data class PlaybackBookmark internal constructor(
    internal val episode: BookmarkEpisode,
    val id: Long,
    val positionMs: Long,
    val createdAtMs: Long,
    val note: String,
)

/** The names and cover a bookmark is listed under, kept with it so 书签 needs no network. */
data class BookmarkSource(val albumTitle: String, val trackTitle: String, val anchor: String, val coverUrl: String?)

/**
 * A bookmark with the album and episode it belongs to, as 书签 lists it across every album. [named] is false until the
 * names have been looked up; an episode whose catalogue has no cover is named too, with no cover.
 */
data class BookmarkEntry(
    val albumId: String,
    val trackId: String,
    val positionMs: Long,
    val createdAtMs: Long,
    val note: String,
    val source: BookmarkSource,
    val named: Boolean,
)

const val BookmarkNoteLimit = 1_000

/** Match the original limit on user-perceived characters, not UTF-16 code units. */
fun isBookmarkNoteValid(note: String): Boolean =
    countGraphemeClustersBounded(note, BookmarkNoteLimit) <= BookmarkNoteLimit

/** Bookmarks are local, one list for the device whichever account is signed in; no credential, media URL or cloud history state is stored here. */
class PlaybackBookmarkStore(databasesDir: String) {
    private val database by lazy {
        SqliteDatabase(
            dbPath = PlatformFiles.join(databasesDir, "playback-bookmarks.db"),
            version = 3,
            onCreate = ::createTable,
            onUpgrade = { db, oldVersion, _ ->
                if (oldVersion < 2) {
                    db.execSQL("ALTER TABLE bookmarks ADD COLUMN album_title TEXT NOT NULL DEFAULT ''")
                    db.execSQL("ALTER TABLE bookmarks ADD COLUMN track_title TEXT NOT NULL DEFAULT ''")
                    db.execSQL("ALTER TABLE bookmarks ADD COLUMN anchor TEXT NOT NULL DEFAULT ''")
                    db.execSQL("ALTER TABLE bookmarks ADD COLUMN cover TEXT")
                }
                if (oldVersion < 3) {
                    db.execSQL("DROP INDEX IF EXISTS bookmarks_by_episode")
                    db.execSQL("ALTER TABLE bookmarks RENAME TO bookmarks_with_account")
                    createTable(db)
                    db.execSQL(
                        "INSERT INTO bookmarks (id, album, track, position_ms, created_ms, note, album_title, track_title, anchor, cover) " +
                            "SELECT id, album, track, position_ms, created_ms, note, album_title, track_title, anchor, cover FROM bookmarks_with_account",
                    )
                    db.execSQL("DROP TABLE bookmarks_with_account")
                }
            },
        )
    }

    internal suspend fun list(episode: BookmarkEpisode): List<PlaybackBookmark> = withContext(Dispatchers.IO) {
        database.read { db ->
            db.prepare(
                "SELECT id, position_ms, created_ms, note FROM bookmarks WHERE $EpisodeFilter ORDER BY created_ms DESC, id DESC",
            ).use { stmt ->
                stmt.bindText(1, episode.albumId)
                stmt.bindText(2, episode.trackId)
                buildList {
                    while (stmt.step()) {
                        add(PlaybackBookmark(episode, stmt.getLong(0), stmt.getLong(1), stmt.getLong(2), stmt.getText(3)))
                    }
                }
            }
        }
    }

    /**
     * Writes the names and cover of an episode's bookmarks that have not been looked up. A NULL cover means not looked up
     * yet; an empty one means looked up and the catalogue has none, so the episode is never looked up again.
     */
    suspend fun completeSource(albumId: String, trackId: String, source: BookmarkSource) = withContext(Dispatchers.IO) {
        database.write { db ->
            db.prepare(
                "UPDATE bookmarks SET album_title = ?, track_title = ?, anchor = ?, cover = ? WHERE album = ? AND track = ? AND cover IS NULL",
            ).use { stmt ->
                stmt.bindText(1, source.albumTitle)
                stmt.bindText(2, source.trackTitle)
                stmt.bindText(3, source.anchor)
                stmt.bindText(4, source.coverUrl.orEmpty())
                stmt.bindText(5, albumId)
                stmt.bindText(6, trackId)
                stmt.step()
            }
        }
        Unit
    }

    /** Every bookmark on this device, newest first. */
    suspend fun all(): List<BookmarkEntry> = withContext(Dispatchers.IO) {
        database.read { db ->
            db.prepare(
                "SELECT album, track, position_ms, created_ms, note, album_title, track_title, anchor, cover, cover IS NOT NULL " +
                    "FROM bookmarks ORDER BY created_ms DESC, id DESC",
            ).use { stmt ->
                buildList {
                    while (stmt.step()) {
                        val rawCover = stmt.getTextOrNull(8)
                        add(
                            BookmarkEntry(
                                albumId = stmt.getText(0),
                                trackId = stmt.getText(1),
                                positionMs = stmt.getLong(2),
                                createdAtMs = stmt.getLong(3),
                                note = stmt.getText(4),
                                source = BookmarkSource(
                                    albumTitle = stmt.getText(5),
                                    trackTitle = stmt.getText(6),
                                    anchor = stmt.getText(7),
                                    coverUrl = rawCover?.ifEmpty { null },
                                ),
                                named = stmt.getInt(9) == 1,
                            ),
                        )
                    }
                }
            }
        }
    }

    /** Replaces every device bookmark atomically from a backup archive. */
    suspend fun replaceAll(entries: List<BookmarkEntry>) = withContext(Dispatchers.IO) {
        database.transaction { db ->
            db.execSQL("DELETE FROM bookmarks")
            for (entry in entries) {
                if (entry.albumId.isBlank() || entry.trackId.isBlank()) continue
                val note = entry.note.dartTrim().takeIf(::isBookmarkNoteValid) ?: continue
                db.prepare(
                    "INSERT INTO bookmarks (album, track, position_ms, created_ms, note, album_title, track_title, anchor, cover) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                ).use { stmt ->
                    stmt.bindText(1, entry.albumId)
                    stmt.bindText(2, entry.trackId)
                    stmt.bindLong(3, entry.positionMs.coerceAtLeast(0L))
                    stmt.bindLong(4, entry.createdAtMs.coerceAtLeast(0L))
                    stmt.bindText(5, note)
                    stmt.bindText(6, entry.source.albumTitle)
                    stmt.bindText(7, entry.source.trackTitle)
                    stmt.bindText(8, entry.source.anchor)
                    stmt.bindTextOrNull(9, if (entry.named) entry.source.coverUrl.orEmpty() else null)
                    stmt.step()
                }
            }
        }
    }

    internal suspend fun add(draft: BookmarkDraft, note: String): PlaybackBookmark = withContext(Dispatchers.IO) {
        val clean = checkedNote(note)
        val id = database.transaction { db ->
            db.prepare(
                "INSERT INTO bookmarks (album, track, position_ms, created_ms, note, album_title, track_title, anchor, cover) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
            ).use { stmt ->
                stmt.bindText(1, draft.episode.albumId)
                stmt.bindText(2, draft.episode.trackId)
                stmt.bindLong(3, draft.positionMs)
                stmt.bindLong(4, draft.createdAtMs)
                stmt.bindText(5, clean)
                stmt.bindText(6, draft.source.albumTitle)
                stmt.bindText(7, draft.source.trackTitle)
                stmt.bindText(8, draft.source.anchor)
                stmt.bindText(9, draft.source.coverUrl.orEmpty())
                stmt.step()
            }
            db.prepare("SELECT last_insert_rowid()").use { stmt ->
                stmt.step()
                stmt.getLong(0)
            }
        }
        PlaybackBookmark(draft.episode, id, draft.positionMs, draft.createdAtMs, clean)
    }

    internal suspend fun edit(bookmark: PlaybackBookmark, note: String): PlaybackBookmark = withContext(Dispatchers.IO) {
        val clean = checkedNote(note)
        val changed = database.transaction { db ->
            db.prepare("UPDATE bookmarks SET note = ? WHERE $RecordFilter").use { stmt ->
                stmt.bindText(1, clean)
                stmt.bindText(2, bookmark.episode.albumId)
                stmt.bindText(3, bookmark.episode.trackId)
                stmt.bindLong(4, bookmark.id)
                stmt.bindText(5, bookmark.note)
                stmt.step()
            }
            db.prepare("SELECT changes()").use { stmt ->
                stmt.step()
                stmt.getInt(0)
            }
        }
        if (changed != 1) stale()
        bookmark.copy(note = clean)
    }

    internal suspend fun delete(bookmark: PlaybackBookmark) = withContext(Dispatchers.IO) {
        val changed = database.transaction { db ->
            db.prepare("DELETE FROM bookmarks WHERE $RecordFilter").use { stmt ->
                stmt.bindText(1, bookmark.episode.albumId)
                stmt.bindText(2, bookmark.episode.trackId)
                stmt.bindLong(3, bookmark.id)
                stmt.bindText(4, bookmark.note)
                stmt.step()
            }
            db.prepare("SELECT changes()").use { stmt ->
                stmt.step()
                stmt.getInt(0)
            }
        }
        if (changed != 1) stale()
    }

    private fun checkedNote(note: String): String {
        if (!isBookmarkNoteValid(note)) throw XmlyException("bookmark_note_limit")
        return note.dartTrim()
    }

    private fun createTable(db: SQLiteConnection) {
        db.execSQL(
            """
            CREATE TABLE bookmarks (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                album TEXT NOT NULL,
                track TEXT NOT NULL,
                position_ms INTEGER NOT NULL,
                created_ms INTEGER NOT NULL,
                note TEXT NOT NULL,
                album_title TEXT NOT NULL DEFAULT '',
                track_title TEXT NOT NULL DEFAULT '',
                anchor TEXT NOT NULL DEFAULT '',
                cover TEXT
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX bookmarks_by_episode ON bookmarks(album, track, created_ms DESC, id DESC)")
    }

    private companion object {
        const val EpisodeFilter = "album = ? AND track = ?"
        const val RecordFilter = "$EpisodeFilter AND id = ? AND note = ?"
        fun stale(): Nothing = throw XmlyException("stale_bookmark")
    }
}
