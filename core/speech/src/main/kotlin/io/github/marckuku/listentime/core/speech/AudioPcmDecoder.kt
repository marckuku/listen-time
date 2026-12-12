package io.github.marckuku.listentime.core.speech

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaDataSource
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File
import java.io.IOException
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Decodes Android-supported audio streams (m4a/AAC, mp3, flac, ogg, wav) into 16 kHz mono float PCM using
 * [MediaExtractor] and [MediaCodec], with no native FFmpeg dependency.
 */
internal object AudioPcmDecoder {
    const val TargetSampleRate = 16_000
    private const val DequeueTimeoutUs = 10_000L

    sealed interface Input {
        data class LocalFile(val file: File) : Input
        data class DataSource(val sourceFactory: () -> MediaDataSource) : Input
    }

    /**
     * Decodes audio within `[startMs, endMs)` (`endMs == null` means through EOF), invoking [onChunk] with
     * monotonically ordered 16 kHz mono float slices and the exact presentation timestamp of each chunk's first sample.
     * Returns the container's reported duration in ms if known.
     */
    suspend fun decodeRange(
        input: Input,
        startMs: Long = 0L,
        endMs: Long? = null,
        onChunk: suspend (samples: FloatArray, startPtsMs: Long) -> Unit,
    ): Long {
        val extractor = MediaExtractor()
        var customSource: MediaDataSource? = null
        var codec: MediaCodec? = null
        try {
            when (input) {
                is Input.LocalFile -> extractor.setDataSource(input.file.absolutePath)
                is Input.DataSource -> {
                    customSource = input.sourceFactory()
                    extractor.setDataSource(customSource)
                }
            }
            val trackIndex = findAudioTrack(extractor)
            if (trackIndex < 0) throw IOException("No audio track found")
            extractor.selectTrack(trackIndex)

            val format = extractor.getTrackFormat(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: throw IOException("Missing audio MIME")
            val durationMs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION) / 1000L
            } else {
                0L
            }

            if (startMs > 0L) {
                extractor.seekTo(startMs * 1000L, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            }

            var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channelCount = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            var pcmEncoding = AudioFormat.ENCODING_PCM_16BIT

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            val resampler = LinearResampler(sampleRate, TargetSampleRate)

            while (!outputDone) {
                coroutineContext.ensureActive()

                if (!inputDone) {
                    val inputIndex = codec.dequeueInputBuffer(DequeueTimeoutUs)
                    if (inputIndex >= 0) {
                        val buffer = codec.getInputBuffer(inputIndex)
                        val sampleSize = if (buffer != null) extractor.readSampleData(buffer, 0) else -1
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inputIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            val ptsUs = extractor.sampleTime.coerceAtLeast(0L)
                            if (endMs != null && ptsUs >= (endMs + 500L) * 1000L) {
                                codec.queueInputBuffer(inputIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inputIndex, 0, sampleSize, ptsUs, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outputIndex = codec.dequeueOutputBuffer(info, DequeueTimeoutUs)
                when {
                    outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFormat = codec.outputFormat
                        if (outFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            resampler.updateInputRate(sampleRate)
                        }
                        if (outFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = outFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                        if (outFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                            pcmEncoding = outFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        }
                    }
                    outputIndex >= 0 -> {
                        val outBuffer = codec.getOutputBuffer(outputIndex)
                        if (outBuffer != null && info.size > 0) {
                            val framePtsMs = info.presentationTimeUs / 1000L
                            val inWindow = (framePtsMs + 2000L >= startMs) && (endMs == null || framePtsMs < endMs)
                            if (inWindow) {
                                outBuffer.position(info.offset)
                                outBuffer.limit(info.offset + info.size)
                                val mono = downmixToMono(outBuffer, info.size, channelCount, pcmEncoding)
                                val resampled = resampler.process(mono)
                                if (resampled.isNotEmpty()) {
                                    // Trim samples strictly before startMs or after endMs if needed.
                                    var trimStart = 0
                                    var chunkStartMs = framePtsMs
                                    if (framePtsMs < startMs) {
                                        val skipMs = startMs - framePtsMs
                                        trimStart = ((skipMs * TargetSampleRate) / 1000L).toInt().coerceAtMost(resampled.size)
                                        chunkStartMs = startMs
                                    }
                                    var trimEnd = resampled.size
                                    if (endMs != null) {
                                        val maxSamples = (((endMs - framePtsMs) * TargetSampleRate) / 1000L).toInt()
                                        if (maxSamples < trimEnd) trimEnd = maxSamples.coerceAtLeast(trimStart)
                                    }
                                    if (trimEnd > trimStart) {
                                        val slice = if (trimStart == 0 && trimEnd == resampled.size) {
                                            resampled
                                        } else {
                                            resampled.copyOfRange(trimStart, trimEnd)
                                        }
                                        onChunk(slice, chunkStartMs)
                                    }
                                }
                            }
                        }
                        codec.releaseOutputBuffer(outputIndex, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }
            return durationMs
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
            runCatching { customSource?.close() }
        }
    }

    private fun findAudioTrack(extractor: MediaExtractor): Int {
        for (i in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith("audio/")) return i
        }
        return -1
    }

    private fun downmixToMono(
        buffer: java.nio.ByteBuffer,
        sizeBytes: Int,
        channels: Int,
        pcmEncoding: Int,
    ): FloatArray {
        val safeChannels = channels.coerceAtLeast(1)
        val duplicate = buffer.slice().order(ByteOrder.LITTLE_ENDIAN)
        return when (pcmEncoding) {
            AudioFormat.ENCODING_PCM_FLOAT -> {
                val floatCount = sizeBytes / 4
                val frames = floatCount / safeChannels
                val out = FloatArray(frames)
                val fb = duplicate.asFloatBuffer()
                for (f in 0 until frames) {
                    var sum = 0f
                    for (c in 0 until safeChannels) sum += fb.get()
                    out[f] = (sum / safeChannels).coerceIn(-1f, 1f)
                }
                out
            }
            else -> {
                val shortCount = sizeBytes / 2
                val frames = shortCount / safeChannels
                val out = FloatArray(frames)
                val sb = duplicate.asShortBuffer()
                for (f in 0 until frames) {
                    var sum = 0f
                    for (c in 0 until safeChannels) sum += sb.get() / 32768f
                    out[f] = (sum / safeChannels).coerceIn(-1f, 1f)
                }
                out
            }
        }
    }

    private class LinearResampler(
        private var inputRate: Int,
        private val outputRate: Int,
    ) {
        private var lastSample = 0f
        private var hasLast = false
        private var phase = 0.0

        fun updateInputRate(rate: Int) {
            if (rate > 0 && rate != inputRate) {
                inputRate = rate
                phase = 0.0
                hasLast = false
            }
        }

        fun process(input: FloatArray): FloatArray {
            if (input.isEmpty()) return FloatArray(0)
            if (inputRate == outputRate) return input
            val step = inputRate.toDouble() / outputRate.toDouble()
            val estimated = ((input.size / step) + 2).toInt().coerceAtLeast(1)
            val result = FloatArray(estimated)
            var outCount = 0
            while (phase < input.size) {
                val idx = phase.toInt()
                val frac = (phase - idx).toFloat()
                val s0 = if (idx == 0 && phase < 0.0) lastSample else input[idx]
                val s1 = if (idx + 1 < input.size) input[idx + 1] else s0
                if (outCount >= result.size) break
                result[outCount++] = s0 + (s1 - s0) * frac
                phase += step
            }
            phase -= input.size
            lastSample = input[input.size - 1]
            hasLast = true
            return if (outCount == result.size) result else result.copyOf(outCount)
        }
    }
}
