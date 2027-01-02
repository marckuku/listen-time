package io.github.marckuku.listentime.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.DialogProperties
import java.io.File
import java.util.concurrent.TimeUnit

@Composable
internal actual fun platformWallpaperScheme(darkTheme: Boolean): ColorScheme? = null

private fun runCmdCapture(vararg cmd: String): String? = runCatching {
    val process = ProcessBuilder(*cmd)
        .redirectErrorStream(true)
        .start()
    val finished = process.waitFor(250, TimeUnit.MILLISECONDS)
    if (!finished) {
        process.destroyForcibly()
        return@runCatching null
    }
    if (process.exitValue() != 0) return@runCatching null
    process.inputStream.bufferedReader().use { it.readText().trim() }
}.getOrNull()

private fun detectDesktopAnimationsEnabled(): Boolean {
    val osName = System.getProperty("os.name").orEmpty().lowercase()
    return when {
        osName.contains("mac") -> {
            val out = runCmdCapture("defaults", "read", "com.apple.universalaccess", "reduceMotion") ?: return true
            out != "1" && !out.equals("true", ignoreCase = true)
        }
        osName.contains("win") -> {
            val out = runCmdCapture("reg", "query", "HKCU\\Control Panel\\Desktop\\WindowMetrics", "/v", "MinAnimate")
                ?: return true
            !Regex("""MinAnimate\s+REG_\w+\s+0(\s|$)""", RegexOption.IGNORE_CASE).containsMatchIn(out)
        }
        else -> {
            val gnome = runCmdCapture("gsettings", "get", "org.gnome.desktop.interface", "enable-animations")
            if (gnome != null) {
                return !gnome.equals("false", ignoreCase = true)
            }
            val kdeGlobals = File(System.getProperty("user.home").orEmpty(), ".config/kdeglobals")
            if (kdeGlobals.isFile) {
                val content = runCatching { kdeGlobals.readText() }.getOrNull().orEmpty()
                if (Regex("""(?m)^\s*AnimationDurationFactor\s*=\s*0(?:\.0+)?\s*$""").containsMatchIn(content)) {
                    return false
                }
            }
            true
        }
    }
}

private var desktopAnimationsEnabledState by mutableStateOf(detectDesktopAnimationsEnabled())

/** Allows `:desktopApp` to supply authoritative native OS animation settings (e.g. Win32 `SystemParametersInfoW`). */
fun updateDesktopSystemAnimationsEnabled(enabled: Boolean) {
    desktopAnimationsEnabledState = enabled
}

@Composable
actual fun rememberPlatformAnimationsEnabled(): Boolean = desktopAnimationsEnabledState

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
