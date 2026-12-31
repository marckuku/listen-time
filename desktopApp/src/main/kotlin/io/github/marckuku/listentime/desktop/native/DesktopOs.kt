package io.github.marckuku.listentime.desktop.native

/** Host desktop operating system classification. */
enum class DesktopOs {
    Mac,
    Windows,
    Linux,
    ;

    companion object {
        val current: DesktopOs by lazy {
            val name = System.getProperty("os.name").orEmpty().lowercase()
            when {
                name.contains("mac") || name.contains("darwin") -> Mac
                name.contains("win") -> Windows
                else -> Linux
            }
        }
    }
}

/** Whether the host desktop OS currently prefers dark appearance. */
fun isDesktopSystemDark(): Boolean = when (DesktopOs.current) {
    DesktopOs.Mac -> runCatching {
        val proc = ProcessBuilder("defaults", "read", "-g", "AppleInterfaceStyle")
            .redirectErrorStream(true)
            .start()
        val out = proc.inputStream.bufferedReader().readText().trim()
        proc.waitFor() == 0 && out.equals("Dark", ignoreCase = true)
    }.getOrDefault(false)
    DesktopOs.Windows -> runCatching {
        val proc = ProcessBuilder(
            "reg", "query",
            "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
            "/v", "AppsUseLightTheme",
        ).redirectErrorStream(true).start()
        val out = proc.inputStream.bufferedReader().readText()
        proc.waitFor() == 0 && out.contains("0x0")
    }.getOrDefault(false)
    DesktopOs.Linux -> runCatching {
        val proc = ProcessBuilder("gsettings", "get", "org.gnome.desktop.interface", "color-scheme")
            .redirectErrorStream(true)
            .start()
        val out = proc.inputStream.bufferedReader().readText().lowercase()
        proc.waitFor() == 0 && out.contains("dark")
    }.getOrDefault(false)
}
