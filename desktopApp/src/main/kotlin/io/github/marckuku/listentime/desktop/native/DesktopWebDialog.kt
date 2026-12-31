package io.github.marckuku.listentime.desktop.native

import java.awt.Desktop
import java.net.URI

/**
 * On-demand system web handoff for verification / release links.
 * Avoids embedding an idle Chromium/WebView runtime in memory when not needed.
 */
object DesktopWebDialog {
    fun openUrl(url: String): Boolean {
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        if (uri.scheme != "https" && uri.scheme != "http") return false
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            if (runCatching { Desktop.getDesktop().browse(uri) }.isSuccess) return true
        }
        val cmd = when (DesktopOs.current) {
            DesktopOs.Mac -> listOf("open", url)
            DesktopOs.Windows -> listOf("rundll32", "url.dll,FileProtocolHandler", url)
            DesktopOs.Linux -> listOf("xdg-open", url)
        }
        return runCatching { ProcessBuilder(cmd).start(); true }.getOrDefault(false)
    }
}
