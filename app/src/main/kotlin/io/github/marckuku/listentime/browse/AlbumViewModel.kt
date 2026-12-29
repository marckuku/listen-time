package io.github.marckuku.listentime.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.marckuku.listentime.core.account.AccountRepository
import io.github.marckuku.listentime.core.media.ListenHistoryStore
import io.github.marckuku.listentime.core.media.ListenRecord
import io.github.marckuku.listentime.core.model.AlbumDetail
import io.github.marckuku.listentime.core.model.AlbumReply
import io.github.marckuku.listentime.core.model.AlbumReview
import io.github.marckuku.listentime.core.model.AlbumScore
import io.github.marckuku.listentime.core.model.AlbumSimilar
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.core.protocol.XmlyAlbum
import io.github.marckuku.listentime.core.download.DownloadTask
import io.github.marckuku.listentime.download.DownloadActions
import io.github.marckuku.listentime.library.LibraryActions
import io.github.marckuku.listentime.library.LibraryToggle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SubscriptionNotice { Subscribed, Unsubscribed, Failed }

/** Everything one album page shows. Each part loads and fails on its own. */
data class AlbumState(
    val detail: AlbumDetail? = null,
    val headerLoading: Boolean = true,
    val headerErrorCode: String? = null,
    val introduction: String? = null,
    val introductionLoading: Boolean = false,
    val introductionErrorCode: String? = null,
    val similar: AlbumSimilar? = null,
    val similarLoading: Boolean = false,
    val similarErrorCode: String? = null,
    /** True for episode-number order, oldest first. */
    val ascending: Boolean = true,
    /** The episodes loaded so far, in the order on screen. Each page is added when the list asks for it. */
    val episodes: List<Track> = emptyList(),
    val episodePage: Int = 0,
    val episodesHasMore: Boolean = false,
    val episodesLoading: Boolean = false,
    val episodesErrorCode: String? = null,
    /** Episodes are being picked for download; [selected] holds their ids. */
    val selecting: Boolean = false,
    val selected: Set<String> = emptySet(),
    val searchOpen: Boolean = false,
    val query: String = "",
    val hits: List<Track> = emptyList(),
    val hitPage: Int = 0,
    val hitsHasMore: Boolean = false,
    val hitsLoading: Boolean = false,
    val hitsErrorCode: String? = null,
    val newestReviews: Boolean = false,
    val score: AlbumScore? = null,
    val reviews: List<AlbumReview> = emptyList(),
    val reviewTotal: Int? = null,
    val reviewPage: Int = 0,
    val reviewsHasMore: Boolean = false,
    val reviewsLoading: Boolean = false,
    val reviewsErrorCode: String? = null,
    /** The review whose replies sheet is open, if any. */
    val replyTo: AlbumReview? = null,
    /** True for oldest-first chronological conversation order; false for server default newest-first order. */
    val oldestReplies: Boolean = true,
    val replies: List<AlbumReply> = emptyList(),
    val replyTotal: Int? = null,
    val replyPage: Int = 0,
    val replyNextServerPage: Int? = null,
    val repliesHasMore: Boolean = false,
    val repliesLoading: Boolean = false,
    val repliesErrorCode: String? = null,
    val subscription: LibraryToggle = LibraryToggle(),
    val subscriptionNotice: SubscriptionNotice? = null,
    val savedRecord: ListenRecord? = null,
)

/**
 * One album's page. The header loads first, with the introduction, similar albums and the first page of episodes. Reviews
 * load when their tab opens; search results and replies page on demand.
 */
