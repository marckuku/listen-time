package io.github.marckuku.listentime.core.platform

import java.io.File

actual fun platformFreeSpaceBytes(path: String): Long =
    generateSequence(File(path)) { it.parentFile }.firstOrNull { it.exists() }?.usableSpace ?: 0L
