package io.github.marckuku.listentime.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.window.DialogProperties

/** Dynamic wallpaper accent palette on platforms that provide it (Android 12+); null elsewhere. */
@Composable
internal expect fun platformWallpaperScheme(darkTheme: Boolean): ColorScheme?

/** Respects system "remove animations" / reduced-motion preference. */
@Composable
expect fun rememberPlatformAnimationsEnabled(): Boolean

/**
 * True when modal sheets/dialogs render in an independent OS window that resets [LocalDensity]
 * (Android `DialogWindow`), false when rendered on the same Compose canvas (Desktop/iOS CMP overlays).
 */
internal expect val platformUsesSeparateOverlayWindow: Boolean

/** Builds full-bleed overlay [DialogProperties] with edge-to-edge support on Android. */
internal expect fun platformFullBleedDialogProperties(
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
): DialogProperties

/** Clones caller [DialogProperties] with `usePlatformDefaultWidth = false` while keeping platform flags intact. */
internal expect fun platformAlertDialogProperties(base: DialogProperties): DialogProperties
