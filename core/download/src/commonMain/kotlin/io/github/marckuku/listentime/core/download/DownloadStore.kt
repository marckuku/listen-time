package io.github.marckuku.listentime.core.download

import io.github.marckuku.listentime.core.model.ContentKind
import io.github.marckuku.listentime.core.platform.PlatformFiles
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/** The download list on this device, kept as one JSON file. */
class DownloadStore(private val filePath: String) {
    /**
     * The saved tasks. A record this build cannot read is dropped on its own, so one bad entry cannot take the rest of
     * the list with it. A file that cannot be read at all is moved aside as `.corrupt`, so nothing is lost for good,
     * and the list starts empty.
     */
    fun load(): List<DownloadTask> {
        if (!PlatformFiles.isRegularFile(filePath)) return emptyList()
        val root = try {
            val raw = PlatformFiles.readTextOrNull(filePath) ?: return emptyList()
            Json.parseToJsonElement(raw) as? JsonObject
        } catch (_: Exception) {
            null
        }
        val tasks = root?.get("tasks") as? JsonArray
        if (tasks == null) {
            setAside()
            return emptyList()
        }
        return decodeTasks(tasks)
    }

    /** Encodes [tasks] into a JSON array matching the on-disk schema, for backup archives. */
    fun encodeTasks(tasks: Collection<DownloadTask>): JsonArray = JsonArray(tasks.map { it.toJson() })

    /** Decodes a JSON array produced by [encodeTasks], skipping malformed entries individually. */
    fun decodeTasks(array: JsonArray): List<DownloadTask> = array.mapNotNull { element ->
        try {
            (element as JsonObject).toTask()
        } catch (_: Exception) {
            null
        }
    }

    /** Keeps an unreadable file under a name of its own, so a later bad file never overwrites the one before it. */
    private fun setAside() {
        var target = "$filePath.corrupt"
        var index = 2
        while (PlatformFiles.exists(target)) {
            target = "$filePath.corrupt.$index"
            index++
        }
        runCatching { PlatformFiles.moveAtomicOrCopy(filePath, target) }
    }

    /**
     * Writes the whole list through a temporary file. A failed write is not thrown, since it runs in the background:
     * the list stays in memory and the next change writes it again.
     */
    fun save(tasks: Collection<DownloadTask>) {
        val text = buildJsonObject {
            put("version", 1)
            putJsonArray("tasks") { tasks.forEach { add(it.toJson()) } }
        }.toString()
        runCatching { PlatformFiles.writeTextAtomic(filePath, text) }
    }

    private fun DownloadTask.toJson() = buildJsonObject {
        put("trackId", trackId)
        put("taskId", taskId)
        put("albumId", albumId)
        put("albumTitle", albumTitle)
        put("title", title)
        put("index", index)
        put("albumTotal", albumTotal)
        put("durationSeconds", durationSeconds)
        put("state", state.key)
        put("bytes", bytes)
        put("totalBytes", totalBytes)
        put("file", file)
        put("accountIdentity", accountIdentity)
        put("receiptId", receiptId)
        put("error", error)
        put("createdAt", createdAt)
        put("coverUrl", coverUrl)
        put("confirmedSeconds", confirmedSeconds)
        put("kind", kind.key)
        put("quality", quality)
        put("item", item)
    }

    private fun JsonObject.toTask(): DownloadTask {
        fun text(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
        fun required(key: String): String = text(key) ?: throw IllegalStateException("missing $key")
        return DownloadTask(
            trackId = required("trackId"),
            taskId = required("taskId"),
            albumId = required("albumId"),
            albumTitle = text("albumTitle").orEmpty(),
            title = text("title").orEmpty(),
            index = text("index")?.toIntOrNull(),
            albumTotal = text("albumTotal")?.toIntOrNull() ?: 0,
            durationSeconds = text("durationSeconds")?.toDoubleOrNull() ?: 0.0,
            state = DownloadState.fromKey(text("state")) ?: throw IllegalStateException("missing state"),
            bytes = text("bytes")?.toLongOrNull() ?: 0L,
            totalBytes = text("totalBytes")?.toLongOrNull(),
            file = text("file"),
            accountIdentity = text("accountIdentity"),
            receiptId = text("receiptId"),
            error = text("error"),
            createdAt = text("createdAt")?.toLongOrNull() ?: 0L,
            coverUrl = text("coverUrl"),
            confirmedSeconds = text("confirmedSeconds")?.toIntOrNull(),
            kind = ContentKind.fromKey(text("kind")),
            quality = text("quality"),
            item = text("item"),
        )
    }
}