class AlbumViewModel(
    private val albumId: String,
    private val album: XmlyAlbum,
    private val accounts: AccountRepository,
    private val library: LibraryActions,
    val downloads: DownloadActions,
    private val listens: ListenHistoryStore? = null,
) : ViewModel() {
    private val mutable = MutableStateFlow(AlbumState())
    val state: StateFlow<AlbumState> = mutable.asStateFlow()

    /** Every download on the device, for the episode rows' download state. */
    val downloadTasks: StateFlow<List<DownloadTask>> get() = downloads.tasks
    private var started = false
    private var headerJob: Job? = null
    private var introductionJob: Job? = null
    private var similarJob: Job? = null
    private var episodesJob: Job? = null
    private var hitsJob: Job? = null
    private var reviewsJob: Job? = null
    private var repliesJob: Job? = null

    /** Opens the album once; the screen may call it again when it comes back. */
    fun start() {
        if (started) return
        started = true
        loadHeader()
        loadSubscription()
        if (listens != null) {
            viewModelScope.launch {
                listens.albumRecord(albumId).collect { record ->
                    mutable.update { it.copy(savedRecord = record) }
                }
            }
        }
    }

    fun retryHeader() = loadHeader()

    /** 订阅 shows only for a signed-in account; after a failed read, a tap on the switch reads it again. */
    private fun loadSubscription() {
        viewModelScope.launch {
            if (accounts.primaryCredentials() == null) return@launch
            mutable.update { it.copy(subscription = LibraryToggle(signedIn = true)) }
            try {
                val subscribed = library.isSubscribed(albumId)
                mutable.update { it.copy(subscription = it.subscription.copy(on = subscribed)) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutable.update { it.copy(subscription = it.subscription.copy(failed = true)) }
            }
        }
    }

    /** Starts picking episodes to download, with [trackId] already picked when given (a long press on its row). */
    fun startSelecting(trackId: String? = null) {
        if (mutable.value.searchOpen) closeSearch()
        mutable.update { it.copy(selecting = true, selected = setOfNotNull(trackId)) }
    }

    fun stopSelecting() = mutable.update { it.copy(selecting = false, selected = emptySet()) }

    fun toggleSelected(trackId: String) = mutable.update {
        it.copy(selected = if (trackId in it.selected) it.selected - trackId else it.selected + trackId)
    }

    fun setSelected(ids: Set<String>) = mutable.update { it.copy(selected = ids) }

    fun pauseDownload(trackId: String) {
        viewModelScope.launch { downloads.pause(trackId) }
    }

    fun resumeDownload(trackId: String) {
        viewModelScope.launch { downloads.resume(trackId) }
    }

    fun toggleSubscription() {
        val current = mutable.value.subscription
        if (current.busy) return
        val subscribed = current.on
        if (subscribed == null) {
            if (current.failed) loadSubscription()
            return
        }
        val target = !subscribed
        mutable.update { it.copy(subscription = it.subscription.copy(busy = true, failed = false), subscriptionNotice = null) }
        viewModelScope.launch {
            try {
                library.setSubscribed(albumId, target)
                mutable.update {
                    it.copy(
                        subscription = it.subscription.copy(on = target, busy = false),
                        subscriptionNotice = if (target) SubscriptionNotice.Subscribed else SubscriptionNotice.Unsubscribed,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutable.update {
                    it.copy(subscription = it.subscription.copy(busy = false, failed = true), subscriptionNotice = SubscriptionNotice.Failed)
                }
            }
        }
    }

    fun clearSubscriptionNotice() = mutable.update { it.copy(subscriptionNotice = null) }

    private fun loadHeader() {
        headerJob?.cancel()
        mutable.update { it.copy(headerLoading = true, headerErrorCode = null) }
        headerJob = viewModelScope.launch {
            try {
                val detail = withContext(Dispatchers.Default) { album.detail(albumId) }
                mutable.update { it.copy(detail = detail, headerLoading = false) }
                loadIntroduction()
                loadSimilar()
                loadEpisodes(1)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.update { it.copy(headerLoading = false, headerErrorCode = codeOf(failure)) }
            }
        }
    }

    fun retryIntroduction() = loadIntroduction()

    private fun loadIntroduction() {
        introductionJob?.cancel()
        mutable.update { it.copy(introductionLoading = true, introductionErrorCode = null) }
        introductionJob = viewModelScope.launch {
            try {
                val html = withContext(Dispatchers.Default) { album.introduction(albumId, accounts.primaryCredentials()) }
                mutable.update { it.copy(introduction = html, introductionLoading = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.update { it.copy(introductionLoading = false, introductionErrorCode = codeOf(failure)) }
            }
        }
    }

    fun retrySimilar() = loadSimilar()

    private fun loadSimilar() {
        similarJob?.cancel()
        mutable.update { it.copy(similarLoading = true, similarErrorCode = null) }
        similarJob = viewModelScope.launch {
            try {
                val similar = withContext(Dispatchers.Default) { album.similar(albumId) }
                mutable.update { it.copy(similar = similar, similarLoading = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.update { it.copy(similarLoading = false, similarErrorCode = codeOf(failure)) }
            }
        }
    }

    /** Episodes are shown oldest first or newest first. Either way the whole album is listed again from its first page. */
    fun selectOrder(ascending: Boolean) {
        if (mutable.value.ascending == ascending) return
        mutable.update { it.copy(ascending = ascending, episodes = emptyList(), episodePage = 0, episodesHasMore = false) }
        loadEpisodes(1)
    }

    fun loadMoreEpisodes() {
        val state = mutable.value
        if (state.episodePage > 0 && state.episodesHasMore && !state.episodesLoading && state.episodesErrorCode == null) {
            loadEpisodes(state.episodePage + 1)
        }
    }

    fun retryEpisodes() {
        val state = mutable.value
        if (state.episodesLoading) return
        // A list whose album changed while it was read starts again, so its positions agree with the new total.
        loadEpisodes(if (state.episodesErrorCode == "catalogue_changed") 1 else state.episodePage + 1)
    }

    /** Reads one page in the order the state asks for. Page 1 starts the list; later pages are added to its end. */
    private fun loadEpisodes(page: Int) {
        val state = mutable.value
        val detail = state.detail ?: return
        val ascending = state.ascending
        episodesJob?.cancel()
        mutable.update { it.copy(episodesLoading = true, episodesErrorCode = null) }
        episodesJob = viewModelScope.launch {
            try {
                val read = withContext(Dispatchers.Default) {
                    album.episodePage(albumId, page, ascending, detail.recordDescending, accounts.primaryCredentials())
                }
                // The first page sets the total, as the original app does, so an album that gained an episode since its
                // details were read still lists. A later page whose total has moved means the album changed under us.
                if (page > 1 && read.total != detail.album.trackCount) throw XmlyException("catalogue_changed")
                val tracks = read.items.sortedWith(
                    if (ascending) compareBy { it.officialPosition } else compareByDescending { it.officialPosition },
                )
                mutable.update { now ->
                    now.copy(
                        detail = now.detail?.let {
                            if (page == 1 && it.album.trackCount != read.total) it.copy(album = it.album.copy(trackCount = read.total)) else it
                        },
                        episodes = (if (page == 1) emptyList() else now.episodes) + tracks,
                        episodePage = page,
                        episodesHasMore = page * read.pageSize < read.total,
                        episodesLoading = false,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.update { it.copy(episodesLoading = false, episodesErrorCode = codeOf(failure)) }
            }
        }
    }

    fun openSearch() = mutable.update { it.copy(searchOpen = true) }

    fun closeSearch() {
        hitsJob?.cancel()
        mutable.update {
            it.copy(
                searchOpen = false, query = "", hits = emptyList(), hitPage = 0, hitsHasMore = false,
                hitsLoading = false, hitsErrorCode = null,
            )
        }
    }

    fun setQuery(query: String) = mutable.update { it.copy(query = query) }

    /** Searches the album for the query now in the field. A blank query only clears the results. */
    fun submitSearch() {
        hitsJob?.cancel()
        mutable.update { it.copy(hits = emptyList(), hitPage = 0, hitsHasMore = false, hitsLoading = false, hitsErrorCode = null) }
        if (mutable.value.query.isNotBlank()) loadHits(1)
    }

    fun loadMoreHits() {
        val state = mutable.value
        if (state.hitPage > 0 && state.hitsHasMore && !state.hitsLoading && state.hitsErrorCode == null) loadHits(state.hitPage + 1)
    }

    fun retryHits() {
        val state = mutable.value
        if (!state.hitsLoading) loadHits(state.hitPage + 1)
    }

    private fun loadHits(page: Int) {
        val query = mutable.value.query.trim()
        hitsJob?.cancel()
        mutable.update { it.copy(hitsLoading = true, hitsErrorCode = null) }
        hitsJob = viewModelScope.launch {
            try {
                val read = withContext(Dispatchers.Default) { album.searchEpisodes(albumId, query, page) }
                mutable.update { now ->
                    val known = if (page == 1) HashSet() else now.hits.mapTo(HashSet()) { it.id }
                    now.copy(
                        hits = (if (page == 1) emptyList() else now.hits) + read.items.filter { known.add(it.id) },
                        hitPage = page,
                        hitsHasMore = page * read.pageSize < read.total,
                        hitsLoading = false,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.update { it.copy(hitsLoading = false, hitsErrorCode = codeOf(failure)) }
            }
        }
    }

    /** Loads the reviews the first time their tab is shown; later calls do nothing. */
    fun ensureReviews() {
        val state = mutable.value
        if (state.reviewPage == 0 && !state.reviewsLoading) loadReviews(1)
    }

    fun setNewestReviews(newest: Boolean) {
        if (mutable.value.newestReviews == newest) return
        mutable.update {
            it.copy(newestReviews = newest, reviews = emptyList(), reviewTotal = null, reviewPage = 0, reviewsHasMore = false, reviewsErrorCode = null)
        }
        loadReviews(1)
    }

    fun refreshReviews() {
        if (!mutable.value.reviewsLoading) loadReviews(1)
    }

    fun loadMoreReviews() {
        val state = mutable.value
        if (state.reviewPage > 0 && state.reviewsHasMore && !state.reviewsLoading && state.reviewsErrorCode == null) loadReviews(state.reviewPage + 1)
    }

    fun retryReviews() {
        val state = mutable.value
        if (!state.reviewsLoading) loadReviews(state.reviewPage + 1)
    }

    private fun loadReviews(page: Int) {
        val newest = mutable.value.newestReviews
        reviewsJob?.cancel()
        mutable.update { it.copy(reviewsLoading = true, reviewsErrorCode = null) }
        reviewsJob = viewModelScope.launch {
            try {
                val read = withContext(Dispatchers.Default) { album.reviews(albumId, page, newest) }
                mutable.update { now ->
                    val known = if (page == 1) HashSet() else now.reviews.mapTo(HashSet()) { it.id }
                    now.copy(
                        score = if (page == 1) read.score else now.score,
                        reviews = (if (page == 1) emptyList() else now.reviews) + read.items.filter { known.add(it.id) },
                        reviewTotal = if (page == 1) read.total ?: now.reviewTotal else now.reviewTotal,
                        reviewPage = page,
                        reviewsHasMore = read.hasMore,
                        reviewsLoading = false,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.update { it.copy(reviewsLoading = false, reviewsErrorCode = codeOf(failure)) }
            }
        }
    }

    fun openReplies(review: AlbumReview) {
        repliesJob?.cancel()
        mutable.update {
            it.copy(
                replyTo = review,
                oldestReplies = true,
                replies = emptyList(),
                replyTotal = null,
                replyPage = 0,
                replyNextServerPage = null,
                repliesHasMore = false,
                repliesLoading = false,
                repliesErrorCode = null,
            )
        }
        loadReplies(reset = true)
    }

    fun closeReplies() {
        repliesJob?.cancel()
        mutable.update {
            it.copy(
                replyTo = null,
                replies = emptyList(),
                replyTotal = null,
                replyPage = 0,
                replyNextServerPage = null,
                repliesHasMore = false,
                repliesLoading = false,
                repliesErrorCode = null,
            )
        }
    }

    fun setOldestReplies(oldest: Boolean) {
        val state = mutable.value
        if (state.replyTo == null || state.oldestReplies == oldest) return
        repliesJob?.cancel()
        mutable.update {
            it.copy(
                oldestReplies = oldest,
                replies = emptyList(),
                replyPage = 0,
                replyNextServerPage = null,
                repliesHasMore = false,
                repliesLoading = false,
                repliesErrorCode = null,
            )
        }
        loadReplies(reset = true)
    }

    fun refreshReplies() {
        val state = mutable.value
        if (state.replyTo == null || state.repliesLoading) return
        loadReplies(reset = true)
    }

    fun loadMoreReplies() {
        val state = mutable.value
        if (state.replyPage > 0 && state.repliesHasMore && state.replyNextServerPage != null && !state.repliesLoading && state.repliesErrorCode == null) {
            loadReplies(reset = false)
        }
    }

    fun retryReplies() {
        val state = mutable.value
        if (state.repliesLoading) return
        loadReplies(reset = state.replyPage == 0 || state.replies.isEmpty())
    }

    private fun loadReplies(reset: Boolean) {
        val snapshot = mutable.value
        val root = snapshot.replyTo?.id ?: return
        val oldestFirst = snapshot.oldestReplies
        val targetServerPage = if (reset) 1 else snapshot.replyNextServerPage ?: return
        repliesJob?.cancel()
        mutable.update { it.copy(repliesLoading = true, repliesErrorCode = null) }
        repliesJob = viewModelScope.launch {
            try {
                val batch: List<AlbumReply>
                val nextServerPage: Int?
                val total: Int?
                if (oldestFirst && reset) {
                    val probe = withContext(Dispatchers.Default) { album.replies(albumId, root, 1) }
                    total = probe.total
                    val last = probe.maxPage
                    if (last <= 1) {
                        batch = probe.items.asReversed()
                        nextServerPage = null
                    } else {
                        val oldestPage = withContext(Dispatchers.Default) { album.replies(albumId, root, last) }
                        val combined = oldestPage.items.asReversed().toMutableList()
                        var cursor = last - 1
                        // Avoid leaving a tiny 1-5 item tail page as the entire first screen.
                        if (combined.size < 10 && cursor >= 1) {
                            val earlier = withContext(Dispatchers.Default) { album.replies(albumId, root, cursor) }
                            combined += earlier.items.asReversed()
                            cursor--
                        }
                        batch = combined
                        nextServerPage = cursor.takeIf { it >= 1 }
                    }
                } else {
                    val read = withContext(Dispatchers.Default) { album.replies(albumId, root, targetServerPage) }
                    total = if (reset) read.total else null
                    batch = if (oldestFirst) read.items.asReversed() else read.items
                    nextServerPage = if (oldestFirst) {
                        (targetServerPage - 1).takeIf { it >= 1 }
                    } else {
                        (targetServerPage + 1).takeIf { targetServerPage < read.maxPage }
                    }
                }
                mutable.update { now ->
                    if (now.replyTo?.id != root || now.oldestReplies != oldestFirst) return@update now
                    val known = if (reset) HashSet() else now.replies.mapTo(HashSet()) { it.id }
                    val pinnedPreview = if (reset) {
                        now.replyTo.preview?.takeIf { known.add(it.id) }?.let(::listOf).orEmpty()
                    } else {
                        emptyList()
                    }
                    now.copy(
                        replies = (if (reset) pinnedPreview else now.replies) + batch.filter { known.add(it.id) },
                        replyTotal = if (reset) total ?: now.replyTotal else now.replyTotal,
                        replyPage = if (reset) 1 else now.replyPage + 1,
                        replyNextServerPage = nextServerPage,
                        repliesHasMore = nextServerPage != null,
                        repliesLoading = false,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.update { it.copy(repliesLoading = false, repliesErrorCode = codeOf(failure)) }
            }
        }
    }

    companion object {
        fun factory(
            albumId: String,
            album: XmlyAlbum,
            accounts: AccountRepository,
            library: LibraryActions,
            downloads: DownloadActions,
            listens: ListenHistoryStore? = null,
        ): ViewModelProvider.Factory =
            viewModelFactory { initializer { AlbumViewModel(albumId, album, accounts, library, downloads, listens) } }
    }
}
