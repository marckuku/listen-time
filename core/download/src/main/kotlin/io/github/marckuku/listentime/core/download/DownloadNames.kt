package io.github.marckuku.listentime.core.download

import java.security.MessageDigest

/** File and folder names for downloads, from the default pattern: DL-10 to DL-13. */
internal object DownloadNames {
    private const val MaxNameBytes = 255
    private const val MaxFolderBytes = 120
    /** Room kept for the title, so a long id alone cannot fill the name. */
    private const val MinTitleBytes = 16
    /** A longer id keeps its head and a hash of the whole, which stays short and still keeps two ids apart. */
    private const val MaxIdBytes = 64
    private const val HashChars = 16
    private val Illegal = Regex("[<>:\"/\\\\|?*\\x00-\\x1f\\x7f]")
    private val Reserved = Regex("^(?:CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])(?:\\..*)?$", RegexOption.IGNORE_CASE)

    /** Episode 7 of 120 is `007`; the width follows the album's total and is at least three digits. */
    fun index(index: Int, albumTotal: Int): String = index.toString().padStart(maxOf(3, albumTotal.toString().length), '0')

    /** `{index} - {title} [{trackId}]` with an extension, within the file system's limit whatever the parts are. */
    fun episode(index: String, title: String, trackId: String, extension: String): String =
        compose("$index - ", title, id(trackId), extension)

    /** `{album title} [{albumId}]`, the folder that holds one album's episodes. */
    fun album(title: String, albumId: String): String {
        val tail = " [${id(albumId)}]"
        return cut(clean(title).ifEmpty { "album" }, (MaxFolderBytes - bytes(tail)).coerceAtLeast(MinTitleBytes)) + tail
    }

    /**
     * `{artist} - {title} [{songId}]` with an extension, the file of one song. The id keeps two songs of the same name
     * apart, also across plugins, the way an episode's own id does.
     */
    fun song(artist: String, title: String, songId: String, extension: String): String =
        compose(clean(artist).ifEmpty { "song" } + " - ", title, id(songId), extension)

    /** The folder songs go to, next to the albums. A name on disk, not a label. */
    const val SongsFolder = "音乐" // ui-text: data

    /** `head` and the title, shortened to leave room for the id and the extension. */
    private fun compose(head: String, title: String, id: String, extension: String): String {
        val tail = " [$id].$extension"
        val room = (MaxNameBytes - bytes(tail)).coerceAtLeast(MinTitleBytes)
        return cut(head + clean(title).ifEmpty { id }, room) + tail
    }

    private fun id(text: String): String {
        val safe = clean(text)
        if (bytes(safe) <= MaxIdBytes) return safe
        val hash = MessageDigest.getInstance("SHA-256").digest(safe.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(HashChars)
        return cut(safe, MaxIdBytes - HashChars - 1) + "-" + hash
    }

    private fun clean(text: String): String {
        val safe = text.replace(Illegal, "_").trim().trimEnd('.', ' ')
        return if (Reserved.matches(safe)) "_$safe" else safe
    }

    private fun cut(text: String, maxBytes: Int): String {
        val out = StringBuilder()
        var used = 0
        var offset = 0
        while (offset < text.length) {
            val codePoint = text.codePointAt(offset)
            val size = bytes(String(Character.toChars(codePoint)))
            if (used + size > maxBytes) break
            out.appendCodePoint(codePoint)
            used += size
            offset += Character.charCount(codePoint)
        }
        return out.toString().trimEnd('.', ' ')
    }

    private fun bytes(text: String) = text.toByteArray(Charsets.UTF_8).size
}
