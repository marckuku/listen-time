package io.github.marckuku.listentime.shared.listen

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.core.model.AnchorAlbum
import io.github.marckuku.listentime.core.model.AnchorProfile
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.anchor_no_albums
import io.github.marckuku.listentime.shared.generated.resources.anchor_no_tracks
import io.github.marckuku.listentime.shared.generated.resources.search_kind_album
import io.github.marckuku.listentime.shared.generated.resources.search_kind_track
import io.github.marckuku.listentime.shared.ui.SharedDetailArtworkBackdrop
import io.github.marckuku.listentime.shared.ui.SharedListSkeleton
import io.github.marckuku.listentime.shared.ui.SharedScrollingTabs
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private enum class SharedAnchorTab { Albums, Tracks }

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
    val scope = rememberCoroutineScope()
    var profile by remember(uid) { mutableStateOf<AnchorProfile?>(null) }
    var albums by remember(uid) { mutableStateOf<List<AnchorAlbum>>(emptyList()) }
    var tracks by remember(uid) { mutableStateOf<List<Track>>(emptyList()) }
    var tab by rememberSaveable(uid) { mutableStateOf(SharedAnchorTab.Albums) }
    var loading by remember(uid) { mutableStateOf(true) }
    var errorCode by remember(uid) { mutableStateOf<String?>(null) }

    fun load() {
        scope.launch {
            loading = true
            errorCode = null
            try {
                val creds = graph.accounts.primaryCredentials()
                profile = graph.anchor.profile(uid, creds)
                albums = graph.anchor.albums(uid, creds, page = 1).items
                tracks = graph.anchor.tracks(uid, page = 1).items
            } catch (e: XmlyException) {
                errorCode = e.code
            } catch (_: Throwable) {
                errorCode = "network"
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(uid) { load() }

    Box(modifier = modifier.fillMaxSize()) {
        SharedDetailArtworkBackdrop(
            artworkUrl = profile?.avatarUrl,
            fadeStartEdge = LocalWindowSpec.current.useSideNav,
            modifier = Modifier.fillMaxWidth().height(220.dp),
        )
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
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
                loading && profile == null -> SharedListSkeleton(
                    modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 12.dp),
                    rows = 6,
                )
                errorCode != null && profile == null -> Box(Modifier.padding(spec.pagePadding)) {
                    SharedRetryCard(message = stringResource(listenErrorRes(errorCode)), onRetry = ::load)
                }
                else -> {
                    val loaded = profile ?: return@Column
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = spec.pagePadding),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SharedArtworkImage(
                                url = loaded.avatarUrl,
                                shape = CircleShape,
                                fallbackIcon = SharedIcons.Filled.Person,
                                modifier = Modifier.size(64.dp),
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = loaded.nickname,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (loaded.intro.isNotBlank()) {
                                    Text(
                                        text = loaded.intro,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        SharedScrollingTabs(
                            labels = listOf(
                                stringResource(Res.string.search_kind_album),
                                stringResource(Res.string.search_kind_track),
                            ),
                            selected = if (tab == SharedAnchorTab.Albums) 0 else 1,
                            onSelect = { tab = if (it == 0) SharedAnchorTab.Albums else SharedAnchorTab.Tracks },
                        )

                        when (tab) {
                            SharedAnchorTab.Albums -> if (albums.isEmpty()) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = stringResource(Res.string.anchor_no_albums),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            } else {
                                val cols = if (spec.widthDp >= 1100.dp) 5 else if (spec.isDualPane) 4 else 3
                                val anchorAlbumsState = rememberLazyListState()
                                LazyColumn(
                                    state = anchorAlbumsState,
                                    modifier = Modifier.fillMaxSize().xmVerticalScrollbar(anchorAlbumsState, bottomPadding = 112.dp),
                                    contentPadding = PaddingValues(end = 10.dp, bottom = 112.dp),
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
                                }
                            }

                            SharedAnchorTab.Tracks -> if (tracks.isEmpty()) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = stringResource(Res.string.anchor_no_tracks),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            } else {
                                val anchorTracksState = rememberLazyListState()
                                LazyColumn(
                                    state = anchorTracksState,
                                    modifier = Modifier.fillMaxSize().xmVerticalScrollbar(anchorTracksState, bottomPadding = 112.dp),
                                    contentPadding = PaddingValues(end = 10.dp, bottom = 112.dp),
                                ) {
                                    itemsIndexed(tracks, key = { _, t -> t.id }) { idx, track ->
                                        SharedEpisodeRow(
                                            track = track,
                                            indexLabel = (idx + 1).toString(),
                                            isCurrent = track.id == currentTrackId,
                                            onClick = { onPlayTrack(track) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
