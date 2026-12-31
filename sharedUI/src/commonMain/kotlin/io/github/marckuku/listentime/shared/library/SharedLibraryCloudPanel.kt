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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.account.AccountsState
import io.github.marckuku.listentime.core.model.Album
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
import io.github.marckuku.listentime.shared.generated.resources.action_retry
import io.github.marckuku.listentime.shared.generated.resources.library_action_failed
import io.github.marckuku.listentime.shared.generated.resources.library_favorites
import io.github.marckuku.listentime.shared.generated.resources.library_sign_in
import io.github.marckuku.listentime.shared.generated.resources.library_sign_in_hint
import io.github.marckuku.listentime.shared.generated.resources.listen_empty_cloud
import io.github.marckuku.listentime.shared.generated.resources.listen_empty_subscriptions
import io.github.marckuku.listentime.shared.generated.resources.listen_empty_updates
import io.github.marckuku.listentime.shared.generated.resources.listen_tab_cloud
import io.github.marckuku.listentime.shared.generated.resources.listen_tab_subscriptions
import io.github.marckuku.listentime.shared.generated.resources.listen_tab_updates
import io.github.marckuku.listentime.shared.generated.resources.rss_refresh
import io.github.marckuku.listentime.shared.generated.resources.search_more
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedPlayingBars
import io.github.marckuku.listentime.shared.ui.SharedPlayingMarkSize
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private enum class CloudSection { Subscriptions, Favorites, Updates, History }

/**
 * Signed-in Ximalaya cloud library panel (Subscriptions / Saved episodes / Updates / Cloud history).
 * Strictly obeys `harness/rules/ui.md` §4.4: shown only in the dedicated Ximalaya cloud view;
 * never gates local bookmarks or music when signed out.
 */
