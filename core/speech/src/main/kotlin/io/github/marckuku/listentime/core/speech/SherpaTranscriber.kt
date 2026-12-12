package io.github.marckuku.listentime.core.speech

import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig
import com.k2fsa.sherpa.onnx.SileroVadModelConfig
import com.k2fsa.sherpa.onnx.Vad
import com.k2fsa.sherpa.onnx.VadModelConfig
import java.io.IOException
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Runs Silero VAD + X-ASR Zipformer Transducer (int8, zh-en-punct) via sherpa-onnx with native hotwords
 * (`modified_beam_search`) to turn an episode's audio into timestamped cues.
 *
 * When [anchorPositionMs] is past the opening seconds, transcribes `[anchor - 15s, end)` first so the listener
 * immediately sees the lines around what they are hearing, then fills `[0, anchor - 15s)` in the background.
 */
internal class SherpaTranscriber {
    private val engineLock = Mutex()
    private var loadedPaths: SpeechModelPaths? = null
    private var recognizer: OfflineRecognizer? = null
    private var vad: Vad? = null
    private var hotwordsFormatter: HotwordsFormatter? = null

    suspend fun transcribe(
        paths: SpeechModelPaths,
        input: AudioPcmDecoder.Input,
        anchorPositionMs: Long,
        glossaryProvider: () -> List<GlossaryEntry>,
        onProgress: suspend (cues: List<TranscriptCue>, fraction: Float) -> Unit,
    ): List<TranscriptCue> = engineLock.withLock {
        val engine = ensureLoaded(paths)
        val collected = mutableListOf<TranscriptCue>()
        val anchorStartMs = (anchorPositionMs - AnchorLeadMs).coerceAtLeast(0L)
        val splitRun = anchorStartMs >= MinSplitAnchorMs

        // Cache the formatted hotwords string per glossary snapshot so live edits apply on the next segment.
        var lastEntries: List<GlossaryEntry>? = null
        var cachedHotwords = ""
        fun currentHotwords(): String {
            val entries = glossaryProvider()
            if (entries != lastEntries) {
                lastEntries = entries
                cachedHotwords = engine.hotwords.format(entries)
            }
            return cachedHotwords
        }

        var totalDurationMs = 0L
        if (splitRun) {
            totalDurationMs = runPass(
                recognizer = engine.recognizer,
                vad = engine.vad,
                input = input,
                startMs = anchorStartMs,
                endMs = null,
                hotwordsProvider = ::currentHotwords,
                onCue = { cue ->
                    collected += cue
                    val sorted = collected.sortedBy { it.startMs }
                    val progress = estimateProgress(totalDurationMs, firstPassDone = false, currentEndMs = cue.endMs, anchorStartMs = anchorStartMs)
                    onProgress(sorted, progress)
                },
            )
            // Backfill the opening segment [0, anchorStartMs) so the full episode is saved.
            runPass(
                recognizer = engine.recognizer,
                vad = engine.vad,
                input = input,
                startMs = 0L,
                endMs = anchorStartMs,
                hotwordsProvider = ::currentHotwords,
                onCue = { cue ->
                    collected += cue
                    val sorted = collected.sortedBy { it.startMs }
                    val progress = estimateProgress(totalDurationMs, firstPassDone = true, currentEndMs = cue.endMs, anchorStartMs = anchorStartMs)
                    onProgress(sorted, progress)
                },
            )
        } else {
            totalDurationMs = runPass(
                recognizer = engine.recognizer,
                vad = engine.vad,
                input = input,
                startMs = 0L,
                endMs = null,
                hotwordsProvider = ::currentHotwords,
                onCue = { cue ->
                    collected += cue
                    val progress = if (totalDurationMs > 0L) {
                        (cue.endMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0.02f, 0.99f)
                    } else {
                        0.5f
                    }
                    onProgress(collected.toList(), progress)
                },
            )
        }
        collected.sortedBy { it.startMs }
    }

    suspend fun release() = engineLock.withLock {
        releaseInternal()
    }

    private data class LoadedEngine(
        val recognizer: OfflineRecognizer,
        val vad: Vad,
        val hotwords: HotwordsFormatter,
    )

    private fun ensureLoaded(paths: SpeechModelPaths): LoadedEngine {
        val existingRec = recognizer
        val existingVad = vad
        val existingHotwords = hotwordsFormatter
        if (existingRec != null && existingVad != null && existingHotwords != null && loadedPaths == paths) {
            return LoadedEngine(existingRec, existingVad, existingHotwords)
        }
        releaseInternal()
        if (!paths.encoder.isFile || !paths.decoder.isFile || !paths.joiner.isFile || !paths.tokens.isFile || !paths.sileroVad.isFile) {
            throw IOException("Speech model files missing")
        }
        val threads = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(2, 4)
        val recConfig = OfflineRecognizerConfig(
            modelConfig = OfflineModelConfig(
                transducer = OfflineTransducerModelConfig(
                    encoder = paths.encoder.absolutePath,
                    decoder = paths.decoder.absolutePath,
                    joiner = paths.joiner.absolutePath,
                ),
                tokens = paths.tokens.absolutePath,
                numThreads = threads,
                provider = "cpu",
                debug = false,
                modelingUnit = "cjkchar",
            ),
            decodingMethod = "modified_beam_search",
            maxActivePaths = 4,
            hotwordsScore = 1.5f,
        )
        val vadConfig = VadModelConfig(
            sileroVadModelConfig = SileroVadModelConfig(
                model = paths.sileroVad.absolutePath,
                threshold = 0.45f,
                minSilenceDuration = 0.35f,
                minSpeechDuration = 0.25f,
                windowSize = VadWindowSize,
                maxSpeechDuration = 12.0f,
            ),
            sampleRate = AudioPcmDecoder.TargetSampleRate,
            numThreads = 1,
            provider = "cpu",
            debug = false,
        )
        val createdHotwords = HotwordsFormatter.fromTokensFile(paths.tokens)
        val createdRec = OfflineRecognizer(assetManager = null, config = recConfig)
        val createdVad = try {
            Vad(assetManager = null, config = vadConfig)
        } catch (error: Throwable) {
            runCatching { createdRec.release() }
            throw error
        }
        recognizer = createdRec
        vad = createdVad
        hotwordsFormatter = createdHotwords
        loadedPaths = paths
        return LoadedEngine(createdRec, createdVad, createdHotwords)
    }

