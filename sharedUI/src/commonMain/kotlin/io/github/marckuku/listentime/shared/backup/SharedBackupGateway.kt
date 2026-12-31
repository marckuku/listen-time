package io.github.marckuku.listentime.shared.backup

import io.github.marckuku.listentime.shared.AppGraph

enum class SharedBackupError {
    TooLarge,
    InvalidArchive,
    UnsupportedVersion,
    ReadFailed,
    WriteFailed,
    RestoreFailed,
}

class SharedBackupException(
    val error: SharedBackupError,
    cause: Throwable? = null,
) : Exception(error.name, cause)

data class SharedLocalBooksStats(
    val count: Int = 0,
    val totalBytes: Long = 0L,
)

/** Safe metadata shown in the restore preview dialog before mutating any local data. */
data class SharedBackupPreview(
    val exportTime: String,
    val versionName: String,
    val hasSettings: Boolean,
    val bookmarkCount: Int,
    val historyCount: Int,
    val likedSongCount: Int,
    val sheetCount: Int,
    val starredSheetCount: Int,
    val downloadCount: Int,
    val accountCount: Int,
    val includeLogins: Boolean,
    val downloadRoot: String?,
    val remapsDownloadFolder: Boolean,
    val hasPluginsSection: Boolean = false,
    val pluginCount: Int = 0,
    val pluginSubscriptionCount: Int = 0,
    val hasBooksSection: Boolean = false,
    val bookCount: Int = 0,
    val bookSourceCount: Int = 0,
    val bookRssCount: Int = 0,
    val bookReplaceRuleCount: Int = 0,
    val bookHttpTtsCount: Int = 0,
    val localBookCount: Int = 0,
)

/** Validated backup archive handle ready to restore or discard. */
interface SharedBackupDraft {
    val preview: SharedBackupPreview
    fun cleanup()
}

/**
 * Cross-platform streaming `.zip` backup/restore gateway compatible with Android `BackupArchive`
 * (`formatVersion = 2` & `1`), including automatic `downloadRoot` path remapping across OSes.
 */
interface SharedBackupGateway {
    suspend fun localBooksStats(): SharedLocalBooksStats

    suspend fun exportToFile(
        targetPath: String,
        versionName: String,
        includeAccounts: Boolean,
        includeLocalBooks: Boolean,
    )

    suspend fun inspectFile(sourcePath: String): SharedBackupDraft

    suspend fun restore(
        draft: SharedBackupDraft,
        onBeforeRestore: suspend () -> Unit = {},
    )
}

expect fun createSharedBackupGateway(graph: AppGraph): SharedBackupGateway
