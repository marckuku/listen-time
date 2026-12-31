package io.github.marckuku.listentime.core.download

import io.github.marckuku.listentime.core.account.AccountRepository
import io.github.marckuku.listentime.core.account.UsageLedger
import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.core.platform.currentTimeMillis
import io.github.marckuku.listentime.core.platform.randomUuid
import io.github.marckuku.listentime.core.protocol.XmlyPlayback
import java.io.File
import kotlinx.coroutines.CoroutineScope

fun DownloadStore(file: File): DownloadStore = DownloadStore(file.absolutePath)

fun DownloadManager(
    folder: File,
    store: DownloadStore,
    accounts: AccountRepository,
    playback: XmlyPlayback,
    ledger: UsageLedger,
    scope: CoroutineScope,
    songSource: SongResolver = SongResolver { _, _ -> null },
    songLyric: suspend (MusicItem) -> String? = { null },
    songQuality: () -> String = { "standard" },
    clock: () -> Long = ::currentTimeMillis,
    newId: () -> String = ::randomUuid,
): DownloadManager = DownloadManager(
    folderPath = folder.absolutePath,
    store = store,
    accounts = accounts,
    playback = playback,
    ledger = ledger,
    scope = scope,
    songSource = songSource,
    songLyric = songLyric,
    songQuality = songQuality,
    clock = clock,
    newId = newId,
)

val DownloadManager.downloadDirectory: File
    get() = File(downloadDirectoryPath)

fun DownloadManager.completedFile(trackId: String): File? =
    completedFilePath(trackId)?.let(::File)

fun DownloadManager.completedSongFile(song: MusicItem): File? =
    completedSongFilePath(song)?.let(::File)
