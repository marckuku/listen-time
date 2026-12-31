package io.github.marckuku.listentime.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.window.DialogProperties
import java.util.concurrent.TimeUnit

@Composable
internal actual fun platformWallpaperScheme(darkTheme: Boolean): ColorScheme? = null

private val desktopAnimationsEnabled: Boolean by lazy {
    val osName = System.getProperty("os.name").orEmpty().lowercase()
    if (!osName.contains("mac")) return@lazy true
    runCatching {
        val process = ProcessBuilder("defaults", "read", "com.apple.universalaccess", "reduceMotion")
            .redirectErrorStream(true)
            .start()
        val finished = process.waitFor(250, TimeUnit.MILLISECONDS)
        if (!finished) {
            process.destroyForcibly()
            return@runCatching true
        }
        if (process.exitValue() != 0) return@runCatching true
        val output = process.inputStream.bufferedReader().use { it.readText().trim() }
        output != "1" && !output.equals("true", ignoreCase = true)
    }.getOrDefault(true)
}

@Composable
actual fun rememberPlatformAnimationsEnabled(): Boolean = desktopAnimationsEnabled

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
