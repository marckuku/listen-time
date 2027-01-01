package io.github.marckuku.listentime.core.speech

import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig
import com.k2fsa.sherpa.onnx.SileroVadModelConfig
import com.k2fsa.sherpa.onnx.Vad
import com.k2fsa.sherpa.onnx.VadModelConfig
import java.io.File
import java.io.IOException
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal data class DesktopTranscriptionProgress(
    val cues: List<TranscriptCue>,
    val coveredRanges: List<TimeRange>,
    val durationMs: Long,
    val flushToDisk: Boolean,
)

internal data class DesktopTranscriptionResult(
    val cues: List<TranscriptCue>,
    val coveredRanges: List<TimeRange>,
    val durationMs: Long,
    val complete: Boolean,
)

/**
 * Desktop Silero VAD + X-ASR Zipformer Transducer (int8) engine backed by `sherpa-onnx-jvm` and
 * on-demand OS native libraries. Runs anchor-first (`[pos - 15s, end)` then `[0, anchor)`) so
 * the listener sees live subtitles right around their current playback position within seconds.
 */
internal class DesktopSherpaTranscriber(
    private val tempDir: File,
) {
    private data class RecognizerKey(
        val paths: SpeechModelPaths,
        val threads: Int,
        val beamSearch: Boolean,
    )

    private data class LoadedAssets(
        val vad: Vad,
        val hotwords: HotwordsFormatter,
    )

    private val engineLock = Mutex()
    private var loadedAssetPaths: SpeechModelPaths? = null
    private var loadedRecognizerKey: RecognizerKey? = null
    private var recognizer: OfflineRecognizer? = null
    private var vad: Vad? = null
    private var hotwordsFormatter: HotwordsFormatter? = null

    suspend fun transcribeFile(
        paths: SpeechModelPaths,
        audioFile: File,
        anchorPositionMs: Long,
        existingCues: List<TranscriptCue>,
        existingRanges: List<TimeRange>,
        existingDurationMs: Long,
        glossaryProvider: () -> List<GlossaryEntry>,
        onProgress: suspend (DesktopTranscriptionProgress) -> Unit,
    ): DesktopTranscriptionResult = engineLock.withLock {
        val threads = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(2, 4)
        val assets = ensureAssetsLoaded(paths)
        var mergedCues = existingCues.sortedBy { it.startMs }
        var mergedRanges = TimeRanges.merge(existingRanges)
        var knownDurationMs = existingDurationMs

        var lastEntries: List<GlossaryEntry>? = null
        var cachedHotwords = ""
        fun currentHotwords(): String {
            val entries = glossaryProvider()
            if (entries != lastEntries) {
                lastEntries = entries
                cachedHotwords = assets.hotwords.format(entries)
            }
            return cachedHotwords
        }

        var activeRecognizer = ensureRecognizer(paths, threads, beamSearch = currentHotwords().isNotEmpty())
        fun recognizerFor(hotwords: String): OfflineRecognizer {
            if (hotwords.isNotEmpty() && loadedRecognizerKey?.beamSearch != true) {
                activeRecognizer = ensureRecognizer(paths, threads, beamSearch = true)
            }
            return activeRecognizer
        }

        DesktopAudioPcmDecoder.prepare(audioFile, tempDir).use { session ->
            if (session.durationMs > 0L) knownDurationMs = session.durationMs
            val anchorStartMs = (anchorPositionMs - AnchorLeadMs).coerceAtLeast(0L)

            suspend fun decodeWindow(startMs: Long, endMs: Long?) {
                val passCues = mutableListOf<TranscriptCue>()
                var passEmittedEnd = startMs
                assets.vad.reset()
                var passAnchorPtsMs = -1L
                val pending = FloatArray(VadWindowSize)
                var pendingLen = 0

                suspend fun drainSegments() {
                    while (!assets.vad.empty()) {
                        coroutineContext.ensureActive()
                        val segment = assets.vad.front()
                        assets.vad.pop()
                        val samples = segment.samples
                        if (samples.size < MinSpeechSamples) continue
                        val baseMs = if (passAnchorPtsMs >= 0L) passAnchorPtsMs else startMs
                        val segmentStartMs = baseMs + (segment.start * 1000L) / DesktopAudioPcmDecoder.TargetSampleRate
                        val segmentDurationMs = (samples.size.toLong() * 1000L) / DesktopAudioPcmDecoder.TargetSampleRate
                        val segmentEndMs = segmentStartMs + segmentDurationMs
                        val hotwords = currentHotwords()
                        val text = decodeSegment(recognizerFor(hotwords), samples, hotwords)
                        if (text.isNotEmpty()) {
                            val cue = TranscriptCue(segmentStartMs, segmentEndMs, text)
                            passCues += cue
                            if (cue.endMs > passEmittedEnd) passEmittedEnd = cue.endMs
                            val passRange = TimeRange(startMs, passEmittedEnd)
                            val liveRanges = TimeRanges.merge(mergedRanges + passRange)
                            val liveCues = TimeRanges.mergeCues(mergedCues, passCues.toList(), passRange)
                            onProgress(
                                DesktopTranscriptionProgress(
                                    cues = liveCues,
                                    coveredRanges = liveRanges,
                                    durationMs = knownDurationMs,
                                    flushToDisk = false,
                                ),
                            )
                        }
                    }
                }

                val lastDecodedMs = DesktopAudioPcmDecoder.streamRange(
                    session = session,
                    startMs = startMs,
                    endMs = endMs,
                ) { chunk, chunkPtsMs ->
                    if (passAnchorPtsMs < 0L) passAnchorPtsMs = chunkPtsMs
                    var offset = 0
                    while (offset < chunk.size) {
                        coroutineContext.ensureActive()
                        val take = minOf(VadWindowSize - pendingLen, chunk.size - offset)
                        chunk.copyInto(pending, pendingLen, offset, offset + take)
                        pendingLen += take
                        offset += take
                        if (pendingLen == VadWindowSize) {
                            assets.vad.acceptWaveform(pending)
                            pendingLen = 0
                            drainSegments()
                        }
                    }
                }
                if (pendingLen > 0) {
                    pending.fill(0f, pendingLen, VadWindowSize)
                    assets.vad.acceptWaveform(pending)
                }
                assets.vad.flush()
                drainSegments()

                val actualDecodedEnd = maxOf(lastDecodedMs, passEmittedEnd)
                val effectiveEnd = when {
                    endMs != null && actualDecodedEnd >= (endMs - EndToleranceMs).coerceAtLeast(startMs) -> endMs
                    endMs == null && knownDurationMs > 0L &&
                        actualDecodedEnd >= (knownDurationMs - TailSnapToleranceMs).coerceAtLeast(startMs) ->
                        maxOf(actualDecodedEnd, knownDurationMs)
                    else -> actualDecodedEnd
                }
                if (effectiveEnd > startMs) {
                    val range = TimeRange(startMs, effectiveEnd)
                    mergedRanges = TimeRanges.merge(mergedRanges + range)
                    mergedCues = TimeRanges.mergeCues(mergedCues, passCues.toList(), range)
                    onProgress(
                        DesktopTranscriptionProgress(
                            cues = mergedCues,
                            coveredRanges = mergedRanges,
                            durationMs = knownDurationMs,
                            flushToDisk = true,
                        ),
                    )
                }
            }

            // Pass 1: anchor to end
            if (knownDurationMs <= 0L) {
                decodeWindow(TimeRanges.nextUncoveredStart(mergedRanges, anchorStartMs), null)
            } else {
                for (gap in TimeRanges.uncoveredGaps(mergedRanges, anchorStartMs, knownDurationMs)) {
                    decodeWindow(gap.startMs, gap.endMs)
                }
            }

            // Pass 2: backfill [0, anchor)
            if (anchorStartMs > 0L) {
                for (gap in TimeRanges.uncoveredGaps(mergedRanges, 0L, anchorStartMs)) {
                    decodeWindow(gap.startMs, gap.endMs)
                }
            }

            val complete = knownDurationMs <= 0L || TimeRanges.isFullyCovered(mergedRanges, knownDurationMs)
            val fullRanges = if (complete && knownDurationMs > 0L) listOf(TimeRange(0L, knownDurationMs)) else mergedRanges
            DesktopTranscriptionResult(mergedCues, fullRanges, knownDurationMs, complete = complete)
        }
    }

    suspend fun release() = engineLock.withLock {
        releaseInternal()
    }

    private fun ensureAssetsLoaded(paths: SpeechModelPaths): LoadedAssets {
        val existingVad = vad
        val existingHotwords = hotwordsFormatter
        if (existingVad != null && existingHotwords != null && loadedAssetPaths == paths) {
            return LoadedAssets(existingVad, existingHotwords)
        }
        releaseInternal()
        if (!paths.encoder.isFile || !paths.decoder.isFile || !paths.joiner.isFile ||
            !paths.tokens.isFile || !paths.sileroVad.isFile
        ) {
            throw IOException("Speech model files missing")
        }
        val silero = SileroVadModelConfig.builder()
            .setModel(paths.sileroVad.absolutePath)
            .setThreshold(0.45f)
            .setMinSilenceDuration(0.35f)
            .setMinSpeechDuration(0.25f)
            .setWindowSize(VadWindowSize)
            .setMaxSpeechDuration(12.0f)
            .build()
        val vadConfig = VadModelConfig.builder()
            .setSileroVadModelConfig(silero)
            .setSampleRate(DesktopAudioPcmDecoder.TargetSampleRate)
            .setNumThreads(1)
            .setProvider("cpu")
            .setDebug(false)
            .build()
        val createdHotwords = HotwordsFormatter.fromTokensFile(paths.tokens)
        val createdVad = Vad(vadConfig)
        vad = createdVad
        hotwordsFormatter = createdHotwords
        loadedAssetPaths = paths
        return LoadedAssets(createdVad, createdHotwords)
    }

    private fun ensureRecognizer(
        paths: SpeechModelPaths,
        threads: Int,
        beamSearch: Boolean,
    ): OfflineRecognizer {
        val key = RecognizerKey(paths = paths, threads = threads, beamSearch = beamSearch)
        val existing = recognizer
        if (existing != null && loadedRecognizerKey == key) return existing
        runCatching { existing?.release() }
        recognizer = null
        loadedRecognizerKey = null
        val transducer = OfflineTransducerModelConfig.builder()
            .setEncoder(paths.encoder.absolutePath)
            .setDecoder(paths.decoder.absolutePath)
            .setJoiner(paths.joiner.absolutePath)
            .build()
        val modelConfig = OfflineModelConfig.builder()
            .setTransducer(transducer)
            .setTokens(paths.tokens.absolutePath)
            .setNumThreads(threads)
            .setProvider("cpu")
            .setDebug(false)
            .setModelingUnit("cjkchar")
            .build()
        val recConfig = OfflineRecognizerConfig.builder()
            .setOfflineModelConfig(modelConfig)
            .setDecodingMethod(if (beamSearch) "modified_beam_search" else "greedy_search")
            .setMaxActivePaths(4)
            .setHotwordsScore(if (beamSearch) 1.5f else 0f)
            .build()
        val createdRec = OfflineRecognizer(recConfig)
        recognizer = createdRec
        loadedRecognizerKey = key
        return createdRec
    }

    private fun decodeSegment(
        recognizer: OfflineRecognizer,
        samples: FloatArray,
        hotwords: String,
    ): String {
        val stream = if (hotwords.isNotEmpty()) recognizer.createStream(hotwords) else recognizer.createStream()
        return try {
            stream.acceptWaveform(samples, DesktopAudioPcmDecoder.TargetSampleRate)
            recognizer.decode(stream)
            cleanDecodedText(recognizer.getResult(stream).text)
        } finally {
            stream.release()
        }
    }

    private fun releaseInternal() {
        runCatching { vad?.release() }
        runCatching { recognizer?.release() }
        vad = null
        recognizer = null
        hotwordsFormatter = null
        loadedAssetPaths = null
        loadedRecognizerKey = null
    }

    companion object {
        private const val VadWindowSize = 512
        private const val AnchorLeadMs = 15_000L
        private const val EndToleranceMs = 2_500L
        private const val TailSnapToleranceMs = 5_000L
        private const val MinSpeechSamples = DesktopAudioPcmDecoder.TargetSampleRate / 5
        private val SpaceAroundCjkPunct = Regex("""\s*([，。！？：；、])\s*""") // ui-text: data
        private val MultiSpace = Regex("""\s{2,}""")

        private fun cleanDecodedText(raw: String): String =
            raw.replace('\u2581', ' ')
                .replace(SpaceAroundCjkPunct, "$1")
                .replace(MultiSpace, " ")
                .trim()
    }
}
