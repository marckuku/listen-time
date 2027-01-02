package io.github.marckuku.listentime.shared.listen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.model.Album
import io.github.marckuku.listentime.core.model.AlbumStats
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.formatDockTime
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedPlayingBars
import io.github.marckuku.listentime.shared.ui.SharedPlayingMarkSize
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.account_expired
import io.github.marckuku.listentime.shared.generated.resources.account_read_error
import io.github.marckuku.listentime.shared.generated.resources.account_uncertain
import io.github.marckuku.listentime.shared.generated.resources.action_retry
import io.github.marckuku.listentime.shared.generated.resources.count_unit_large
import io.github.marckuku.listentime.shared.generated.resources.count_unit_medium
import io.github.marckuku.listentime.shared.generated.resources.count_unit_small
import io.github.marckuku.listentime.shared.generated.resources.error_generic
import io.github.marckuku.listentime.shared.generated.resources.error_network
import io.github.marckuku.listentime.shared.generated.resources.error_rate_limited
import io.github.marckuku.listentime.shared.generated.resources.player_insufficient_quota
import io.github.marckuku.listentime.shared.generated.resources.player_login_required
import io.github.marckuku.listentime.shared.generated.resources.player_permission_denied
import io.github.marckuku.listentime.shared.generated.resources.player_queue_changed
import io.github.marckuku.listentime.shared.generated.resources.player_queue_limit
import io.github.marckuku.listentime.shared.generated.resources.player_unavailable
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** True when a Ximalaya playback error can be recovered inside Listen's account management screen. */
fun isAccountRecoverableError(code: String?): Boolean =
    code in setOf("login_required", "login_expired", "insufficient_quota", "usage_uncertain", "uncertain")

/** Maps protocol/playback error codes to plain user-facing resources matching Android `PlayerScreen.playbackMessage`. */
fun listenErrorRes(code: String?): StringResource = when (code) {
    "login_required" -> Res.string.player_login_required
    "login_expired" -> Res.string.account_expired
    "insufficient_quota" -> Res.string.player_insufficient_quota
    "permission_denied", "preview_only" -> Res.string.player_permission_denied
    "rate_limited" -> Res.string.error_rate_limited
    "network", "network_error", "timeout" -> Res.string.error_network
    "catalogue_changed", "duplicate_page", "missing_track" -> Res.string.player_queue_changed
    "catalogue_limit" -> Res.string.player_queue_limit
    "usage_uncertain", "uncertain" -> Res.string.account_uncertain
    "account_read_failed", "invalid_ledger" -> Res.string.account_read_error
    "unavailable", "source_load_failed", "engine_unavailable" -> Res.string.player_unavailable
    else -> Res.string.error_generic
}

fun formatSpeedTag(speed: Float): String {
    val hundredths = (speed * 100f).roundToInt()
    val whole = hundredths / 100
    val frac = hundredths % 100
    return when {
        frac == 0 -> "$whole"
        frac % 10 == 0 -> "$whole.${frac / 10}"
        else -> "$whole.${frac.toString().padStart(2, '0')}"
    }
}

fun formatTrackDuration(durationSeconds: Double): String {
    val ms = (durationSeconds * 1000.0).toLong().coerceAtLeast(0L)
    return if (ms > 0L) formatDockTime(ms) else ""
}

/**
 * Pure Kotlin cross-platform date formatter (`YYYY-MM-DD`, UTC+8 / UTC civil conversion) for episode
 * publish dates and review timestamps without JVM/Android-only `java.time` dependencies.
 */
fun formatSharedDate(epochMillis: Long): String {
    if (epochMillis <= 0L) return ""
    // Convert epoch milliseconds to proleptic Gregorian date using Howard Hinnant's civil-from-days algorithm.
    val days = (epochMillis / 86_400_000L) + 719_468L
    val era = (if (days >= 0L) days else days - 146_096L) / 146_097L
    val doe = days - era * 146_097L
    val yoe = (doe - doe / 1460L + doe / 36_524L - doe / 146_096L) / 365L
    val y = yoe + era * 400L
    val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
    val mp = (5L * doy + 2L) / 153L
    val day = (doy - (153L * mp + 2L) / 5L + 1L).toInt()
    val month = (mp + if (mp < 10L) 3L else -9L).toInt()
    val year = (y + if (month <= 2) 1L else 0L).toInt()
    if (year !in 1970..2100) return ""
    val mm = month.toString().padStart(2, '0')
    val dd = day.toString().padStart(2, '0')
    return "$year-$mm-$dd"
}

/**
 * Pure Kotlin cross-platform short date-time formatter (`YYYY-MM-DD HH:mm`, UTC+8 default offset).
 */
