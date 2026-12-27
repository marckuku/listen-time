@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.marckuku.listentime.ui.screens

import io.github.marckuku.listentime.ui.components.softPanelEdges
import androidx.compose.foundation.lazy.rememberLazyListState
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import coil3.compose.AsyncImage
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.book.BookManager
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.XmShadowLevel
import io.github.marckuku.listentime.core.designsystem.xmShadow
import io.github.marckuku.listentime.core.book.model.BookJson
import io.github.marckuku.listentime.core.book.model.SearchBook
import io.github.marckuku.listentime.ui.components.FloatingSheet
import io.github.marckuku.listentime.ui.components.FloatingSheetHeader
import io.github.marckuku.listentime.ui.components.LocalAppSnackbar
import io.github.marckuku.listentime.ui.components.animateUiColor
import io.github.marckuku.listentime.ui.components.pressable
import io.github.marckuku.listentime.ui.components.quietClickable
import io.github.marckuku.listentime.ui.components.quietSelectable
import io.github.marckuku.listentime.ui.components.sheetRaisedSurfaceColor
import io.github.marckuku.listentime.ui.icons.XmIcons
import kotlin.math.roundToInt

private data class BookCoverPalette(
    val bgTop: Color,
    val bgBottom: Color,
    val ink: Color,
    val sub: Color,
    val accent: Color,
    val watermark: Color,
    val glow: Color,
    val edge: Color,
)

private val BookCoverLightPalettes = listOf(
    // 竹影浅青
    BookCoverPalette(
        bgTop = Color(0xFFEAF3EE), bgBottom = Color(0xFFDCEBE3),
        ink = Color(0xFF1D372C), sub = Color(0x9E1D372C),
        accent = Color(0xFF2D8A68), watermark = Color(0x121D372C),
        glow = Color(0xADFFFFFF), edge = Color(0x262D644E),
    ),
    // 宣纸暖白
    BookCoverPalette(
        bgTop = Color(0xFFF7F2E8), bgBottom = Color(0xFFEDE4D4),
        ink = Color(0xFF32281F), sub = Color(0x9932281F),
        accent = Color(0xFFB0784E), watermark = Color(0x124E3824),
        glow = Color(0xB8FFFFFF), edge = Color(0x29786048),
    ),
    // 月白雾蓝
    BookCoverPalette(
        bgTop = Color(0xFFECF2F8), bgBottom = Color(0xFFDDE7F2),
        ink = Color(0xFF213346), sub = Color(0x99213346),
        accent = Color(0xFF4B7AA3), watermark = Color(0x1221374E),
        glow = Color(0xB3FFFFFF), edge = Color(0x263C5C7C),
    ),
    // 杏粉陶纸
    BookCoverPalette(
        bgTop = Color(0xFFF8EFEA), bgBottom = Color(0xFFEFE1D9),
        ink = Color(0xFF442C24), sub = Color(0x99442C24),
        accent = Color(0xFFB96B52), watermark = Color(0x125C3226),
        glow = Color(0xB3FFFFFF), edge = Color(0x26885848),
    ),
    // 暮烟浅紫
    BookCoverPalette(
        bgTop = Color(0xFFF1EEF8), bgBottom = Color(0xFFE4DFF0),
        ink = Color(0xFF312944), sub = Color(0x99312944),
        accent = Color(0xFF7A66A6), watermark = Color(0x123C2E5C),
        glow = Color(0xB3FFFFFF), edge = Color(0x26605084),
    ),
    // 青瓷雾绿
    BookCoverPalette(
        bgTop = Color(0xFFE8F4F3), bgBottom = Color(0xFFD8EAE8),
        ink = Color(0xFF1D3939), sub = Color(0x991D3939),
        accent = Color(0xFF2D8582), watermark = Color(0x121C4242),
        glow = Color(0xADFFFFFF), edge = Color(0x26306868),
    ),
    // 麦芽浅驼
    BookCoverPalette(
        bgTop = Color(0xFFF5F0E4), bgBottom = Color(0xFFEAE0CD),
        ink = Color(0xFF3B3123), sub = Color(0x993B3123),
        accent = Color(0xFF9E7F4E), watermark = Color(0x12544226),
        glow = Color(0xB3FFFFFF), edge = Color(0x297E6846),
    ),
    // 云灰素纸
    BookCoverPalette(
        bgTop = Color(0xFFF0F3F5), bgBottom = Color(0xFFE3E8EC),
        ink = Color(0xFF2A323A), sub = Color(0x992A323A),
        accent = Color(0xFF5B6E82), watermark = Color(0x112A3644),
        glow = Color(0xB8FFFFFF), edge = Color(0x26546270),
    ),
)

