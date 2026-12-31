package io.github.marckuku.listentime.core.data

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import io.github.marckuku.listentime.core.platform.PlatformFiles
import io.github.marckuku.listentime.core.platform.PlatformLock
import io.github.marckuku.listentime.core.platform.withPlatformLock

/**
 * Lightweight, zero-migration cross-platform SQLite wrapper built on `androidx.sqlite:sqlite-bundled`.
 * Opens existing Android `SQLiteOpenHelper` `.db` files in place while preserving `PRAGMA user_version`
 * and WAL journal semantics across Android, Desktop JVM, and iOS.
 */
class SqliteDatabase(
    private val dbPath: String,
    private val version: Int,
    private val onCreate: (SQLiteConnection) -> Unit,
    private val onUpgrade: (SQLiteConnection, oldVersion: Int, newVersion: Int) -> Unit = { _, _, _ -> },
) {
    private val lock = PlatformLock()
    private val driver = BundledSQLiteDriver()
    private var connection: SQLiteConnection? = null

    private fun openLocked(): SQLiteConnection {
        connection?.let { return it }
        PlatformFiles.parent(dbPath)?.let { PlatformFiles.mkdirs(it) }
        val conn = driver.open(dbPath)
        try {
            conn.execSQL("PRAGMA busy_timeout = 5000")
            runCatching { conn.execSQL("PRAGMA journal_mode = WAL") }
            val current = conn.prepare("PRAGMA user_version").use { stmt ->
                if (stmt.step()) stmt.getInt(0) else 0
            }
            if (current == 0) {
                conn.execSQL("BEGIN IMMEDIATE")
                try {
                    onCreate(conn)
                    conn.execSQL("PRAGMA user_version = $version")
                    conn.execSQL("COMMIT")
                } catch (t: Throwable) {
                    runCatching { conn.execSQL("ROLLBACK") }
                    throw t
                }
            } else if (current < version) {
                conn.execSQL("BEGIN IMMEDIATE")
                try {
                    onUpgrade(conn, current, version)
                    conn.execSQL("PRAGMA user_version = $version")
                    conn.execSQL("COMMIT")
                } catch (t: Throwable) {
                    runCatching { conn.execSQL("ROLLBACK") }
                    throw t
                }
            }
            connection = conn
            return conn
        } catch (t: Throwable) {
            runCatching { conn.close() }
            throw t
        }
    }

    fun <T> read(block: (SQLiteConnection) -> T): T = withPlatformLock(lock) {
        block(openLocked())
    }

    fun <T> write(block: (SQLiteConnection) -> T): T = withPlatformLock(lock) {
        block(openLocked())
    }

    fun <T> transaction(block: (SQLiteConnection) -> T): T = withPlatformLock(lock) {
        val conn = openLocked()
        conn.execSQL("BEGIN IMMEDIATE")
        try {
            val result = block(conn)
            conn.execSQL("COMMIT")
            result
        } catch (t: Throwable) {
            runCatching { conn.execSQL("ROLLBACK") }
            throw t
        }
    }

    fun close() = withPlatformLock(lock) {
        connection?.let { runCatching { it.close() } }
        connection = null
    }
}

fun SQLiteStatement.bindTextOrNull(index: Int, value: String?) {
    if (value == null) bindNull(index) else bindText(index, value)
}

fun SQLiteStatement.getTextOrNull(index: Int): String? =
    if (isNull(index)) null else getText(index)
