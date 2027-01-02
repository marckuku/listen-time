package io.github.marckuku.listentime.core.media

import io.github.marckuku.listentime.core.account.AccountRepository
import io.github.marckuku.listentime.core.model.AlbumDetail
import io.github.marckuku.listentime.core.model.Credentials
import io.github.marckuku.listentime.core.model.Page
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.core.protocol.XmlyAlbum
import io.github.marckuku.listentime.core.protocol.XmlyPlayback
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class QueueChoice(
    val queue: AlbumPlaybackQueue,
    val target: Track?,
    val keepLoaded: Boolean = false,
    val positionMs: Long? = null,
    /** Episodes a check for new ones found; null when the queue changed for another reason. */
    val added: Int? = null,
)

/**
 * Owns the album playback queue window, 200-episode forward/backward paging, episode navigation, and "check for new
 * episodes", keeping queue I/O and intent cancellation completely decoupled from ExoPlayer and UsageLedger.
 */
class AlbumQueueCoordinator(
    private val accounts: AccountRepository,
    private val resolver: XmlyPlayback,
    private val catalogue: XmlyAlbum,
    private val awaitLedger: suspend () -> Unit,
    private val scope: CoroutineScope,
    private val errorCodeOf: (Exception) -> String,
    private val canMutate: () -> Boolean,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main,
) {
    private val mutableState = MutableStateFlow(PlaybackQueueState())
    val state: StateFlow<PlaybackQueueState> = mutableState.asStateFlow()

    private var window: AlbumPlaybackQueue? = null
    private var queueWork: Job? = null
    private var queueIntent = 0L
    private var paging: Job? = null
    private var pagingIntent = 0L

    val isBusy: Boolean get() = queueWork != null
    val currentIntent: Long get() = queueIntent
    val hasWindow: Boolean get() = window != null

    fun neighbor(trackId: String, forward: Boolean): Track? = window?.neighbor(trackId, forward)

    fun hasNext(trackId: String): Boolean = window?.hasNext(trackId) == true

    fun hasLaterPage(): Boolean = window?.hasLaterPage == true

    fun restore(queue: AlbumPlaybackQueue, trackId: String) {
        window = queue
        mutableState.value = PlaybackQueueState(
            items = queue.items,
            currentTrackId = trackId,
            hasNext = queue.hasNext(trackId),
            reachedEnd = !queue.hasLaterPage,
            hasEarlier = queue.hasEarlierPage,
            totalEpisodes = queue.total,
            firstPage = queue.firstPage,
            lastPage = queue.lastPage,
        )
    }

    fun publishWindow(queue: AlbumPlaybackQueue, currentTrackId: String?, added: Int? = null) {
        window = queue
        mutableState.value = PlaybackQueueState(
            items = queue.items,
            currentTrackId = currentTrackId,
            hasNext = currentTrackId != null && queue.hasNext(currentTrackId),
            addedCount = added,
            reachedEnd = !queue.hasLaterPage,
            hasEarlier = queue.hasEarlierPage,
            totalEpisodes = queue.total,
            firstPage = queue.firstPage,
            lastPage = queue.lastPage,
        )
    }

    /**
     * Jumps the queue browsing window directly to any 1-based [page] (200-episode segment) without interrupting
     * playback. Adjacent scrolling continues seamlessly from that page, and selecting any row plays it immediately.
     */
    fun jumpToPage(
        page: Int,
        onApplied: (QueueChoice) -> Unit,
    ) {
        if (!canMutate() || queueWork != null) return
        val snapshot = window ?: return
        val totalPages = ((snapshot.total + PlaybackAlbumPageSize - 1) / PlaybackAlbumPageSize).coerceAtLeast(1)
        val clamped = page.coerceIn(1, totalPages)
        if (clamped in snapshot.firstPage..snapshot.lastPage) return
        pagingIntent++
        paging?.cancel()
        paging = null
        readQueue(onApplied = onApplied) { credentials ->
            val result = readAlbumPage(snapshot.detail, clamped, credentials)
            val jumped = AlbumPlaybackQueue.openPage(snapshot.detail, clamped, result)
            QueueChoice(jumped, null)
        }
    }

    /** Reloads the page containing [track] when the user jumped away to browse another segment of the album. */
    fun locateTrack(
        track: Track,
        onApplied: (QueueChoice) -> Unit,
    ) {
        if (!canMutate() || queueWork != null) return
        val snapshot = window ?: return
        if (snapshot.items.any { it.id == track.id }) return
        pagingIntent++
        paging?.cancel()
        paging = null
        readQueue(onApplied = onApplied) { credentials ->
            val choice = readChoice(
                detail = snapshot.detail,
                trackId = track.id,
                known = track,
                credentials = credentials,
                keepLoaded = true,
            )
            QueueChoice(choice.queue, null)
        }
    }

    /**
     * Adds the album page after ([forward]) or before the queue's window, as the queue sheet scrolls or prefetch nears
     * a 200-episode boundary. What is playing is left alone; a queue rebuilt in the meantime wins over the page.
     */
    fun loadMore(
        forward: Boolean,
        onApplied: (QueueChoice) -> Unit,
    ) {
        if (!canMutate() || queueWork != null || paging != null) return
        val snapshot = window ?: return
        if (if (forward) !snapshot.hasLaterPage else !snapshot.hasEarlierPage) return
        val page = if (forward) snapshot.lastPage + 1 else snapshot.firstPage - 1
        val intent = ++pagingIntent
        mutableState.value = mutableState.value.copy(pagingForward = forward, pagingErrorCode = null)
        paging = scope.launch(dispatcher) {
            try {
                awaitLedger()
                val credentials = accounts.primaryCredentials()
                val updated = snapshot.merge(page, readAlbumPage(snapshot.detail, page, credentials))
                currentCoroutineContext().ensureActive()
                if (intent != pagingIntent || window !== snapshot || queueWork != null) return@launch
                if (credentials?.cacheIdentity != accounts.primaryCredentials()?.cacheIdentity) {
                    throw XmlyException("account_mismatch")
                }
                onApplied(QueueChoice(updated, null))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (intent == pagingIntent && window === snapshot) {
                    mutableState.value = mutableState.value.copy(
                        pagingErrorCode = errorCodeOf(failure),
                        pagingErrorForward = forward,
                    )
                }
            } finally {
                if (intent == pagingIntent) {
                    paging = null
                    if (mutableState.value.pagingForward != null) {
                        mutableState.value = mutableState.value.copy(pagingForward = null)
                    }
                }
            }
        }
    }

    fun selectInWindow(trackId: String): QueueChoice? {
        val snapshot = window ?: return null
        val target = snapshot.items.firstOrNull { it.id == trackId } ?: return null
        cancelWork()
        return QueueChoice(snapshot, target)
    }

    fun move(
        current: Track,
        forward: Boolean,
        fromAutoAdvance: Boolean,
        onBeforeMove: () -> Unit,
        onApplied: (QueueChoice) -> Unit,
        onAutoAdvanceError: (String) -> Unit,
        onNoAction: () -> Unit,
    ) {
        if (!canMutate()) {
            onNoAction()
            return
        }
        val snapshot = window
        if (snapshot == null) {
            onNoAction()
            return
        }
        if (queueWork != null && !fromAutoAdvance) return
        onBeforeMove()
        snapshot.neighbor(current.id, forward)?.let { next ->
            cancelWork()
            onApplied(QueueChoice(snapshot, next))
            return
        }
        if (!forward && current.officialPosition == 1) {
            cancelWork()
            onApplied(QueueChoice(snapshot, current, positionMs = 0))
            return
        }
        readQueue(
            onApplied = onApplied,
            onError = { code -> if (fromAutoAdvance) onAutoAdvanceError(code) },
        ) { credentials ->
            var updated = if (snapshot.items.any { it.id == current.id }) {
                snapshot.recheckEdge(forward)
            } else {
                // User jumped to browse another segment while [current] kept playing; re-anchor around [current].
                readChoice(
                    detail = snapshot.detail,
                    trackId = current.id,
                    known = current,
                    credentials = credentials,
                    keepLoaded = true,
                ).queue
            }
            var target = updated.neighbor(current.id, forward)
            if (target == null) {
                if (forward && updated.refreshTailFirst) {
                    val tail = updated.lastPage
                    updated = updated.merge(tail, readAlbumPage(updated.detail, tail, credentials))
                } else if (!forward && updated.items.isNotEmpty()) {
                    val head = AlbumPlaybackQueue.pageFor(updated.items.first())
                    updated = updated.refreshHead(readAlbumPage(updated.detail, head, credentials))
                }
                target = updated.neighbor(current.id, forward)
            }
            while (target == null && if (forward) updated.hasLaterPage else updated.hasEarlierPage) {
                val page = if (forward) updated.lastPage + 1 else updated.firstPage - 1
                updated = updated.merge(page, readAlbumPage(updated.detail, page, credentials))
                target = updated.neighbor(current.id, forward)
            }
            if (!forward && target == null) QueueChoice(updated, current, positionMs = 0) else QueueChoice(updated, target)
        }
    }

    fun checkNewEpisodes(onApplied: (QueueChoice) -> Unit) {
        if (!canMutate() || queueWork != null) return
        val snapshot = window ?: return
        readQueue(onApplied = onApplied) { credentials ->
            var updated = snapshot.recheckEdge(forward = true)
            if (updated.refreshTailFirst) {
                val tail = updated.lastPage
                updated = updated.merge(tail, readAlbumPage(updated.detail, tail, credentials))
            }
            while (updated.hasLaterPage) {
                val page = updated.lastPage + 1
                updated = updated.merge(page, readAlbumPage(updated.detail, page, credentials))
            }
            QueueChoice(updated, null, added = updated.items.size - snapshot.items.size)
        }
    }

    suspend fun readChoice(
        detail: AlbumDetail,
        trackId: String,
        known: Track?,
        credentials: Credentials?,
        keepLoaded: Boolean = false,
        positionMs: Long? = null,
    ): QueueChoice {
        val hint = if (known != null && (known.officialPosition != null || known.orderNo != null)) {
            known
        } else {
            resolver.trackMetadata(trackId, credentials)
        }
        val page = AlbumPlaybackQueue.pageFor(hint)
        val result = readAlbumPage(detail, page, credentials)
        val queue = AlbumPlaybackQueue.start(detail, hint, page, result)
        return QueueChoice(queue, queue.items.first { it.id == trackId }, keepLoaded = keepLoaded, positionMs = positionMs)
    }

    fun readQueue(
        onApplied: (QueueChoice) -> Unit,
        onError: (String) -> Unit = {},
        read: suspend (Credentials?) -> QueueChoice,
    ) {
        cancelWork()
        val intent = queueIntent
        mutableState.value = mutableState.value.copy(isLoading = true)
        queueWork = scope.launch(dispatcher) {
            try {
                awaitLedger()
                val credentials = accounts.primaryCredentials()
                val choice = read(credentials)
                val currentCredentials = accounts.primaryCredentials()
                currentCoroutineContext().ensureActive()
                if (intent != queueIntent) return@launch
                if (credentials?.cacheIdentity != currentCredentials?.cacheIdentity) {
                    throw XmlyException("account_mismatch")
                }
                queueWork = null
                onApplied(choice)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (intent == queueIntent) {
                    queueWork = null
                    val code = errorCodeOf(failure)
                    mutableState.value = mutableState.value.copy(isLoading = false, errorCode = code)
                    onError(code)
                }
            } finally {
                if (intent == queueIntent && queueWork != null) {
                    queueWork = null
                    mutableState.value = mutableState.value.copy(isLoading = false)
                }
            }
        }
    }

    fun cancelWork() {
        queueIntent++
        queueWork?.cancel()
        queueWork = null
        val state = mutableState.value
        if (state.isLoading || state.errorCode != null) {
            mutableState.value = state.copy(isLoading = false, errorCode = null)
        }
    }

    fun clear() {
        cancelWork()
        pagingIntent++
        paging?.cancel()
        paging = null
        window = null
        mutableState.value = PlaybackQueueState()
    }

    private suspend fun readAlbumPage(detail: AlbumDetail, page: Int, credentials: Credentials?): Page<Track> =
        catalogue.episodePage(
            detail.album.id,
            page,
            ascending = true,
            recordDescending = detail.recordDescending,
            credentials = credentials,
        )
}
