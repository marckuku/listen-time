package io.github.marckuku.listentime.shared.library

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.account.AccountsState
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.core.model.Album
import io.github.marckuku.listentime.core.model.AnchorProfile
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.core.protocol.CloudListen
import io.github.marckuku.listentime.core.protocol.SubscribedAlbum
import io.github.marckuku.listentime.core.protocol.UpdatedTrack
import io.github.marckuku.listentime.core.protocol.XmlyHistory
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedBottomInset
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.formatDockTime
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_play
import io.github.marckuku.listentime.shared.generated.resources.action_retry
import io.github.marckuku.listentime.shared.generated.resources.downloads_open_album
import io.github.marckuku.listentime.shared.generated.resources.history_finished
import io.github.marckuku.listentime.shared.generated.resources.library_action_failed
import io.github.marckuku.listentime.shared.generated.resources.library_favorites
import io.github.marckuku.listentime.shared.generated.resources.library_sign_in
import io.github.marckuku.listentime.shared.generated.resources.library_sign_in_hint
import io.github.marckuku.listentime.shared.generated.resources.listen_empty_anchors
import io.github.marckuku.listentime.shared.generated.resources.listen_empty_cloud
import io.github.marckuku.listentime.shared.generated.resources.listen_empty_favorites
import io.github.marckuku.listentime.shared.generated.resources.listen_empty_subscriptions
import io.github.marckuku.listentime.shared.generated.resources.listen_empty_updates
import io.github.marckuku.listentime.shared.generated.resources.listen_tab_anchors
import io.github.marckuku.listentime.shared.generated.resources.listen_tab_cloud
import io.github.marckuku.listentime.shared.generated.resources.listen_tab_subscriptions
import io.github.marckuku.listentime.shared.generated.resources.listen_tab_updates
import io.github.marckuku.listentime.shared.generated.resources.listen_unfavorite
import io.github.marckuku.listentime.shared.generated.resources.listen_unsubscribe
import io.github.marckuku.listentime.shared.generated.resources.player_more
import io.github.marckuku.listentime.shared.generated.resources.rss_refresh
import io.github.marckuku.listentime.shared.generated.resources.search_more
import io.github.marckuku.listentime.shared.generated.resources.settings_ximalaya_account
import io.github.marckuku.listentime.shared.generated.resources.settings_ximalaya_error_hint
import io.github.marckuku.listentime.shared.generated.resources.settings_ximalaya_loading_hint
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedMenu
import io.github.marckuku.listentime.shared.ui.SharedMenuItem
import io.github.marckuku.listentime.shared.ui.SharedPlayingBars
import io.github.marckuku.listentime.shared.ui.SharedPlayingMarkSize
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.onSecondaryClick
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

internal enum class LibraryCloudSection {
    Subscriptions,
    Favorites,
    Updates,
    Anchors,
    History,
}

@Composable
internal fun LibraryCloudSection.displayLabel(): String = stringResource(
    when (this) {
        LibraryCloudSection.Subscriptions -> Res.string.listen_tab_subscriptions
        LibraryCloudSection.Favorites -> Res.string.library_favorites
        LibraryCloudSection.Updates -> Res.string.listen_tab_updates
        LibraryCloudSection.Anchors -> Res.string.listen_tab_anchors
        LibraryCloudSection.History -> Res.string.listen_tab_cloud
    },
)

private sealed interface CloudRemovalCandidate {
    data class Unsubscribe(val album: Album) : CloudRemovalCandidate
    data class Unfavorite(val track: Track) : CloudRemovalCandidate
}

/**
 * Signed-in Ximalaya cloud library stage driven directly by the Library left index pane
 * (Subscriptions / Favorites / Updates / Following Anchors / Cloud history).
 * Strictly obeys `harness/rules/ui.md` §4.4:
 * - Loading shows placeholder, Unavailable shows error recovery (never misreported as signed out);
 * - Only confirmed empty account list prompts sign-in;
 * - Never gates local bookmarks or music when signed out.
 */
