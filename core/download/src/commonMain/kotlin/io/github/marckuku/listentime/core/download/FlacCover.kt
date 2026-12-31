package io.github.marckuku.listentime.core.download

import io.github.marckuku.listentime.core.platform.PlatformFiles
import okio.Buffer
import okio.BufferedSink
import okio.FileHandle
import okio.buffer
import okio.use

/**
 * Puts a cover into a FLAC file. jaudiotagger reads FLAC pictures but writes none, so the block is added by hand: the
 * metadata blocks are walked, any picture is dropped, the new one goes last with the last-block flag, and the audio
 * frames are copied unchanged. A file that does not look like FLAC is left alone.
 *
 * The file is streamed into a sibling and moved over the original: a whole song does not fit in memory.
 */
internal object FlacCover {
    fun write(filePath: String, image: ByteArray) {
        val parent = PlatformFiles.parent(filePath)
        val tempPath = if (parent != null) {
            PlatformFiles.join(parent, "${PlatformFiles.name(filePath)}.cover")
        } else {
            "$filePath.cover"
        }
        try {
            write(filePath, tempPath, image)
        } catch (_: Throwable) {
            // The song keeps playing; the cover is lost.
        } finally {
            PlatformFiles.deleteIfExists(tempPath)
        }
    }

    private fun write(filePath: String, tempPath: String, image: ByteArray) {
        val srcPath = PlatformFiles.path(filePath)
        val tmpPath = PlatformFiles.path(tempPath)
        val fs = PlatformFiles.fs
        var moved = false
        fs.openReadOnly(srcPath).use { input ->
            val fileLength = input.size()
            val magic = ByteArray(4)
            if (readFullyAt(input, 0L, magic) != 4 ||
                magic[0] != 'f'.code.toByte() || magic[1] != 'L'.code.toByte() ||
                magic[2] != 'a'.code.toByte() || magic[3] != 'C'.code.toByte()
            ) return

            // Walk the metadata, keeping where each block that is not a picture sits; the frames follow the last one.
            val blocks = ArrayList<LongArray>()
            var offset = 4L
            var audio = -1L
            val header = ByteArray(4)
            while (offset + 4 <= fileLength) {
                if (readFullyAt(input, offset, header) != 4) return
                val first = header[0].toInt() and 0xFF
                val length = ((header[1].toInt() and 0xFF) shl 16) or ((header[2].toInt() and 0xFF) shl 8) or
                    (header[3].toInt() and 0xFF)
                val end = offset + 4 + length
                if (end > fileLength) return
                // Old pictures are replaced by the new one.
                if (first and 0x7F != Picture) blocks += longArrayOf(offset, length.toLong())
                if (first and 0x80 != 0) {
                    audio = end
                    break
                }
                offset = end
            }
            if (audio < 0) return

            val block = picture(image)
            fs.sink(tmpPath).buffer().use { out ->
                out.write(magic)
                for (old in blocks) {
                    if (readFullyAt(input, old[0], header) != 4) return
                    // Only the block written last may carry the last-block flag.
                    out.writeByte(header[0].toInt() and 0x7F)
                    out.write(header, 1, 3)
                    copy(input, old[0] + 4L, out, old[1])
                }
                out.writeByte(Picture or 0x80)
                out.writeByte(block.size ushr 16)
                out.writeByte(block.size ushr 8)
                out.writeByte(block.size)
                out.write(block)
                copy(input, audio, out, fileLength - audio)
                out.flush()
            }
            moved = true
        }
        if (moved) {
            PlatformFiles.moveAtomicOrCopy(tempPath, filePath)
        }
    }

    private fun readFullyAt(handle: FileHandle, offset: Long, dst: ByteArray): Int {
        var total = 0
        while (total < dst.size) {
            val read = handle.read(offset + total, dst, total, dst.size - total)
            if (read <= 0) break
            total += read
        }
        return total
    }

    /** Copies a byte count in chunks, never the whole file. */
    private fun copy(input: FileHandle, startOffset: Long, out: BufferedSink, bytes: Long) {
        val chunk = ByteArray(BufferSize)
        var pos = startOffset
        var left = bytes
        while (left > 0) {
            val want = minOf(left, chunk.size.toLong()).toInt()
            val read = input.read(pos, chunk, 0, want)
            if (read <= 0) return
            out.write(chunk, 0, read)
            pos += read
            left -= read
        }
    }

    /** A FLAC picture block: front cover, no description, the frame size when the image tells it. */
    private fun picture(image: ByteArray): ByteArray {
        val (width, height) = size(image)
        val mime = mime(image).encodeToByteArray()
        val out = Buffer()
        out.writeInt(3) // Front cover
        out.writeInt(mime.size)
        out.write(mime)
        out.writeInt(0) // No description
        out.writeInt(width)
        out.writeInt(height)
        out.writeInt(24) // Bits per pixel, a guess players rarely read
        out.writeInt(0) // Not an indexed image
        out.writeInt(image.size)
        out.write(image)
        return out.readByteArray()
    }

    private fun mime(image: ByteArray): String = when {
        image.size > 8 && image[0] == 0xFF.toByte() && image[1] == 0xD8.toByte() -> "image/jpeg"
        image.size > 8 && image[1] == 0x50.toByte() && image[2] == 0x4E.toByte() -> "image/png"
        image.size > 12 && image[8] == 0x57.toByte() && image[9] == 0x45.toByte() -> "image/webp"
        else -> "image/jpeg"
    }

    /** The image's own size, or zeroes when it is not a JPEG or PNG this can read. */
    private fun size(image: ByteArray): Pair<Int, Int> {
        if (image.size > 24 && image[1] == 0x50.toByte() && image[2] == 0x4E.toByte()) {
            return pair(image, 16) to pair(image, 20)
        }
        if (image.size > 4 && image[0] == 0xFF.toByte() && image[1] == 0xD8.toByte()) {
            var at = 2
            while (at + 9 < image.size) {
                if (image[at] != 0xFF.toByte()) {
                    at++
                    continue
                }
                val marker = image[at + 1].toInt() and 0xFF
                val start = marker in 0xC0..0xCF && marker != 0xC4 && marker != 0xC8 && marker != 0xCC
                if (start) return pair(image, at + 7) to pair(image, at + 5)
                if (marker == 0xD8 || marker == 0xD9) {
                    at += 2
                    continue
                }
                at += 2 + pair(image, at + 2)
            }
        }
        return 0 to 0
    }

    private fun pair(image: ByteArray, at: Int): Int =
        if (at + 1 < image.size) ((image[at].toInt() and 0xFF) shl 8) or (image[at + 1].toInt() and 0xFF) else 0

    private const val Picture = 6
    private const val BufferSize = 64 * 1024
}