    private fun releaseInternal() {
        runCatching { vad?.release() }
        runCatching { recognizer?.release() }
        vad = null
        recognizer = null
        hotwordsFormatter = null
        loadedPaths = null
    }

    private suspend fun runPass(
        recognizer: OfflineRecognizer,
        vad: Vad,
        input: AudioPcmDecoder.Input,
        startMs: Long,
        endMs: Long?,
        hotwordsProvider: () -> String,
        onCue: suspend (TranscriptCue) -> Unit,
    ): Long {
        vad.reset()
        var passAnchorPtsMs = -1L
        val pending = FloatArray(VadWindowSize)
        var pendingLen = 0

        suspend fun drainSegments() {
            while (!vad.empty()) {
                coroutineContext.ensureActive()
                val segment = vad.front()
                vad.pop()
                val samples = segment.samples
                if (samples.size < MinSpeechSamples) continue
                val baseMs = if (passAnchorPtsMs >= 0L) passAnchorPtsMs else startMs
                val cueStartMs = baseMs + (segment.start * 1000L) / AudioPcmDecoder.TargetSampleRate
                val cueDurationMs = (samples.size.toLong() * 1000L) / AudioPcmDecoder.TargetSampleRate
                val cueEndMs = cueStartMs + cueDurationMs
                val text = decodeSegment(recognizer, samples, hotwordsProvider())
                if (text.isNotEmpty()) {
                    onCue(TranscriptCue(cueStartMs, cueEndMs, text))
                }
            }
        }

        val durationMs = AudioPcmDecoder.decodeRange(input, startMs, endMs) { chunk, chunkPtsMs ->
            if (passAnchorPtsMs < 0L) passAnchorPtsMs = chunkPtsMs
            var offset = 0
            while (offset < chunk.size) {
                coroutineContext.ensureActive()
                val take = minOf(VadWindowSize - pendingLen, chunk.size - offset)
                chunk.copyInto(pending, pendingLen, offset, offset + take)
                pendingLen += take
                offset += take
                if (pendingLen == VadWindowSize) {
                    vad.acceptWaveform(pending)
                    pendingLen = 0
                    drainSegments()
                }
            }
        }
        if (pendingLen > 0) {
            pending.fill(0f, pendingLen, VadWindowSize)
            vad.acceptWaveform(pending)
        }
        vad.flush()
        drainSegments()
        return durationMs
    }

    private fun decodeSegment(recognizer: OfflineRecognizer, samples: FloatArray, hotwords: String): String {
        val stream = if (hotwords.isNotEmpty()) recognizer.createStream(hotwords) else recognizer.createStream()
        return try {
            stream.acceptWaveform(samples, AudioPcmDecoder.TargetSampleRate)
            recognizer.decode(stream)
            cleanDecodedText(recognizer.getResult(stream).text)
        } finally {
            stream.release()
        }
    }

    private fun estimateProgress(
        durationMs: Long,
        firstPassDone: Boolean,
        currentEndMs: Long,
        anchorStartMs: Long,
    ): Float {
        if (durationMs <= 0L) return if (firstPassDone) 0.85f else 0.4f
        val coveredMs = if (!firstPassDone) {
            (currentEndMs - anchorStartMs).coerceAtLeast(0L)
        } else {
            (durationMs - anchorStartMs).coerceAtLeast(0L) + currentEndMs.coerceAtMost(anchorStartMs)
        }
        return (coveredMs.toFloat() / durationMs.toFloat()).coerceIn(0.02f, 0.99f)
    }

    companion object {
        private const val VadWindowSize = 512
        private const val AnchorLeadMs = 15_000L
        private const val MinSplitAnchorMs = 20_000L
        private const val MinSpeechSamples = AudioPcmDecoder.TargetSampleRate / 5
        private val SpaceAroundCjkPunct = Regex("""\s*([，。！？：；、])\s*""") // ui-text: data
        private val MultiSpace = Regex("""\s{2,}""")

        internal fun cleanDecodedText(raw: String): String =
            raw.replace('\u2581', ' ')
                .replace(SpaceAroundCjkPunct, "$1")
                .replace(MultiSpace, " ")
                .trim()
    }
}
