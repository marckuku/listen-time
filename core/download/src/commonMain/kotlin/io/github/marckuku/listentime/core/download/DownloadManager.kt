package io.github.marckuku.listentime.core.download

import io.github.marckuku.listentime.core.account.AccountRepository
import io.github.marckuku.listentime.core.account.DebitState
import io.github.marckuku.listentime.core.account.UsageLedger
import io.github.marckuku.listentime.core.model.ContentKind
import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.core.platform.HttpRequestSpec
import io.github.marckuku.listentime.core.platform.PlatformFiles
import io.github.marckuku.listentime.core.platform.PlatformHttpClient
import io.github.marckuku.listentime.core.platform.PlatformHttpException
import io.github.marckuku.listentime.core.platform.PlatformHttpStreamer
import io.github.marckuku.listentime.core.platform.createPlatformHttpClient
import io.github.marckuku.listentime.core.platform.createPlatformHttpStreamer
import io.github.marckuku.listentime.core.platform.currentTimeMillis
import io.github.marckuku.listentime.core.platform.parseHttpUrl
import io.github.marckuku.listentime.core.platform.randomUuid
import io.github.marckuku.listentime.core.platform.resolveRelativeUrl
import io.github.marckuku.listentime.core.protocol.XmlyPlayback
import io.github.marckuku.listentime.core.protocol.validatePlaybackUrlString
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.BufferedSink
import okio.IOException
import okio.buffer

/**
 * Downloads episodes and songs into [folderPath].
 *
 * - A paid episode is charged through the usage ledger before its bytes are requested, and only with the listening time
 *   the listener confirmed when it was queued. The charge is keyed by the task id, so a retry gets the confirmed receipt
 *   back and never charges again.
 * - Pause and cancel stop the transfer at once. A paused transfer keeps its partial file and continues with a range
 *   request.
 * - Tasks are saved in [store]. After a restart nothing runs by itself: unfinished tasks wait as paused.
 * - Songs (from M5) are tasks of [ContentKind.Song], keyed by their `mf:platform:id`. They go through [songSource] and
 *   never touch the ledger, accounts or confirmed listening time. A finished song gets its tags, cover and lyric written
 *   from [songLyric] and its artwork; that never fails the download.
 */
