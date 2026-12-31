package io.github.marckuku.listentime.core.download

internal actual object SongTags {
    actual fun write(filePath: String, title: String, artist: String, album: String, cover: ByteArray?, lyric: String?) {
        // Pure-Kotlin streaming FLAC cover block injection works identically on iOS without loading the file into RAM.
        if (cover != null && cover.size <= MaxCoverBytes) {
            FlacCover.write(filePath, cover)
        }
    }

    private const val MaxCoverBytes = 8 * 1024 * 1024
}
