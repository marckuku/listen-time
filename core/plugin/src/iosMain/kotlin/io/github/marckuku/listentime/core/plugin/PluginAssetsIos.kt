package io.github.marckuku.listentime.core.plugin

import io.github.marckuku.listentime.core.platform.PlatformFiles
import platform.Foundation.NSBundle

actual fun loadBundledPluginAsset(path: String): String {
    val clean = path.trimStart('/')
    val resourceRoot = NSBundle.mainBundle.resourcePath
    if (resourceRoot != null) {
        val candidate = PlatformFiles.join(resourceRoot, clean)
        PlatformFiles.readTextOrNull(candidate)?.let { return it }
    }
    error("Bundled plugin asset not found in NSBundle: $path")
}
