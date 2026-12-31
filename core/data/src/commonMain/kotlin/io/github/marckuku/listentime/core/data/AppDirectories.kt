package io.github.marckuku.listentime.core.data

import io.github.marckuku.listentime.core.platform.PlatformFiles

/** Logical per-platform storage roots shared across Android, Desktop (macOS/Windows/Linux) and iOS. */
data class AppDirectories(
    /** Internal application data root (settings, plugins, books, backups). */
    val dataDir: String,
    /** Non-cloud-backed root for encrypted credentials and device-local secrets. */
    val noBackupDir: String,
    /** Reclaimable cache root (audio stream cache, lyric cache, cover search cache). */
    val cacheDir: String,
    /** User-visible offline download folder for episodes and songs. */
    val downloadsDir: String,
    /** Directory storing SQLite `.db` files (on Android, `context.getDatabasePath(...)` parent). */
    val databasesDir: String,
    /** On-demand extension packs (offline ASR models, optional transcoding tools). */
    val extensionsDir: String,
) {
    fun databasePath(name: String): String {
        PlatformFiles.mkdirs(databasesDir)
        return PlatformFiles.join(databasesDir, name)
    }

    fun dataFile(vararg segments: String): String = PlatformFiles.join(dataDir, *segments)

    fun cacheFile(vararg segments: String): String = PlatformFiles.join(cacheDir, *segments)
}
