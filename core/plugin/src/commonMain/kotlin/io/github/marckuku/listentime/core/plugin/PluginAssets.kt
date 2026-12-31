package io.github.marckuku.listentime.core.plugin

/** Loads a bundled JS runtime script (e.g. `musicfree/packages.js`) from platform package resources. */
expect fun loadBundledPluginAsset(path: String): String
