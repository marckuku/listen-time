package io.github.marckuku.listentime.shared.backup

import io.github.marckuku.listentime.shared.AppGraph

private class IosSharedBackupGateway : SharedBackupGateway {
    override suspend fun localBooksStats(): SharedLocalBooksStats = SharedLocalBooksStats()

    override suspend fun exportToFile(
        targetPath: String,
        versionName: String,
        includeAccounts: Boolean,
        includeLocalBooks: Boolean,
    ) {
        throw SharedBackupException(SharedBackupError.WriteFailed)
    }

    override suspend fun inspectFile(sourcePath: String): SharedBackupDraft {
        throw SharedBackupException(SharedBackupError.ReadFailed)
    }

    override suspend fun restore(draft: SharedBackupDraft, onBeforeRestore: suspend () -> Unit) {
        draft.cleanup()
        throw SharedBackupException(SharedBackupError.RestoreFailed)
    }
}

actual fun createSharedBackupGateway(graph: AppGraph): SharedBackupGateway = IosSharedBackupGateway()