@Composable
internal fun SharedLibraryCloudPanel(
    graph: AppGraph,
    section: LibraryCloudSection,
    currentTrackId: String?,
    showBack: Boolean = false,
    onBack: () -> Unit = {},
    onOpenAlbum: (Album) -> Unit,
    onOpenAnchor: (String) -> Unit,
    onPlayTrack: (Track, Long) -> Unit,
    onOpenAccounts: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val palette = rememberSharedSettingsPalette()
    val accountState by graph.accounts.state.collectAsState()

    when (val state = accountState) {
        AccountsState.Loading -> {
            Column(modifier = Modifier.fillMaxSize()) {
                CloudStageHeader(
                    title = stringResource(Res.string.listen_tab_cloud),
                    showBack = showBack,
                    onBack = onBack,
                )
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                    Text(
                        text = stringResource(Res.string.settings_ximalaya_loading_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return
        }
        AccountsState.Unavailable -> {
            Column(modifier = Modifier.fillMaxSize()) {
                CloudStageHeader(
                    title = stringResource(Res.string.listen_tab_cloud),
                    showBack = showBack,
                    onBack = onBack,
                )
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.cardSurface,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.settings_ximalaya_error_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.settings_ximalaya_account),
                            primary = true,
                            onClick = onOpenAccounts,
                        )
                    }
                }
            }
            return
        }
        is AccountsState.Ready -> {
            val primaryAccount = state.accounts.firstOrNull { it.primary } ?: state.accounts.firstOrNull()
            if (primaryAccount == null) {
                Column(modifier = Modifier.fillMaxSize()) {
                    CloudStageHeader(
                        title = stringResource(Res.string.listen_tab_cloud),
                        showBack = showBack,
                        onBack = onBack,
                    )
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.cardSurface,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.library_sign_in_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            SharedSettingsPillButton(
                                label = stringResource(Res.string.library_sign_in),
                                primary = true,
                                onClick = onOpenAccounts,
                            )
                        }
                    }
                }
                return
            }

            SignedInCloudContent(
                graph = graph,
                section = section,
                primaryIdentity = primaryAccount.identity,
                primaryUid = primaryAccount.uid,
                currentTrackId = currentTrackId,
                showBack = showBack,
                onBack = onBack,
                onOpenAlbum = onOpenAlbum,
                onOpenAnchor = onOpenAnchor,
                onPlayTrack = onPlayTrack,
                scope = scope,
            )
        }
    }
}

@Composable
private fun CloudStageHeader(
    title: String,
    showBack: Boolean,
    onBack: () -> Unit,
    onRefresh: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (showBack) 0.dp else 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (showBack) {
            SharedTopGlassIconButton(
                icon = SharedIcons.Outlined.ArrowBack,
                contentDescription = stringResource(Res.string.action_back),
                onClick = onBack,
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp, lineHeight = 28.sp),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (onRefresh != null) {
            SharedTopGlassIconButton(
                icon = SharedIcons.Outlined.Refresh,
                contentDescription = stringResource(Res.string.rss_refresh),
                onClick = onRefresh,
            )
        }
    }
}

