package io.github.marckuku.listentime.shared.listen

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.XmShadowLevel
import io.github.marckuku.listentime.core.designsystem.xmShadow
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.core.model.AnchorAlbum
import io.github.marckuku.listentime.core.model.AnchorProfile
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedBottomInset
import io.github.marckuku.listentime.shared.LocalSharedTopChromeInsets
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.album_tab_episodes
import io.github.marckuku.listentime.shared.generated.resources.anchor_album_count
import io.github.marckuku.listentime.shared.generated.resources.anchor_follow
import io.github.marckuku.listentime.shared.generated.resources.anchor_follower_count
import io.github.marckuku.listentime.shared.generated.resources.anchor_following
import io.github.marckuku.listentime.shared.generated.resources.anchor_no_albums
import io.github.marckuku.listentime.shared.generated.resources.anchor_no_matches
import io.github.marckuku.listentime.shared.generated.resources.anchor_no_tracks
import io.github.marckuku.listentime.shared.generated.resources.anchor_search_hint
import io.github.marckuku.listentime.shared.generated.resources.anchor_sound_count
import io.github.marckuku.listentime.shared.generated.resources.anchor_track_limit
import io.github.marckuku.listentime.shared.generated.resources.anchor_verified
import io.github.marckuku.listentime.shared.generated.resources.search_kind_album
import io.github.marckuku.listentime.shared.ui.SharedDetailArtworkBackdrop
import io.github.marckuku.listentime.shared.ui.SharedDialogHeader
import io.github.marckuku.listentime.shared.ui.SharedFieldSize
import io.github.marckuku.listentime.shared.ui.SharedFloatingDialog
import io.github.marckuku.listentime.shared.ui.SharedListSkeleton
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedScrollingTabs
import io.github.marckuku.listentime.shared.ui.SharedSearchFieldRow
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private enum class SharedAnchorTab { Albums, Tracks }

private const val MaxAnchorKeywordLength = 200

