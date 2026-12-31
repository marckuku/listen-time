package io.github.marckuku.listentime.ui.screens

import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.ui.icons.XmIcons
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.browse.SearchResult
import io.github.marckuku.listentime.browse.SearchState
import io.github.marckuku.listentime.browse.SearchViewModel
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.designsystem.XmPreview
import io.github.marckuku.listentime.core.designsystem.XmPreviews
import io.github.marckuku.listentime.core.model.Album
import io.github.marckuku.listentime.core.model.AnchorProfile
import io.github.marckuku.listentime.core.model.HotWord
import io.github.marckuku.listentime.core.model.SearchKind
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.ui.components.*
import io.github.marckuku.listentime.ui.components.EmptyState
import io.github.marckuku.listentime.ui.components.SectionHeader
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** The tabs, in the order they are shown. */
private val SearchTabs = listOf(SearchKind.All, SearchKind.Album, SearchKind.Track, SearchKind.Anchor)

@StringRes
private fun SearchKind.label(): Int = when (this) {
    SearchKind.All -> R.string.search_kind_all
    SearchKind.Album -> R.string.search_kind_album
    SearchKind.Track -> R.string.search_kind_track
    SearchKind.Anchor -> R.string.search_kind_anchor
}

@Composable
fun SearchScreen(viewModel: SearchViewModel, onOpenAlbum: (String) -> Unit = {}, onOpenAnchor: (String) -> Unit = {}, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadHotWords() }
    SearchContent(
        state, onBack, viewModel::submit, viewModel::clear, viewModel::dismissInvalid,
        viewModel::selectKind, viewModel::loadMore, viewModel::retry, onOpenAlbum, onOpenAnchor,
        viewModel::removeHistory, viewModel::clearHistory,
    )
}

@Composable
internal fun SearchContent(
    state: SearchState,
    onBack: () -> Unit,
    onSubmit: (String) -> Unit,
    onClear: () -> Unit,
    onEdit: () -> Unit,
    onSelectKind: (SearchKind) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: (SearchKind) -> Unit,
    onOpenAlbum: (String) -> Unit = {},
    onOpenAnchor: (String) -> Unit = {},
    onRemoveHistory: (String) -> Unit = {},
    onClearHistory: () -> Unit = {},
) {
    val query = rememberTextFieldState()
    val focus = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    fun submit(text: String) {
        focus.clearFocus()
        onSubmit(text)
    }
    LaunchedEffect(Unit) { if (state.keyword == null && query.text.isEmpty()) focusRequester.requestFocus() }
    // The warning goes away as soon as the text changes.
    LaunchedEffect(state.invalid) {
        if (state.invalid) {
            snapshotFlow { query.text.toString() }.drop(1).first()
            onEdit()
        }
    }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
        SearchFieldRow(query, focusRequester, state.invalid, R.string.search_hint, onBack, onClear, ::submit)
        if (state.keyword == null) {
            Suggestions(
                state.history, state.hotWords, hotLoading = !state.hotWordsSettled && state.hotWords.isEmpty(),
                onPick = {
                    query.setTextAndPlaceCursorAtEnd(it)
                    submit(it)
                },
                onRemove = onRemoveHistory, onClear = onClearHistory,
            )
        } else {
            Results(state, onSelectKind, onLoadMore, onRetry, onOpenAlbum, onOpenAnchor)
        }
    }
}