@Composable
private fun SignedInCloudContent(
    graph: AppGraph,
    section: LibraryCloudSection,
    primaryIdentity: String,
    primaryUid: String,
    currentTrackId: String?,
    showBack: Boolean,
    onBack: () -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onOpenAnchor: (String) -> Unit,
    onPlayTrack: (Track, Long) -> Unit,
    scope: kotlinx.coroutines.CoroutineScope,
) {
    val palette = rememberSharedSettingsPalette()
    val density = LocalDensity.current

    var loadingSections by remember { mutableStateOf<Set<LibraryCloudSection>>(emptySet()) }
    var errorSections by remember { mutableStateOf<Set<LibraryCloudSection>>(emptySet()) }
    var pendingRemoval by remember { mutableStateOf<CloudRemovalCandidate?>(null) }

    var subscriptions by remember(primaryIdentity) { mutableStateOf<List<SubscribedAlbum>>(emptyList()) }
    var subsPage by remember(primaryIdentity) { mutableIntStateOf(1) }
    var subsHasMore by remember(primaryIdentity) { mutableStateOf(false) }

    var favorites by remember(primaryIdentity) { mutableStateOf<List<Track>>(emptyList()) }
    var favPage by remember(primaryIdentity) { mutableIntStateOf(1) }
    var favHasMore by remember(primaryIdentity) { mutableStateOf(false) }

    var updates by remember(primaryIdentity) { mutableStateOf<List<UpdatedTrack>>(emptyList()) }
    var updatesCursor by remember(primaryIdentity) { mutableStateOf<Long?>(null) }
    var updatesHasMore by remember(primaryIdentity) { mutableStateOf(false) }

    var anchors by remember(primaryIdentity) { mutableStateOf<List<AnchorProfile>>(emptyList()) }
    var anchorsPage by remember(primaryIdentity) { mutableIntStateOf(1) }
    var anchorsHasMore by remember(primaryIdentity) { mutableStateOf(false) }

    var historyListing by remember(primaryIdentity) { mutableStateOf<XmlyHistory.Listing?>(null) }
    var cloudHistory by remember(primaryIdentity) { mutableStateOf<List<CloudListen>>(emptyList()) }
    var historyNextPage by remember(primaryIdentity) { mutableStateOf<Int?>(null) }

    fun load(target: LibraryCloudSection, append: Boolean) {
        if (target in loadingSections) return
        loadingSections = loadingSections + target
        errorSections = errorSections - target
        scope.launch {
            try {
                when (target) {
                    LibraryCloudSection.Subscriptions -> {
                        val creds = graph.accounts.primaryCredentials() ?: return@launch
                        val nextPage = if (append) subsPage + 1 else 1
                        val res = graph.library.subscriptions(creds, nextPage)
                        subscriptions = if (append) {
                            (subscriptions + res.items).distinctBy { it.album.id }
                        } else {
                            res.items
                        }
                        subsPage = nextPage
                        subsHasMore = res.hasMore
                    }
                    LibraryCloudSection.Favorites -> {
                        val creds = graph.accounts.primaryCredentials() ?: return@launch
                        val nextPage = if (append) favPage + 1 else 1
                        val res = graph.library.favorites(creds, nextPage)
                        favorites = if (append) {
                            (favorites + res.tracks).distinctBy { it.id }
                        } else {
                            res.tracks
                        }
                        favPage = nextPage
                        favHasMore = res.hasMore
                    }
                    LibraryCloudSection.Updates -> {
                        val creds = graph.accounts.primaryCredentials() ?: return@launch
                        val cursor = if (append) updatesCursor else null
                        val res = graph.library.updates(creds, cursor)
                        updates = if (append) {
                            (updates + res.items).distinctBy { it.track.id }
                        } else {
                            res.items
                        }
                        updatesCursor = res.nextBefore
                        updatesHasMore = res.hasMore && res.nextBefore != null
                    }
                    LibraryCloudSection.Anchors -> {
                        val nextPage = if (append) anchorsPage + 1 else 1
                        val res = graph.anchor.followings(primaryUid, nextPage)
                        anchors = if (append) {
                            (anchors + res.items).distinctBy { it.uid }
                        } else {
                            res.items
                        }
                        anchorsPage = nextPage
                        anchorsHasMore = res.hasMore
                    }
                    LibraryCloudSection.History -> {
                        val creds = graph.accounts.primaryCredentials() ?: return@launch
                        val listing = if (append && historyListing != null) {
                            historyListing!!
                        } else {
                            graph.history.listing().also { historyListing = it }
                        }
                        val nextPage = if (append) historyNextPage ?: 1 else 1
                        val res = listing.page(creds, nextPage)
                        cloudHistory = if (append) {
                            (cloudHistory + res.items).distinctBy { it.trackId }
                        } else {
                            res.items
                        }
                        historyNextPage = res.nextPage
                    }
                }
            } catch (_: Throwable) {
                errorSections = errorSections + target
            } finally {
                loadingSections = loadingSections - target
            }
        }
    }

    LaunchedEffect(section, primaryIdentity) {
        val needsInitial = when (section) {
            LibraryCloudSection.Subscriptions -> subscriptions.isEmpty()
            LibraryCloudSection.Favorites -> favorites.isEmpty()
            LibraryCloudSection.Updates -> updates.isEmpty()
            LibraryCloudSection.Anchors -> anchors.isEmpty()
            LibraryCloudSection.History -> cloudHistory.isEmpty()
        }
        if (needsInitial) load(section, append = false)
    }

    val isLoadingCurrent = section in loadingSections
    val hasErrorCurrent = section in errorSections

    Column(modifier = Modifier.fillMaxSize()) {
        CloudStageHeader(
            title = section.displayLabel(),
            showBack = showBack,
            onBack = onBack,
            onRefresh = { if (!isLoadingCurrent) load(section, append = false) },
        )

        Spacer(Modifier.height(10.dp))

        if (hasErrorCurrent && !isLoadingCurrent) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.cardSurface,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.library_action_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                    )
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.action_retry),
                        onClick = { load(section, append = false) },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        when (section) {
            LibraryCloudSection.Subscriptions -> {
                if (isLoadingCurrent && subscriptions.isEmpty()) {
                    CloudLoadingBox()
                } else if (subscriptions.isEmpty()) {
                    CloudEmptyCard(stringResource(Res.string.listen_empty_subscriptions))
                } else {
                    val cloudListState = rememberLazyListState()
                    val cloudBottom = LocalSharedBottomInset.current
                    LazyColumn(
                        state = cloudListState,
                        contentPadding = PaddingValues(end = 10.dp, bottom = cloudBottom),
                        modifier = Modifier.fillMaxSize().xmVerticalScrollbar(cloudListState, bottomPadding = cloudBottom),
                    ) {
                        items(subscriptions, key = { it.album.id }) { item ->
                            var menuOpen by remember { mutableStateOf(false) }
                            var menuOffset by remember { mutableStateOf(DpOffset.Zero) }
                            Column(Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onSecondaryClick { pos ->
                                            menuOffset = with(density) { DpOffset(pos.x.toDp(), pos.y.toDp()) }
                                            menuOpen = true
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .sharedQuietClickable(hoverShape = RoundedCornerShape(12.dp)) {
                                                onOpenAlbum(item.album)
                                            }
                                            .padding(vertical = 10.dp, horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        SharedArtworkImage(
                                            url = item.album.coverUrl,
                                            shape = RoundedCornerShape(10.dp),
                                            fallbackIcon = SharedIcons.Outlined.Headphones,
                                            modifier = Modifier.size(50.dp),
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = item.album.title,
                                                fontSize = 15.sp,
                                                lineHeight = 20.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            val sub = item.latestTitle.ifBlank { item.album.artist }
                                            if (sub.isNotBlank()) {
                                                Text(
                                                    text = sub,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        if (item.unreadCount > 0L) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                            ) {
                                                Text(
                                                    text = item.unreadCount.toString(),
                                                    style = MaterialTheme.typography.labelSmall.sharedTabular(),
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                )
                                            }
                                            Spacer(Modifier.width(4.dp))
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .sharedPressable(
                                                    onClick = {
                                                        menuOffset = DpOffset.Zero
                                                        menuOpen = true
                                                    },
                                                    role = Role.Button,
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = SharedIcons.Outlined.MoreVert,
                                                contentDescription = stringResource(Res.string.player_more),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                    }
                                    SharedMenu(
                                        expanded = menuOpen,
                                        onDismissRequest = { menuOpen = false },
                                        offset = menuOffset,
                                    ) {
                                        SharedMenuItem(
                                            text = stringResource(Res.string.downloads_open_album),
                                            onClick = {
                                                menuOpen = false
                                                onOpenAlbum(item.album)
                                            },
                                            icon = SharedIcons.Outlined.Album,
                                        )
                                        SharedMenuItem(
                                            text = stringResource(Res.string.listen_unsubscribe),
                                            onClick = {
                                                menuOpen = false
                                                pendingRemoval = CloudRemovalCandidate.Unsubscribe(item.album)
                                            },
                                            icon = SharedIcons.Outlined.Delete,
                                            destructive = true,
                                        )
                                    }
                                }
                                SharedMediaHairlineDivider(startIndent = 70.dp, endIndent = 8.dp)
                            }
                        }
                        if (subsHasMore) {
                            item(key = "subs_more") {
                                CloudLoadMoreRow(loading = isLoadingCurrent) { load(LibraryCloudSection.Subscriptions, append = true) }
                            }
                        }
                    }
                }
            }

            LibraryCloudSection.Favorites -> {
                if (isLoadingCurrent && favorites.isEmpty()) {
                    CloudLoadingBox()
                } else if (favorites.isEmpty()) {
                    CloudEmptyCard(stringResource(Res.string.listen_empty_favorites))
                } else {
                    val cloudListState = rememberLazyListState()
                    val cloudBottom = LocalSharedBottomInset.current
                    LazyColumn(
                        state = cloudListState,
                        contentPadding = PaddingValues(end = 10.dp, bottom = cloudBottom),
                        modifier = Modifier.fillMaxSize().xmVerticalScrollbar(cloudListState, bottomPadding = cloudBottom),
                    ) {
                        items(favorites, key = { it.id }) { track ->
                            Column(Modifier.fillMaxWidth()) {
                                CloudTrackRow(
                                    track = track,
                                    subtitle = track.albumTitle.ifBlank { track.artist },
                                    isPlaying = currentTrackId != null && currentTrackId == track.id,
                                    onClick = { onPlayTrack(track, 0L) },
                                    onOpenAlbum = track.albumId.takeIf { it.isNotBlank() }?.let { albumId ->
                                        {
                                            onOpenAlbum(
                                                Album(
                                                    id = albumId,
                                                    title = track.albumTitle.ifBlank { track.title },
                                                    artist = track.artist,
                                                    coverUrl = track.coverUrl,
                                                ),
                                            )
                                        }
                                    },
                                    destructiveLabel = stringResource(Res.string.listen_unfavorite),
                                    onDestructive = { pendingRemoval = CloudRemovalCandidate.Unfavorite(track) },
                                )
                                SharedMediaHairlineDivider(startIndent = 68.dp, endIndent = 8.dp)
                            }
                        }
                        if (favHasMore) {
                            item(key = "fav_more") {
                                CloudLoadMoreRow(loading = isLoadingCurrent) { load(LibraryCloudSection.Favorites, append = true) }
                            }
                        }
                    }
                }
            }

            LibraryCloudSection.Updates -> {
                if (isLoadingCurrent && updates.isEmpty()) {
                    CloudLoadingBox()
                } else if (updates.isEmpty()) {
                    CloudEmptyCard(stringResource(Res.string.listen_empty_updates))
                } else {
                    val cloudListState = rememberLazyListState()
                    val cloudBottom = LocalSharedBottomInset.current
                    LazyColumn(
                        state = cloudListState,
                        contentPadding = PaddingValues(end = 10.dp, bottom = cloudBottom),
                        modifier = Modifier.fillMaxSize().xmVerticalScrollbar(cloudListState, bottomPadding = cloudBottom),
                    ) {
                        items(updates, key = { it.track.id }) { item ->
                            Column(Modifier.fillMaxWidth()) {
                                CloudTrackRow(
                                    track = item.track,
                                    subtitle = item.track.albumTitle.ifBlank { item.track.artist },
                                    isPlaying = currentTrackId != null && currentTrackId == item.track.id,
                                    onClick = { onPlayTrack(item.track, 0L) },
                                    onOpenAlbum = item.track.albumId.takeIf { it.isNotBlank() }?.let { albumId ->
                                        {
                                            onOpenAlbum(
                                                Album(
                                                    id = albumId,
                                                    title = item.track.albumTitle.ifBlank { item.track.title },
                                                    artist = item.track.artist,
                                                    coverUrl = item.track.coverUrl,
                                                ),
                                            )
                                        }
                                    },
                                )
                                SharedMediaHairlineDivider(startIndent = 68.dp, endIndent = 8.dp)
                            }
                        }
                        if (updatesHasMore) {
                            item(key = "updates_more") {
                                CloudLoadMoreRow(loading = isLoadingCurrent) { load(LibraryCloudSection.Updates, append = true) }
                            }
                        }
                    }
                }
            }

            LibraryCloudSection.Anchors -> {
                if (isLoadingCurrent && anchors.isEmpty()) {
                    CloudLoadingBox()
                } else if (anchors.isEmpty()) {
                    CloudEmptyCard(stringResource(Res.string.listen_empty_anchors))
                } else {
                    val cloudListState = rememberLazyListState()
                    val cloudBottom = LocalSharedBottomInset.current
                    LazyColumn(
                        state = cloudListState,
                        contentPadding = PaddingValues(end = 10.dp, bottom = cloudBottom),
                        modifier = Modifier.fillMaxSize().xmVerticalScrollbar(cloudListState, bottomPadding = cloudBottom),
                    ) {
                        items(anchors, key = { it.uid }) { anchor ->
                            Column(Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .sharedQuietClickable(hoverShape = RoundedCornerShape(12.dp)) {
                                            onOpenAnchor(anchor.uid)
                                        }
                                        .padding(vertical = 10.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SharedArtworkImage(
                                        url = anchor.avatarUrl,
                                        shape = CircleShape,
                                        fallbackIcon = SharedIcons.Outlined.Person,
                                        modifier = Modifier.size(48.dp),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = anchor.nickname.ifBlank { anchor.uid },
                                            fontSize = 15.sp,
                                            lineHeight = 20.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val sub = anchor.verification.ifBlank { anchor.intro }
                                        if (sub.isNotBlank()) {
                                            Text(
                                                text = sub,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = SharedIcons.Outlined.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                SharedMediaHairlineDivider(startIndent = 68.dp, endIndent = 8.dp)
                            }
                        }
                        if (anchorsHasMore) {
                            item(key = "anchors_more") {
                                CloudLoadMoreRow(loading = isLoadingCurrent) { load(LibraryCloudSection.Anchors, append = true) }
                            }
                        }
                    }
                }
            }

            LibraryCloudSection.History -> {
                if (isLoadingCurrent && cloudHistory.isEmpty()) {
                    CloudLoadingBox()
                } else if (cloudHistory.isEmpty()) {
                    CloudEmptyCard(stringResource(Res.string.listen_empty_cloud))
                } else {
                    val cloudListState = rememberLazyListState()
                    val cloudBottom = LocalSharedBottomInset.current
                    LazyColumn(
                        state = cloudListState,
                        contentPadding = PaddingValues(end = 10.dp, bottom = cloudBottom),
                        modifier = Modifier.fillMaxSize().xmVerticalScrollbar(cloudListState, bottomPadding = cloudBottom),
                    ) {
                        items(cloudHistory, key = { "${it.albumId}:${it.trackId}" }) { item ->
                            val track = remember(item) {
                                Track(
                                    id = item.trackId,
                                    title = item.trackTitle,
                                    artist = "",
                                    albumTitle = item.albumTitle,
                                    albumId = item.albumId,
                                    durationSeconds = item.durationSeconds.toDouble(),
                                    coverUrl = item.coverUrl,
                                )
                            }
                            val durationMs = item.durationSeconds * 1_000L
                            val finished = durationMs > 0L && item.progress.positionMs >= (durationMs - 1_000L).coerceAtLeast(0L)
                            val resumePos = if (finished) 0L else item.progress.positionMs
                            val posText = when {
                                finished -> stringResource(Res.string.history_finished)
                                item.progress.positionMs > 0L -> formatDockTime(item.progress.positionMs)
                                else -> ""
                            }
                            Column(Modifier.fillMaxWidth()) {
                                CloudTrackRow(
                                    track = track,
                                    subtitle = item.albumTitle,
                                    trailingMeta = posText,
                                    isPlaying = currentTrackId != null && currentTrackId == item.trackId,
                                    onClick = { onPlayTrack(track, resumePos) },
                                    onOpenAlbum = item.albumId.takeIf { it.isNotBlank() }?.let { albumId ->
                                        {
                                            onOpenAlbum(
                                                Album(
                                                    id = albumId,
                                                    title = item.albumTitle.ifBlank { item.trackTitle },
                                                    artist = "",
                                                    coverUrl = item.coverUrl,
                                                ),
                                            )
                                        }
                                    },
                                )
                                SharedMediaHairlineDivider(startIndent = 68.dp, endIndent = 8.dp)
                            }
                        }
                        if (historyNextPage != null) {
                            item(key = "history_more") {
                                CloudLoadMoreRow(loading = isLoadingCurrent) { load(LibraryCloudSection.History, append = true) }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingRemoval?.let { removal ->
        val (title, body, actionLabel) = when (removal) {
            is CloudRemovalCandidate.Unsubscribe -> Triple(
                stringResource(Res.string.listen_unsubscribe),
                removal.album.title,
                stringResource(Res.string.listen_unsubscribe),
            )
            is CloudRemovalCandidate.Unfavorite -> Triple(
                stringResource(Res.string.listen_unfavorite),
                removal.track.title,
                stringResource(Res.string.listen_unfavorite),
            )
        }
        XmAlertDialog(
            onDismissRequest = { pendingRemoval = null },
            title = { Text(title) },
            text = { Text(body, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = { pendingRemoval = null },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = actionLabel,
                    danger = true,
                    onClick = {
                        pendingRemoval = null
                        scope.launch {
                            val creds = graph.accounts.primaryCredentials() ?: return@launch
                            runCatching {
                                when (removal) {
                                    is CloudRemovalCandidate.Unsubscribe -> {
                                        graph.library.setSubscribed(creds, removal.album.id, false)
                                        subscriptions = subscriptions.filterNot { it.album.id == removal.album.id }
                                    }
                                    is CloudRemovalCandidate.Unfavorite -> {
                                        graph.library.setFavorite(creds, removal.track.id, removal.track.albumId, false)
                                        favorites = favorites.filterNot { it.id == removal.track.id }
                                    }
                                }
                            }
                        }
                    },
                )
            },
        )
    }
}

@Composable
private fun CloudTrackRow(
    track: Track,
    subtitle: String,
    isPlaying: Boolean,
    onClick: () -> Unit,
    trailingMeta: String = "",
    onOpenAlbum: (() -> Unit)? = null,
    destructiveLabel: String? = null,
    onDestructive: (() -> Unit)? = null,
) {
    val density = LocalDensity.current
    var menuOpen by remember { mutableStateOf(false) }
    var menuOffset by remember { mutableStateOf(DpOffset.Zero) }
    val hasMenu = onOpenAlbum != null || (destructiveLabel != null && onDestructive != null)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (hasMenu) {
                    Modifier.onSecondaryClick { pos ->
                        menuOffset = with(density) { DpOffset(pos.x.toDp(), pos.y.toDp()) }
                        menuOpen = true
                    }
                } else Modifier,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sharedQuietClickable(hoverShape = RoundedCornerShape(12.dp), onClick = onClick)
                .padding(vertical = 10.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SharedArtworkImage(
                url = track.coverUrl,
                shape = RoundedCornerShape(10.dp),
                fallbackIcon = SharedIcons.Outlined.Headphones,
                modifier = Modifier.size(48.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isPlaying) {
                        SharedPlayingBars(
                            modifier = Modifier.size(SharedPlayingMarkSize),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        text = track.title,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = if (isPlaying) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailingMeta.isNotBlank()) {
                Spacer(Modifier.width(12.dp))
                Text(
                    text = trailingMeta,
                    style = MaterialTheme.typography.labelMedium.sharedTabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            if (hasMenu) {
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .sharedPressable(
                            onClick = {
                                menuOffset = DpOffset.Zero
                                menuOpen = true
                            },
                            role = Role.Button,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = SharedIcons.Outlined.MoreVert,
                        contentDescription = stringResource(Res.string.player_more),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }

        if (hasMenu) {
            SharedMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                offset = menuOffset,
            ) {
                SharedMenuItem(
                    text = stringResource(Res.string.action_play),
                    onClick = {
                        menuOpen = false
                        onClick()
                    },
                    icon = SharedIcons.Filled.PlayArrow,
                )
                if (onOpenAlbum != null) {
                    SharedMenuItem(
                        text = stringResource(Res.string.downloads_open_album),
                        onClick = {
                            menuOpen = false
                            onOpenAlbum()
                        },
                        icon = SharedIcons.Outlined.Album,
                    )
                }
                if (destructiveLabel != null && onDestructive != null) {
                    SharedMenuItem(
                        text = destructiveLabel,
                        onClick = {
                            menuOpen = false
                            onDestructive()
                        },
                        icon = SharedIcons.Outlined.Delete,
                        destructive = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun CloudLoadingBox() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
    }
}

@Composable
private fun CloudEmptyCard(message: String) {
    val palette = rememberSharedSettingsPalette()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.cardSurface,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
    ) {
        Box(modifier = Modifier.padding(20.dp)) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CloudLoadMoreRow(loading: Boolean, onLoadMore: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
        } else {
            SharedSettingsPillButton(
                label = stringResource(Res.string.search_more),
                neutral = true,
                onClick = onLoadMore,
            )
        }
    }
}
