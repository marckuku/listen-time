package io.github.marckuku.listentime.core.speech

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaDataSource
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File
import java.io.IOException
import java.io.InterruptedIOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive

/**
 * Decodes Android-supported audio streams (m4a/AAC, mp3, flac, ogg, wav) into 16 kHz mono float PCM using
 * [MediaExtractor] and [MediaCodec], with no native FFmpeg dependency.
 */
internal object AudioPcmDecoder {
    const val TargetSampleRate = 16_000
    private const val DequeueTimeoutUs = 10_000L

    sealed interface Input {
        data class LocalFile(val file: File) : Input
        data class DataSource(
            val isByteRangeCached: (startPos: Long, endPos: Long) -> Boolean = { _, _ -> false },
            val isFullyCached: () -> Boolean = { false },
            val hasActiveWriter: () -> Boolean = { false },
            val isPlaybackEnded: () -> Boolean = { false },
            val sourceFactory: (followBuffer: Boolean, shouldAbort: () -> Boolean, onWaitingChanged: (Boolean) -> Unit) -> MediaDataSource,
        ) : Input {
            fun asNonBlocking(): DataSource = DataSource(
                isByteRangeCached = isByteRangeCached,
                isFullyCached = isFullyCached,
                hasActiveWriter = { false },
                isPlaybackEnded = { true },
                sourceFactory = { _, shouldAbort, onWaitingChanged ->
                    sourceFactory(false, shouldAbort, onWaitingChanged)
                },
            )
        }
    }

    data class DecodeOutcome(
        val durationMs: Long,
        val lastDecodedMs: Long,
        val aborted: Boolean,
    )

    private data class Packet(
        val size: Int,
        val ptsUs: Long,
    )

    private interface PacketSource : AutoCloseable {
        val format: MediaFormat
        val durationMs: Long
        val isRawPcm: Boolean
        fun seekToMs(positionMs: Long)
        fun readInto(target: ByteBuffer): Packet?
    }

    private class LocalFilePacketSource(file: File) : PacketSource {
        private val extractor = MediaExtractor()
        override val format: MediaFormat
        override val durationMs: Long
        override val isRawPcm: Boolean

        init {
            try {
                extractor.setDataSource(file.absolutePath)
                val trackIndex = findAudioTrack(extractor)
                if (trackIndex < 0) throw IOException("No audio track found")
                extractor.selectTrack(trackIndex)
                format = extractor.getTrackFormat(trackIndex)
                durationMs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                    format.getLong(MediaFormat.KEY_DURATION) / 1000L
                } else {
                    0L
                }
                isRawPcm = format.getString(MediaFormat.KEY_MIME) == MediaFormat.MIMETYPE_AUDIO_RAW
            } catch (error: Throwable) {
                runCatching { extractor.release() }
                throw error
            }
        }

        override fun seekToMs(positionMs: Long) {
            if (positionMs > 0L) {
                extractor.seekTo(positionMs * 1000L, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            }
        }

        override fun readInto(target: ByteBuffer): Packet? {
            val size = extractor.readSampleData(target, 0)
            if (size < 0) return null
            val ptsUs = extractor.sampleTime.coerceAtLeast(0L)
            extractor.advance()
            return Packet(size, ptsUs)
        }

        override fun close() {
            runCatching { extractor.release() }
        }
    }

    private class StreamingPacketSource(
        private val demuxer: Media3AudioDemuxer,
    ) : PacketSource {
        override val format: MediaFormat = demuxer.mediaFormat()
        override val durationMs: Long = demuxer.durationMs
        override val isRawPcm: Boolean = Media3AudioDemuxer.isRawPcm(demuxer.format)

        private var leftover: Media3AudioDemuxer.Sample? = null
        private var leftoverOffset: Int = 0

        override fun seekToMs(positionMs: Long) {
            leftover = null
            leftoverOffset = 0
            demuxer.seekToMs(positionMs)
        }

        override fun readInto(target: ByteBuffer): Packet? {
            val sample = leftover ?: demuxer.nextSample() ?: return null
            val remainingInSample = sample.data.size - leftoverOffset
            val toCopy = minOf(remainingInSample, target.capacity())
            if (toCopy <= 0) {
                leftover = null
                leftoverOffset = 0
                return null
            }
            target.clear()
            target.put(sample.data, leftoverOffset, toCopy)
            target.flip()
            val ptsUs = sample.timeUs
            if (toCopy < remainingInSample) {
                leftover = sample
                leftoverOffset += toCopy
            } else {
                leftover = null
                leftoverOffset = 0
            }
            return Packet(toCopy, ptsUs)
        }

        override fun close() {
            leftover = null
            leftoverOffset = 0
            demuxer.close()
        }
    }