/** Back, unified global [XmTextField] search input with animated clear button, and Search action; shared across modules. */
@Composable
internal fun SearchFieldRow(
    query: TextFieldState,
    focusRequester: FocusRequester,
    invalid: Boolean,
    @StringRes hint: Int,
    onBack: () -> Unit,
    onClear: () -> Unit,
    submit: (String) -> Unit,
) {
    val topOffset = xmTextFieldLabelTopOffset(XmFieldSize.Compact)
    val controlHeight = xmTextFieldSingleLineContainerHeight(XmFieldSize.Compact)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .padding(top = topOffset)
                .height(controlHeight),
            contentAlignment = Alignment.Center,
        ) {
            IconButton(onClick = onBack) {
                Icon(XmIcons.Outlined.ArrowBack, stringResource(R.string.action_back))
            }
        }
        XmTextField(
            state = query,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester),
            label = stringResource(hint),
            leadingIcon = XmIcons.Outlined.Search,
            isError = invalid,
            supportingText = if (invalid) stringResource(R.string.search_invalid) else null,
            imeAction = ImeAction.Search,
            onImeAction = { submit(query.text.toString()) },
            onClear = {
                onClear()
                focusRequester.requestFocus()
            },
            size = XmFieldSize.Compact,
        )
        Box(
            modifier = Modifier
                .padding(top = topOffset)
                .height(controlHeight),
            contentAlignment = Alignment.Center,
        ) {
            TopGlassIconButton(
                icon = XmIcons.Outlined.Search,
                contentDescription = stringResource(R.string.search_submit),
                onClick = { submit(query.text.toString()) },
            )
        }
    }
}

private val ChipHeight = 32.dp
private val ChipGap = 8.dp
private const val HotPlaceholders = 8

