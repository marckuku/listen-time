package io.github.marckuku.listentime.core.speech

import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Host registration hook allowing `:desktopApp` (JDK 22+ Panama FFM) to supply native zero-dependency
 * audio-to-WAV transcoders (Windows Media Foundation, Linux `libmpv` `ao=pcm`) without raising `:core:speech`
 * past JVM 17.
 */
object DesktopSpeechPlatform {
    @Volatile
    internal var platformTranscoder: ((inputFile: File, outputWav: File, sampleRate: Int) -> Boolean)? = null

    fun registerPcmTranscoder(transcoder: (inputFile: File, outputWav: File, sampleRate: Int) -> Boolean) {
        platformTranscoder = transcoder
    }
}

/**
 * Decodes local desktop audio files (M4A/AAC, MP3, FLAC, OGG, WAV) into 16 kHz mono Float32 PCM chunks:
 * - Direct WAV fast-path for uncompressed 16 kHz mono WAV inputs;
 * - macOS: built-in `/usr/bin/afconvert` (Apple CoreAudio, zero external installs);
 * - Windows: registered Media Foundation transcoder, falling back to `ffmpeg.exe`;
 * - Linux: `ffmpeg` on `PATH`, falling back to registered `libmpv` `ao=pcm` transcoder.
 */
internal object DesktopAudioPcmDecoder {
    const val TargetSampleRate = 16_000
    private const val BytesPerSample = 4
    private const val ChunkSamples = 4096

    internal class DecodedPcmSession(
        val wavFile: File,
        private val deleteOnClose: Boolean,
        val dataOffsetBytes: Long,
        val dataSizeBytes: Long,
        val bitsPerSample: Int,
        val isFloatPcm: Boolean,
        val durationMs: Long,
    ) : AutoCloseable {
        override fun close() {
            if (deleteOnClose) {
                runCatching { wavFile.delete() }
            }
        }
    }

    fun prepare(inputFile: File, tempDir: File): DecodedPcmSession {
        if (!inputFile.isFile || inputFile.length() <= 0L) {
            throw IOException("Audio file unavailable")
        }
        // Fast path: if already 16 kHz mono Float32/Int16 WAV, read in place without transcoding.
        parseWavHeader(inputFile)?.let { info ->
            if (info.sampleRate == TargetSampleRate && info.channels == 1 && (info.isFloat32 || info.isInt16)) {
                return DecodedPcmSession(
                    wavFile = inputFile,
                    deleteOnClose = false,
                    dataOffsetBytes = info.dataOffset,
                    dataSizeBytes = info.dataSize,
                    bitsPerSample = info.bitsPerSample,
                    isFloatPcm = info.isFloat32,
                    durationMs = info.durationMs,
                )
            }
        }

        tempDir.mkdirs()
        val tempWav = File.createTempFile("asr-pcm-", ".wav", tempDir)
        val ok = try {
            transcodeToPcmWav(inputFile, tempWav)
        } catch (t: Throwable) {
            runCatching { tempWav.delete() }
            throw t
        }
        if (!ok || !tempWav.isFile || tempWav.length() <= 44L) {
            runCatching { tempWav.delete() }
            throw IOException("Unable to decode audio to 16kHz PCM")
        }
        val wavInfo = parseWavHeader(tempWav)
        if (wavInfo == null || wavInfo.sampleRate != TargetSampleRate || wavInfo.channels != 1) {
            runCatching { tempWav.delete() }
            throw IOException("Unexpected decoded WAV format")
        }
        return DecodedPcmSession(
            wavFile = tempWav,
            deleteOnClose = true,
            dataOffsetBytes = wavInfo.dataOffset,
            dataSizeBytes = wavInfo.dataSize,
            bitsPerSample = wavInfo.bitsPerSample,
            isFloatPcm = wavInfo.isFloat32,
            durationMs = wavInfo.durationMs,
        )
    }

