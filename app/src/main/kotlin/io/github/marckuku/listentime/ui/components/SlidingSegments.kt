package io.github.marckuku.listentime.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** Pager gestures already supply a continuous position. Never animate that position a second time. */
@Composable
internal fun SlidingPagerTabs(pager: PagerState, labels: List<String>, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val animated = rememberAnimationsEnabled()
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    SlidingSegments(
        labels = labels,
        selected = pager.currentPage,
        modifier = modifier,
        pager = pager,
    ) { index ->
        scope.launch {
            if (animated) pager.animateScrollToPage(index, animationSpec = spec) else pager.scrollToPage(index)
        }
    }
}

/** Equal-width choices sharing one raised thumb, including the compact two-row quality picker. */
@Composable
internal fun SlidingSegments(
    labels: List<String>,
    selected: Int,
    modifier: Modifier = Modifier,
    columns: Int = labels.size,
    pager: PagerState? = null,
    onSelect: (Int) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val rows = labels.chunked(columns)
    val shape = if (rows.size == 1) CircleShape else RoundedCornerShape(18.dp)
    val thumbShape = if (rows.size == 1) CircleShape else RoundedCornerShape(14.dp)
    val height = with(LocalDensity.current) { maxOf(40.dp, MaterialTheme.typography.labelLarge.lineHeight.toDp() + 12.dp) }
    val spec = if (rememberAnimationsEnabled()) MaterialTheme.motionScheme.fastSpatialSpec<Float>() else snap()
    val x = if (pager == null) animateFloatAsState((selected % columns).toFloat(), spec, label = "segmentX") else null
    val y = if (rows.size > 1) animateFloatAsState((selected / columns).toFloat(), spec, label = "segmentY") else null
    fun column(): Float {
        val position = pager?.let { it.currentPage + it.currentPageOffsetFraction } ?: x?.value ?: 0f
        return position.coerceIn(0f, columns - 1f)
    }
    fun row() = (y?.value ?: 0f).coerceIn(0f, rows.size - 1f)

    Surface(modifier.fillMaxWidth(), shape = shape, color = scheme.surfaceContainerHigh) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(4.dp)) {
            val width = maxWidth / columns
            Surface(
                modifier = Modifier.offset {
                    IntOffset((width.toPx() * column()).roundToInt(), (height.toPx() * row()).roundToInt())
                }.width(width).height(height),
                color = sheetRaisedSurfaceColor(),
                shape = thumbShape,
                border = BorderStroke(0.5.dp, scheme.outlineVariant.copy(alpha = 0.4f)),
            ) {}
            Column(Modifier.fillMaxWidth().selectableGroup()) {
                rows.forEachIndexed { r, options ->
                    Row(Modifier.fillMaxWidth()) {
                        options.forEachIndexed { c, label ->
                            val index = r * columns + c
                            Box(
                                Modifier.weight(1f).height(height).quietSelectable(
                                    selected = index == selected,
                                    role = if (pager == null) Role.RadioButton else Role.Tab,
                                    onClick = { onSelect(index) },
                                ).padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                val fraction = (1f - abs(column() - c) - abs(row() - r)).coerceIn(0f, 1f)
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (index == selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = lerp(scheme.onSurfaceVariant, scheme.onSurface, fraction),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