private val BookCoverDarkPalettes = listOf(
    // 松烟青（深）
    BookCoverPalette(
        bgTop = Color(0xFF1E2F28), bgBottom = Color(0xFF15221D),
        ink = Color(0xFFE4F0EA), sub = Color(0xA8E4F0EA),
        accent = Color(0xFF68CCA0), watermark = Color(0x13AAEBCD),
        glow = Color(0x2468CCA0), edge = Color(0x218CD2B4),
    ),
    // 暖墨宣纸（深）
    BookCoverPalette(
        bgTop = Color(0xFF2D2722), bgBottom = Color(0xFF211C18),
        ink = Color(0xFFF0E9DE), sub = Color(0xA8F0E9DE),
        accent = Color(0xFFD8A679), watermark = Color(0x13F5DCBE),
        glow = Color(0x21D8A679), edge = Color(0x1FDCC3A5),
    ),
    // 夜雾蓝（深）
    BookCoverPalette(
        bgTop = Color(0xFF202A36), bgBottom = Color(0xFF161E28),
        ink = Color(0xFFE6EEF6), sub = Color(0xA8E6EEF6),
        accent = Color(0xFF84B4DC), watermark = Color(0x13AFD2F5),
        glow = Color(0x2484B4DC), edge = Color(0x21A0C3E6),
    ),
    // 陶土褐（深）
    BookCoverPalette(
        bgTop = Color(0xFF332420), bgBottom = Color(0xFF251A17),
        ink = Color(0xFFF4EAE4), sub = Color(0xA8F4EAE4),
        accent = Color(0xFFDF977E), watermark = Color(0x13F5C3AF),
        glow = Color(0x24DF977E), edge = Color(0x1FE1B4A5),
    ),
    // 暮烟紫（深）
    BookCoverPalette(
        bgTop = Color(0xFF2A2535), bgBottom = Color(0xFF1E1A27),
        ink = Color(0xFFECE8F6), sub = Color(0xA8ECE8F6),
        accent = Color(0xFFB39EE0), watermark = Color(0x13CDBEF5),
        glow = Color(0x24B39EE0), edge = Color(0x21BEAFE6),
    ),
    // 青黛碧（深）
    BookCoverPalette(
        bgTop = Color(0xFF1C2E2F), bgBottom = Color(0xFF142122),
        ink = Color(0xFFE3F0F0), sub = Color(0xA8E3F0F0),
        accent = Color(0xFF6DC6C2), watermark = Color(0x13A5E6E4),
        glow = Color(0x246DC6C2), edge = Color(0x2191D2D0),
    ),
    // 胡桃驼（深）
    BookCoverPalette(
        bgTop = Color(0xFF2E2921), bgBottom = Color(0xFF211D17),
        ink = Color(0xFFF1EAE0), sub = Color(0xA8F1EAE0),
        accent = Color(0xFFCAAE7B), watermark = Color(0x13EBD7AF),
        glow = Color(0x21CAAE7B), edge = Color(0x1FD7C39B),
    ),
    // 岩灰蓝（深）
    BookCoverPalette(
        bgTop = Color(0xFF252A30), bgBottom = Color(0xFF1B1F24),
        ink = Color(0xFFE9EEF2), sub = Color(0xA8E9EEF2),
        accent = Color(0xFF96AABF), watermark = Color(0x13C3D2E1),
        glow = Color(0x2196AABF), edge = Color(0x21AFBECB),
    ),
)

/**
 * Editorial portrait book cover with soft paper (light) / mineral dark-paper (dark) fallback,
 * subtle physical spine crease and oversized letterpress first-character watermark.
 */