    suspend fun streamRange(
        session: DecodedPcmSession,
        startMs: Long,
        endMs: Long?,
        onChunk: suspend (samples: FloatArray, ptsMs: Long) -> Unit,
    ): Long {
        val sampleBytes = if (session.isFloatPcm) BytesPerSample else 2
        val totalSamples = session.dataSizeBytes / sampleBytes
        if (totalSamples <= 0L) return startMs

        val startSample = ((startMs.coerceAtLeast(0L) * TargetSampleRate) / 1000L).coerceIn(0L, totalSamples)
        val endSample = if (endMs != null) {
            ((endMs.coerceAtLeast(startMs) * TargetSampleRate) / 1000L).coerceIn(startSample, totalSamples)
        } else {
            totalSamples
        }
        if (endSample <= startSample) return startMs

        val byteBuf = ByteArray(ChunkSamples * sampleBytes)
        val floatBuf = FloatArray(ChunkSamples)
        var currentSample = startSample

        RandomAccessFile(session.wavFile, "r").use { raf ->
            raf.seek(session.dataOffsetBytes + startSample * sampleBytes)
            while (currentSample < endSample) {
                coroutineContext.ensureActive()
                val samplesToRead = minOf(ChunkSamples.toLong(), endSample - currentSample).toInt()
                val bytesToRead = samplesToRead * sampleBytes
                val readBytes = raf.read(byteBuf, 0, bytesToRead)
                if (readBytes <= 0) break
                val actualSamples = readBytes / sampleBytes
                if (actualSamples <= 0) break
                val bb = ByteBuffer.wrap(byteBuf, 0, actualSamples * sampleBytes).order(ByteOrder.LITTLE_ENDIAN)
                if (session.isFloatPcm) {
                    for (i in 0 until actualSamples) {
                        floatBuf[i] = bb.float.coerceIn(-1f, 1f)
                    }
                } else {
                    for (i in 0 until actualSamples) {
                        floatBuf[i] = (bb.short / 32768f).coerceIn(-1f, 1f)
                    }
                }
                val ptsMs = (currentSample * 1000L) / TargetSampleRate
                val out = if (actualSamples == floatBuf.size) floatBuf.copyOf() else floatBuf.copyOf(actualSamples)
                onChunk(out, ptsMs)
                currentSample += actualSamples
            }
        }
        return (currentSample * 1000L) / TargetSampleRate
    }

    private fun transcodeToPcmWav(inputFile: File, outputWav: File): Boolean {
        val os = System.getProperty("os.name").orEmpty().lowercase()
        if (os.contains("mac")) {
            val afconvert = File("/usr/bin/afconvert")
            if (afconvert.canExecute()) {
                val ok = runTool(
                    listOf(
                        afconvert.absolutePath,
                        "-f", "WAVE",
                        "-d", "LEF32@$TargetSampleRate",
                        "-c", "1",
                        inputFile.absolutePath,
                        outputWav.absolutePath,
                    ),
                )
                if (ok && outputWav.length() > 44L) return true
            }
        }
        if (os.contains("win")) {
            val nativeOk = runCatching {
                DesktopSpeechPlatform.platformTranscoder?.invoke(inputFile, outputWav, TargetSampleRate) == true
            }.getOrDefault(false)
            if (nativeOk && outputWav.length() > 44L) return true
        }
        val ffmpeg = findExecutable(if (os.contains("win")) "ffmpeg.exe" else "ffmpeg")
        if (ffmpeg != null) {
            val ok = runTool(
                listOf(
                    ffmpeg,
                    "-y",
                    "-v", "error",
                    "-i", inputFile.absolutePath,
                    "-vn",
                    "-ac", "1",
                    "-ar", TargetSampleRate.toString(),
                    "-f", "wav",
                    "-acodec", "pcm_f32le",
                    outputWav.absolutePath,
                ),
            )
            if (ok && outputWav.length() > 44L) return true
        }
        if (!os.contains("win") && !os.contains("mac")) {
            val nativeOk = runCatching {
                DesktopSpeechPlatform.platformTranscoder?.invoke(inputFile, outputWav, TargetSampleRate) == true
            }.getOrDefault(false)
            if (nativeOk && outputWav.length() > 44L) return true
        }
        return false
    }

    private fun runTool(command: List<String>): Boolean {
        var process: Process? = null
        return try {
            process = ProcessBuilder(command)
                .redirectErrorStream(true)
                .start()
            // Drain stdout/stderr so the subprocess never blocks on a full pipe buffer.
            process.inputStream.use { it.readBytes() }
            process.waitFor() == 0
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { process?.destroyForcibly() }
        }
    }

