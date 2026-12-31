package io.github.marckuku.listentime.core.download

/**
 * Writes title, artist, album, cover artwork, and lyric tags into a finished song file where supported.
 * Never fails the download if a format cannot be tagged.
 */
internal expect object SongTags {
    fun write(filePath: String, title: String, artist: String, album: String, cover: ByteArray?, lyric: String?)
}
