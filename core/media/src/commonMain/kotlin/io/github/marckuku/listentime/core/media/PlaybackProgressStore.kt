package io.github.marckuku.listentime.core.media

import androidx.sqlite.SQLiteException
import androidx.sqlite.execSQL
import io.github.marckuku.listentime.core.data.SqliteDatabase
import io.github.marckuku.listentime.core.platform.PlatformFiles
import io.github.marckuku.listentime.core.platform.PlatformLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** [finished] marks an episode that played to its end; its position is then the end and opening it starts over. */
internal data class PlaybackProgress(val positionMs: Long, val observedAtMs: Long, val finished: Boolean = false)

/** Device-local progress, isolated from credentials, quota and the usage journal. */
class PlaybackProgressStore(databasesDir: String) {
    private val access = Mutex()
    private val database by lazy {
        SqliteDatabase(
            dbPath = PlatformFiles.join(databasesDir, "playback-progress.db"),
            version = 2,
            onCreate = { db ->
                db.execSQL(
                    """
                    CREATE TABLE progress (
                        account TEXT NOT NULL,
                        track TEXT NOT NULL,
                        position_ms INTEGER NOT NULL,
                        observed_at_ms INTEGER NOT NULL,
                        finished INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY (account, track)
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX progress_by_account ON progress(account)")
            },
            onUpgrade = { db, oldVersion, _ ->
                if (oldVersion < 2) db.execSQL("ALTER TABLE progress ADD COLUMN finished INTEGER NOT NULL DEFAULT 0")
            },
        )
    }

    internal suspend fun latest(account: String, track: String): PlaybackProgress? = onDisk(null) {
        database.read { db ->
            db.prepare("SELECT position_ms, observed_at_ms, finished FROM progress WHERE account = ? AND track = ?").use { stmt ->
                stmt.bindText(1, account)
                stmt.bindText(2, track)
                if (!stmt.step()) return@use null
                val position = stmt.getLong(0)
                val observedAt = stmt.getLong(1)
                if (position in 0..MaxPositionMs && observedAt >= 0) {
                    PlaybackProgress(position, observedAt, stmt.getInt(2) != 0)
                } else null
            }
        }
    }

    internal suspend fun save(account: String, track: String, progress: PlaybackProgress): Boolean {
        if (progress.positionMs !in 0..MaxPositionMs || progress.observedAtMs < 0) return false
        return onDisk(false) {
            database.transaction { db ->
                // INSERT OR REPLACE moves the entry to the end of the per-account rowid order.
                db.prepare(
                    "INSERT OR REPLACE INTO progress (account, track, position_ms, observed_at_ms, finished) VALUES (?, ?, ?, ?, ?)",
                ).use { stmt ->
                    stmt.bindText(1, account)
                    stmt.bindText(2, track)
                    stmt.bindLong(3, progress.positionMs)
                    stmt.bindLong(4, progress.observedAtMs)
                    stmt.bindInt(5, if (progress.finished) 1 else 0)
                    stmt.step()
                }
                db.prepare(
                    """
                    DELETE FROM progress WHERE account = ? AND rowid <= (
                        SELECT rowid FROM progress WHERE account = ? ORDER BY rowid DESC LIMIT 1 OFFSET $MaxEntries
                    )
                    """.trimIndent(),
                ).use { stmt ->
                    stmt.bindText(1, account)
                    stmt.bindText(2, account)
                    stmt.step()
                }
            }
            true
        }
    }

    private suspend fun <T> onDisk(fallback: T, readOrWrite: () -> T): T = access.withLock {
        withContext(Dispatchers.IO) {
            try {
                readOrWrite()
            } catch (_: SQLiteException) {
                PlatformLog.w("PlaybackProgress", "Local playback progress is temporarily unavailable")
                fallback
            }
        }
    }

    private companion object {
        const val MaxEntries = 5_000
        const val MaxPositionMs = Int.MAX_VALUE * 1_000L
    }
}
