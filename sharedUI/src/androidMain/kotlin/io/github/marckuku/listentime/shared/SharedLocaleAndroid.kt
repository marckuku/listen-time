package io.github.marckuku.listentime.shared

import java.util.Locale

private val InitialSystemLocale: Locale = Locale.getDefault()

actual fun applyPlatformLocale(tag: String) {
    val target = if (tag.isBlank()) InitialSystemLocale else Locale.forLanguageTag(tag)
    Locale.setDefault(target)
}
