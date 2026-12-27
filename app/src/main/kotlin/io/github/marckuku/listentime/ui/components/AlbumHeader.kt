package io.github.marckuku.listentime.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import io.github.marckuku.listentime.core.designsystem.XmShadowLevel
import io.github.marckuku.listentime.core.designsystem.xmShadow
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.designsystem.XmPreview
import io.github.marckuku.listentime.core.designsystem.XmPreviews
import io.github.marckuku.listentime.core.model.Album
import io.github.marckuku.listentime.core.model.AlbumDetail
import io.github.marckuku.listentime.core.model.AlbumStats
import io.github.marckuku.listentime.library.LibraryToggle
import io.github.marckuku.listentime.ui.icons.XmIcons

private val HeaderCover = 114.dp
private val AnchorHeight = 24.dp
private val TagHeight = 28.dp
private const val MaxTags = 6

/**
 * The album's head: blurred cover extending behind the status bar, compact cover + title/anchor/stats row,
 * and a balanced primary action row (`Play all` / `Continue` + `Subscribe` when signed in).
 * Tags live at the top of the Introduction tab via [AlbumTagsRow] so episodes sit higher on first glance.
 */
@Composable
fun AlbumHero(
    detail: AlbumDetail,
    modifier: Modifier = Modifier,
    playingHere: Boolean = false,
    canPlay: Boolean = false,
    onPlayAll: (() -> Unit)? = null,
    subscription: LibraryToggle? = null,
    onToggleSubscribe: (() -> Unit)? = null,
    onOpenAnchor: (() -> Unit)? = null,
) {
    val album = detail.album
    val shape = RoundedCornerShape(14.dp)
    DetailHero(album.coverUrl, modifier) {
        Column(
            Modifier.widthIn(max = XmLayout.ContentWidth).fillMaxWidth().padding(horizontal = XmLayout.PagePadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Cover(album.coverUrl, Modifier.size(HeaderCover).xmShadow(XmShadowLevel.Hero, shape), shape)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        album.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, lineHeight = 26.sp),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    AnchorLine(album.artist, album.anchorAvatarUrl, detail.anchorVerified, onOpenAnchor)
                    Text(
                        statsLine(detail),
                        Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (onPlayAll != null || (subscription != null && subscription.signedIn && onToggleSubscribe != null)) {
                AlbumHeroActions(
                    playingHere = playingHere,
                    canPlay = canPlay,
                    onPlayAll = onPlayAll,
                    subscription = subscription,
                    onToggleSubscribe = onToggleSubscribe,
                )
            } else {
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun AlbumHeroActions(
    playingHere: Boolean,
    canPlay: Boolean,
    onPlayAll: (() -> Unit)?,
    subscription: LibraryToggle?,
    onToggleSubscribe: (() -> Unit)?,
) {
    val palette = rememberSettingsSplicedPalette()
    val scheme = MaterialTheme.colorScheme
    val showSubscribe = subscription != null && subscription.signedIn && onToggleSubscribe != null
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (onPlayAll != null) {
            val playBg = animateUiColor(
                if (canPlay) scheme.primary else scheme.onSurface.copy(alpha = 0.12f),
                "albumPlayBg",
            )
            val playFg = animateUiColor(
                if (canPlay) scheme.onPrimary else scheme.onSurface.copy(alpha = 0.38f),
                "albumPlayFg",
            )
            Row(
                modifier = Modifier
                    .weight(if (showSubscribe) 1.15f else 1f)
                    .heightIn(min = 44.dp)
                    .clip(CircleShape)
                    .background(playBg)
                    .pressable(onClick = onPlayAll, enabled = canPlay, role = Role.Button)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(XmIcons.Filled.PlayArrow, contentDescription = null, Modifier.size(18.dp), tint = playFg)
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(if (playingHere) R.string.album_continue_play else R.string.album_play_all),
                    color = playFg,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
        if (showSubscribe) {
            val subscribed = subscription.on == true
            val enabled = !subscription.busy && (subscription.on != null || subscription.failed)
            val bg = animateUiColor(
                when {
                    !enabled -> palette.cardSurface.copy(alpha = 0.65f)
                    subscribed -> palette.cardSurface
                    else -> scheme.secondaryContainer
                },
                "albumSubBg",
            )
            val fg = animateUiColor(
                when {
                    !enabled -> scheme.onSurfaceVariant.copy(alpha = 0.55f)
                    subscribed -> scheme.onSurfaceVariant
                    else -> scheme.onSecondaryContainer
                },
                "albumSubFg",
            )
            val iconTint = animateUiColor(if (subscribed && enabled) scheme.primary else fg, "albumSubIcon")
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(CircleShape)
                    .background(bg)
                    .pressable(onClick = onToggleSubscribe, enabled = enabled, role = Role.Button)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (subscription.busy) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = fg)
                } else {
                    Icon(
                        if (subscribed) XmIcons.Filled.CollectionsBookmark else XmIcons.Outlined.CollectionsBookmark,
                        contentDescription = null,
                        Modifier.size(18.dp),
                        tint = iconTint,
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(if (subscribed) R.string.album_subscribed else R.string.album_subscribe),
                    color = fg,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Stands in for [AlbumHero] while the album loads: blocks where the cover, title, anchor, numbers and actions will be. */
@Composable
fun AlbumHeroSkeleton(modifier: Modifier = Modifier) {
    DetailHero(null, modifier) {
        Column(
            Modifier.widthIn(max = XmLayout.ContentWidth).fillMaxWidth().padding(horizontal = XmLayout.PagePadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(HeaderCover).skeleton(RoundedCornerShape(12.dp)))
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth().height(20.dp).skeleton())
                    Box(Modifier.fillMaxWidth(0.6f).height(20.dp).skeleton())
                    Row(Modifier.height(AnchorHeight), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(20.dp).skeleton(CircleShape))
                        Spacer(Modifier.width(6.dp))
                        Box(Modifier.width(96.dp).height(14.dp).skeleton())
                    }
                    Box(Modifier.fillMaxWidth(0.7f).height(14.dp).skeleton())
                }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1.15f).height(44.dp).skeleton(CircleShape))
                Box(Modifier.weight(1f).height(44.dp).skeleton(CircleShape))
            }
        }
    }
}

@Composable
private fun statsLine(detail: AlbumDetail): String {
    val count = detail.album.trackCount
    return listOfNotNull(
        detail.stats.playCount?.let { stringResource(R.string.rank_plays, formatCount(it)) },
        if (count > 0) pluralStringResource(R.plurals.episode_count, count, count) else null,
        stringResource(if (detail.stats.finished) R.string.album_status_finished else R.string.album_status_ongoing),
        if (detail.paid) stringResource(R.string.album_paid) else null,
    ).joinToString(" · ")
}

/** The anchor's avatar and name also serve as the entry to their page. */
@Composable
private fun AnchorLine(name: String, avatar: String?, verified: Boolean, onOpen: (() -> Unit)?) {
    if (name.isNotEmpty()) {
        val click = if (onOpen != null) Modifier.quietClickable(role = Role.Button, onClick = onOpen) else Modifier
        Row(click.height(AnchorHeight), verticalAlignment = Alignment.CenterVertically) {
            Avatar(avatar, Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                name, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodyMedium,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (verified) {
                Spacer(Modifier.width(4.dp))
                Icon(XmIcons.Filled.Verified, stringResource(R.string.anchor_verified), Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/** Album tags on a single horizontal strip, placed at the top of the Introduction tab. */
@Composable
internal fun AlbumTagsRow(tags: List<String>, modifier: Modifier = Modifier) {
    if (tags.isEmpty()) return
    val palette = rememberSettingsSplicedPalette()
    Row(
        modifier.fillMaxWidth().height(TagHeight).horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tags.take(MaxTags).forEach { tag ->
            Box(
                Modifier.clip(CircleShape).background(palette.cardSurface).padding(horizontal = 11.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    tag,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@XmPreviews
@Composable
private fun AlbumHeroPreview() = XmPreview {
    AlbumHero(
        AlbumDetail(
            Album("1", "A long album title that wraps onto a second line", "Anchor name", coverUrl = null, trackCount = 215),
            AlbumStats(playCount = 123_456, finished = false),
            paid = true, anchorVerified = true, tags = listOf("Fantasy", "Drama"), recordDescending = false,
        ),
        canPlay = true,
        onPlayAll = {},
        subscription = LibraryToggle(signedIn = true, on = false),
        onToggleSubscribe = {},
    )
}
