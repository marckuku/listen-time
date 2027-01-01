package io.github.marckuku.listentime.core.speech

import android.media.MediaDataSource
import android.media.MediaFormat
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.DataReader
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.MediaFormatUtil
import androidx.media3.common.util.ParsableByteArray
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.DefaultExtractorInput
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.DiscardingTrackOutput
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.TrackOutput
import java.io.EOFException
import java.io.IOException

/**
 * Streaming audio demuxer backed by Media3's [DefaultExtractorsFactory] — the exact same extractors and seek maps
 * ExoPlayer uses when playing the episode.
 *
 * Unlike Android's Stagefright [android.media.MediaExtractor], Media3's `Mp4Extractor` and `Mp3Extractor` stop probing
 * as soon as header metadata is parsed and never jump to EOF (ID3v1 / trailing atoms) or linearly scan uncached holes
 * on seek, so partial buffer-following caches decode immediately without stalling.
 */
@OptIn(UnstableApi::class)
internal class Media3AudioDemuxer private constructor(
    private val source: MediaDataSource,
    private val shouldAbort: () -> Boolean,
) : AutoCloseable {
    data class Sample(
        val data: ByteArray,
        val timeUs: Long,
    )

    private val reader = DataSourceReader(source, shouldAbort)
    private val positionHolder = PositionHolder()
    private val pendingSamples = ArrayDeque<Sample>()

    private var totalLength: Long = C.LENGTH_UNSET.toLong()
    private var extractor: Extractor? = null
    private var input: DefaultExtractorInput? = null
    private var audioTrackId: Int = C.INDEX_UNSET
    private var trackFormat: Format? = null
    private var seekMap: SeekMap? = null
    private var tracksEnded = false
    private var eof = false

    private var sampleBuffer = ByteArray(InitialSampleCapacity)
    private var sampleBufferSize = 0

    val format: Format
        get() = checkNotNull(trackFormat) { "Demuxer not opened" }

    val durationMs: Long
        get() {
            val durUs = seekMap?.durationUs ?: C.TIME_UNSET
            return if (durUs != C.TIME_UNSET && durUs > 0L) durUs / 1000L else 0L
        }

    fun mediaFormat(): MediaFormat {
        val fmt = format
        val mf = MediaFormatUtil.createMediaFormatFromFormat(fmt)
        if (!mf.containsKey(MediaFormat.KEY_MIME) && fmt.sampleMimeType != null) {
            mf.setString(MediaFormat.KEY_MIME, fmt.sampleMimeType)
        }
        val durUs = seekMap?.durationUs ?: C.TIME_UNSET
        if (durUs != C.TIME_UNSET && durUs > 0L) {
            mf.setLong(MediaFormat.KEY_DURATION, durUs)
        }
        return mf
    }

    /**
     * Sniffs the container and reads header metadata until the audio track format and seek map are available.
     * Returns `false` if [shouldAbort] triggered before preparation finished.
     */
    fun prepare(): Boolean {
        val size = source.size
        if (shouldAbort()) return false
        totalLength = if (size > 0L) size else C.LENGTH_UNSET.toLong()

        reader.position = 0L
        var sniffInput = DefaultExtractorInput(reader, 0L, totalLength)
        val candidates = DefaultExtractorsFactory().createExtractors()
        var chosen: Extractor? = null
        for (candidate in candidates) {
            if (shouldAbort()) return false
            val matched = try {
                candidate.sniff(sniffInput)
            } catch (_: EOFException) {
                false
            } finally {
                sniffInput.resetPeekPosition()
            }
            if (matched) {
                chosen = candidate
                break
            }
        }
        if (shouldAbort()) return false
        val selected = chosen ?: throw IOException("Unsupported audio stream format")
        extractor = selected
        selected.init(output)

        // Reset input cleanly to position 0 for metadata parsing.
        reader.position = 0L
        input = DefaultExtractorInput(reader, 0L, totalLength)

        var iterations = 0
        while (!isPrepared() && !eof) {
            if (shouldAbort()) return false
            if (++iterations > MaxPrepareIterations) {
                throw IOException("Audio header parsing exceeded limit")
            }
            stepExtractor()
        }
        if (shouldAbort()) return false
        if (trackFormat == null) throw IOException("No audio track found")
        return true
    }

    /**
     * Picks the earliest start timestamp in `[minAllowedStartMs, desiredStartMs]` whose byte range up to
     * [desiredStartMs] is already completely cached locally, so normal start-from-0 playback never drops the opening
     * seconds even if ASR begins a few seconds later, while mid-episode resumes/seeks never step into uncached holes.
     */
    fun resolveCachedStartMs(
        desiredStartMs: Long,
        minAllowedStartMs: Long,
        isByteRangeCached: (startPos: Long, endPos: Long) -> Boolean,
    ): Long {
        val clampedDesired = desiredStartMs.coerceAtLeast(0L)
        val floorMs = minAllowedStartMs.coerceIn(0L, clampedDesired)
        if (clampedDesired <= floorMs) return clampedDesired
        val map = seekMap ?: return clampedDesired
        if (!map.isSeekable) {
            return if (floorMs == 0L && clampedDesired <= FullHeadSnapWindowMs) 0L else clampedDesired
        }

        val targetByte = map.getSeekPoints(clampedDesired * 1000L).first.position
        val candidates = ArrayList<Long>(5)
        if (clampedDesired <= FullHeadSnapWindowMs && floorMs == 0L) {
            candidates += 0L
        }
        for (lead in CachedBacktrackLeadsMs) {
            val cand = (clampedDesired - lead).coerceAtLeast(floorMs)
            if (cand < clampedDesired && cand !in candidates) {
                candidates += cand
            }
        }
        candidates.sort()
        for (cand in candidates) {
            val candByte = map.getSeekPoints(cand * 1000L).first.position
            if (candByte >= targetByte || isByteRangeCached(candByte, targetByte)) {
                return cand
            }
        }
        return clampedDesired
    }

    /** Returns the subset of uncovered [gaps] whose byte spans are already completely cached locally. */
    fun filterCachedGaps(
        gaps: List<TimeRange>,
        isByteRangeCached: (startPos: Long, endPos: Long) -> Boolean,
    ): List<TimeRange> {
        if (gaps.isEmpty()) return emptyList()
        val map = seekMap ?: return emptyList()
        if (!map.isSeekable) return emptyList()
        return gaps.filter { gap ->
            if (gap.endMs <= gap.startMs) return@filter false
            val startByte = map.getSeekPoints(gap.startMs * 1000L).first.position
            val endByte = map.getSeekPoints(gap.endMs * 1000L).first.position
            if (endByte > startByte) {
                isByteRangeCached(startByte, endByte)
            } else {
                isByteRangeCached(startByte, startByte + 1L)
            }
        }
    }

    /** Seeks using the exact same [SeekMap.getSeekPoints] first point ExoPlayer uses. */
    fun seekToMs(positionMs: Long) {
        if (positionMs <= 0L) return
        val map = seekMap ?: return
        if (!map.isSeekable) return
        val targetUs = positionMs * 1000L
        val point = map.getSeekPoints(targetUs).first
        val ext = extractor ?: return
        pendingSamples.clear()
        sampleBufferSize = 0
        eof = false
        ext.seek(point.position, point.timeUs)
        reader.position = point.position
        input = DefaultExtractorInput(reader, point.position, totalLength)
    }

    /** Returns the next elementary audio frame, or `null` at EOF or when [shouldAbort] becomes true. */
    fun nextSample(): Sample? {
        while (pendingSamples.isEmpty() && !eof) {
            if (shouldAbort()) return null
            stepExtractor()
        }
        return pendingSamples.removeFirstOrNull()
    }

    override fun close() {
        runCatching { extractor?.release() }
        extractor = null
        input = null
        pendingSamples.clear()
        sampleBufferSize = 0
    }

    private fun isPrepared(): Boolean =
        trackFormat != null && seekMap != null && (tracksEnded || pendingSamples.isNotEmpty())

    private fun stepExtractor() {
        val ext = extractor ?: run {
            eof = true
            return
        }
        val currentInput = input ?: run {
            eof = true
            return
        }
        positionHolder.position = currentInput.position
        val result = try {
            ext.read(currentInput, positionHolder)
        } catch (end: EOFException) {
            if (shouldAbort()) {
                eof = true
                return
            }
            // Some containers report truncated tail at EOF; treat cleanly once metadata is ready.
            if (trackFormat != null) {
                eof = true
                return
            }
            throw end
        }
        when (result) {
            Extractor.RESULT_CONTINUE -> Unit
            Extractor.RESULT_SEEK -> {
                val targetPos = positionHolder.position.coerceAtLeast(0L)
                reader.position = targetPos
                input = DefaultExtractorInput(reader, targetPos, totalLength)
            }
            Extractor.RESULT_END_OF_INPUT -> {
                eof = true
            }
        }
    }

    private val audioTrackOutput = object : TrackOutput {
        private val scratch = ByteArray(ReadScratchSize)

        override fun format(format: Format) {
            trackFormat = format
        }

        override fun sampleData(
            input: DataReader,
            length: Int,
            allowEndOfInput: Boolean,
            sampleDataPart: Int,
        ): Int {
            if (length <= 0) return 0
            val toRead = minOf(length, scratch.size)
            val bytesRead = input.read(scratch, 0, toRead)
            if (bytesRead == C.RESULT_END_OF_INPUT) {
                if (allowEndOfInput) return C.RESULT_END_OF_INPUT
                throw EOFException()
            }
            if (sampleDataPart == TrackOutput.SAMPLE_DATA_PART_MAIN && bytesRead > 0) {
                appendSampleBytes(scratch, 0, bytesRead)
            }
            return bytesRead
        }

        override fun sampleData(
            data: ParsableByteArray,
            length: Int,
            sampleDataPart: Int,
        ) {
            if (length <= 0) return
            if (sampleDataPart == TrackOutput.SAMPLE_DATA_PART_MAIN) {
                ensureCapacity(sampleBufferSize + length)
                data.readBytes(sampleBuffer, sampleBufferSize, length)
                sampleBufferSize += length
            } else {
                data.skipBytes(length)
            }
        }

        override fun sampleMetadata(
            timeUs: Long,
            flags: Int,
            size: Int,
            offset: Int,
            cryptoData: TrackOutput.CryptoData?,
        ) {
            val safeOffset = offset.coerceIn(0, sampleBufferSize)
            val end = sampleBufferSize - safeOffset
            val start = (end - size).coerceAtLeast(0)
            val count = (end - start).coerceAtLeast(0)
            if (count > 0) {
                pendingSamples.addLast(Sample(sampleBuffer.copyOfRange(start, end), timeUs.coerceAtLeast(0L)))
            }
            if (safeOffset > 0) {
                sampleBuffer.copyInto(sampleBuffer, destinationOffset = 0, startIndex = end, endIndex = sampleBufferSize)
                sampleBufferSize = safeOffset
            } else {
                sampleBufferSize = 0
            }
        }
    }

    private val output = object : ExtractorOutput {
        override fun track(id: Int, type: Int): TrackOutput {
            if (type == C.TRACK_TYPE_AUDIO && (audioTrackId == C.INDEX_UNSET || audioTrackId == id)) {
                audioTrackId = id
                return audioTrackOutput
            }
            return DiscardingTrackOutput()
        }

        override fun endTracks() {
            tracksEnded = true
        }

        override fun seekMap(seekMap: SeekMap) {
            this@Media3AudioDemuxer.seekMap = seekMap
        }
    }

    private fun appendSampleBytes(src: ByteArray, offset: Int, length: Int) {
        ensureCapacity(sampleBufferSize + length)
        src.copyInto(sampleBuffer, destinationOffset = sampleBufferSize, startIndex = offset, endIndex = offset + length)
        sampleBufferSize += length
    }

    private fun ensureCapacity(required: Int) {
        if (required <= sampleBuffer.size) return
        var next = sampleBuffer.size
        while (next < required) next *= 2
        sampleBuffer = sampleBuffer.copyOf(next)
    }

    private class DataSourceReader(
        private val source: MediaDataSource,
        private val shouldAbort: () -> Boolean,
    ) : DataReader {
        var position: Long = 0L

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (length == 0) return 0
            if (shouldAbort()) return C.RESULT_END_OF_INPUT
            val read = source.readAt(position, buffer, offset, length)
            if (read < 0) return C.RESULT_END_OF_INPUT
            position += read
            return read
        }
    }

    companion object {
        private const val InitialSampleCapacity = 16 * 1024
        private const val ReadScratchSize = 8 * 1024
        private const val MaxPrepareIterations = 4096
        private const val FullHeadSnapWindowMs = 15_000L
        private val CachedBacktrackLeadsMs = longArrayOf(10_000L, 5_000L, 2_000L)

        fun open(
            source: MediaDataSource,
            shouldAbort: () -> Boolean,
        ): Media3AudioDemuxer? {
            val demuxer = Media3AudioDemuxer(source, shouldAbort)
            return try {
                if (demuxer.prepare()) {
                    demuxer
                } else {
                    demuxer.close()
                    null
                }
            } catch (error: Throwable) {
                demuxer.close()
                throw error
            }
        }

        fun isRawPcm(format: Format): Boolean = format.sampleMimeType == MimeTypes.AUDIO_RAW
    }
}
