package io.github.marckuku.listentime.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.designsystem.XmSheetTextScale
import io.github.marckuku.listentime.core.designsystem.XmSheetWindow
import io.github.marckuku.listentime.settings.MaxTextScale
import io.github.marckuku.listentime.settings.MinTextScale
import io.github.marckuku.listentime.ui.components.ApplyWhenSettled
import io.github.marckuku.listentime.ui.components.SheetHeader
import io.github.marckuku.listentime.ui.components.SheetPresets
import io.github.marckuku.listentime.ui.components.Stepper
import io.github.marckuku.listentime.ui.icons.XmIcons
import kotlin.math.roundToInt

/** 字号 is stored as a factor; the stepper and its cells speak in percent, the way 倍速 does. */
internal val TextSizeMin = (MinTextScale * 100).roundToInt()
internal val TextSizeMax = (MaxTextScale * 100).roundToInt()
private const val TextSizeStep = 5
private const val TextSizeDefault = 100
private val TextSizePresets = listOf(90, 100, 110, 125, 150)

/** The scale the settings keep, as the percentage the sheet shows. */
internal fun textSizePercent(scale: Float): Int = (scale * 100).roundToInt().coerceIn(TextSizeMin, TextSizeMax)

/**
 * The text size in 5% steps from 80% to 150%, with the common sizes one tap away and a sample line that grows as it
 * changes. Every size applies as it is picked, so the sheet scales itself along with the pages behind it. Holding a
 * stepper button runs through the sizes, and the one it stops on applies a moment later.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppearanceTextSizeSheet(scale: Float, onScale: (Float) -> Unit, onDismiss: () -> Unit) {
    var shown by remember(scale) { mutableIntStateOf(textSizePercent(scale)) }
    val sheet = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    fun commit(value: Int) {
        if (value != textSizePercent(scale)) onScale(value / 100f)
    }
    ApplyWhenSettled(shown, ::commit)

    XmSheetWindow {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheet,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentWindowInsets = { WindowInsets.safeDrawing },
        ) {
            // The sheet is a window of its own and takes its density from there, so the text size picked here is
            // multiplied back in once, for everything the sheet draws.
            XmSheetTextScale {
                Column(
                    Modifier.fillMaxWidth()
                        .padding(start = XmLayout.PagePadding, end = XmLayout.PagePadding, bottom = XmLayout.ItemGap),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    val name = stringResource(R.string.appearance_text_size)
                    SheetHeader(name) {
                        if (shown != TextSizeDefault) IconButton(onClick = {
                            shown = TextSizeDefault
                            commit(TextSizeDefault)
                        }) {
                            Icon(XmIcons.Outlined.RestartAlt, stringResource(R.string.appearance_text_size_reset))
                        }
                    }
                    Stepper(
                        value = shown,
                        range = TextSizeMin..TextSizeMax,
                        onValue = { shown = it },
                        text = stringResource(R.string.appearance_text_size_value, shown),
                        name = name,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        step = TextSizeStep,
                        large = true,
                    )
                    SheetPresets(
                        options = TextSizePresets,
                        selected = shown,
                        label = { stringResource(R.string.appearance_text_size_value, it) },
                        onSelect = {
                            shown = it
                            commit(it)
                        },
                    )
                    Box(
                        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(12.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                stringResource(R.string.appearance_text_preview),
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                stringResource(R.string.appearance_text_size_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
