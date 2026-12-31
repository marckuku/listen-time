package io.github.marckuku.listentime.core.book

import io.github.marckuku.listentime.core.book.engine.WebBook
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import io.github.marckuku.listentime.core.book.model.BookSource
import io.github.marckuku.listentime.core.book.store.BookSourceStore
import io.github.marckuku.listentime.core.book.store.ChapterCache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

enum class BookCacheStatus {
    Running,
    Paused,
    Completed,
    Cancelled,
    Failed,
}

/**
 * Snapshot of a full-book or chapter-range offline caching task for one [Book].
 */
data class BookCacheTask(
    val bookUrl: String,
    val bookName: String,
    val startIndex: Int,
    val endIndex: Int,
    val totalTarget: Int,
    val completed: Int,
    val failedIndices: Set<Int> = emptySet(),
    val status: BookCacheStatus,
    val errorMessage: String? = null,
) {
    val progress: Float
        get() = if (totalTarget <= 0) 1f else (completed.toFloat() / totalTarget).coerceIn(0f, 1f)

    val isActive: Boolean
        get() = status == BookCacheStatus.Running || status == BookCacheStatus.Paused
}

/**
 * Coordinates explicit full-book and chapter-range caching with a fixed worker pool, per-source
 * rate limiting (inside `AnalyzeUrl`), pause/resume, cancellation and per-chapter failure tracking.
 *
 * UI updates and [ChapterCache] version notifications are throttled during bulk runs so large
 * downloads stay smooth even at high chapter-per-second throughput.
 */
