package io.github.marckuku.listentime.core.platform

import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath

/** Cross-platform atomic file operations built on Okio's SYSTEM FileSystem. */
object PlatformFiles {
    val fs: FileSystem get() = FileSystem.SYSTEM

    fun path(path: String): Path = path.toPath()

    fun join(dir: String, vararg segments: String): String {
        var current = dir.toPath()
        for (segment in segments) {
            current = current / segment
        }
        return current.toString()
    }

    fun exists(path: String): Boolean = fs.exists(path.toPath())

    fun isRegularFile(path: String): Boolean = fs.metadataOrNull(path.toPath())?.isRegularFile == true

    fun mkdirs(dir: String) {
        fs.createDirectories(dir.toPath(), mustCreate = false)
    }

    fun readBytesOrNull(path: String): ByteArray? {
        val p = path.toPath()
        if (!fs.exists(p)) return null
        return runCatching { fs.read(p) { readByteArray() } }.getOrNull()
    }

    fun readTextOrNull(path: String): String? = readBytesOrNull(path)?.decodeToString()

    fun writeBytesAtomic(path: String, bytes: ByteArray) {
        val target = path.toPath()
        target.parent?.let { fs.createDirectories(it, mustCreate = false) }
        val tmp = "$path.tmp".toPath()
        fs.write(tmp) { write(bytes) }
        try {
            fs.atomicMove(tmp, target)
        } catch (_: Exception) {
            // Fallback when atomicMove cannot replace an existing file on some filesystems.
            fs.write(target) { write(bytes) }
            runCatching { fs.delete(tmp) }
        }
    }

    fun writeTextAtomic(path: String, text: String) {
        writeBytesAtomic(path, text.encodeToByteArray())
    }

    fun deleteIfExists(path: String) {
        runCatching { fs.delete(path.toPath(), mustExist = false) }
    }

    fun listNames(dir: String): List<String> {
        val p = dir.toPath()
        if (!fs.exists(p)) return emptyList()
        return runCatching { fs.list(p).map { it.name } }.getOrDefault(emptyList())
    }
}

/** Lightweight cross-platform diagnostic logger. Android app shell may attach android.util.Log at startup. */
object PlatformLog {
    @kotlin.concurrent.Volatile
    var sink: ((level: String, tag: String, message: String) -> Unit)? = null

    fun d(tag: String, message: String) {
        sink?.invoke("D", tag, message)
    }

    fun w(tag: String, message: String) {
        sink?.invoke("W", tag, message)
    }

    fun e(tag: String, message: String) {
        sink?.invoke("E", tag, message)
    }
}
