package io.github.marckuku.listentime.core.media

import androidx.sqlite.SQLiteStatement
import androidx.sqlite.execSQL
import io.github.marckuku.listentime.core.data.SqliteDatabase
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.core.platform.PlatformFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal data class HistoryObservation(
    val account: String,
    val albumId: String,
    val trackId: String,
    val positionMs: Long,
    val startedAtMs: Long,
    val endedAtMs: Long,
    val direction: Int,
)

internal data class PendingHistoryUpload(val id: Long, val observation: HistoryObservation, val attempted: Boolean)

/** Local-only consent and outbox. The only account field on disk is its existing opaque identity. */
internal class HistoryUploadStore(databasesDir: String) {
    private val database by lazy {
        SqliteDatabase(
            dbPath = PlatformFiles.join(databasesDir, "history-upload.db"),
            version = 1,
            onCreate = { db ->
                db.execSQL("CREATE TABLE consent (id INTEGER PRIMARY KEY, enabled INTEGER NOT NULL)")
                db.execSQL(
                    """
                    CREATE TABLE pending (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        account TEXT NOT NULL,
                        album TEXT NOT NULL,
                        track TEXT NOT NULL,
                        position_ms INTEGER NOT NULL,
                        started_ms INTEGER NOT NULL,
                        ended_ms INTEGER NOT NULL,
                        direction INTEGER NOT NULL,
                        attempted INTEGER NOT NULL DEFAULT 0,
                        UNIQUE(account, album)
                    )
                    """.trimIndent(),
                )
            },
        )
    }
    private val access = Mutex()

    suspend fun readConsent(): Boolean = onDisk {
        database.read { db ->
            db.prepare("SELECT enabled FROM consent WHERE id = 1").use { stmt ->
                stmt.step() && stmt.getInt(0) == 1
            }
        }
    }

    suspend fun saveConsent(enabled: Boolean) = onDisk {
        database.write { db ->
            db.prepare("INSERT OR REPLACE INTO consent (id, enabled) VALUES (1, ?)").use { stmt ->
                stmt.bindInt(1, if (enabled) 1 else 0)
                stmt.step()
            }
        }
    }

    suspend fun record(observation: HistoryObservation) = onDisk {
        database.transaction { db ->
            val previous = db.prepare("SELECT ended_ms FROM pending WHERE account = ? AND album = ?").use { stmt ->
                stmt.bindText(1, observation.account)
                stmt.bindText(2, observation.albumId)
                if (stmt.step()) stmt.getLong(0) else null
            }
            if (previous == null || observation.endedAtMs > previous) {
                if (previous == null) {
                    val count = db.prepare("SELECT COUNT(*) FROM pending WHERE account = ?").use { stmt ->
                        stmt.bindText(1, observation.account)
                        if (stmt.step()) stmt.getInt(0) else 0
                    }
                    if (count >= MaxPendingPerAccount) throw XmlyException("history_queue_full")
                }
                db.prepare(
                    """
                    INSERT OR REPLACE INTO pending (account, album, track, position_ms, started_ms, ended_ms, direction, attempted)
                    VALUES (?, ?, ?, ?, ?, ?, ?, 0)
                    """.trimIndent(),
                ).use { stmt ->
                    stmt.bindText(1, observation.account)
                    stmt.bindText(2, observation.albumId)
                    stmt.bindText(3, observation.trackId)
                    stmt.bindLong(4, observation.positionMs)
                    stmt.bindLong(5, observation.startedAtMs)
                    stmt.bindLong(6, observation.endedAtMs)
                    stmt.bindInt(7, observation.direction)
                    stmt.step()
                }
            }
        }
    }

    suspend fun pending(account: String): List<PendingHistoryUpload> = onDisk {
        database.read { db ->
            db.prepare(
                """
                SELECT id, account, album, track, position_ms, started_ms, ended_ms, direction, attempted
                FROM pending WHERE account = ? ORDER BY ended_ms, id
                """.trimIndent(),
            ).use { stmt ->
                stmt.bindText(1, account)
                buildList {
                    while (stmt.step()) add(stmt.pendingUpload())
                }
            }
        }
    }

    suspend fun markAttempted(id: Long, manual: Boolean): Boolean = onDisk {
        database.transaction { db ->
            val sql = if (manual) {
                "UPDATE pending SET attempted = 1 WHERE id = ?"
            } else {
                "UPDATE pending SET attempted = 1 WHERE id = ? AND attempted = 0"
            }
            db.prepare(sql).use { stmt ->
                stmt.bindLong(1, id)
                stmt.step()
            }
            db.prepare("SELECT changes()").use { stmt ->
                stmt.step() && stmt.getInt(0) == 1
            }
        }
    }

    suspend fun acknowledge(id: Long) = onDisk {
        database.write { db ->
            db.prepare("DELETE FROM pending WHERE id = ?").use { stmt ->
                stmt.bindLong(1, id)
                stmt.step()
            }
        }
    }

    private suspend fun <T> onDisk(operation: () -> T): T = access.withLock {
        withContext(Dispatchers.IO) { operation() }
    }

    private fun SQLiteStatement.pendingUpload() = PendingHistoryUpload(
        id = getLong(0),
        observation = HistoryObservation(
            account = getText(1),
            albumId = getText(2),
            trackId = getText(3),
            positionMs = getLong(4),
            startedAtMs = getLong(5),
            endedAtMs = getLong(6),
            direction = getInt(7),
        ),
        attempted = getInt(8) != 0,
    )

    private companion object {
        const val MaxPendingPerAccount = 256
    }
}