fun formatSharedDateTime(epochMillis: Long, tzOffsetMillis: Long = 8L * 3_600_000L): String {
    if (epochMillis <= 0L) return ""
    val localMs = epochMillis + tzOffsetMillis
    val date = formatSharedDate(localMs)
    if (date.isBlank()) return ""
    val dayMs = ((localMs % 86_400_000L) + 86_400_000L) % 86_400_000L
    val hour = (dayMs / 3_600_000L).toInt().toString().padStart(2, '0')
    val minute = ((dayMs % 3_600_000L) / 60_000L).toInt().toString().padStart(2, '0')
    return "$date $hour:$minute"
}

/** Circular user/anchor avatar backed by Coil 3 with quiet Person fallback. */
@Composable
fun SharedAvatar(
    url: String?,
    modifier: Modifier = Modifier,
    fallbackIconSize: Dp = 16.dp,
) {
    SharedArtworkImage(
        url = url,
        shape = CircleShape,
        fallbackIcon = SharedIcons.Outlined.Person,
        fallbackIconSize = fallbackIconSize,
        decodeSizePx = 128,
        modifier = modifier,
    )
}

@Composable
fun formatSharedCount(count: Long): String {
    if (count < 0L) return "0"
    fun oneDecimal(value: Double): String {
        val rounded = (value * 10.0).roundToInt()
        val whole = rounded / 10
        val frac = rounded % 10
        return if (frac == 0) "$whole" else "$whole.$frac"
    }
    return when {
        count >= 1_000_000_000_000L -> stringResource(Res.string.count_unit_large, oneDecimal(count / 1_000_000_000_000.0))
        count >= 100_000_000L -> stringResource(Res.string.count_unit_medium, oneDecimal(count / 100_000_000.0))
        count >= 10_000L -> stringResource(Res.string.count_unit_small, oneDecimal(count / 10_000.0))
        else -> count.toString()
    }
}

@Composable
fun SharedPlayCountBadge(
    count: Long,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .padding(6.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = 0.56f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = SharedIcons.Filled.PlayArrow,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(11.dp),
        )
        Text(
            text = formatSharedCount(count),
            style = MaterialTheme.typography.labelSmall.sharedTabular().copy(fontSize = 10.5.sp, lineHeight = 13.sp),
            color = Color.White,
            maxLines = 1,
        )
    }
}

@Composable
fun SharedAlbumCard(
    album: Album,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    stats: AlbumStats? = null,
    compactTitle: Boolean = false,
) {
    Column(
        modifier = modifier
            .sharedPressable(onClick = onClick, hoverShape = RoundedCornerShape(14.dp))
            .padding(3.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            SharedArtworkImage(
                url = album.coverUrl,
                shape = RoundedCornerShape(12.dp),
                fallbackIcon = SharedIcons.Outlined.Headphones,
                fallbackIconSize = 28.dp,
                modifier = Modifier.matchParentSize(),
            )
            stats?.playCount?.takeIf { it > 0L }?.let { plays ->
                SharedPlayCountBadge(
                    count = plays,
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = album.title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = if (compactTitle) 13.sp else 13.5.sp,
                lineHeight = if (compactTitle) 17.5.sp else 18.5.sp,
            ),
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = if (compactTitle) 1 else 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (album.artist.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = album.artist,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 15.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Clean media list row following `harness/rules/ui.md` §2.1 & `desktop.md` §4:
 * pure canvas surface, text-aligned hairline divider, desktop hover highlight, and playing indicator.
 */
@Composable
fun SharedEpisodeRow(
    track: Track,
    indexLabel: String,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sharedQuietClickable(hoverShape = RoundedCornerShape(10.dp), onClick = onClick)
                .padding(vertical = 11.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.width(34.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (isCurrent) {
                    SharedPlayingBars(
                        modifier = Modifier.size(SharedPlayingMarkSize),
                        color = colors.primary,
                    )
                } else {
                    Text(
                        text = indexLabel,
                        style = MaterialTheme.typography.labelMedium.sharedTabular(),
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isCurrent) colors.primary else colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val duration = formatTrackDuration(track.durationSeconds)
                val subtitle = buildString {
                    if (track.artist.isNotBlank()) append(track.artist)
                    if (duration.isNotBlank()) {
                        if (isNotEmpty()) append(" · ")
                        append(duration)
                    }
                }
                if (subtitle.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.sharedTabular(),
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        SharedMediaHairlineDivider(startIndent = 40.dp)
    }
}

@Composable
fun SharedModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SharedBrowseChip(
        label = label,
        selected = selected,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
fun SharedRetryCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = rememberSharedSettingsPalette()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.cardSurface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_retry),
                primary = true,
                onClick = onRetry,
            )
        }
    }
}
