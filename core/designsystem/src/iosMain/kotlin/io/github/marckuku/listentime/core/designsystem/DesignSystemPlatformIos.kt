package io.github.marckuku.listentime.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.window.DialogProperties
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

@Composable
internal actual fun platformWallpaperScheme(darkTheme: Boolean): ColorScheme? = null

@Composable
actual fun rememberPlatformAnimationsEnabled(): Boolean = !UIAccessibilityIsReduceMotionEnabled()

internal actual val platformUsesSeparateOverlayWindow: Boolean = false

internal actual fun platformFullBleedDialogProperties(
    dismissOnBackPress: Boolean,
    dismissOnClickOutside: Boolean,
): DialogProperties = DialogProperties(
    dismissOnBackPress = dismissOnBackPress,
    dismissOnClickOutside = dismissOnClickOutside,
    usePlatformDefaultWidth = false,
)

internal actual fun platformAlertDialogProperties(base: DialogProperties): DialogProperties = DialogProperties(
    dismissOnBackPress = base.dismissOnBackPress,
    dismissOnClickOutside = base.dismissOnClickOutside,
    usePlatformDefaultWidth = false,
)
