@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package io.github.marckuku.listentime.core.platform

import okio.FileSystem
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSystemFreeSize
import platform.Foundation.NSNumber

actual fun platformFreeSpaceBytes(path: String): Long {
    val fm = NSFileManager.defaultManager
    var cur: String? = path
    while (cur != null && cur.isNotEmpty() && !fm.fileExistsAtPath(cur)) {
        cur = PlatformFiles.parent(cur)
    }
    val target = cur ?: "/"
    val attrs = fm.attributesOfFileSystemForPath(target, error = null) ?: return 0L
    val num = attrs[NSFileSystemFreeSize] as? NSNumber ?: return 0L
    return num.longLongValue.coerceAtLeast(0L)
}

actual fun platformSystemFileSystem(): FileSystem = FileSystem.SYSTEM