/** Before a search: this device's history on top, then the popular searches as a ranked list; the two scroll together. */
@Composable
internal fun Suggestions(
    history: List<String>,
    hotWords: List<HotWord>,
    hotLoading: Boolean,
    onPick: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClear: () -> Unit,
) {
    if (history.isEmpty() && hotWords.isEmpty() && !hotLoading) return Message(R.string.search_prompt)
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val bottomClearance = rememberBottomBarClearance()
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val edgeState = rememberLazyListState()
        LazyColumn(Modifier.widthIn(max = XmLayout.ContentWidth).fillMaxSize().softScrollEdges(edgeState), state = edgeState, contentPadding = PaddingValues(bottom = bottomClearance)) {
            if (history.isNotEmpty()) {
                item(key = "history-head") {
                    SectionHead(R.string.search_history) {
                        IconButton({ confirmClear = true }) {
                            Icon(XmIcons.Outlined.Delete, stringResource(R.string.search_history_clear))
                        }
                    }
                }
                item(key = "history") { HistoryChips(history, onPick, onRemove) }
            }
            if (hotLoading || hotWords.isNotEmpty()) {
                item(key = "hot-head") { SectionHead(R.string.search_hot) }
                if (hotLoading) {
                    items(HotPlaceholders, key = { "hot-placeholder-$it" }) { HotWordPlaceholder() }
                } else {
                    // The same word can be listed twice, so rows are keyed by rank.
                    itemsIndexed(hotWords, key = { index, _ -> "hot-$index" }) { index, word ->
                        Column(Modifier.fillMaxWidth()) {
                            HotWordRow(index + 1, word.display) { onPick(word.word) }
                            if (index < hotWords.lastIndex) {
                                MediaHairlineDivider(startIndent = 48.dp)
                            }
                        }
                    }
                }
            }
        }
    }
    if (confirmClear) {
        XmAlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.search_history_clear_title)) },
            confirmButton = {
                TextButton({ confirmClear = false; onClear() }) { Text(stringResource(R.string.history_clear_confirm)) }
            },
            dismissButton = { TextButton({ confirmClear = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun SectionHead(@StringRes title: Int, action: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 48.dp).padding(start = XmLayout.PagePadding, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(title),
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
            fontWeight = FontWeight.SemiBold,
        )
        action()
    }
}

/** One line of keywords; the arrow at its end opens the rest. A long press removes a keyword. */
@Composable
private fun HistoryChips(history: List<String>, onPick: (String) -> Unit, onRemove: (String) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val palette = rememberSettingsSplicedPalette()
    CollapsibleChipRows(
        expanded,
        Modifier.fillMaxWidth().padding(horizontal = XmLayout.PagePadding)
            .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec()),
        toggle = {
            Box(
                modifier = Modifier
                    .size(ChipHeight)
                    .clip(CircleShape)
                    .background(palette.cardSurface)
                    .quietClickable(role = Role.Button) { expanded = !expanded },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (expanded) XmIcons.Filled.KeyboardArrowUp else XmIcons.Filled.KeyboardArrowDown,
                    stringResource(if (expanded) R.string.search_history_collapse else R.string.search_history_expand),
                    Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) {
        history.forEach { keyword ->
            HistoryChip(keyword, onClick = { onPick(keyword) }) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onRemove(keyword)
            }
        }
    }
}

@Composable
private fun HistoryChip(keyword: String, onClick: () -> Unit, onLongClick: () -> Unit) {
    val palette = rememberSettingsSplicedPalette()
    Box(
        Modifier
            .clip(CircleShape)
            .background(palette.cardSurface)
            .quietClickable(
                role = Role.Button,
                onClickLabel = null,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .height(ChipHeight)
            .widthIn(max = 200.dp)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            keyword,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Chips in rows. Collapsed, only the first row shows, with [toggle] at its end; expanded, every row shows and [toggle]
 * ends the last one. When everything fits on one row there is no [toggle].
 */
@Composable
private fun CollapsibleChipRows(
    expanded: Boolean,
    modifier: Modifier,
    toggle: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Layout(listOf(content, toggle), modifier) { (chipMeasurables, toggleMeasurables), constraints ->
        val gap = ChipGap.roundToPx()
        val width = constraints.maxWidth
        val switch = toggleMeasurables.first().measure(Constraints())
        val chips = chipMeasurables.map { it.measure(Constraints(maxWidth = (width - switch.width - gap).coerceAtLeast(0))) }
        fun span(line: List<Int>) = line.sumOf { chips[it].width } + gap * (line.size - 1)
        fun lines(firstWidth: Int): List<List<Int>> {
            val result = mutableListOf<MutableList<Int>>()
            chips.indices.forEach { index ->
                val line = result.lastOrNull()
                val room = if (result.size <= 1) firstWidth else width
                if (line != null && span(line) + gap + chips[index].width <= room) line += index else result += mutableListOf(index)
            }
            return result
        }
        val all = lines(width)
        val overflowing = all.size > 1
        val shown = if (overflowing && !expanded) lines(width - switch.width - gap).take(1) else all
        val switchRow = when {
            !overflowing -> -1
            !expanded -> 0
            span(shown.last()) + gap + switch.width <= width -> shown.size - 1
            else -> shown.size
        }
        val rowHeight = maxOf(chips.maxOfOrNull { it.height } ?: 0, switch.height)
        val rows = maxOf(shown.size, switchRow + 1)
        layout(width, (rows * rowHeight + (rows - 1) * gap).coerceAtLeast(0)) {
            shown.forEachIndexed { row, line ->
                var x = 0
                val y = row * (rowHeight + gap)
                line.forEach {
                    chips[it].placeRelative(x, y + (rowHeight - chips[it].height) / 2)
                    x += chips[it].width + gap
                }
            }
            if (switchRow >= 0) {
                switch.placeRelative(width - switch.width, switchRow * (rowHeight + gap) + (rowHeight - switch.height) / 2)
            }
        }
    }
}

/** A popular search with its rank; the top three stand out in the accent colour. */
@Composable
private fun HotWordRow(rank: Int, text: String, onClick: () -> Unit) {
    val top = rank <= 3
    Row(
        Modifier.fillMaxWidth().quietClickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = XmLayout.PagePadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            rank.toString(),
            Modifier.width(32.dp),
            style = MaterialTheme.typography.titleMedium.tabular(),
            fontWeight = if (top) FontWeight.Bold else FontWeight.Medium,
            color = if (top) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text,
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
            fontWeight = if (top) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HotWordPlaceholder() {
    Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = XmLayout.PagePadding), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 16.dp, height = 16.dp).skeleton())
        Spacer(Modifier.width(16.dp))
        Box(Modifier.fillMaxWidth(0.5f).height(14.dp).skeleton())
    }
}

@Composable
private fun ColumnScope.Results(
    state: SearchState,
    onSelectKind: (SearchKind) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: (SearchKind) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenAnchor: (String) -> Unit,
) {
    val pager = rememberPagerState(SearchTabs.indexOf(state.kind)) { SearchTabs.size }
    val scope = rememberCoroutineScope()
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.collect { onSelectKind(SearchTabs[it]) } }
    fun show(kind: SearchKind) {
        scope.launch { pager.animateScrollToPage(SearchTabs.indexOf(kind)) }
    }
    DetailTabs(pager, SearchTabs.map { it.label() })
    SettlingPager(pager, Modifier.weight(1f).fillMaxWidth(), key = { SearchTabs[it].code }) { index ->
        val kind = SearchTabs[index]
        ResultPane(kind, state.results[kind], ::show, onLoadMore, { onRetry(kind) }, onOpenAlbum, onOpenAnchor)
    }
}

@Composable
private fun ResultPane(
    kind: SearchKind,
    result: SearchResult?,
    onMore: (SearchKind) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenAnchor: (String) -> Unit,
) {
    when {
        result == null || (!result.loaded && result.errorCode == null) -> ListSkeleton()
        !result.loaded -> ErrorState(result.errorCode.orEmpty(), onRetry)
        result.empty -> Message(R.string.search_empty)
        else -> ResultList(kind, result, onMore, onLoadMore, onRetry, onOpenAlbum, onOpenAnchor)
    }
}

@Composable
private fun ResultList(
    kind: SearchKind,
    result: SearchResult,
    onMore: (SearchKind) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenAnchor: (String) -> Unit,
) {
    val listState = rememberLazyListState()
    val bottomClearance = rememberBottomBarClearance()
    if (kind != SearchKind.All) {
        // Ask for the next page when the end is a few rows away; runs again whenever a page lands.
        LoadMoreEffect({ listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }, { listState.layoutInfo.totalItemsCount },
            listState, result.page, result.loading, onLoadMore = onLoadMore)
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(Modifier.widthIn(max = XmLayout.ContentWidth).fillMaxSize().softScrollEdges(listState), listState, contentPadding = PaddingValues(bottom = bottomClearance)) {
            if (kind == SearchKind.All) {
                anchors(result.anchors, result.totals[SearchKind.Anchor] ?: 0, onMore, onOpenAnchor)
                albums(result.albums, result.totals[SearchKind.Album] ?: 0, onMore, onOpenAlbum)
                tracks(result.tracks, result.totals[SearchKind.Track] ?: 0, onMore, onOpenAlbum)
            } else {
                itemsIndexed(result.anchors, key = { _, it -> "anchor-" + it.uid }) { index, anchor ->
                    Column(Modifier.fillMaxWidth()) {
                        AnchorRow(anchor) { onOpenAnchor(anchor.uid) }
                        if (index < result.anchors.lastIndex) MediaHairlineDivider(startIndent = AnchorRowDividerIndent)
                    }
                }
                itemsIndexed(result.albums, key = { _, it -> "album-" + it.id }) { index, album ->
                    Column(Modifier.fillMaxWidth()) {
                        AlbumRow(album) { onOpenAlbum(album.id) }
                        if (index < result.albums.lastIndex) MediaHairlineDivider(startIndent = AlbumRowDividerIndent)
                    }
                }
                itemsIndexed(result.tracks, key = { _, it -> "track-" + it.id }) { index, track ->
                    Column(Modifier.fillMaxWidth()) {
                        TrackRow(track, onClick = openAlbum(track, onOpenAlbum))
                        if (index < result.tracks.lastIndex) MediaHairlineDivider(startIndent = TrackRowDividerIndent)
                    }
                }
                item(key = "footer") { PagingFooter(result.loading, result.errorCode != null, result.hasMore, onRetry) }
            }
        }
    }
}

private fun LazyListScope.anchors(rows: List<AnchorProfile>, total: Int, onMore: (SearchKind) -> Unit, onOpenAnchor: (String) -> Unit) {
    if (rows.isEmpty()) return
    item(key = "head-anchor") { ResultHeader(R.string.search_kind_anchor, total > rows.size) { onMore(SearchKind.Anchor) } }
    itemsIndexed(rows, key = { _, it -> "anchor-" + it.uid }) { index, anchor ->
        Column(Modifier.fillMaxWidth()) {
            AnchorRow(anchor) { onOpenAnchor(anchor.uid) }
            if (index < rows.lastIndex) MediaHairlineDivider(startIndent = AnchorRowDividerIndent)
        }
    }
}

private fun LazyListScope.albums(rows: List<Album>, total: Int, onMore: (SearchKind) -> Unit, onOpenAlbum: (String) -> Unit) {
    if (rows.isEmpty()) return
    item(key = "head-album") { ResultHeader(R.string.search_kind_album, total > rows.size) { onMore(SearchKind.Album) } }
    itemsIndexed(rows, key = { _, it -> "album-" + it.id }) { index, album ->
        Column(Modifier.fillMaxWidth()) {
            AlbumRow(album) { onOpenAlbum(album.id) }
            if (index < rows.lastIndex) MediaHairlineDivider(startIndent = AlbumRowDividerIndent)
        }
    }
}

private fun LazyListScope.tracks(rows: List<Track>, total: Int, onMore: (SearchKind) -> Unit, onOpenAlbum: (String) -> Unit) {
    if (rows.isEmpty()) return
    item(key = "head-track") { ResultHeader(R.string.search_kind_track, total > rows.size) { onMore(SearchKind.Track) } }
    itemsIndexed(rows, key = { _, it -> "track-" + it.id }) { index, track ->
        Column(Modifier.fillMaxWidth()) {
            TrackRow(track, onClick = openAlbum(track, onOpenAlbum))
            if (index < rows.lastIndex) MediaHairlineDivider(startIndent = TrackRowDividerIndent)
        }
    }
}

/** A found sound opens the album it belongs to; without one there is nothing to open. */
private fun openAlbum(track: Track, onOpenAlbum: (String) -> Unit): (() -> Unit)? =
    if (track.albumId.isEmpty()) null else ({ onOpenAlbum(track.albumId) })

@Composable
private fun ResultHeader(@StringRes title: Int, hasMore: Boolean, onMore: () -> Unit) {
    SectionHeader(
        stringResource(title),
        actionLabel = if (hasMore) stringResource(R.string.search_more) else null,
        onAction = if (hasMore) onMore else null,
    )
}

@Composable
private fun Message(@StringRes text: Int) {
    EmptyState(text = stringResource(text))
}

private val sampleAlbums = (1..3).map { Album("a$it", "Album $it", "Anchor $it", "", null, 40 * it) }
private val sampleTracks = (1..3).map { Track("t$it", "Sound $it", "Anchor", "Album $it", "a$it", 75.0 * it) }
private val sampleAnchors = listOf(AnchorProfile("u1", "Anchor One", verified = true, intro = "A short line about this anchor.", fans = 123_456, albums = 4, tracks = 90))

@XmPreviews
@Composable
private fun SearchResultsPreview() = XmPreview {
    SearchContent(
        SearchState(
            hotWords = listOf(HotWord("a", "Hot")), keyword = "q",
            results = mapOf(SearchKind.All to SearchResult(sampleAlbums, sampleTracks, sampleAnchors, mapOf(SearchKind.Album to 30), page = 1)),
        ),
        {}, {}, {}, {}, {}, {}, {},
    )
}

@XmPreviews
@Composable
private fun SearchIdlePreview() = XmPreview {
    SearchContent(
        SearchState(
            hotWords = (1..12).map { HotWord("w$it", "Popular search $it") }, hotWordsSettled = true,
            history = listOf("Mystery", "A rather long keyword", "History", "Sci-fi", "Comedy", "Audiobook"),
        ),
        {}, {}, {}, {}, {}, {}, {},
    )
}
