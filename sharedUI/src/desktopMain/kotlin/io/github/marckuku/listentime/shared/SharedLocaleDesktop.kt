package io.github.marckuku.listentime.shared

import java.util.Locale

private val InitialDesktopLocale: Locale = Locale.getDefault()

actual fun applyPlatformLocale(tag: String) {
    val target = if (tag.isBlank()) InitialDesktopLocale else Locale.forLanguageTag(tag)
    Locale.setDefault(target)
}
