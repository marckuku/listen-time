package io.github.marckuku.listentime.core.speech

import android.content.Context
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow

/**
 * Android on-demand offline speech recognition pack manager (X-ASR Zipformer Transducer int8 + Silero VAD).
 */
class SpeechModelManager(
    directory: File,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    legacyDirectories: List<File> = emptyList(),
) {
    constructor(context: Context, scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)) : this(
        directory = File(context.applicationContext.filesDir, SpeechModelAssets.ModelDirRelPath),
        scope = scope,
        legacyDirectories = listOf(
            File(context.applicationContext.filesDir, "speech/models/sense-voice-int8"),
            File(context.applicationContext.filesDir, "speech/models/speaker-diarization-v1"),
            File(context.applicationContext.filesDir, "speech/voices"),
        ),
    )

    private val pack = OnDemandAssetPackManager(
        directory = directory,
        assets = SpeechModelAssets.Assets,
        scope = scope,
        legacyDirectories = legacyDirectories,
    )

    val state: StateFlow<ModelDownloadState> = pack.state

    /** Total nominal size of the offline pack in bytes, for UI hints before downloading. */
    val packSizeBytes: Long = pack.packSizeBytes

    fun isInstalled(): Boolean = pack.isInstalled()

    fun modelPaths(): SpeechModelPaths? {
        if (!pack.isInstalled()) return null
        return SpeechModelAssets.modelPathsIn(pack.directory)
    }

    fun startDownload() = pack.startDownload()

    fun cancelDownload() = pack.cancelDownload()

    fun deleteModel() = pack.deleteModel()
}
