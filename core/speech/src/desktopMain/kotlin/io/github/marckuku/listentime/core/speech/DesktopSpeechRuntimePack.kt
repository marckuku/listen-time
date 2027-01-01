package io.github.marckuku.listentime.core.speech

import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile

/**
 * Resolves and extracts the platform-matched `sherpa-onnx` v2.0.4 native library JAR on Desktop
 * (macOS / Windows / Linux) so the base installer stays lean and native inference libraries are
 * downloaded on demand alongside the X-ASR model pack, verified by exact byte size and SHA-256.
 */
internal object DesktopSpeechRuntimePack {
    private const val ReleaseBase = "https://github.com/k2-fsa/sherpa-onnx/releases/download/v2.0.4"
    private const val ChinaMirrorPrefix = "https://gh-proxy.com/"
    private const val NativeSubdir = "native"

    private data class NativeJarSpec(
        val fileName: String,
        val sizeBytes: Long,
        val sha256: String,
    )

    private fun currentSpec(): NativeJarSpec? {
        val os = System.getProperty("os.name").orEmpty().lowercase()
        val arch = System.getProperty("os.arch").orEmpty().lowercase()
        val isArm64 = arch.contains("aarch64") || arch.contains("arm64")
        val isX64 = arch.contains("amd64") || arch.contains("x86_64")
        return when {
            os.contains("mac") && isArm64 -> NativeJarSpec(
                fileName = "sherpa-onnx-native-lib-osx-aarch64-2.0.4.jar",
                sizeBytes = 10_254_320L,
                sha256 = "6c5236d7304ccbd48440b415e5da5e8e9f38b0f1be46a297e703ed2399202b92",
            )
            os.contains("mac") && isX64 -> NativeJarSpec(
                fileName = "sherpa-onnx-native-lib-osx-x64-2.0.4.jar",
                sizeBytes = 11_650_054L,
                sha256 = "5c64dd17d85b87c6169a09be6d543fe2ffa083ed14824f218d880fdc829c574",
            )
            os.contains("win") && isX64 -> NativeJarSpec(
                fileName = "sherpa-onnx-native-lib-win-x64-2.0.4.jar",
                sizeBytes = 8_784_831L,
                sha256 = "016f0c7b3412e7d0e701b96bf5cad6ceb01192759ef0e56ad03e872959a1e804",
            )
            os.contains("win") && isArm64 -> NativeJarSpec(
                fileName = "sherpa-onnx-native-lib-win-arm64-2.0.4.jar",
                sizeBytes = 8_352_549L,
                sha256 = "7dbc53ed8c919f129a4717adb9f0074586ca43080d0dbb199b47af7d36755ceb",
            )
            os.contains("linux") && isX64 -> NativeJarSpec(
                fileName = "sherpa-onnx-native-lib-linux-x64-2.0.4.jar",
                sizeBytes = 11_421_286L,
                sha256 = "86cf220f4020e0a921066a6cc0b20b35d706d560f1ef1b6071da0f72f7662fbf",
            )
            os.contains("linux") && isArm64 -> NativeJarSpec(
                fileName = "sherpa-onnx-native-lib-linux-aarch64-2.0.4.jar",
                sizeBytes = 14_073_429L,
                sha256 = "f0f7859d78879f06a7628ee847a68de7e77382f90dc7618ee3887af15d9fec63",
            )
            else -> null
        }
    }

    fun isPlatformSupported(): Boolean = currentSpec() != null

    fun currentPlatformAsset(): OnDemandAssetPackManager.AssetSpec? {
        val spec = currentSpec() ?: return null
        val origin = "$ReleaseBase/${spec.fileName}"
        return OnDemandAssetPackManager.AssetSpec(
            fileName = spec.fileName,
            mirrors = listOf(
                OnDemandAssetPackManager.Mirror("$ChinaMirrorPrefix$origin", spec.sizeBytes, spec.sha256),
                OnDemandAssetPackManager.Mirror(origin, spec.sizeBytes, spec.sha256),
            ),
        )
    }

    fun nativeDir(packDir: File): File = File(packDir, NativeSubdir)

    fun isNativeExtracted(packDir: File): Boolean {
        val dir = nativeDir(packDir)
        val jniLib = File(dir, System.mapLibraryName("sherpa-onnx-jni"))
        return jniLib.isFile && jniLib.length() > 0L
    }

    fun extractNativeLibs(packDir: File): Boolean {
        val spec = currentSpec() ?: return false
        val jarFile = File(packDir, spec.fileName)
        if (!jarFile.isFile) return false
        val outDir = nativeDir(packDir)
        outDir.mkdirs()
        var extracted = 0
        runCatching {
            ZipFile(jarFile).use { zip ->
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    if (entry.isDirectory) continue
                    val name = entry.name
                    if (!name.startsWith("sherpa-onnx/native/")) continue
                    val baseName = name.substringAfterLast('/')
                    if (baseName.isBlank()) continue
                    val isNativeBinary = baseName.endsWith(".dylib") ||
                        baseName.endsWith(".dll") ||
                        baseName.endsWith(".so") ||
                        baseName.contains(".so.")
                    if (!isNativeBinary) continue
                    val target = File(outDir, baseName)
                    val tmp = File(outDir, "$baseName.tmp")
                    zip.getInputStream(entry).use { input ->
                        FileOutputStream(tmp).use { output ->
                            input.copyTo(output)
                        }
                    }
                    if (target.exists()) target.delete()
                    if (!tmp.renameTo(target)) {
                        tmp.copyTo(target, overwrite = true)
                        tmp.delete()
                    }
                    runCatching { target.setExecutable(true, false) }
                    extracted++
                }
            }
        }.onFailure { return false }
        return extracted > 0 && isNativeExtracted(packDir)
    }

    /** Configures `sherpa_onnx.native.path` so `sherpa-onnx-jvm`'s `LibraryUtils` loads from our on-demand dir. */
    fun prepareNativePath(packDir: File): Boolean {
        if (!isNativeExtracted(packDir)) {
            if (!extractNativeLibs(packDir)) return false
        }
        val dir = nativeDir(packDir)
        System.setProperty("sherpa_onnx.native.path", dir.absolutePath)
        return true
    }
}
