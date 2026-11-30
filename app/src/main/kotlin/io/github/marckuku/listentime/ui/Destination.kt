package io.github.marckuku.listentime.ui

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.marckuku.listentime.settings.ContentPreference
import io.github.marckuku.listentime.ui.icons.XmIcons
import io.github.marckuku.listentime.R

enum class Destination(
    @StringRes val label: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    Discover(R.string.tab_discover, XmIcons.Outlined.Headphones, XmIcons.Filled.Headphones),
    Music(R.string.tab_music, XmIcons.Filled.MusicNote, XmIcons.Filled.MusicNote),
    Library(R.string.tab_library, XmIcons.Outlined.History, XmIcons.Filled.History),
    Me(R.string.tab_me, XmIcons.Outlined.Person, XmIcons.Filled.Person),
}

/**
 * The tabs in the order the listener's 内容偏好 puts them. The kind they listen to most sits leftmost, which is also
 * where the app opens and where back returns before it leaves.
 */
fun tabs(preference: ContentPreference): List<Destination> = when (preference) {
    ContentPreference.Listen -> listOf(Destination.Discover, Destination.Music, Destination.Library, Destination.Me)
    ContentPreference.Music -> listOf(Destination.Music, Destination.Discover, Destination.Library, Destination.Me)
}