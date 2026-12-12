package io.github.marckuku.listentime.backup

import io.github.marckuku.listentime.XmApplication
import java.io.InputStream
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Coordinates exporting and restoring Listen Time ZIP backups across settings, library, downloads and (optionally)
 * encrypted account logins. Playback and downloads are always paused before restoring so nothing plays or spends
 * listening time automatically.
 */
class BackupManager(private val app: XmApplication) {
    suspend fun export(includeAccounts: Boolean): ByteArray = withContext(Dispatchers.IO) {
        val settings = BackupSettingsPayload(
            appearance = app.appearance.state.value,
            contentPreference = app.contentPreference.state.value,
            autoCheckUpdates = app.updates.state.value.autoCheck,
            musicPlayQuality = app.musicQuality.play.value,
            musicDownloadQuality = app.musicQuality.download.value,
            episodeCacheLimit = app.episodeCache.limit,
            musicCacheLimit = app.musicMediaCache.limit,
            albumSkips = app.albumSkips.exportAll(),
            albumAudio = app.albumAudio.exportAll(),
            glossaries = app.speech.glossaries.allModified(),
            autoTranscribe = app.speech.autoTranscribe.value,
        )
        val listens = app.listens.exportAll()
        val bookmarks = app.bookmarks.all()
        val musicLibrary = app.musicLibrary.exportJson()
        val downloads = app.downloads.exportTasksJson()
        val accounts = if (includeAccounts) {
            app.accounts.load()
            app.accounts.exportSnapshot()
        } else {
            null
        }
        BackupArchive.encode(
            versionName = app.updates.versionLabel,
            exportTimeIso = Instant.now().toString(),
            downloadRoot = app.downloads.downloadDirectory.absolutePath,
            settings = settings,
            listens = listens,
            bookmarks = bookmarks,
            musicLibrary = musicLibrary,
            downloads = downloads,
            accounts = accounts,
        )
    }

    suspend fun inspect(input: InputStream): BackupDraft = withContext(Dispatchers.IO) {
        val bytes = BackupArchive.readBounded(input)
        BackupArchive.inspect(
            zipBytes = bytes,
            currentDownloadRoot = app.downloads.downloadDirectory.absolutePath,
            decodeDownloads = app.downloads::decodeTasksJson,
        )
    }

    suspend fun restore(draft: BackupDraft) = withContext(Dispatchers.IO) {
        // Stop live playback and active transfers before replacing local state.
        withContext(Dispatchers.Main) {
            app.arbiter.pause()
        }
        app.downloads.pauseAll()

        draft.settings?.let { s ->
            s.appearance?.let { a ->
                app.appearance.setThemeMode(a.themeMode)
                app.appearance.setSeedColor(a.seedColor)
                app.appearance.setOledBlack(a.oledBlack)
                app.appearance.setTextScale(a.textScale)
                app.appearance.setDynamicColor(a.dynamicColor)
            }
            s.contentPreference?.let(app.contentPreference::set)
            s.autoCheckUpdates?.let(app.updates::setAutoCheck)
            s.musicPlayQuality?.let(app.musicQuality::setPlay)
            s.musicDownloadQuality?.let(app.musicQuality::setDownload)
            s.episodeCacheLimit?.let { app.episodeCache.setLimit(it) }
            s.musicCacheLimit?.let { app.musicMediaCache.setLimit(it) }
            s.albumSkips?.let(app.albumSkips::replaceAll)
            s.albumAudio?.let(app.albumAudio::replaceAll)
            s.glossaries?.let(app.speech.glossaries::replaceAll)
            s.autoTranscribe?.let(app.speech::setAutoTranscribe)
        }

        draft.listens?.let { app.listens.replaceAll(it) }
        draft.bookmarks?.let { app.bookmarks.replaceAll(it) }
        draft.musicLibrary?.let { app.musicLibrary.replaceFromJson(it) }
        draft.downloads?.let { app.downloads.replaceFromBackup(it, draft.preview.downloadRoot) }
        draft.accounts?.let { incoming ->
            app.accounts.load()
            app.accounts.restoreSnapshot(incoming)
        }
    }
}
