package io.github.marckuku.listentime.core.plugin

import java.io.File

actual fun loadBundledPluginAsset(path: String): String {
    val loader = PluginRuntime::class.java.classLoader
        ?: error("Missing classLoader for plugin asset: $path")
    val stream = loader.getResourceAsStream(path)
        ?: error("Bundled plugin asset not found on classpath: $path")
    return stream.use { it.readBytes().decodeToString() }
}

/** JVM/Android compatibility helpers keeping existing File-based callers unchanged. */
val MediaSource.localFile: File?
    get() = localPath?.let(::File)

fun MediaSource(
    url: String,
    headers: Map<String, String>,
    quality: String?,
    localFile: File?,
    resolverPlatform: String? = null,
    resolverName: String? = null,
    isCrossSource: Boolean = false,
): MediaSource = MediaSource(
    url = url,
    headers = headers,
    quality = quality,
    localPath = localFile?.absolutePath,
    resolverPlatform = resolverPlatform,
    resolverName = resolverName,
    isCrossSource = isCrossSource,
)

val PluginBackupExport.files: List<Pair<String, File>>
    get() = filePaths.map { (name, path) -> name to File(path) }