class DownloadManager(
    private val folderPath: String,
    private val store: DownloadStore,
    private val accounts: AccountRepository,
    private val playback: XmlyPlayback,
    private val ledger: UsageLedger,
    private val scope: CoroutineScope,
    /** Where a song downloads from. Without it a song task fails; 听书 never calls it. */
    private val songSource: SongResolver = SongResolver { _, _ -> null },
    /** The lyric text written into a finished song file. */
    private val songLyric: suspend (MusicItem) -> String? = { null },
    /** The quality a song takes when it is queued without one: the download quality setting. */
    private val songQuality: () -> String = { "standard" },
    private val clock: () -> Long = ::currentTimeMillis,
    private val newId: () -> String = ::randomUuid,
    private val streamer: PlatformHttpStreamer = createPlatformHttpStreamer(),
    private val httpClient: PlatformHttpClient = createPlatformHttpClient(),
) {
    private val lock = Mutex()
    private val tasks = LinkedHashMap<String, DownloadTask>()
    private val jobs = HashMap<String, Job>()
    private val published = MutableStateFlow<List<DownloadTask>>(emptyList())
    private val publishedSongs = MutableStateFlow<List<DownloadTask>>(emptyList())

    /** Every task, in the order they were added. */
    val list: StateFlow<List<DownloadTask>> = published.asStateFlow()

    /** Song tasks only, in the order they were queued. */
    val songs: StateFlow<List<DownloadTask>> = publishedSongs.asStateFlow()

    /** Directory path where completed downloads live on this device (recorded in backups for path remapping). */
    val downloadDirectoryPath: String get() = folderPath

    /** Encodes all download tasks for inclusion in a backup archive. */
    fun exportTasksJson(): kotlinx.serialization.json.JsonArray = store.encodeTasks(published.value)

    /** Decodes download tasks from a backup archive without mutating live state (used for preview). */
    fun decodeTasksJson(array: kotlinx.serialization.json.JsonArray): List<DownloadTask> = store.decodeTasks(array)

    /**
     * Replaces the download task list from a backup archive. Active jobs are stopped first; restored unfinished tasks
     * stay paused so restoring never downloads or charges listening time on its own. Any legacy absolute file path
     * rooted at [oldRoot] is remapped into [folderPath].
     */
    suspend fun replaceFromBackup(restored: List<DownloadTask>, oldRoot: String?) {
        pauseAll()
        lock.withLock {
            tasks.clear()
            for (raw in restored) {
                val remappedFile = remapFile(raw.file, oldRoot)
                val normalized = raw.copy(file = remappedFile)
                tasks[normalized.trackId] = when (normalized.state) {
                    DownloadState.Queued, DownloadState.Running ->
                        normalized.copy(state = DownloadState.Paused, bytes = partialLength(normalized.taskId))
                    DownloadState.Completed ->
                        if (remappedFile != null && PlatformFiles.isRegularFile(targetPath(remappedFile))) normalized
                        else normalized.copy(state = DownloadState.Failed, error = "file_missing")
                    else -> normalized
                }
            }
            commitLocked()
        }
    }

    private fun remapFile(path: String?, oldRoot: String?): String? {
        if (path.isNullOrBlank()) return null
        val normalized = path.replace('\\', '/')
        val relative = if (normalized.startsWith("/")) {
            val cleanedOld = oldRoot?.replace('\\', '/')?.trimEnd('/')
            val cleanedNew = folderPath.replace('\\', '/').trimEnd('/')
            when {
                cleanedOld != null && normalized.startsWith("$cleanedOld/") -> normalized.removePrefix("$cleanedOld/")
                normalized.startsWith("$cleanedNew/") -> normalized.removePrefix("$cleanedNew/")
                else -> normalized.trimStart('/')
            }
        } else {
            normalized
        }
        val safe = relative.split('/').filter { it.isNotEmpty() && it != "." && it != ".." }.joinToString("/")
        return safe.ifEmpty { null }
    }

    /** Loads the saved list. Whatever was running is paused, since the process that ran it has gone. */
    suspend fun start() = lock.withLock {
        for (task in store.load()) {
            tasks[task.trackId] = when (task.state) {
                DownloadState.Queued, DownloadState.Running ->
                    task.copy(state = DownloadState.Paused, bytes = partialLength(task.taskId))
                DownloadState.Completed ->
                    if (task.file != null && PlatformFiles.isRegularFile(targetPath(task.file))) task
                    else task.copy(state = DownloadState.Failed, error = "file_missing")
                else -> task
            }
        }
        commitLocked()
    }

    /** The finished file path for an episode, for playback. Null when it is not downloaded. */
    fun completedFilePath(trackId: String): String? {
        val task = published.value.firstOrNull { it.trackId == trackId && it.state == DownloadState.Completed } ?: return null
        return task.file?.let(::targetPath)?.takeIf(PlatformFiles::isRegularFile)
    }

    /** The finished file path for a song, so it plays without a plugin (MP-01). Null when it is not downloaded. */
    fun completedSongFilePath(song: MusicItem): String? = published.value
        .firstOrNull { it.trackId == song.key && it.kind == ContentKind.Song && it.state == DownloadState.Completed }
        ?.file?.let(::targetPath)?.takeIf(PlatformFiles::isRegularFile)

    /** A song's task, whatever its state; null when it was never queued. */
    fun songTask(song: MusicItem): DownloadTask? =
        published.value.firstOrNull { it.trackId == song.key && it.kind == ContentKind.Song }

    /**
     * Queues [requests] of one album and returns how many were added. Episodes already waiting, running, paused or
     * downloaded are left alone; failed ones queue again, with the listening time confirmed this time.
     */
    suspend fun enqueue(
        albumId: String,
        albumTitle: String,
        coverUrl: String?,
        albumTotal: Int,
        requests: List<DownloadRequest>,
    ): Int = lock.withLock {
        val now = clock()
        var added = 0
        for ((track, confirmed) in requests) {
            val existing = tasks[track.id]
            when {
                existing == null -> tasks[track.id] = DownloadTask(
                    trackId = track.id,
                    taskId = newId(),
                    albumId = albumId,
                    albumTitle = albumTitle,
                    title = track.title,
                    index = track.officialPosition ?: track.orderNo,
                    albumTotal = albumTotal,
                    durationSeconds = track.durationSeconds,
                    state = DownloadState.Queued,
                    createdAt = now,
                    coverUrl = coverUrl,
                    confirmedSeconds = confirmed,
                )
                existing.state == DownloadState.Failed -> tasks[track.id] = existing.copy(
                    state = DownloadState.Queued,
                    error = null,
                    coverUrl = coverUrl ?: existing.coverUrl,
                    confirmedSeconds = confirmed ?: existing.confirmedSeconds,
                )
                else -> continue
            }
            added++
        }
        pumpLocked()
        commitLocked()
        added
    }

    /**
     * Queues a song at [quality], or at the download quality setting when it is null. True when it was added.
     * A song already waiting, running, paused or downloaded is left alone; a failed one queues again. Nothing is
     * charged: [DownloadTask.accountIdentity], [DownloadTask.receiptId] and [DownloadTask.confirmedSeconds] stay null.
     */
    suspend fun enqueueSong(song: MusicItem, quality: String? = null): Boolean = lock.withLock {
        val existing = tasks[song.key]
        when {
            existing == null -> tasks[song.key] = DownloadTask(
                trackId = song.key,
                taskId = newId(),
                albumId = song.platform,
                albumTitle = song.artist,
                title = song.title,
                index = null,
                albumTotal = 0,
                durationSeconds = song.durationSeconds,
                state = DownloadState.Queued,
                createdAt = clock(),
                coverUrl = song.artwork,
                kind = ContentKind.Song,
                quality = quality ?: songQuality(),
                item = song.raw.toString(),
            )
            existing.state == DownloadState.Failed -> tasks[song.key] = existing.copy(
                state = DownloadState.Queued,
                error = null,
                coverUrl = song.artwork ?: existing.coverUrl,
                quality = quality ?: existing.quality ?: songQuality(),
                item = song.raw.toString(),
            )
            else -> return@withLock false
        }
        pumpLocked()
        commitLocked()
        true
    }

    /** Stops a waiting or running episode. Its partial file stays, so [resume] continues where it stopped. */
    suspend fun pause(trackId: String) {
        val job = lock.withLock {
            val task = tasks[trackId] ?: return
            if (task.state != DownloadState.Queued && task.state != DownloadState.Running) return
            tasks[trackId] = task.copy(state = DownloadState.Paused)
            commitLocked()
            jobs[trackId]
        }
        job?.cancelAndJoin()
    }

    /** Queues a paused or failed episode again. A failed one keeps its task id, so its charge is never repeated. */
    suspend fun resume(trackId: String) = lock.withLock {
        val task = tasks[trackId] ?: return@withLock
        if (task.state == DownloadState.Paused || task.state == DownloadState.Failed) {
            tasks[trackId] = task.copy(state = DownloadState.Queued, error = null)
            pumpLocked()
            commitLocked()
        }
    }

    /** Removes an episode that is not downloaded yet, with its partial file. */
    suspend fun cancel(trackId: String) {
        val (job, taskId) = lock.withLock {
            val task = tasks[trackId] ?: return
            if (task.state == DownloadState.Completed) return
            tasks.remove(trackId)
            commitLocked()
            jobs[trackId] to task.taskId
        }
        job?.cancelAndJoin()
        PlatformFiles.deleteIfExists(partialPath(taskId))
    }

    /** Removes a downloaded episode and its audio file. */
    suspend fun delete(trackId: String) = lock.withLock {
        val task = tasks[trackId] ?: return@withLock
        if (task.state != DownloadState.Completed) return@withLock
        tasks.remove(trackId)
        commitLocked()
        task.file?.let { PlatformFiles.deleteIfExists(targetPath(it)) }
    }

    /** Removes a downloaded song and its audio file. */
    suspend fun deleteSong(song: MusicItem) = delete(song.key)

    /** Removes every song task: downloaded songs with their files, unfinished ones with their partial files. */
    suspend fun deleteSongs() {
        val removed = lock.withLock {
            val gone = tasks.values.filter { it.kind == ContentKind.Song }
            if (gone.isEmpty()) return
            gone.forEach { tasks.remove(it.trackId) }
            commitLocked()
            gone.map { jobs[it.trackId] to it }
        }
        removed.forEach { (job, _) -> job?.cancelAndJoin() }
        removed.forEach { (_, task) ->
            PlatformFiles.deleteIfExists(partialPath(task.taskId))
            task.file?.let { PlatformFiles.deleteIfExists(targetPath(it)) }
        }
    }

    /** Removes every downloaded episode of one album, with their audio files. */
    suspend fun deleteAlbum(albumId: String) = lock.withLock {
        val gone = tasks.values.filter { it.albumId == albumId && it.kind == ContentKind.Episode && it.state == DownloadState.Completed }
        if (gone.isEmpty()) return@withLock
        gone.forEach { tasks.remove(it.trackId) }
        commitLocked()
        gone.forEach { task -> task.file?.let { PlatformFiles.deleteIfExists(targetPath(it)) } }
    }

    /**
     * Pauses everything waiting or running in one step, so a slot freed by one pause is not handed to an episode that
     * is about to be paused too (and might be charged first).
     */
    suspend fun pauseAll(taskIds: Set<String>? = null) {
        val running = lock.withLock {
            val active = tasks.values.filter {
                (taskIds == null || it.taskId in taskIds) &&
                    (it.state == DownloadState.Queued || it.state == DownloadState.Running)
            }
            if (active.isEmpty()) return
            active.forEach { tasks[it.trackId] = it.copy(state = DownloadState.Paused) }
            commitLocked()
            active.mapNotNull { jobs[it.trackId] }
        }
        running.forEach { it.cancelAndJoin() }
    }

    /** Removes every episode that is not downloaded yet, with the partial files, in one step for the same reason. */
    suspend fun cancelAll(taskIds: Set<String>? = null) {
        val removed = lock.withLock {
            val unfinished = tasks.values.filter {
                it.state != DownloadState.Completed && (taskIds == null || it.taskId in taskIds)
            }
            if (unfinished.isEmpty()) return
            unfinished.forEach { tasks.remove(it.trackId) }
            commitLocked()
            unfinished.map { jobs[it.trackId] to it.taskId }
        }
        removed.forEach { (job, _) -> job?.cancelAndJoin() }
        removed.forEach { (_, taskId) -> PlatformFiles.deleteIfExists(partialPath(taskId)) }
    }

    /** Free space where the downloads are kept. */
    fun freeBytes(): Long = PlatformFiles.freeSpaceBytes(folderPath)

    suspend fun resumeAll(taskIds: Set<String>? = null) = lock.withLock {
        val selected = tasks.values.filter {
            (taskIds == null || it.taskId in taskIds) &&
                (it.state == DownloadState.Paused || it.state == DownloadState.Failed)
        }
        if (selected.isEmpty()) return@withLock
        selected.forEach { tasks[it.trackId] = it.copy(state = DownloadState.Queued, error = null) }
        pumpLocked()
        commitLocked()
    }

    suspend fun deleteCompleted(taskIds: Set<String>) = lock.withLock {
        val removed = tasks.values.filter { it.state == DownloadState.Completed && it.taskId in taskIds }
        if (removed.isEmpty()) return@withLock
        removed.forEach { tasks.remove(it.trackId) }
        commitLocked()
        removed.forEach { task -> task.file?.let { PlatformFiles.deleteIfExists(targetPath(it)) } }
    }

    private fun pumpLocked() {
        while (jobs.size < Concurrency) {
            val next = tasks.values.firstOrNull { it.state == DownloadState.Queued } ?: return
            tasks[next.trackId] = next.copy(state = DownloadState.Running, error = null)
            jobs[next.trackId] = scope.launch { run(next.trackId) }
        }
    }

    /** Runs one task to completion, retrying transient failures. A pause or cancel ends the run without a state change. */
    private suspend fun run(trackId: String) {
        var failures = 0
        try {
            while (true) {
                try {
                    val file = transfer(trackId)
                    complete(trackId, file)
                    // Tags are written after the file is complete, so a slow cover or lyric never holds the download back.
                    if (lock.withLock { tasks[trackId] }?.kind == ContentKind.Song) tag(trackId, file)
                    return
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    currentCoroutineContext().ensureActive()
                    failures++
                    val code = errorCode(error)
                    if (!retryable(error) || failures >= MaxRetries) {
                        fail(trackId, code)
                        return
                    }
                    delay(if (code == "rate_limited") RateLimitWait else RetryBackoff * failures)
                }
            }
        } finally {
            withContext(NonCancellable) {
                lock.withLock {
                    jobs.remove(trackId)
                    pumpLocked()
                    commitLocked()
                }
            }
        }
    }

    /** One attempt: an episode is priced first when it needs listening time; a song is not. Both stream into the partial file. */
    private suspend fun transfer(trackId: String): String {
        val task = lock.withLock { tasks[trackId] } ?: throw CancellationException("download removed")
        return if (task.kind == ContentKind.Song) transferSong(task) else transferEpisode(task)
    }

    /** One attempt of an episode: priced first when it needs listening time, then streamed into the partial file. */
    private suspend fun transferEpisode(task: DownloadTask): String {
        val trackId = task.trackId
        val index = task.index ?: throw XmlyException("missing_index", definitive = true)
        val credentials = accounts.primaryCredentials()
        val authorization = playback.resolve(task.trackId, credentials, ledger::queryQuota)
        val url = authorization.url?.takeIf { parseHttpUrl(it) != null } ?: throw XmlyException("invalid_media", definitive = true)
        if (authorization.requiresListeningTime) {
            val receipt = ledger.prepay(
                identity = authorization.accountIdentity,
                taskId = task.taskId,
                trackId = task.trackId,
                durationSeconds = task.durationSeconds,
                requiresReward = true,
                userConfirmed = task.confirmedSeconds != null,
                expectedSeconds = task.confirmedSeconds,
            )
            val confirmed = receipt?.takeIf { it.state == DebitState.Confirmed }
                ?: throw XmlyException("receipt_required", definitive = true)
            priced(trackId, authorization.accountIdentity, confirmed.operationId)
        }
        PlatformFiles.mkdirs(folderPath)
        checkSpace(task)
        val partial = partialPath(task.taskId)
        PlatformFiles.parent(partial)?.let(PlatformFiles::mkdirs)
        val existing = partialLength(task.taskId)
        downloadEpisodeWithRedirects(trackId, url, partial, existing)
        if ((PlatformFiles.size(partial) ?: 0L) == 0L) throw IOException("empty audio")
        val rawPath = parseHttpUrl(url)?.rawPath.orEmpty()
        val extension = rawPath.substringAfterLast('.', "").lowercase().takeIf { it in AudioExtensions } ?: "m4a"
        val albumDirName = DownloadNames.album(task.albumTitle, task.albumId)
        val directory = PlatformFiles.join(folderPath, albumDirName)
        PlatformFiles.mkdirs(directory)
        val name = DownloadNames.episode(DownloadNames.index(index, task.albumTotal), task.title, task.trackId, extension)
        val target = PlatformFiles.join(directory, name)
        if (PlatformFiles.isRegularFile(target) && (PlatformFiles.size(target) ?: 0L) > 0L) {
            PlatformFiles.deleteIfExists(partial)
        } else {
            PlatformFiles.moveAtomicOrCopy(partial, target)
        }
        return "$albumDirName/$name"
    }

    /** One attempt of a song: its link from the plugins, streamed into the partial file, named after the song. */
    private suspend fun transferSong(task: DownloadTask): String {
        val song = task.song() ?: throw XmlyException("invalid_item", definitive = true)
        val source = songSource.resolve(song, task.quality ?: songQuality())
            ?: throw XmlyException("no_source", definitive = true)
        PlatformFiles.mkdirs(folderPath)
        checkSpace(task)
        val partial = partialPath(task.taskId)
        PlatformFiles.parent(partial)?.let(PlatformFiles::mkdirs)
        val existing = partialLength(task.taskId)
        val headers = buildList {
            for ((k, v) in source.headers) add(k to v)
            if (existing > 0) add("Range" to "bytes=$existing-")
        }
        val type = downloadStream(
            trackId = task.trackId,
            request = HttpRequestSpec(
                method = "GET",
                url = source.url,
                headers = headers,
                connectTimeoutMs = 10_000L,
                readTimeoutMs = 30_000L,
                callTimeoutMs = 0L,
                followRedirects = true,
            ),
            partialPath = partial,
            existing = existing,
        )
        if ((PlatformFiles.size(partial) ?: 0L) == 0L) throw IOException("empty audio")
        val extension = extension(source.url) ?: typeExtension(type) ?: "mp3"
        val directory = PlatformFiles.join(folderPath, DownloadNames.SongsFolder)
        PlatformFiles.mkdirs(directory)
        val name = DownloadNames.song(task.albumTitle, task.title, song.id, extension)
        val target = PlatformFiles.join(directory, name)
        if (PlatformFiles.isRegularFile(target) && (PlatformFiles.size(target) ?: 0L) > 0L) {
            PlatformFiles.deleteIfExists(partial)
        } else {
            PlatformFiles.moveAtomicOrCopy(partial, target)
        }
        return "${DownloadNames.SongsFolder}/$name"
    }

    /** Same playback redirect rules: audio hosts only, no account headers, six hops at most. */
    private suspend fun downloadEpisodeWithRedirects(
        trackId: String,
        initialUrl: String,
        partialPath: String,
        existing: Long,
    ): String? {
        var currentUrl = initialUrl
        repeat(6) { hop ->
            val validated = try {
                validatePlaybackUrlString(currentUrl)
            } catch (failure: XmlyException) {
                throw IOException("Invalid audio source", failure)
            }
            val headers = buildList {
                if (existing > 0) add("Range" to "bytes=$existing-")
            }
            var redirectTarget: String? = null
            val type = downloadStream(
                trackId = trackId,
                request = HttpRequestSpec(
                    method = "GET",
                    url = validated,
                    headers = headers,
                    connectTimeoutMs = 10_000L,
                    readTimeoutMs = 30_000L,
                    callTimeoutMs = 0L,
                    followRedirects = false,
                ),
                partialPath = partialPath,
                existing = existing,
                onRedirect = { status, location ->
                    if (status in RedirectCodes) {
                        val next = location?.takeIf(String::isNotBlank)?.let { resolveRelativeUrl(validated, it) }
                        if (next == null || hop == 5) throw IOException("Invalid audio redirect")
                        redirectTarget = next
                        true
                    } else false
                },
            )
            val next = redirectTarget ?: return type
            currentUrl = next
        }
        throw IOException("Invalid audio redirect")
    }

    /** Streams one request into [partialPath], continuing from [existing] bytes. Returns content-type header. */
    private suspend fun downloadStream(
        trackId: String,
        request: HttpRequestSpec,
        partialPath: String,
        existing: Long,
        onRedirect: ((status: Int, location: String?) -> Boolean)? = null,
    ): String? = withContext(Dispatchers.IO) {
        var handle: okio.FileHandle? = null
        var sink: BufferedSink? = null
        var written = 0L
        var reported = 0L
        var expectedTotal: Long? = null
        var contentType: String? = null
        var redirected = false
        try {
            streamer.stream(
                request = request,
                onHead = { head ->
                    if (onRedirect != null && onRedirect(head.status, head.header("Location"))) {
                        redirected = true
                        return@stream false
                    }
                    when (head.status) {
                        200, 206 -> Unit
                        416 -> {
                            PlatformFiles.deleteIfExists(partialPath)
                            throw IOException("range not satisfiable")
                        }
                        429 -> throw XmlyException("rate_limited")
                        401, 403 -> throw XmlyException("link_expired")
                        in 400..499 -> throw XmlyException("http_error", definitive = true)
                        else -> throw IOException("http ${head.status}")
                    }
                    contentType = head.header("Content-Type")
                    val resumed = head.status == 206
                    val start = if (resumed) existing else 0L
                    expectedTotal = head.contentLength.takeIf { it >= 0 }?.let { it + start }
                    written = start
                    reported = start
                    val fh = PlatformFiles.fs.openReadWrite(PlatformFiles.path(partialPath))
                    handle = fh
                    if (!resumed) fh.resize(0L)
                    sink = fh.sink(start).buffer()
                    true
                },
                onChunk = { buffer, offset, count ->
                    currentCoroutineContext().ensureActive()
                    sink?.write(buffer, offset, count)
                    written += count
                    if (written - reported >= ReportEvery) {
                        report(trackId, written, expectedTotal)
                        reported = written
                    }
                },
            )
            sink?.flush()
            if (!redirected) {
                val total = expectedTotal
                if (total != null && written < total) throw IOException("short read")
                report(trackId, written, total)
            }
            contentType
        } finally {
            runCatching { sink?.close() }
            runCatching { handle?.close() }
        }
    }

    /**
     * Writes a finished song's tags, cover and lyric into its file, then keeps the file whatever happens: a song without
     * tags still plays. Runs off the main thread, after the transfer.
     */
    private suspend fun tag(trackId: String, file: String) {
        val task = lock.withLock { tasks[trackId] } ?: return
        val song = task.song() ?: return
        try {
            val lyric = try {
                songLyric(song)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            val artwork = cover(song.artwork)
            withContext(Dispatchers.IO) {
                SongTags.write(targetPath(file), task.title, task.albumTitle, song.album, artwork, lyric)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // The song plays without its tags.
        }
    }

    /** The song's artwork, for the file's cover. Null when the link is missing, not an image or too large. */
    private suspend fun cover(url: String?): ByteArray? {
        if (url.isNullOrBlank()) return null
        return try {
            val response = httpClient.execute(
                HttpRequestSpec(
                    method = "GET",
                    url = url,
                    connectTimeoutMs = 10_000L,
                    readTimeoutMs = 20_000L,
                    callTimeoutMs = 20_000L,
                    followRedirects = true,
                ),
                maxBytes = MaxCoverBytes.toInt(),
            )
            if (response.status !in 200..299) return null
            if (response.header("Content-Type")?.startsWith("image/", ignoreCase = true) != true) return null
            response.body?.takeIf { it.isNotEmpty() && it.size <= MaxCoverBytes }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun priced(trackId: String, identity: String, receipt: String) = lock.withLock {
        update(trackId) { it.copy(accountIdentity = identity, receiptId = receipt) }
        commitLocked()
    }

    private suspend fun report(trackId: String, bytes: Long, total: Long?) = lock.withLock {
        update(trackId) { it.copy(bytes = bytes, totalBytes = total) }
        publish()
    }

    private suspend fun complete(trackId: String, file: String) = lock.withLock {
        val size = PlatformFiles.size(targetPath(file)) ?: 0L
        update(trackId) { it.copy(state = DownloadState.Completed, file = file, bytes = size, totalBytes = size, error = null) }
        commitLocked()
    }

    private suspend fun fail(trackId: String, code: String) = lock.withLock {
        update(trackId) { it.copy(state = DownloadState.Failed, error = code) }
        commitLocked()
    }

    private fun update(trackId: String, change: (DownloadTask) -> DownloadTask) {
        tasks[trackId]?.let { tasks[trackId] = change(it) }
    }

    private fun commitLocked() {
        store.save(tasks.values)
        publish()
    }

    private fun publish() {
        published.value = tasks.values.toList()
        publishedSongs.value = published.value.filter { it.kind == ContentKind.Song }
    }

    private fun targetPath(relative: String) = PlatformFiles.join(folderPath, relative)

    private fun partialPath(taskId: String) = PlatformFiles.join(folderPath, ".partial", "$taskId.part")

    private fun partialLength(taskId: String): Long =
        partialPath(taskId).let { if (PlatformFiles.isRegularFile(it)) PlatformFiles.size(it) ?: 0L else 0L }

    private fun retryable(error: Exception) = when (error) {
        is XmlyException -> !error.definitive
        is PlatformHttpException -> true
        is IOException -> !diskFull(error)
        else -> false
    }

    private fun errorCode(error: Exception) = when (error) {
        is XmlyException -> error.code
        is PlatformHttpException -> "network"
        is IOException -> if (diskFull(error)) "disk_space" else "network"
        else -> "unknown"
    }

    /** A full disk fails the same way every time, so the next attempt would only wait for the same error. */
    private fun diskFull(error: Throwable): Boolean {
        var cause: Throwable? = error
        while (cause != null) {
            val message = cause.message.orEmpty()
            if (message.contains("ENOSPC") || message.contains("No space left", ignoreCase = true)) return true
            cause = cause.cause.takeIf { it !== cause }
        }
        return false
    }

    /** Fails before the transfer when the folder cannot hold the rest of the file and the usual reserve. */
    private fun checkSpace(task: DownloadTask) {
        val rest = (task.totalBytes ?: 0L) - task.bytes
        if (PlatformFiles.freeSpaceBytes(folderPath) < MinFreeBytes + rest.coerceAtLeast(0L)) {
            throw XmlyException("disk_space", definitive = true)
        }
    }

    /** The extension a link's path ends with, when it is one this app plays; MusicFree's `getExtensionName`. */
    private fun extension(url: String): String? {
        val path = parseHttpUrl(url)?.rawPath
        path?.substringAfterLast('.', "")?.lowercase()?.takeIf { it in SongExtensions }?.let { return it }
        return url.substringBefore('?').substringAfterLast('.', "").lowercase().takeIf { it in SongExtensions }
    }

    /** The extension a response's content type stands for, when the link gave none. */
    private fun typeExtension(type: String?): String? = when (type?.substringBefore(';')?.trim()?.lowercase()) {
        "audio/mpeg", "audio/mp3" -> "mp3"
        "audio/flac", "audio/x-flac" -> "flac"
        "audio/mp4", "audio/m4a", "audio/x-m4a" -> "m4a"
        "audio/ogg", "application/ogg" -> "ogg"
        "audio/aac" -> "aac"
        "audio/wav", "audio/x-wav" -> "wav"
        else -> null
    }

    private companion object {
        const val Concurrency = 3
        const val MaxRetries = 3
        const val MinFreeBytes = 512L * 1024 * 1024
        const val ReportEvery = 256L * 1024
        const val MaxCoverBytes = 8L * 1024 * 1024
        val RateLimitWait = 5.minutes
        val RetryBackoff = 5.seconds
        val AudioExtensions = setOf("m4a", "mp3", "aac")
        val RedirectCodes = setOf(301, 302, 303, 307, 308)

        /** What a song may be kept as; anything else is kept as an mp3, as MusicFree does. */
        val SongExtensions = setOf("mp3", "flac", "m4a", "ogg", "aac", "wav", "wma", "opus")
    }
}