@Composable
internal fun BookCover(
    title: String,
    coverUrl: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp,
    elevation: Dp = 2.dp,
    author: String? = null,
    formatTag: String? = null,
    @Suppress("UNUSED_PARAMETER") fallbackTopPadding: Dp = 0.dp,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val shape = RoundedCornerShape(cornerRadius)
    val palette = remember(title, isDark) {
        val list = if (isDark) BookCoverDarkPalettes else BookCoverLightPalettes
        list[title.hashCode().mod(list.size)]
    }
    val watermarkChar = remember(title) {
        title.trim().firstOrNull()?.toString().orEmpty()
    }

    BoxWithConstraints(
        modifier = modifier
            .then(
                if (elevation > 0.dp) {
                    Modifier.xmShadow(
                        level = if (elevation >= 4.dp) XmShadowLevel.Hero else XmShadowLevel.Subtle,
                        shape = shape,
                        darkOverride = isDark,
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(Brush.linearGradient(listOf(palette.bgTop, palette.bgBottom)))
            .border(BorderStroke(0.6.dp, palette.edge), shape),
    ) {
        val compact = maxWidth < 72.dp

        // Subtle luminous top-right wash & right page edge highlight.
        Box(
            Modifier
                .matchParentSize()
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.glow, Color.Transparent),
                            center = Offset(size.width * 0.86f, size.height * 0.12f),
                            radius = size.maxDimension * 0.62f,
                        ),
                    )
                    drawLine(
                        color = Color.White.copy(alpha = if (isDark) 0.08f else 0.22f),
                        start = Offset(size.width - 0.75.dp.toPx(), 0f),
                        end = Offset(size.width - 0.75.dp.toPx(), size.height),
                        strokeWidth = 1.dp.toPx(),
                    )
                },
        )

        // Subtle oversized letterpress watermark bled softly at bottom-right.
        if (watermarkChar.isNotEmpty()) {
            Text(
                text = watermarkChar,
                fontSize = if (compact) 46.sp else 84.sp,
                lineHeight = if (compact) 46.sp else 84.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Serif,
                color = palette.watermark,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = if (compact) 5.dp else 8.dp, y = if (compact) 11.dp else 18.dp),
            )
        }

        // Physical book spine crease on the left edge.
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(if (compact) 5.dp else 7.dp)
                .background(
                    Brush.horizontalGradient(
                        0.0f to (if (isDark) Color.Black.copy(alpha = 0.28f) else Color(0x1A403628)),
                        0.55f to (if (isDark) Color.Black.copy(alpha = 0.08f) else Color(0x06403628)),
                        0.66f to Color.White.copy(alpha = if (isDark) 0.15f else 0.78f),
                        0.80f to Color.White.copy(alpha = if (isDark) 0.04f else 0.22f),
                        1.0f to Color.Transparent,
                    ),
                ),
        )

        if (compact) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 9.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 1.24.em),
                    autoSize = TextAutoSize.StepBased(minFontSize = 8.5.sp, maxFontSize = 11.sp),
                    fontWeight = FontWeight.Bold,
                    color = palette.ink,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(lineHeight = 1.28.em),
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 11.sp,
                            maxFontSize = if (title.length > 5) 13.5.sp else 15.sp,
                        ),
                        fontWeight = FontWeight.Bold,
                        color = palette.ink,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(7.dp))
                    Box(
                        Modifier
                            .size(width = 16.dp, height = 2.dp)
                            .clip(CircleShape)
                            .background(palette.accent.copy(alpha = 0.85f)),
                    )
                }

                val cleanAuthor = author?.trim().orEmpty()
                val cleanTag = formatTag?.trim().orEmpty()
                if (cleanAuthor.isNotEmpty() || cleanTag.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            text = cleanAuthor,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = palette.sub,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (cleanTag.isNotEmpty()) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = cleanTag,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 0.05.em,
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = palette.sub.copy(alpha = 0.72f),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        if (!coverUrl.isNullOrBlank()) {
            AsyncImage(
                model = coverUrl,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

internal fun encodeBookRoute(book: Book): String =
    BookJson.encodeToString(Book.serializer(), book.snapshot())

internal fun decodeBookRoute(raw: String): Book? =
    runCatching { BookJson.decodeFromString(Book.serializer(), raw) }.getOrNull()

/**
 * Reusable modal sheet for switching a book to another matching book source.
 * Persists the discovered source list per book until the user explicitly taps refresh.
 */
@Composable
internal fun BookSwitchSourceSheet(
    book: Book,
    bookManager: BookManager,
    switching: Boolean,
    initialOrigins: List<SearchBook> = emptyList(),
    onSelect: (SearchBook) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialMerged = remember(book.bookUrl, book.name, book.author, initialOrigins) {
        val merged = LinkedHashMap<String, SearchBook>()
        bookManager.getSavedSwitchSources(book).forEach { merged["${it.origin}|${it.bookUrl}"] = it }
        initialOrigins.forEach { merged["${it.origin}|${it.bookUrl}"] = it }
        val list = merged.values.toList()
        if (initialOrigins.isNotEmpty() && list.isNotEmpty()) {
            bookManager.saveSwitchSources(book, list)
        }
        list
    }
    var candidates by remember(book.bookUrl, book.name, book.author) { mutableStateOf(initialMerged) }
    var searching by remember(book.bookUrl, book.name, book.author) { mutableStateOf(initialMerged.isEmpty()) }
    var refreshNonce by remember(book.bookUrl, book.name, book.author) { mutableIntStateOf(0) }

    LaunchedEffect(book.bookUrl, book.name, book.author, refreshNonce) {
        val isManualRefresh = refreshNonce > 0
        if (!isManualRefresh && candidates.isNotEmpty()) {
            searching = false
            return@LaunchedEffect
        }
        searching = true
        val previous = candidates
        val currentEntry = previous.firstOrNull { it.origin == book.origin && it.bookUrl == book.bookUrl }
        val fresh = LinkedHashMap<String, SearchBook>()
        try {
            runCatching {
                bookManager.findSwitchSources(book).collect { list ->
                    var changed = false
                    for (item in list) {
                        val key = "${item.origin}|${item.bookUrl}"
                        if (fresh.put(key, item) != item) changed = true
                    }
                    if (changed && fresh.isNotEmpty()) {
                        val snap = buildList(fresh.size + 1) {
                            addAll(fresh.values)
                            if (currentEntry != null && fresh.values.none { it.origin == book.origin && it.bookUrl == book.bookUrl }) {
                                add(currentEntry)
                            }
                        }
                        candidates = snap
                        // Persist incrementally as matches arrive so closing early never loses discovered sources.
                        bookManager.saveSwitchSources(book, snap)
                    }
                }
            }
        } finally {
            if (fresh.isNotEmpty()) {
                val finalList = buildList(fresh.size + 1) {
                    addAll(fresh.values)
                    if (currentEntry != null && fresh.values.none { it.origin == book.origin && it.bookUrl == book.bookUrl }) {
                        add(currentEntry)
                    }
                }
                candidates = finalList
                bookManager.saveSwitchSources(book, finalList)
            } else if (isManualRefresh && previous.isNotEmpty()) {
                // Keep existing saved list if a manual refresh returned nothing (e.g. temporary network issue).
                candidates = previous
            }
            searching = false
        }
    }

    BookPanelSheet(onDismiss = onDismiss) {
        val supporting = if (candidates.isNotEmpty()) {
            "${book.name} · ${stringResource(R.string.book_search_source_count, candidates.size)}"
        } else {
            book.name
        }
        BookCompactHeader(
            title = stringResource(R.string.book_switch_source),
            supporting = supporting,
            action = {
                IconButton(
                    onClick = { refreshNonce++ },
                    enabled = !searching && !switching,
                ) {
                    Icon(
                        XmIcons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.book_switch_source_refresh),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (searching || switching) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape),
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                )
            }
            if (!searching && candidates.isEmpty()) {
                BookPanelCard {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.book_switch_source_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                BookPanelCard(contentPadding = PaddingValues(vertical = 6.dp)) {
                    val edgeState = rememberLazyListState()
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp).softPanelEdges(edgeState), state = edgeState,
                    ) {
                        items(candidates, key = { "${it.origin}|${it.bookUrl}" }) { item ->
                            val isCurrent = item.origin == book.origin && item.bookUrl == book.bookUrl
                            val sub = item.latestChapterTitle?.takeIf { it.isNotBlank() }
                                ?: item.author.takeIf { it.isNotBlank() }
                            val colors = MaterialTheme.colorScheme
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isCurrent) colors.primaryContainer.copy(alpha = 0.72f) else Color.Transparent)
                                    .quietClickable(enabled = !switching && !isCurrent) { onSelect(item) }
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = item.originName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isCurrent) colors.onPrimaryContainer else colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (sub != null) {
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isCurrent) colors.onPrimaryContainer.copy(alpha = 0.76f) else colors.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                when {
                                    isCurrent -> Icon(
                                        XmIcons.Outlined.Check,
                                        contentDescription = stringResource(R.string.book_switch_source_current),
                                        tint = colors.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    switching -> CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                    else -> Icon(
                                        XmIcons.Outlined.ChevronRight,
                                        contentDescription = null,
                                        tint = colors.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            if (item != candidates.lastOrNull()) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = colors.outlineVariant.copy(alpha = 0.35f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChapterRow(
    chapter: BookChapter,
    current: Boolean,
    cached: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val rowBg = if (current) colors.primary.copy(alpha = 0.06f) else Color.Transparent
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowBg)
                .quietClickable(enabled = !chapter.isVolume, onClick = onClick)
                .heightIn(min = if (chapter.isVolume) 44.dp else 50.dp)
                .padding(horizontal = 20.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (current && !chapter.isVolume) {
                Box(
                    modifier = Modifier
                        .size(width = 3.dp, height = 16.dp)
                        .clip(RoundedCornerShape(1.5.dp))
                        .background(colors.primary),
                )
            }
            Text(
                chapter.title,
                style = if (chapter.isVolume) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyLarge,
                fontWeight = if (current || chapter.isVolume) FontWeight.SemiBold else FontWeight.Normal,
                color = when {
                    current || chapter.isVolume -> colors.primary
                    else -> colors.onSurface
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (cached && !chapter.isVolume) {
                Surface(
                    color = if (current) colors.primary.copy(alpha = 0.12f) else colors.surfaceContainerHigh,
                    shape = CircleShape,
                ) {
                    Text(
                        text = stringResource(R.string.book_toc_cached),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (current) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 20.dp),
            thickness = 0.5.dp,
            color = colors.outlineVariant.copy(alpha = 0.25f),
        )
    }
}

@Composable
internal fun BookSheetHeader(
    title: String,
    supporting: String? = null,
    action: @Composable () -> Unit = {},
) {
    FloatingSheetHeader(
        title = title,
        supporting = supporting,
        action = action,
    )
}

internal data class BookSheetAction(
    val icon: ImageVector,
    val label: String,
    val highlighted: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * Floating rounded sheet delegating to the app-wide [FloatingSheet] shell so all sheets share identical geometry.
 */
@Composable
internal fun BookPanelSheet(
    onDismiss: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(start = 18.dp, top = 16.dp, end = 18.dp, bottom = 18.dp),
    verticalSpacing: Dp = 12.dp,
    scrollable: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    FloatingSheet(
        onDismiss = onDismiss,
        contentPadding = contentPadding,
        verticalSpacing = verticalSpacing,
        scrollable = scrollable,
    ) {
        content()
    }
}

/**
 * Clean raised surface card inside [BookPanelSheet].
 */
@Composable
internal fun BookPanelCard(
    modifier: Modifier = Modifier,
    color: Color = sheetRaisedSurfaceColor(),
    shape: Shape = RoundedCornerShape(18.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = shape,
        color = color,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
internal fun BookActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val bg = if (highlighted) colors.primary else colors.surfaceContainerHigh
    val fg = if (highlighted) colors.onPrimary else colors.onSurface
    Surface(
        modifier = modifier
            .heightIn(min = 66.dp)
            .pressable(onClick = onClick),
        shape = RoundedCornerShape(15.dp),
        color = bg,
        contentColor = fg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun BookActionRow(
    actions: List<BookSheetAction>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        actions.forEach { item ->
            BookActionTile(
                icon = item.icon,
                label = item.label,
                highlighted = item.highlighted,
                onClick = item.onClick,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Shared floating sheet for horizontal tile-based quick actions (source import, TTS import, etc.).
 */
@Composable
internal fun BookActionSheet(
    title: String,
    actions: List<BookSheetAction>,
    onDismiss: () -> Unit,
    supporting: String? = null,
    headerAction: @Composable () -> Unit = {},
) {
    BookPanelSheet(onDismiss = onDismiss) {
        BookCompactHeader(title = title, supporting = supporting, action = headerAction)
        BookActionRow(actions = actions)
    }
}

/**
 * Unified floating sheet header (`titleLarge` SemiBold + trailing dismiss button) matching Player sheets.
 */
@Composable
internal fun BookCompactHeader(
    title: String,
    supporting: String? = null,
    action: @Composable () -> Unit = {},
) {
    FloatingSheetHeader(
        title = title,
        supporting = supporting,
        action = action,
    )
}

/**
 * Smooth rounded pill progress bar without Material 3's stop-indicator dot, matching [ReaderSlider]'s track.
 */
@Composable
internal fun BookPillProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 5.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = color.copy(alpha = 0.15f),
) {
    val context = LocalContext.current
    val animationsEnabled = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        }.getOrDefault(true)
    }
    val clamped = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastEffectsSpec() else snap(),
        label = "book_pill_progress",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor),
    ) {
        if (animated > 0.002f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

/**
 * Tonal rounded tile selector matching `ReaderChoices` in reader settings (no harsh borders).
 */
@Composable
internal fun <T> BookChoiceTiles(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    icon: ((T) -> ImageVector)? = null,
    enabled: Boolean = true,
    onSelect: (T) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (option in options) {
            val active = option == selected
            val background = animateUiColor(if (active) colors.primary else colors.surfaceContainerHigh, "bookOptBg")
            val foreground = animateUiColor(if (active) colors.onPrimary else colors.onSurface, "bookOptFg")
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(background)
                    .quietSelectable(active, enabled = enabled, role = Role.RadioButton) { onSelect(option) }
                    .heightIn(min = 48.dp)
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            ) {
                if (icon != null) {
                    Icon(icon(option), contentDescription = null, modifier = Modifier.size(18.dp), tint = foreground)
                }
                Text(
                    text = label(option),
                    color = foreground,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Shared live registry of book cover root bounds so reader open/close can animate from/to the cover. */
internal val LocalBookCoverRegistry = staticCompositionLocalOf<MutableMap<String, Rect>?> { null }

/**
 * Full-screen host for [BookReaderScreen] that animates the live reader directly out of the tapped
 * book cover with a 3D spine-hinged hardcover opening/closing transition, keeping the underlying
 * bookshelf/detail page untouched so there is zero layout jump, zero reflow, and zero double animation.
 */
@Composable
internal fun BookReaderOverlayHost(
    book: Book,
    fallbackRect: Rect?,
    coverRegistry: Map<String, Rect>,
    useShelfAnchor: Boolean,
    closing: Boolean,
    onClosed: () -> Unit,
    content: @Composable (openSettled: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val animationsEnabled = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        }.getOrDefault(true)
    }
    // On large screens, use a calm scale-fade instead of stretching a small bookshelf cover across 12 inches.
    val allow3dCover = useShelfAnchor && !LocalWindowSpec.current.isDualPane
    // Lock the opening anchor only when opened directly from the bookshelf on compact/medium screens.
    val openAnchor = remember(book.bookUrl, fallbackRect, allow3dCover) {
        if (!allow3dCover) null
        else (fallbackRect ?: coverRegistry[book.bookUrl])?.takeIf { it.width > 1f && it.height > 1f }
    }
    val hasCoverAnchor = allow3dCover && openAnchor != null
    val progress = remember(book.bookUrl, useShelfAnchor) {
        Animatable(if (animationsEnabled) 0f else 1f)
    }
    var openSettled by remember(book.bookUrl, useShelfAnchor) { mutableStateOf(!animationsEnabled) }
    val readerSnackbar = remember { SnackbarHostState() }

    LaunchedEffect(book.bookUrl, useShelfAnchor) {
        if (progress.value < 1f) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = if (hasCoverAnchor) 380 else 220,
                    easing = FastOutSlowInEasing,
                ),
            )
        }
        openSettled = true
    }

    LaunchedEffect(closing) {
        if (!closing) return@LaunchedEffect
        val closeAnchor = if (allow3dCover) {
            (coverRegistry[book.bookUrl] ?: openAnchor)?.takeIf { it.width > 1f && it.height > 1f }
        } else {
            null
        }
        if (animationsEnabled) {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = if (closeAnchor != null) 320 else 180,
                    easing = FastOutSlowInEasing,
                ),
            )
        }
        onClosed()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val fullW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val fullH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        // Opening uses the locked original shelf slot; closing follows the book's updated shelf slot only when anchored.
        val anchor = if (!allow3dCover) null else {
            (if (closing) coverRegistry[book.bookUrl] ?: openAnchor else openAnchor)
                ?.takeIf { it.width > 1f && it.height > 1f }
        }
        val p = progress.value.coerceIn(0f, 1f)
        val animatingAnchored = (p < 0.999f || closing) && anchor != null
        val animatingPlain = (p < 0.999f || closing) && anchor == null

        if (animatingAnchored) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.34f * p)),
            )
        } else if (animatingPlain) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.16f * p)),
            )
        }

        val curLeft = if (animatingAnchored) lerp(anchor.left, 0f, p) else 0f
        val curTop = if (animatingAnchored) lerp(anchor.top, 0f, p) else 0f
        val curW = if (animatingAnchored) lerp(anchor.width, fullW, p).coerceAtLeast(1f) else fullW
        val curH = if (animatingAnchored) lerp(anchor.height, fullH, p).coerceAtLeast(1f) else fullH
        val sx = (curW / fullW).coerceIn(0.05f, 1f)
        val sy = (curH / fullH).coerceIn(0.05f, 1f)
        val curCorner = (8f * (1f - p)).dp

        // Always keep the live reader composable mounted at full screen size so pagination never reflows.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    when {
                        animatingAnchored -> Modifier.graphicsLayer {
                            transformOrigin = TransformOrigin(0f, 0f)
                            translationX = curLeft
                            translationY = curTop
                            scaleX = sx
                            scaleY = sy
                            clip = true
                            shape = RoundedCornerShape((curCorner.toPx() / sx.coerceAtLeast(0.15f)).coerceAtLeast(0f))
                            shadowElevation = 14.dp.toPx() * (1f - p * 0.65f)
                        }
                        animatingPlain -> Modifier.graphicsLayer {
                            val s = lerp(0.95f, 1f, p)
                            transformOrigin = TransformOrigin.Center
                            scaleX = s
                            scaleY = s
                            alpha = p
                        }
                        else -> Modifier
                    },
                ),
        ) {
            CompositionLocalProvider(LocalAppSnackbar provides readerSnackbar) {
                content(openSettled)
            }
            if (animatingAnchored) {
                // Soft inner spine crease shadow that lifts away as the cover opens.
                Box(
                    Modifier
                        .fillMaxHeight()
                        .width(32.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.24f * (1f - p)), Color.Transparent),
                            ),
                        ),
                )
            }
            if (animatingAnchored || animatingPlain) {
                // Swallow stray taps while opening/closing.
                Box(Modifier.fillMaxSize().pointerInput(Unit) {})
            }
            SnackbarHost(
                hostState = readerSnackbar,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(WindowInsets.safeDrawing.asPaddingValues()),
            )
        }

        // 3D hardcover hinged along the left spine edge: swings open on entry and shuts cleanly on exit.
        if (animatingAnchored) {
            val coverAlpha = (1f - ((p - 0.66f) / 0.24f)).coerceIn(0f, 1f)
            if (coverAlpha > 0.01f) {
                val widthDp = with(density) { curW.toDp() }
                val heightDp = with(density) { curH.toDp() }
                Box(
                    modifier = Modifier
                        .offset { IntOffset(curLeft.roundToInt(), curTop.roundToInt()) }
                        .size(widthDp, heightDp)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0f, 0.5f)
                            rotationY = -112f * p
                            cameraDistance = 28f * density.density
                            alpha = coverAlpha
                        },
                ) {
                    BookCover(
                        title = book.name,
                        coverUrl = book.displayCoverUrl,
                        author = book.author,
                        cornerRadius = curCorner,
                        elevation = 0.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                    // Subtle dynamic cover darkening as it turns away from the light.
                    Box(
                        Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(curCorner))
                            .background(Color.Black.copy(alpha = 0.22f * p)),
                    )
                }
            }
        }
    }
}