    /**
     * Returns the subset of uncovered [gaps] whose audio bytes are already completely present in local disk cache
     * (zero network traffic, non-blocking).
     */
    fun filterCachedGaps(
        input: Input.DataSource,
        gaps: List<TimeRange>,
    ): List<TimeRange> {
        if (gaps.isEmpty()) return emptyList()
        if (input.isFullyCached()) return gaps
        var source: MediaDataSource? = null
        var demuxer: Media3AudioDemuxer? = null
        return try {
            val created = input.sourceFactory(false, { false }, {})
            source = created
            val opened = Media3AudioDemuxer.open(created) { false } ?: return emptyList()
            demuxer = opened
            opened.filterCachedGaps(gaps, input.isByteRangeCached)
        } catch (_: Throwable) {
            emptyList()
        } finally {
            runCatching { demuxer?.close() }
            runCatching { source?.close() }
        }
    }

    /**
     * Decodes audio within `[startMs, endMs)` (`endMs == null` means through EOF), invoking [onChunk] with
     * monotonically ordered 16 kHz mono float slices and the exact presentation timestamp of each chunk's first sample.
     *
     * Local files use Android's [MediaExtractor]; cache-only [Input.DataSource] streams use [Media3AudioDemuxer] so
     * header parsing and seek byte positions match ExoPlayer's streaming extractors without ever probing EOF.
     */
    suspend fun decodeRange(
        input: Input,
        startMs: Long = 0L,
        minStartMs: Long = startMs,
        endMs: Long? = null,
        shouldAbort: () -> Boolean = { false },
        onDurationResolved: (Long) -> Unit = {},
        onEffectiveStart: (Long) -> Unit = {},
        onWaitingChanged: (Boolean) -> Unit = {},
        onChunk: suspend (samples: FloatArray, startPtsMs: Long) -> Unit,
    ): DecodeOutcome {
        var packetSource: PacketSource? = null
        var customSource: MediaDataSource? = null
        var codec: MediaCodec? = null
        var cancelHandle: kotlinx.coroutines.DisposableHandle? = null
        var durationMs = 0L
        var effectiveStartMs = startMs.coerceAtLeast(0L)
        var lastDecodedMs = effectiveStartMs
        val currentCtx = coroutineContext
        val abortLatched = AtomicBoolean(false)
        val combinedAbort = {
            if (abortLatched.get()) {
                true
            } else if (!currentCtx.isActive || shouldAbort()) {
                abortLatched.set(true)
                true
            } else {
                false
            }
        }
        try {
            packetSource = when (input) {
                is Input.LocalFile -> LocalFilePacketSource(input.file)
                is Input.DataSource -> {
                    val created = input.sourceFactory(true, combinedAbort, onWaitingChanged)
                    customSource = created
                    cancelHandle = currentCtx[Job]?.invokeOnCompletion {
                        abortLatched.set(true)
                    }
                    val demuxer = Media3AudioDemuxer.open(created, combinedAbort)
                        ?: return DecodeOutcome(durationMs, lastDecodedMs, aborted = true)
                    effectiveStartMs = demuxer.resolveCachedStartMs(
                        desiredStartMs = effectiveStartMs,
                        minAllowedStartMs = minStartMs,
                        isByteRangeCached = input.isByteRangeCached,
                    )
                    lastDecodedMs = effectiveStartMs
                    StreamingPacketSource(demuxer)
                }
            }
            if (combinedAbort()) {
                return DecodeOutcome(durationMs, lastDecodedMs, aborted = true)
            }
            onEffectiveStart(effectiveStartMs)

            val format = packetSource.format
            val mime = format.getString(MediaFormat.KEY_MIME) ?: throw IOException("Missing audio MIME")
            durationMs = packetSource.durationMs
            if (durationMs > 0L) onDurationResolved(durationMs)

            if (effectiveStartMs > 0L) {
                packetSource.seekToMs(effectiveStartMs)
            }

            var sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else {
                44_100
            }
            var channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else {
                1
            }
            var pcmEncoding = if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                format.getInteger(MediaFormat.KEY_PCM_ENCODING)
            } else {
                AudioFormat.ENCODING_PCM_16BIT
            }
            val resampler = LinearResampler(sampleRate, TargetSampleRate)

            suspend fun emitPcm(buffer: ByteBuffer, sizeBytes: Int, framePtsMs: Long) {
                val inWindow = (framePtsMs + 2000L >= effectiveStartMs) && (endMs == null || framePtsMs < endMs)
                if (!inWindow || sizeBytes <= 0) return
                val mono = downmixToMono(buffer, sizeBytes, channelCount, pcmEncoding)
                val resampled = resampler.process(mono)
                if (resampled.isEmpty()) return
                var trimStart = 0
                var chunkStartMs = framePtsMs
                if (framePtsMs < effectiveStartMs) {
                    val skipMs = effectiveStartMs - framePtsMs
                    trimStart = ((skipMs * TargetSampleRate) / 1000L).toInt().coerceAtMost(resampled.size)
                    chunkStartMs = effectiveStartMs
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
                    val chunkDurationMs = (slice.size.toLong() * 1000L) / TargetSampleRate
                    lastDecodedMs = maxOf(lastDecodedMs, chunkStartMs + chunkDurationMs)
                    onChunk(slice, chunkStartMs)
                }
            }

            if (packetSource.isRawPcm) {
                val rawBuffer = ByteBuffer.allocate(32 * 1024)
                while (true) {
                    coroutineContext.ensureActive()
                    if (combinedAbort()) {
                        return DecodeOutcome(durationMs, lastDecodedMs, aborted = true)
                    }
                    rawBuffer.clear()
                    val packet = packetSource.readInto(rawBuffer) ?: break
                    if (combinedAbort()) {
                        return DecodeOutcome(durationMs, lastDecodedMs, aborted = true)
                    }
                    val ptsMs = packet.ptsUs / 1000L
                    if (endMs != null && ptsMs >= endMs + 500L) break
                    rawBuffer.position(0)
                    rawBuffer.limit(packet.size)
                    emitPcm(rawBuffer, packet.size, ptsMs)
                }
                return DecodeOutcome(durationMs, lastDecodedMs, aborted = combinedAbort())
            }

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false

            while (!outputDone) {
                coroutineContext.ensureActive()
                if (combinedAbort()) {
                    return DecodeOutcome(durationMs, lastDecodedMs, aborted = true)
                }

                if (!inputDone) {
                    val inputIndex = codec.dequeueInputBuffer(DequeueTimeoutUs)
                    if (inputIndex >= 0) {
                        val buffer = codec.getInputBuffer(inputIndex)
                        val packet = if (buffer != null) {
                            try {
                                packetSource.readInto(buffer)
                            } catch (_: InterruptedIOException) {
                                return DecodeOutcome(durationMs, lastDecodedMs, aborted = true)
                            }
                        } else {
                            null
                        }
                        if (combinedAbort()) {
                            return DecodeOutcome(durationMs, lastDecodedMs, aborted = true)
                        }
                        if (packet == null) {
                            codec.queueInputBuffer(inputIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else if (endMs != null && packet.ptsUs >= (endMs + 500L) * 1000L) {
                            codec.queueInputBuffer(inputIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inputIndex, 0, packet.size, packet.ptsUs, 0)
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
                            outBuffer.position(info.offset)
                            outBuffer.limit(info.offset + info.size)
                            emitPcm(outBuffer, info.size, info.presentationTimeUs / 1000L)
                        }
                        codec.releaseOutputBuffer(outputIndex, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }
            if (combinedAbort()) {
                return DecodeOutcome(durationMs, lastDecodedMs, aborted = true)
            }
            return DecodeOutcome(durationMs, lastDecodedMs, aborted = false)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: InterruptedIOException) {
            return DecodeOutcome(durationMs, lastDecodedMs, aborted = true)
        } catch (error: Throwable) {
            if (combinedAbort()) {
                return DecodeOutcome(durationMs, lastDecodedMs, aborted = true)
            }
            throw error
        } finally {
            cancelHandle?.dispose()
            onWaitingChanged(false)
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { packetSource?.close() }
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
