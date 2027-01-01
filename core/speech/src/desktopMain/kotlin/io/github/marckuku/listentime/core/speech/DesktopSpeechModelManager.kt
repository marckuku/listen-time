package io.github.marckuku.listentime.core.speech

import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow

/**
 * Desktop on-demand offline speech pack manager combining the X-ASR Zipformer int8 + Silero VAD model files
 * with the platform-matched `sherpa-onnx` native runtime JAR in one verified download & uninstall lifecycle.
 */
class DesktopSpeechModelManager(
    directory: File,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val runtimeAsset = DesktopSpeechRuntimePack.currentPlatformAsset()
    private val allAssets = buildList {
        runtimeAsset?.let { add(it) }
        addAll(SpeechModelAssets.Assets)
    }

    private val pack = OnDemandAssetPackManager(
        directory = directory,
        assets = allAssets,
        scope = scope,
        extraInstalledCheck = { dir ->
            runtimeAsset == null || DesktopSpeechRuntimePack.isNativeExtracted(dir)
        },
        postInstall = { dir ->
            runtimeAsset == null || DesktopSpeechRuntimePack.extractNativeLibs(dir)
        },
    )

    val state: StateFlow<ModelDownloadState> = pack.state

    val packSizeBytes: Long = pack.packSizeBytes

    val isPlatformSupported: Boolean = DesktopSpeechRuntimePack.isPlatformSupported()

    fun isInstalled(): Boolean = isPlatformSupported && pack.isInstalled()

    fun modelPaths(): SpeechModelPaths? {
        if (!isInstalled()) return null
        return SpeechModelAssets.modelPathsIn(pack.directory)
    }

    fun prepareNativeRuntime(): Boolean {
        if (!isInstalled()) return false
        return DesktopSpeechRuntimePack.prepareNativePath(pack.directory)
    }

    fun startDownload() {
        if (!isPlatformSupported) return
        pack.startDownload()
    }

    fun cancelDownload() = pack.cancelDownload()

    fun deleteModel() = pack.deleteModel()
}
