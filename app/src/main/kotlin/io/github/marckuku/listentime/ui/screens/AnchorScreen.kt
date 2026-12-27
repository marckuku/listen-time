@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.marckuku.listentime.ui.screens

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.ui.icons.XmIcons
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.browse.AnchorListing
import io.github.marckuku.listentime.browse.AnchorListingState
import io.github.marckuku.listentime.browse.AnchorViewModel
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.designsystem.XmShadowLevel
import io.github.marckuku.listentime.core.designsystem.xmShadow
import io.github.marckuku.listentime.core.model.AnchorProfile
import io.github.marckuku.listentime.library.LibraryToggle
import io.github.marckuku.listentime.ui.components.*

private val AnchorTabs = listOf(R.string.search_kind_album, R.string.album_tab_episodes)

@Composable
internal fun AnchorScreen(viewModel: AnchorViewModel, onOpenAlbum: (String) -> Unit, onBack: () -> Unit) {
    val header by viewModel.state.collectAsStateWithLifecycle()
    val albums by viewModel.albums.state.collectAsStateWithLifecycle()
    val tracks by viewModel.tracks.state.collectAsStateWithLifecycle()
    val pager = rememberPagerState { AnchorTabs.size }
    val albumList = rememberLazyListState()
    val trackList = rememberLazyListState()
    var albumQuery by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(viewModel) { viewModel.start() }
    LaunchedEffect(header.uid, pager.settledPage) {
        if (header.uid != null) (if (pager.settledPage == 0) viewModel.albums else viewModel.tracks).ensureLoaded()
    }

    if (header.uid == null) {
        if (header.loading) {
            DetailPage(onBack, header = { AnchorHeroSkeleton() }) { ListSkeleton(Modifier.weight(1f)) }
        } else {
            DetailPage(onBack) { ErrorState(header.errorCode.orEmpty(), viewModel::retryProfile) }
        }
        return
    }

    val profile = header.profile
    val hero: (@Composable () -> Unit)? = when {
        profile != null -> ({ AnchorHero(profile, header.follow, viewModel::toggleFollow) })
        header.loading -> ({ AnchorHeroSkeleton() })
        else -> null
    }
    val refreshing = if (pager.settledPage == 0) albums.refreshing else tracks.refreshing
    val refreshState = rememberPullToRefreshState()
    // Collapsing chrome is inside the refresh box so it expands before a downward drag can trigger a refresh.
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            viewModel.retryProfile()
            (if (pager.settledPage == 0) viewModel.albums else viewModel.tracks).refresh()
        },
        modifier = Modifier.fillMaxSize(),
        state = refreshState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = refreshState, isRefreshing = refreshing,
                modifier = Modifier.align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars).padding(top = DetailTopBarHeight),
            )
        },
    ) {
        val albumCount = profile?.albums ?: albums.total
        val trackCount = profile?.tracks ?: tracks.total
        val tabLabels = listOf(
            if (albumCount != null && albumCount > 0) "${stringResource(R.string.search_kind_album)} ${formatCount(albumCount.toLong())}"
            else stringResource(R.string.search_kind_album),
            if (trackCount != null && trackCount > 0) "${stringResource(R.string.album_tab_episodes)} ${formatCount(trackCount.toLong())}"
            else stringResource(R.string.album_tab_episodes),
        )
        DetailPage(onBack, title = profile?.nickname.orEmpty(), header = hero) {
            header.errorCode?.let { InlineError(it, viewModel::retryProfile) }
            PagerTabs(pager, tabLabels, Modifier.widthIn(max = XmLayout.ContentWidth).fillMaxWidth())
            SettlingPager(pager, Modifier.weight(1f).fillMaxWidth()) { index ->
                if (index == 0) {
                    AnchorWorks(
                        albums, albumList, viewModel.albums, if (albums.keyword == null) R.string.anchor_no_albums else R.string.anchor_no_matches,
                        { it.album.id }, dividerIndent = AlbumRowDividerIndent,
                        top = { AnchorSearchField(albumQuery, { albumQuery = it }, viewModel.albums::search) },
                    ) { item ->
                        AlbumRow(item.album, playCount = item.playCount, showArtist = false) { onOpenAlbum(item.album.id) }
                    }
                } else {
                    AnchorWorks(
                        tracks, trackList, viewModel.tracks, R.string.anchor_no_tracks,
                        { it.id }, dividerIndent = TrackRowDividerIndent, showTrackLimit = true,
                    ) { track ->
                        val open: (() -> Unit)? = track.albumId.takeIf(String::isNotEmpty)?.let { id -> { onOpenAlbum(id) } }
                        TrackRow(track, onClick = open)
                    }
                }
            }
        }
    }
}