@Composable
fun SharedAnchorDetailScreen(
    uid: String,
    graph: AppGraph,
    currentTrackId: String?,
    onBack: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onPlayTrack: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = LocalWindowSpec.current
    val bottomInset = LocalSharedBottomInset.current
    val scope = rememberCoroutineScope()

    var profile by remember(uid) { mutableStateOf<AnchorProfile?>(null) }
    var profileLoading by remember(uid) { mutableStateOf(true) }
    var profileErrorCode by remember(uid) { mutableStateOf<String?>(null) }

    var followSignedIn by remember(uid) { mutableStateOf(false) }
    var following by remember(uid) { mutableStateOf<Boolean?>(null) }
    var followBusy by remember(uid) { mutableStateOf(false) }

    // Albums listing & pagination state (1:1 with Android AnchorViewModel.albums)
    var albums by remember(uid) { mutableStateOf<List<AnchorAlbum>>(emptyList()) }
    var albumsPage by remember(uid) { mutableIntStateOf(0) }
    var albumsHasMore by remember(uid) { mutableStateOf(false) }
    var albumsTotal by remember(uid) { mutableStateOf<Int?>(null) }
    var albumsLoaded by remember(uid) { mutableStateOf(false) }
    var albumsLoading by remember(uid) { mutableStateOf(false) }
    var albumsErrorCode by remember(uid) { mutableStateOf<String?>(null) }
    var albumQuery by rememberSaveable(uid) { mutableStateOf("") }
    var submittedAlbumQuery by rememberSaveable(uid) { mutableStateOf<String?>(null) }
    var albumsJob by remember(uid) { mutableStateOf<Job?>(null) }

    // Tracks listing & pagination state (1:1 with Android AnchorViewModel.tracks)
    var tracks by remember(uid) { mutableStateOf<List<Track>>(emptyList()) }
    var tracksPage by remember(uid) { mutableIntStateOf(0) }
    var tracksHasMore by remember(uid) { mutableStateOf(false) }
    var tracksTotal by remember(uid) { mutableStateOf<Int?>(null) }
    var tracksReportedTotal by remember(uid) { mutableStateOf<Long?>(null) }
    var tracksLoaded by remember(uid) { mutableStateOf(false) }
    var tracksLoading by remember(uid) { mutableStateOf(false) }
    var tracksErrorCode by remember(uid) { mutableStateOf<String?>(null) }
    var tracksJob by remember(uid) { mutableStateOf<Job?>(null) }

    var tab by rememberSaveable(uid) { mutableStateOf(SharedAnchorTab.Albums) }
    var showFullIntro by rememberSaveable(uid) { mutableStateOf(false) }

    // Hoisted per-tab scroll states so switching tabs preserves scroll position.
    val anchorAlbumsState = rememberLazyListState()
    val anchorTracksState = rememberLazyListState()

    fun loadAlbumsPage(page: Int, keyword: String?, append: Boolean) {
        if (append && (albumsLoading || !albumsHasMore)) return
        albumsJob?.cancel()
        albumsLoading = true
        albumsErrorCode = null
        albumsJob = scope.launch {
            try {
                val creds = graph.accounts.primaryCredentials()
                val res = if (keyword.isNullOrBlank()) {
                    graph.anchor.albums(uid, creds, page = page)
                } else {
                    graph.anchor.searchAlbums(uid, keyword, page = page)
                }
                albums = if (append && page > 1) {
                    val known = albums.mapTo(HashSet()) { it.album.id }
                    albums + res.items.filter { known.add(it.album.id) }
                } else {
                    res.items
                }
                albumsPage = res.page
                albumsHasMore = res.hasMore
                if (keyword.isNullOrBlank()) {
                    albumsTotal = res.total ?: albumsTotal
                }
                albumsLoaded = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: XmlyException) {
                albumsErrorCode = e.code
            } catch (_: Throwable) {
                albumsErrorCode = "network"
            } finally {
                albumsLoading = false
            }
        }
    }

    fun loadTracksPage(page: Int, append: Boolean) {
        if (append && (tracksLoading || !tracksHasMore)) return
        tracksJob?.cancel()
        tracksLoading = true
        tracksErrorCode = null
        tracksJob = scope.launch {
            try {
                val res = graph.anchor.tracks(uid, page = page)
                tracks = if (append && page > 1) {
                    val known = tracks.mapTo(HashSet()) { it.id }
                    tracks + res.items.filter { known.add(it.id) }
                } else {
                    res.items
                }
                tracksPage = res.page
                tracksHasMore = res.hasMore
                tracksTotal = res.total
                tracksReportedTotal = res.reportedTotal
                tracksLoaded = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: XmlyException) {
                tracksErrorCode = e.code
            } catch (_: Throwable) {
                tracksErrorCode = "network"
            } finally {
                tracksLoading = false
            }
        }
    }

    fun submitAlbumSearch(raw: String) {
        val next = raw.trim().take(MaxAnchorKeywordLength).takeIf { it.isNotEmpty() }
        if (next == submittedAlbumQuery && albumsLoaded) return
        submittedAlbumQuery = next
        albums = emptyList()
        albumsPage = 0
        albumsHasMore = false
        albumsLoaded = false
        loadAlbumsPage(page = 1, keyword = next, append = false)
    }

    fun loadProfile() {
        scope.launch {
            profileLoading = true
            profileErrorCode = null
            try {
                val creds = graph.accounts.primaryCredentials()
                val loaded = graph.anchor.profile(uid, creds)
                profile = loaded
                if (creds != null && loaded.uid != creds.uid) {
                    followSignedIn = true
                    launch {
                        following = runCatching { graph.library.isFollowing(creds, loaded.uid) }.getOrNull()
                    }
                } else {
                    followSignedIn = false
                    following = null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: XmlyException) {
                profileErrorCode = e.code
            } catch (_: Throwable) {
                profileErrorCode = "network"
            } finally {
                profileLoading = false
            }
        }
    }

    fun toggleFollow() {
        val current = following ?: return
        if (followBusy) return
        scope.launch {
            val creds = graph.accounts.primaryCredentials() ?: return@launch
            followBusy = true
            runCatching {
                graph.library.setFollowing(creds, uid, !current)
                following = !current
            }
            followBusy = false
        }
    }

    LaunchedEffect(uid) {
        loadProfile()
    }

    LaunchedEffect(uid, tab) {
        when (tab) {
            SharedAnchorTab.Albums -> if (!albumsLoaded && !albumsLoading && albumsErrorCode == null) {
                loadAlbumsPage(page = 1, keyword = submittedAlbumQuery, append = false)
            }
            SharedAnchorTab.Tracks -> if (!tracksLoaded && !tracksLoading && tracksErrorCode == null) {
                loadTracksPage(page = 1, append = false)
            }
        }
    }

    val shouldLoadMoreAlbums by remember(albumsHasMore, albumsLoading, albumsPage, tab) {
        derivedStateOf {
            if (tab != SharedAnchorTab.Albums || !albumsHasMore || albumsLoading || albumsPage <= 0) {
                return@derivedStateOf false
            }
            val totalItems = anchorAlbumsState.layoutInfo.totalItemsCount
            val last = anchorAlbumsState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            totalItems > 0 && last >= totalItems - 3
        }
    }
    LaunchedEffect(shouldLoadMoreAlbums) {
        if (shouldLoadMoreAlbums) {
            loadAlbumsPage(page = albumsPage + 1, keyword = submittedAlbumQuery, append = true)
        }
    }

    val shouldLoadMoreTracks by remember(tracksHasMore, tracksLoading, tracksPage, tab) {
        derivedStateOf {
            if (tab != SharedAnchorTab.Tracks || !tracksHasMore || tracksLoading || tracksPage <= 0) {
                return@derivedStateOf false
            }
            val totalItems = anchorTracksState.layoutInfo.totalItemsCount
            val last = anchorTracksState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            totalItems > 0 && last >= totalItems - 6
        }
    }
    LaunchedEffect(shouldLoadMoreTracks) {
        if (shouldLoadMoreTracks) {
            loadTracksPage(page = tracksPage + 1, append = true)
        }
    }

    val topChrome = LocalSharedTopChromeInsets.current
    Box(modifier = modifier.fillMaxSize()) {
        SharedDetailArtworkBackdrop(
            artworkUrl = profile?.backgroundUrl ?: profile?.avatarUrl,
            fadeStartEdge = spec.useSideNav,
            modifier = Modifier.fillMaxWidth().height(220.dp),
        )
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 6.dp + topChrome.topInset, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SharedTopGlassIconButton(
                    icon = SharedIcons.Outlined.ArrowBack,
                    contentDescription = stringResource(Res.string.action_back),
                    onClick = onBack,
                )
                Text(
                    text = profile?.nickname.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            when {
                profileLoading && profile == null -> SharedListSkeleton(
                    modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 12.dp),
                    rows = 6,
                )
                profileErrorCode != null && profile == null -> Box(Modifier.padding(spec.pagePadding)) {
                    SharedRetryCard(
                        message = stringResource(listenErrorRes(profileErrorCode)),
                        onRetry = ::loadProfile,
                    )
                }
                else -> {
                    val loaded = profile ?: return@Column
                    val albumCount = loaded.albums ?: albumsTotal
                    val trackCount = loaded.tracks ?: tracksTotal
                    val albumTabLabel = if (albumCount != null && albumCount > 0) {
                        "${stringResource(Res.string.search_kind_album)} ${formatSharedCount(albumCount.toLong())}"
                    } else {
                        stringResource(Res.string.search_kind_album)
                    }
                    val trackTabLabel = if (trackCount != null && trackCount > 0) {
                        "${stringResource(Res.string.album_tab_episodes)} ${formatSharedCount(trackCount.toLong())}"
                    } else {
                        stringResource(Res.string.album_tab_episodes)
                    }

                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = spec.pagePadding),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                SharedArtworkImage(
                                    url = loaded.avatarUrl,
                                    shape = CircleShape,
                                    fallbackIcon = SharedIcons.Filled.Person,
                                    modifier = Modifier
                                        .size(70.dp)
                                        .xmShadow(XmShadowLevel.Subtle, CircleShape)
                                        .border(
                                            2.dp,
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                            CircleShape,
                                        ),
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Text(
                                            text = loaded.nickname,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (loaded.verified) {
                                            Icon(
                                                imageVector = SharedIcons.Filled.Verified,
                                                contentDescription = stringResource(Res.string.anchor_verified),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    val details = listOf(loaded.verification, loaded.location)
                                        .filter(String::isNotBlank)
                                        .joinToString(" · ")
                                    if (details.isNotEmpty()) {
                                        Text(
                                            text = details,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    val counts = listOfNotNull(
                                        loaded.fans?.let {
                                            pluralStringResource(
                                                Res.plurals.anchor_follower_count,
                                                it,
                                                formatSharedCount(it.toLong()),
                                            )
                                        },
                                        loaded.albums?.takeIf { it > 0 }?.let {
                                            pluralStringResource(
                                                Res.plurals.anchor_album_count,
                                                it,
                                                formatSharedCount(it.toLong()),
                                            )
                                        },
                                        loaded.tracks?.takeIf { it > 0 }?.let {
                                            pluralStringResource(
                                                Res.plurals.anchor_sound_count,
                                                it,
                                                formatSharedCount(it.toLong()),
                                            )
                                        },
                                    ).joinToString(" · ")
                                    if (counts.isNotEmpty()) {
                                        Text(
                                            text = counts,
                                            style = MaterialTheme.typography.bodySmall.sharedTabular(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (followSignedIn && following != null) {
                                    SharedSettingsPillButton(
                                        label = stringResource(
                                            if (following == true) Res.string.anchor_following else Res.string.anchor_follow,
                                        ),
                                        primary = following != true,
                                        enabled = !followBusy,
                                        onClick = ::toggleFollow,
                                    )
                                }
                            }

                            if (loaded.intro.isNotBlank()) {
                                var introOverflow by remember(loaded.intro) { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (introOverflow) {
                                                Modifier.sharedQuietClickable(role = Role.Button) {
                                                    showFullIntro = true
                                                }
                                            } else {
                                                Modifier
                                            },
                                        ),
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = loaded.intro,
                                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        onTextLayout = { if (!introOverflow && it.hasVisualOverflow) introOverflow = true },
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (introOverflow) {
                                        Icon(
                                            imageVector = SharedIcons.Outlined.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp).padding(bottom = 1.dp),
                                        )
                                    }
                                }
                            }
                        }

                        SharedScrollingTabs(
                            labels = listOf(albumTabLabel, trackTabLabel),
                            selected = if (tab == SharedAnchorTab.Albums) 0 else 1,
                            onSelect = { tab = if (it == 0) SharedAnchorTab.Albums else SharedAnchorTab.Tracks },
                        )

                        when (tab) {
                            SharedAnchorTab.Albums -> {
                                SharedSearchFieldRow(
                                    query = albumQuery,
                                    onQueryChange = { albumQuery = it.take(MaxAnchorKeywordLength) },
                                    placeholder = stringResource(Res.string.anchor_search_hint),
                                    onSubmit = { submitAlbumSearch(albumQuery) },
                                    onClear = {
                                        albumQuery = ""
                                        submitAlbumSearch("")
                                    },
                                    size = SharedFieldSize.Compact,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                when {
                                    !albumsLoaded && albumsErrorCode != null -> SharedRetryCard(
                                        message = stringResource(listenErrorRes(albumsErrorCode)),
                                        onRetry = { loadAlbumsPage(page = 1, keyword = submittedAlbumQuery, append = false) },
                                    )
                                    !albumsLoaded && albumsLoading -> SharedListSkeleton(rows = 5)
                                    albums.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = stringResource(
                                                if (submittedAlbumQuery == null) Res.string.anchor_no_albums
                                                else Res.string.anchor_no_matches,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                    else -> {
                                        val cols = if (spec.widthDp >= 1100.dp) 5 else if (spec.isDualPane) 4 else 3
                                        LazyColumn(
                                            state = anchorAlbumsState,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                                .xmVerticalScrollbar(anchorAlbumsState, bottomPadding = bottomInset),
                                            contentPadding = PaddingValues(end = 10.dp, bottom = bottomInset),
                                            verticalArrangement = Arrangement.spacedBy(14.dp),
                                        ) {
                                            items(albums.chunked(cols)) { row ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                ) {
                                                    for (item in row) {
                                                        SharedAlbumCard(
                                                            album = item.album,
                                                            onClick = { onOpenAlbum(item.album.id) },
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                    }
                                                    repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                                                }
                                            }
                                            if (albumsErrorCode != null) {
                                                item(key = "albums-error") {
                                                    SharedRetryCard(
                                                        message = stringResource(listenErrorRes(albumsErrorCode)),
                                                        onRetry = {
                                                            loadAlbumsPage(
                                                                page = (albumsPage + 1).coerceAtLeast(1),
                                                                keyword = submittedAlbumQuery,
                                                                append = albums.isNotEmpty(),
                                                            )
                                                        },
                                                    )
                                                }
                                            } else if (albumsHasMore || albumsLoading) {
                                                item(key = "albums-footer") {
                                                    SharedPagingFooter(
                                                        loading = albumsLoading,
                                                        onLoadMore = {
                                                            loadAlbumsPage(
                                                                page = albumsPage + 1,
                                                                keyword = submittedAlbumQuery,
                                                                append = true,
                                                            )
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            SharedAnchorTab.Tracks -> when {
                                !tracksLoaded && tracksErrorCode != null -> SharedRetryCard(
                                    message = stringResource(listenErrorRes(tracksErrorCode)),
                                    onRetry = { loadTracksPage(page = 1, append = false) },
                                )
                                !tracksLoaded && tracksLoading -> SharedListSkeleton(rows = 6)
                                tracks.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = stringResource(Res.string.anchor_no_tracks),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                else -> {
                                    LazyColumn(
                                        state = anchorTracksState,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .xmVerticalScrollbar(anchorTracksState, bottomPadding = bottomInset),
                                        contentPadding = PaddingValues(end = 10.dp, bottom = bottomInset),
                                    ) {
                                        val limit = tracksTotal
                                        if (limit != null && (tracksReportedTotal ?: 0L) > limit.toLong()) {
                                            item(key = "tracks-limit") {
                                                Text(
                                                    text = stringResource(Res.string.anchor_track_limit, limit),
                                                    style = MaterialTheme.typography.bodySmall.sharedTabular(),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(bottom = 8.dp),
                                                )
                                            }
                                        }
                                        itemsIndexed(tracks, key = { _, t -> t.id }) { idx, track ->
                                            SharedEpisodeRow(
                                                track = track,
                                                indexLabel = (idx + 1).toString(),
                                                isCurrent = track.id == currentTrackId,
                                                onClick = { onPlayTrack(track) },
                                            )
                                            if (idx < tracks.lastIndex) {
                                                SharedMediaHairlineDivider(startIndent = 44.dp)
                                            }
                                        }
                                        if (tracksErrorCode != null) {
                                            item(key = "tracks-error") {
                                                SharedRetryCard(
                                                    message = stringResource(listenErrorRes(tracksErrorCode)),
                                                    onRetry = {
                                                        loadTracksPage(
                                                            page = (tracksPage + 1).coerceAtLeast(1),
                                                            append = tracks.isNotEmpty(),
                                                        )
                                                    },
                                                )
                                            }
                                        } else if (tracksHasMore || tracksLoading) {
                                            item(key = "tracks-footer") {
                                                SharedPagingFooter(
                                                    loading = tracksLoading,
                                                    onLoadMore = { loadTracksPage(page = tracksPage + 1, append = true) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showFullIntro && loaded.intro.isNotBlank()) {
                        SharedFloatingDialog(
                            onDismissRequest = { showFullIntro = false },
                            maxWidth = 520.dp,
                        ) {
                            SharedDialogHeader(
                                title = loaded.nickname,
                                onDismiss = { showFullIntro = false },
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
                            ) {
                                Text(
                                    text = loaded.intro,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