class BookCacheDownloader(
    private val sourceStore: BookSourceStore,
    private val chapterCache: ChapterCache,
    private val concurrencyProvider: () -> Int = { DefaultConcurrency },
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutableTasks = MutableStateFlow<Map<String, BookCacheTask>>(emptyMap())
    val tasks: StateFlow<Map<String, BookCacheTask>> = mutableTasks.asStateFlow()

    /** Optional hook wired by the app layer to keep bulk caching alive in a foreground service. */
    @Volatile
    var onForegroundNeeded: (() -> Unit)? = null

    private class ActiveHandle(
        val job: Job,
        val paused: MutableStateFlow<Boolean>,
    )

    private val handles = ConcurrentHashMap<String, ActiveHandle>()

    fun start(
        book: Book,
        chapters: List<BookChapter>,
        startIndex: Int = 0,
        endIndex: Int = chapters.lastIndex,
        concurrency: Int = concurrencyProvider(),
    ) {
        if (chapters.isEmpty()) return
        val from = startIndex.coerceIn(0, chapters.lastIndex)
        val to = endIndex.coerceIn(from, chapters.lastIndex)
        val targets = chapters.subList(from, to + 1).filter { !it.isVolume }
        if (targets.isEmpty()) return

        launchTargets(
            book = book,
            allChapters = chapters,
            targets = targets,
            startIndex = from,
            endIndex = to,
            concurrency = concurrency.coerceIn(1, MaxConcurrency),
        )
    }

    fun retryFailed(
        book: Book,
        chapters: List<BookChapter>,
        concurrency: Int = concurrencyProvider(),
    ) {
        val prev = mutableTasks.value[book.bookUrl] ?: return
        if (prev.failedIndices.isEmpty() || chapters.isEmpty()) return
        val failedTargets = chapters.filter { !it.isVolume && it.index in prev.failedIndices }
        if (failedTargets.isEmpty()) return
        launchTargets(
            book = book,
            allChapters = chapters,
            targets = failedTargets,
            startIndex = prev.startIndex,
            endIndex = prev.endIndex,
            concurrency = concurrency.coerceIn(1, MaxConcurrency),
        )
    }

    fun pause(bookUrl: String) {
        val handle = handles[bookUrl] ?: return
        handle.paused.value = true
        chapterCache.notifyChanged()
        mutableTasks.update { map ->
            val cur = map[bookUrl] ?: return@update map
            if (cur.status != BookCacheStatus.Running) map
            else map + (bookUrl to cur.copy(status = BookCacheStatus.Paused))
        }
    }

    fun resume(bookUrl: String) {
        val handle = handles[bookUrl] ?: return
        handle.paused.value = false
        mutableTasks.update { map ->
            val cur = map[bookUrl] ?: return@update map
            if (cur.status != BookCacheStatus.Paused) map
            else map + (bookUrl to cur.copy(status = BookCacheStatus.Running))
        }
        onForegroundNeeded?.invoke()
    }

    fun pauseAll() {
        for (bookUrl in handles.keys.toList()) pause(bookUrl)
    }

    fun resumeAll() {
        for (bookUrl in handles.keys.toList()) resume(bookUrl)
    }

    fun cancel(bookUrl: String) {
        handles.remove(bookUrl)?.job?.cancel()
        chapterCache.notifyChanged()
        mutableTasks.update { map ->
            val cur = map[bookUrl] ?: return@update map
            if (!cur.isActive) map
            else map + (bookUrl to cur.copy(status = BookCacheStatus.Cancelled))
        }
    }

    fun cancelAll() {
        for (bookUrl in handles.keys.toList()) cancel(bookUrl)
    }

    fun clear(bookUrl: String) {
        handles.remove(bookUrl)?.job?.cancel()
        mutableTasks.update { it - bookUrl }
    }

    private fun launchTargets(
        book: Book,
        allChapters: List<BookChapter>,
        targets: List<BookChapter>,
        startIndex: Int,
        endIndex: Int,
        concurrency: Int,
    ) {
        handles.remove(book.bookUrl)?.job?.cancel()

        val source = sourceStore.get(book.origin)
        if (source == null) {
            mutableTasks.update {
                it + (book.bookUrl to BookCacheTask(
                    bookUrl = book.bookUrl,
                    bookName = book.name,
                    startIndex = startIndex,
                    endIndex = endIndex,
                    totalTarget = targets.size,
                    completed = 0,
                    status = BookCacheStatus.Failed,
                    errorMessage = "source_missing",
                ))
            }
            return
        }

        val cachedSet = chapterCache.cachedIndices(book.bookUrl, allChapters)
        val pending = targets.filter { it.index !in cachedSet }
        val alreadyDone = targets.size - pending.size

        if (pending.isEmpty()) {
            mutableTasks.update {
                it + (book.bookUrl to BookCacheTask(
                    bookUrl = book.bookUrl,
                    bookName = book.name,
                    startIndex = startIndex,
                    endIndex = endIndex,
                    totalTarget = targets.size,
                    completed = targets.size,
                    failedIndices = emptySet(),
                    status = BookCacheStatus.Completed,
                ))
            }
            return
        }

        val paused = MutableStateFlow(false)
        val completedCount = AtomicInteger(alreadyDone)
        val failedSet = ConcurrentHashMap.newKeySet<Int>()
        val cursor = AtomicInteger(0)
        val lastEmitMs = AtomicLong(0L)
        val workerCount = minOf(concurrency, pending.size)

        mutableTasks.update {
            it + (book.bookUrl to BookCacheTask(
                bookUrl = book.bookUrl,
                bookName = book.name,
                startIndex = startIndex,
                endIndex = endIndex,
                totalTarget = targets.size,
                completed = alreadyDone,
                failedIndices = emptySet(),
                status = BookCacheStatus.Running,
            ))
        }
        onForegroundNeeded?.invoke()

        val job = scope.launch(start = CoroutineStart.LAZY) {
            try {
                coroutineScope {
                    repeat(workerCount) {
                        launch(Dispatchers.IO) {
                            while (true) {
                                if (paused.value) paused.first { !it }
                                val idx = cursor.getAndIncrement()
                                if (idx >= pending.size) break
                                val chapter = pending[idx]
                                val ok = fetchChapterWithRetry(source, book, chapter, allChapters)
                                val done = if (ok) {
                                    completedCount.incrementAndGet()
                                } else {
                                    failedSet.add(chapter.index)
                                    completedCount.get()
                                }
                                val now = System.currentTimeMillis()
                                val prev = lastEmitMs.get()
                                if ((now - prev >= ProgressThrottleMs && lastEmitMs.compareAndSet(prev, now)) || idx == 0) {
                                    if (ok) chapterCache.notifyChanged()
                                    publishProgress(
                                        bookUrl = book.bookUrl,
                                        completed = done,
                                        failed = failedSet.toSet(),
                                        paused = paused.value,
                                    )
                                }
                            }
                        }
                    }
                }
                chapterCache.notifyChanged()
                val finalFailed = failedSet.toSet()
                val finalDone = completedCount.get()
                mutableTasks.update { map ->
                    val cur = map[book.bookUrl] ?: return@update map
                    map + (book.bookUrl to cur.copy(
                        completed = finalDone,
                        failedIndices = finalFailed,
                        status = if (finalDone == 0 && finalFailed.isNotEmpty()) {
                            BookCacheStatus.Failed
                        } else {
                            BookCacheStatus.Completed
                        },
                    ))
                }
            } catch (cancelled: CancellationException) {
                chapterCache.notifyChanged()
                throw cancelled
            } catch (e: Exception) {
                chapterCache.notifyChanged()
                mutableTasks.update { map ->
                    val cur = map[book.bookUrl] ?: return@update map
                    map + (book.bookUrl to cur.copy(
                        status = BookCacheStatus.Failed,
                        errorMessage = e.message,
                    ))
                }
            } finally {
                handles.entries.removeIf { it.key == book.bookUrl && it.value.job === coroutineContext[Job] }
            }
        }
        handles[book.bookUrl] = ActiveHandle(job, paused)
        job.start()
    }

    private suspend fun fetchChapterWithRetry(
        source: BookSource,
        book: Book,
        chapter: BookChapter,
        allChapters: List<BookChapter>,
    ): Boolean {
        if (chapterCache.has(book.bookUrl, chapter)) return true
        val nextUrl = allChapters.getOrNull(chapter.index + 1)?.url
        repeat(MaxAttempts) { attempt ->
            try {
                val text = WebBook.getChapterContent(source, book, chapter, nextUrl)
                if (text.isNotBlank()) {
                    chapterCache.write(book.bookUrl, chapter, text, notify = false)
                    return true
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Progressive backoff to absorb transient hiccups and rate-limit bursts.
            }
            if (attempt + 1 < MaxAttempts) {
                delay(RetryBackoffMs[attempt])
            }
        }
        return false
    }

    private fun publishProgress(
        bookUrl: String,
        completed: Int,
        failed: Set<Int>,
        paused: Boolean,
    ) {
        mutableTasks.update { map ->
            val cur = map[bookUrl] ?: return@update map
            if (!cur.isActive) return@update map
            map + (bookUrl to cur.copy(
                completed = completed,
                failedIndices = failed,
                status = if (paused) BookCacheStatus.Paused else BookCacheStatus.Running,
            ))
        }
    }

    companion object {
        const val DefaultConcurrency = 6
        const val MaxConcurrency = 8
        private const val MaxAttempts = 3
        private const val ProgressThrottleMs = 120L
        private val RetryBackoffMs = longArrayOf(400L, 1200L)
    }
}