@Composable
private fun AnchorHero(profile: AnchorProfile, follow: LibraryToggle, onFollow: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    DetailHero(profile.backgroundUrl ?: profile.avatarUrl) {
        Column(
            Modifier.widthIn(max = XmLayout.ContentWidth).fillMaxWidth()
                .padding(start = XmLayout.PagePadding, end = XmLayout.PagePadding, top = 4.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Avatar(
                    profile.avatarUrl,
                    Modifier
                        .size(74.dp)
                        .xmShadow(XmShadowLevel.Subtle, CircleShape)
                        .border(2.dp, scheme.surface.copy(alpha = 0.85f), CircleShape),
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            profile.nickname, Modifier.weight(1f, fill = false),
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, lineHeight = 25.sp),
                            fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                        if (profile.verified) Icon(
                            XmIcons.Filled.Verified, stringResource(R.string.anchor_verified), Modifier.size(18.dp),
                            tint = scheme.primary,
                        )
                    }
                    val details = listOf(profile.verification, profile.location).filter(String::isNotBlank).joinToString(" · ")
                    if (details.isNotEmpty()) AnchorMetadata(details)
                    val counts = listOfNotNull(
                        profile.fans?.let { pluralStringResource(R.plurals.anchor_follower_count, it, formatCount(it.toLong())) },
                        profile.albums?.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.anchor_album_count, it, formatCount(it.toLong())) },
                        profile.tracks?.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.anchor_sound_count, it, formatCount(it.toLong())) },
                    ).joinToString(" · ")
                    if (counts.isNotEmpty()) AnchorMetadata(counts)
                }
                if (follow.signedIn) LibraryToggleButton(follow, R.string.anchor_following, R.string.anchor_follow, onFollow, compact = true)
            }
            if (profile.intro.isNotBlank()) {
                var truncated by remember(profile.intro) { mutableStateOf(false) }
                var showIntro by rememberSaveable(profile.uid) { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (truncated) Modifier.quietClickable(role = Role.Button) { showIntro = true } else Modifier),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        profile.intro,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        onTextLayout = { if (!truncated && it.hasVisualOverflow) truncated = true },
                    )
                    if (truncated) {
                        Icon(
                            XmIcons.Outlined.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp).padding(bottom = 1.dp),
                            tint = scheme.onSurfaceVariant,
                        )
                    }
                }
                if (showIntro) {
                    FloatingSheet(onDismiss = { showIntro = false }, scrollable = true) { dismiss ->
                        FloatingSheetHeader(title = profile.nickname, onDismiss = dismiss)
                        Text(
                            profile.intro,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                            color = scheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

/** Stands in for [AnchorHero] while the profile loads: the avatar, name, details and introduction as blocks. */
@Composable
private fun AnchorHeroSkeleton() {
    DetailHero(null) {
        Column(
            Modifier.widthIn(max = XmLayout.ContentWidth).fillMaxWidth().padding(XmLayout.PagePadding),
            verticalArrangement = Arrangement.spacedBy(XmLayout.ItemGap),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(XmLayout.ItemGap)) {
                Box(Modifier.size(72.dp).skeleton(CircleShape))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth(0.55f).height(22.dp).skeleton())
                    Box(Modifier.fillMaxWidth(0.4f).height(12.dp).skeleton())
                    Box(Modifier.fillMaxWidth(0.3f).height(12.dp).skeleton())
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.fillMaxWidth().height(12.dp).skeleton())
                Box(Modifier.fillMaxWidth(0.7f).height(12.dp).skeleton())
            }
        }
    }
}