    private fun findExecutable(name: String): String? {
        val pathEnv = System.getenv("PATH").orEmpty()
        val sep = File.pathSeparatorChar
        for (dir in pathEnv.split(sep)) {
            if (dir.isBlank()) continue
            val candidate = File(dir, name)
            if (candidate.isFile && candidate.canExecute()) return candidate.absolutePath
        }
        val extras = listOf("/opt/homebrew/bin", "/usr/local/bin", "/usr/bin")
        for (dir in extras) {
            val candidate = File(dir, name)
            if (candidate.isFile && candidate.canExecute()) return candidate.absolutePath
        }
        return null
    }

    private data class WavInfo(
        val sampleRate: Int,
        val channels: Int,
        val bitsPerSample: Int,
        val audioFormat: Int,
        val dataOffset: Long,
        val dataSize: Long,
    ) {
        val isFloat32: Boolean get() = audioFormat == 3 && bitsPerSample == 32
        val isInt16: Boolean get() = audioFormat == 1 && bitsPerSample == 16
        val durationMs: Long
            get() {
                val bytesPerFrame = (channels * (bitsPerSample / 8)).coerceAtLeast(1)
                val frames = dataSize / bytesPerFrame
                return if (sampleRate > 0) (frames * 1000L) / sampleRate else 0L
            }
    }

    private fun parseWavHeader(file: File): WavInfo? {
        if (!file.isFile || file.length() < 44L) return null
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val riff = ByteArray(12)
                if (raf.read(riff) != 12) return null
                if (String(riff, 0, 4, Charsets.US_ASCII) != "RIFF" ||
                    String(riff, 8, 4, Charsets.US_ASCII) != "WAVE"
                ) {
                    return null
                }
                var audioFormat = -1
                var channels = -1
                var sampleRate = -1
                var bitsPerSample = -1
                var dataOffset = -1L
                var dataSize = -1L
                val chunkHeader = ByteArray(8)
                while (raf.filePointer + 8 <= raf.length()) {
                    if (raf.read(chunkHeader) != 8) break
                    val id = String(chunkHeader, 0, 4, Charsets.US_ASCII)
                    val bb = ByteBuffer.wrap(chunkHeader, 4, 4).order(ByteOrder.LITTLE_ENDIAN)
                    val size = bb.int.toLong() and 0xFFFF_FFFFL
                    val bodyPos = raf.filePointer
                    when (id) {
                        "fmt " -> {
                            val fmtLen = minOf(size, 40L).toInt()
                            if (fmtLen >= 16) {
                                val fmtBytes = ByteArray(fmtLen)
                                raf.readFully(fmtBytes)
                                val fb = ByteBuffer.wrap(fmtBytes).order(ByteOrder.LITTLE_ENDIAN)
                                audioFormat = fb.short.toInt() and 0xFFFF
                                channels = fb.short.toInt() and 0xFFFF
                                sampleRate = fb.int
                                fb.int // byteRate
                                fb.short // blockAlign
                                bitsPerSample = fb.short.toInt() and 0xFFFF
                                if (audioFormat == 0xFFFE && fmtLen >= 26) {
                                    // WAVE_FORMAT_EXTENSIBLE: inspect SubFormat GUID first two bytes
                                    val subFormat = fb.getShort(24).toInt() and 0xFFFF
                                    audioFormat = subFormat
                                }
                            }
                        }
                        "data" -> {
                            dataOffset = bodyPos
                            dataSize = minOf(size, raf.length() - bodyPos)
                            break
                        }
                    }
                    val nextPos = bodyPos + size + (size and 1L)
                    if (nextPos <= bodyPos || nextPos > raf.length()) break
                    raf.seek(nextPos)
                }
                if (audioFormat <= 0 || channels <= 0 || sampleRate <= 0 || bitsPerSample <= 0 || dataOffset < 0L || dataSize <= 0L) {
                    null
                } else {
                    WavInfo(sampleRate, channels, bitsPerSample, audioFormat, dataOffset, dataSize)
                }
            }
        }.getOrNull()
    }
}