@Composable
internal fun SharedLibraryCloudPanel(
    graph: AppGraph,
    currentTrackId: String?,
    onOpenAlbum: (Album) -> Unit,
    onPlayTrack: (Track, Long) -> Unit,
    onOpenAccounts: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val palette = rememberSharedSettingsPalette()
    val accountState by graph.accounts.state.collectAsState()
    val primaryIdentity = (accountState as? AccountsState.Ready)?.accounts
        ?.firstOrNull { it.primary }?.identity
        ?: (accountState as? AccountsState.Ready)?.accounts?.firstOrNull()?.identity
    val signedIn = primaryIdentity != null

    if (!signedIn) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.cardSurface,
            modifier = Modifier.fillMaxWidth(),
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
                Button(onClick = onOpenAccounts) {
                    Text(stringResource(Res.string.library_sign_in))
                }
            }
        }
        return
    }

    var section by rememberSaveable { mutableStateOf(CloudSection.Subscriptions) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }

    var subscriptions by remember { mutableStateOf<List<SubscribedAlbum>>(emptyList()) }
    var subsPage by remember { mutableIntStateOf(1) }
    var subsHasMore by remember { mutableStateOf(false) }

    var favorites by remember { mutableStateOf<List<Track>>(emptyList()) }
    var favPage by remember { mutableIntStateOf(1) }
    var favHasMore by remember { mutableStateOf(false) }

    var updates by remember { mutableStateOf<List<UpdatedTrack>>(emptyList()) }
    var updatesCursor by remember { mutableStateOf<Long?>(null) }
    var updatesHasMore by remember { mutableStateOf(false) }

    var historyListing by remember { mutableStateOf<XmlyHistory.Listing?>(null) }
    var cloudHistory by remember { mutableStateOf<List<CloudListen>>(emptyList()) }
    var historyNextPage by remember { mutableStateOf<Int?>(null) }

    fun load(target: CloudSection, append: Boolean) {
        if (loading) return
        loading = true
        error = false
        scope.launch {
            try {
                val creds = graph.accounts.primaryCredentials() ?: run {
                    loading = false
                    return@launch
                }
                when (target) {
                    CloudSection.Subscriptions -> {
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
                    CloudSection.Favorites -> {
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
                    CloudSection.Updates -> {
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
                    CloudSection.History -> {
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
                error = true
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(section, primaryIdentity) {
        val needsInitial = when (section) {
            CloudSection.Subscriptions -> subscriptions.isEmpty()
            CloudSection.Favorites -> favorites.isEmpty()
            CloudSection.Updates -> updates.isEmpty()
            CloudSection.History -> cloudHistory.isEmpty()
        }
        if (needsInitial) load(section, append = false)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SharedBrowseChip(
                label = stringResource(Res.string.listen_tab_subscriptions),
                selected = section == CloudSection.Subscriptions,
                onClick = { section = CloudSection.Subscriptions },
            )
            SharedBrowseChip(
                label = stringResource(Res.string.library_favorites),
                selected = section == CloudSection.Favorites,
                onClick = { section = CloudSection.Favorites },
            )
            SharedBrowseChip(
                label = stringResource(Res.string.listen_tab_updates),
                selected = section == CloudSection.Updates,
                onClick = { section = CloudSection.Updates },
            )
            SharedBrowseChip(
                label = stringResource(Res.string.listen_tab_cloud),
                selected = section == CloudSection.History,
                onClick = { section = CloudSection.History },
            )
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { load(section, append = false) }, enabled = !loading) {
                Icon(
                    imageVector = SharedIcons.Outlined.Refresh,
                    contentDescription = stringResource(Res.string.rss_refresh),
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        if (error && !loading) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.cardSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.library_action_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { load(section, append = false) }) {
                        Text(stringResource(Res.string.action_retry))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        when (section) {
            CloudSection.Subscriptions -> {
                if (loading && subscriptions.isEmpty()) {
                    CloudLoadingBox()
                } else if (subscriptions.isEmpty()) {
                    CloudEmptyCard(stringResource(Res.string.listen_empty_subscriptions))
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = LocalSharedBottomInset.current),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(subscriptions, key = { it.album.id }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sharedQuietClickable(hoverShape = RoundedCornerShape(10.dp)) {
                                        onOpenAlbum(item.album)
                                    }
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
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
                                        style = MaterialTheme.typography.bodyLarge,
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
                                }
                            }
                            SharedMediaHairlineDivider(startIndent = 62.dp)
                        }
                        if (subsHasMore) {
                            item(key = "subs_more") {
                                CloudLoadMoreRow(loading = loading) { load(CloudSection.Subscriptions, append = true) }
                            }
                        }
                    }
                }
            }

            CloudSection.Favorites -> {
                if (loading && favorites.isEmpty()) {
                    CloudLoadingBox()
                } else if (favorites.isEmpty()) {
                    CloudEmptyCard(stringResource(Res.string.listen_empty_subscriptions))
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = LocalSharedBottomInset.current),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(favorites, key = { it.id }) { track ->
                            CloudTrackRow(
                                track = track,
                                subtitle = track.albumTitle.ifBlank { track.artist },
                                isPlaying = currentTrackId != null && currentTrackId == track.id,
                                onClick = { onPlayTrack(track, 0L) },
                            )
                            SharedMediaHairlineDivider(startIndent = 60.dp)
                        }
                        if (favHasMore) {
                            item(key = "fav_more") {
                                CloudLoadMoreRow(loading = loading) { load(CloudSection.Favorites, append = true) }
                            }
                        }
                    }
                }
            }

            CloudSection.Updates -> {
                if (loading && updates.isEmpty()) {
                    CloudLoadingBox()
                } else if (updates.isEmpty()) {
                    CloudEmptyCard(stringResource(Res.string.listen_empty_updates))
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = LocalSharedBottomInset.current),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(updates, key = { it.track.id }) { item ->
                            CloudTrackRow(
                                track = item.track,
                                subtitle = item.track.albumTitle.ifBlank { item.track.artist },
                                isPlaying = currentTrackId != null && currentTrackId == item.track.id,
                                onClick = { onPlayTrack(item.track, 0L) },
                            )
                            SharedMediaHairlineDivider(startIndent = 60.dp)
                        }
                        if (updatesHasMore) {
                            item(key = "updates_more") {
                                CloudLoadMoreRow(loading = loading) { load(CloudSection.Updates, append = true) }
                            }
                        }
                    }
                }
            }

            CloudSection.History -> {
                if (loading && cloudHistory.isEmpty()) {
                    CloudLoadingBox()
                } else if (cloudHistory.isEmpty()) {
                    CloudEmptyCard(stringResource(Res.string.listen_empty_cloud))
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = LocalSharedBottomInset.current),
                        modifier = Modifier.fillMaxSize(),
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
                            val meta = buildString {
                                if (item.albumTitle.isNotBlank()) append(item.albumTitle)
                                if (item.progress.positionMs > 0L) {
                                    if (isNotEmpty()) append(" · ")
                                    append(formatDockTime(item.progress.positionMs))
                                }
                            }
                            CloudTrackRow(
                                track = track,
                                subtitle = meta,
                                isPlaying = currentTrackId != null && currentTrackId == item.trackId,
                                onClick = { onPlayTrack(track, item.progress.positionMs) },
                            )
                            SharedMediaHairlineDivider(startIndent = 60.dp)
                        }
                        if (historyNextPage != null) {
                            item(key = "history_more") {
                                CloudLoadMoreRow(loading = loading) { load(CloudSection.History, append = true) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudTrackRow(
    track: Track,
    subtitle: String,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sharedQuietClickable(hoverShape = RoundedCornerShape(10.dp), onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp),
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
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isPlaying) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.sharedTabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CloudLoadingBox() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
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
        modifier = Modifier.fillMaxWidth(),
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
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
        } else {
            TextButton(onClick = onLoadMore) {
                Text(stringResource(Res.string.search_more))
            }
        }
    }
}
