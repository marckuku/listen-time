package io.github.marckuku.listentime.desktop.native

import io.github.marckuku.listentime.core.data.KeyValueStore
import java.io.File

/**
 * Idempotently registers `legado://` and `yuedu://` URL protocol handlers under `HKCU\Software\Classes`
 * on packaged Windows installations (no admin/UAC prompt required). macOS registers schemes via
 * `Info.plist` (`CFBundleURLTypes`) and Linux registers them via the `.deb` `.desktop` entry.
 */
internal object DesktopProtocolRegistrar {
    private const val PrefRegisteredExe = "protocol_registered_exe"

    fun ensureRegistered(windowPrefs: KeyValueStore) {
        if (DesktopOs.current != DesktopOs.Windows) return
        val exePath = System.getProperty("jpackage.app-path")?.takeIf { it.isNotBlank() } ?: return
        if (!exePath.endsWith(".exe", ignoreCase = true)) return
        val exeFile = File(exePath)
        if (!exeFile.isFile) return

        val canonicalExe = runCatching { exeFile.canonicalPath }.getOrDefault(exeFile.absolutePath)
        if (windowPrefs.getString(PrefRegisteredExe, null) == canonicalExe) return

        val schemes = listOf(
            "legado" to "URL:Legado Source Import",
            "yuedu" to "URL:Yuedu Source Import",
        )
        var allSucceeded = true
        for ((scheme, label) in schemes) {
            val baseKey = "HKCU\\Software\\Classes\\$scheme"
            val commands = listOf(
                listOf("reg.exe", "add", baseKey, "/ve", "/d", label, "/f"),
                listOf("reg.exe", "add", baseKey, "/v", "URL Protocol", "/d", "", "/f"),
                listOf("reg.exe", "add", "$baseKey\\DefaultIcon", "/ve", "/d", "\"$canonicalExe\",0", "/f"),
                listOf("reg.exe", "add", "$baseKey\\shell\\open\\command", "/ve", "/d", "\"$canonicalExe\" \"%1\"", "/f"),
            )
            for (cmd in commands) {
                val ok = runCatching {
                    ProcessBuilder(cmd).redirectErrorStream(true).start().waitFor() == 0
                }.getOrDefault(false)
                if (!ok) {
                    allSucceeded = false
                    break
                }
            }
            if (!allSucceeded) break
        }
        if (allSucceeded) {
            windowPrefs.edit { putString(PrefRegisteredExe, canonicalExe) }
        }
    }
}
