package io.github.marckuku.listentime.desktop.native

import java.io.File
import java.security.MessageDigest

/**
 * Locates bundled native helpers & libraries (`listentime-rss-webview`, `listentime-win-media.dll`,
 * optional `libmpv`) inside packaged jpackage layouts, falling back to hash-cached classpath extraction
 * during `./gradlew :desktopApp:run`.
 */
internal object NativeBinaryLocator {
    fun appSearchDirectories(): List<File> {
        val dirs = LinkedHashSet<File>()
        fun addIfDir(file: File?) {
            if (file != null && file.isDirectory) {
                dirs += runCatching { file.canonicalFile }.getOrDefault(file)
            }
        }

        val jpackageAppPath = System.getProperty("jpackage.app-path")?.takeIf { it.isNotBlank() }
        if (jpackageAppPath != null) {
            val exeParent = File(jpackageAppPath).parentFile
            addIfDir(exeParent)
            addIfDir(exeParent?.let { File(it, "app") })
            addIfDir(exeParent?.parentFile?.let { File(it, "app") })
            addIfDir(exeParent?.parentFile?.let { File(it, "lib/app") })
            addIfDir(exeParent?.parentFile?.let { File(it, "MacOS") })
        }

        val codeSourceFile = runCatching {
            File(NativeBinaryLocator::class.java.protectionDomain.codeSource.location.toURI())
        }.getOrNull()
        if (codeSourceFile != null) {
            val jarDir = if (codeSourceFile.isDirectory) codeSourceFile else codeSourceFile.parentFile
            addIfDir(jarDir)
            val parent = jarDir?.parentFile
            if (parent != null) {
                if (parent.name == "Contents") {
                    addIfDir(File(parent, "MacOS"))
                }
                addIfDir(File(parent, "bin"))
                addIfDir(parent.parentFile?.let { File(it, "bin") })
            }
        }

        return dirs.toList()
    }

    fun resolveBundledOrExtractedBinary(
        baseName: String,
        cacheDir: String?,
        executable: Boolean,
    ): File? {
        val fileName = if (executable && DesktopOs.current == DesktopOs.Windows && !baseName.endsWith(".exe", true)) {
            "$baseName.exe"
        } else {
            baseName
        }

        // 1. Prefer signed/packaged binary inside the installed application bundle.
        for (dir in appSearchDirectories()) {
            val candidate = File(dir, fileName)
            if (candidate.isFile && (!executable || DesktopOs.current == DesktopOs.Windows || candidate.canExecute())) {
                return candidate
            }
        }

        // 2. Fallback for dev `./gradlew :desktopApp:run`: extract classpath resource once by SHA-256 prefix.
        val osTag = when (DesktopOs.current) {
            DesktopOs.Mac -> "macos"
            DesktopOs.Windows -> "windows"
            DesktopOs.Linux -> "linux"
        }
        val arch = System.getProperty("os.arch").orEmpty().lowercase()
        val archTag = if (arch.contains("aarch64") || arch.contains("arm64")) "arm64" else "x64"
        val resourcePath = "/native/$osTag/$archTag/$fileName"
        val bytes = NativeBinaryLocator::class.java.getResourceAsStream(resourcePath)?.use { it.readBytes() }
            ?: return null

        val targetBaseDir = cacheDir?.takeIf { it.isNotBlank() }?.let { File(it, "bin") }
            ?: File(System.getProperty("java.io.tmpdir"), "listentime-bin")
        targetBaseDir.mkdirs()

        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            .take(8)
            .joinToString("") { "%02x".format(it) }

        val dotIdx = fileName.lastIndexOf('.')
        val hashedName = if (dotIdx > 0) {
            "${fileName.substring(0, dotIdx)}-$digest${fileName.substring(dotIdx)}"
        } else {
            "$fileName-$digest"
        }

        val target = File(targetBaseDir, hashedName)
        if (!target.isFile || target.length() != bytes.size.toLong()) {
            val tmp = File(targetBaseDir, "$hashedName.tmp")
            tmp.writeBytes(bytes)
            if (executable) tmp.setExecutable(true, false)
            if (!tmp.renameTo(target)) {
                target.writeBytes(bytes)
                if (executable) target.setExecutable(true, false)
                tmp.delete()
            }
        } else if (executable && DesktopOs.current != DesktopOs.Windows && !target.canExecute()) {
            target.setExecutable(true, false)
        }
        return target.takeIf { it.isFile && (!executable || DesktopOs.current == DesktopOs.Windows || it.canExecute()) }
    }
}
