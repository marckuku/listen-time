package io.github.marckuku.listentime.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.settings.DefaultLyricScale
import io.github.marckuku.listentime.settings.MaxLyricScale
import io.github.marckuku.listentime.settings.MinLyricScale
import io.github.marckuku.listentime.ui.components.ApplyWhenSettled
import io.github.marckuku.listentime.ui.components.SheetHeader
import io.github.marckuku.listentime.ui.components.SheetPresets
import io.github.marckuku.listentime.ui.components.Stepper
import io.github.marckuku.listentime.ui.icons.XmIcons

/** The common sizes, in percent, one tap away under the stepper. */
private val SizePresets = listOf(90, 100, 110, 125, 140)

/** How far one tap of − or + moves the size. */
private const val SizeStep = 5

/**
 * 歌词大小 in percent of the plain lyric, with the common sizes one tap away, laid out like 倍速 and 定时关闭. Holding
 * − or + runs through the sizes, and the one it stops on applies a moment later, so the lyric is not re-measured at
 * every step. The sheet stays open so the lyric behind it can be read while you pick.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerLyricSizeSheet(
    percent: Int,
    onPercent: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var shown by remember(percent) { mutableIntStateOf(percent) }
    val sheet = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    fun commit(value: Int) {
        if (value != percent) onPercent(value)
    }
    ApplyWhenSettled(shown, ::commit)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentWindowInsets = { WindowInsets.safeDrawing },
    ) {
        Column(
            Modifier.fillMaxWidth()
                .padding(start = XmLayout.PagePadding, end = XmLayout.PagePadding, bottom = XmLayout.ItemGap),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            val name = stringResource(R.string.player_lyric_size)
            SheetHeader(name) {
                if (shown != DefaultLyricScale) IconButton(onClick = {
                    shown = DefaultLyricScale
                    commit(DefaultLyricScale)
                }) {
                    Icon(XmIcons.Outlined.RestartAlt, stringResource(R.string.player_lyric_size_reset))
                }
            }
            Stepper(
                value = shown,
                range = MinLyricScale..MaxLyricScale,
                onValue = { shown = it },
                text = stringResource(R.string.player_lyric_size_value, shown),
                name = name,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                step = SizeStep,
                large = true,
            )
            SheetPresets(
                options = SizePresets,
                selected = shown,
                label = { stringResource(R.string.player_lyric_size_value, it) },
                onSelect = {
                    shown = it
                    commit(it)
                },
            )
            Text(
                stringResource(R.string.player_lyric_size_scope),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