@Composable
private fun AnchorMetadata(text: String, maxLines: Int = 1, modifier: Modifier = Modifier) {
    Text(
        text, modifier = modifier, style = MaterialTheme.typography.bodySmall.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = maxLines, overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun <T> AnchorWorks(
    state: AnchorListingState<T>,
    list: LazyListState,
    listing: AnchorListing<T>,
    emptyLabel: Int,
    itemId: (T) -> String,
    dividerIndent: Dp = 0.dp,
    showTrackLimit: Boolean = false,
    top: (@Composable () -> Unit)? = null,
    row: @Composable (T) -> Unit,
) {
    val bottomClearance = rememberBottomBarClearance()
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = XmLayout.ContentWidth).fillMaxSize()) {
            top?.invoke()
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    !state.loaded && state.errorCode != null -> ErrorState(state.errorCode, listing::retry)
                    !state.loaded -> ListSkeleton()
                    else -> {
                        LoadMoreEffect(
                            { list.layoutInfo.visibleItemsInfo.lastOrNull()?.index }, { state.items.size + 1 },
                            state.next, state.items.size, onLoadMore = listing::loadMore,
                        )
                        CompositionLocalProvider(LocalOverscrollFactory provides null) {
                            LazyColumn(
                                Modifier.fillMaxSize().softScrollEdges(list), list, contentPadding = PaddingValues(bottom = bottomClearance),
                            ) {
                                val total = state.total
                                if (showTrackLimit && total != null && (state.reportedTotal ?: 0) > total) {
                                    item(key = "limit") {
                                        Box(Modifier.padding(XmLayout.PagePadding)) {
                                            AnchorMetadata(stringResource(R.string.anchor_track_limit, total), maxLines = 2)
                                        }
                                    }
                                }
                                if (state.items.isEmpty()) item(key = "empty") {
                                    Text(
                                        stringResource(emptyLabel), Modifier.fillMaxWidth().padding(XmLayout.FormPadding),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                                    )
                                }
                                itemsIndexed(state.items, key = { _, it -> "work:" + itemId(it) }) { index, item ->
                                    Column(Modifier.fillMaxWidth()) {
                                        row(item)
                                        if (index < state.items.lastIndex) {
                                            MediaHairlineDivider(startIndent = dividerIndent)
                                        }
                                    }
                                }
                                state.errorCode?.let { error -> item(key = "error") { InlineError(error, listing::retry) } }
                                if (state.items.isNotEmpty()) item(key = "footer") {
                                    PagingFooter(state.loading, failed = false, hasMore = state.next != null, onRetry = listing::loadMore)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val MaxKeywordLength = 200

/** A filled pill over the albums: the query, a clear button, and the hint when empty. Searches on Search or on clear. */
@Composable
private fun AnchorSearchField(query: String, onQuery: (String) -> Unit, onSubmit: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val palette = rememberSettingsSplicedPalette()
    Row(
        Modifier.fillMaxWidth().padding(horizontal = XmLayout.PagePadding, vertical = 6.dp)
            .height(38.dp).clip(CircleShape).background(palette.cardSurface).padding(start = 13.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(XmIcons.Outlined.Search, contentDescription = null, Modifier.size(17.dp), tint = colors.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        BasicTextField(
            value = query,
            onValueChange = { onQuery(it.take(MaxKeywordLength)) },
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface, fontSize = 14.sp),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit(query) }),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            stringResource(R.string.anchor_search_hint),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                }
            },
        )
        if (query.isNotEmpty()) {
            Box(
                Modifier.size(34.dp).clip(CircleShape).quietClickable(role = Role.Button) { onQuery(""); onSubmit("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(XmIcons.Outlined.Close, stringResource(R.string.search_clear), Modifier.size(17.dp), tint = colors.onSurfaceVariant)
            }
        }
    }
}
