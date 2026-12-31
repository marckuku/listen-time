package io.github.marckuku.listentime.shared

import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import okio.Path.Companion.toPath

private const val SharedImageMemoryCacheBytes = 48L * 1024L * 1024L
private const val SharedImageDiskCacheBytes = 100L * 1024L * 1024L

/**
 * Installs a single cross-platform Coil 3 [ImageLoader] with bounded memory (48 MiB) and disk (100 MiB)
 * caches under [cacheDir], preventing unbounded decoded-bitmap accumulation on Desktop, Android, and iOS.
 */
fun installSharedImageLoader(cacheDir: String) {
    val normalizedDir = cacheDir.trimEnd('/', '\\')
    val diskCachePath = "$normalizedDir/coil_artwork_cache".toPath()
    SingletonImageLoader.setSafe { context ->
        ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizeBytes(SharedImageMemoryCacheBytes)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(diskCachePath)
                    .maxSizeBytes(SharedImageDiskCacheBytes)
                    .build()
            }
            .build()
    }
}
