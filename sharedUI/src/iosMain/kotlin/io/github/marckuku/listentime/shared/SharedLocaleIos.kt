package io.github.marckuku.listentime.shared

import platform.Foundation.NSUserDefaults

actual fun applyPlatformLocale(tag: String) {
    val defaults = NSUserDefaults.standardUserDefaults
    if (tag.isBlank()) {
        defaults.removeObjectForKey("AppleLanguages")
    } else {
        defaults.setObject(listOf(tag), forKey = "AppleLanguages")
    }
    defaults.synchronize()
}
