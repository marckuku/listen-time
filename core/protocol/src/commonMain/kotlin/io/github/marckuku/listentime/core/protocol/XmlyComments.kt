package io.github.marckuku.listentime.core.protocol

import io.github.marckuku.listentime.core.platform.currentTimeMillis

import io.github.marckuku.listentime.core.model.Credentials
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.core.model.dartTrim
import io.github.marckuku.listentime.core.model.xmlyIdentifier
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * One comment on a track or one reply under it. [likes] and [liked] are the server's totals, with [liked] the
 * account's own state; [uid] is empty when the server does not name the author, and only the author may delete it.
 */
data class TrackComment(
    val id: String,
    val uid: String,
    val author: String,
    val content: String,
    val createdAtMillis: Long?,
    val createdAtText: String = "",
    val likes: Long,
    val liked: Boolean,
    val replyCount: Int,
    val avatarUrl: String?,
    val parentAuthor: String = "",
    val parentId: String = "",
    val region: String = "",
    val pinned: Boolean = false,
    val previewReplies: List<TrackComment> = emptyList(),
)

/** One page of a track's comments or replies; [hasMore] follows the server's last page number. */
data class TrackCommentPage(val items: List<TrackComment>, val page: Int, val hasMore: Boolean, val total: Int)

/**
 * A track's comments. Reading works without an account; posting, liking and deleting need one. A write returns only once
 * the server has confirmed it, so the caller can show the new state without guessing.
 */
class XmlyComments(private val http: XmlyHttp, private val clock: () -> Long = ::currentTimeMillis) {
    private val reader = Reader("invalid_comments")

    suspend fun load(
        trackId: String,
        page: Int,
        credentials: Credentials?,
        commentId: String? = null,
        hot: Boolean = true,
    ): TrackCommentPage {
        if (page !in 1..MaxPage) throw XmlyException("comment_limit", definitive = true)
        val replies = commentId != null
        val number = xmlyIdentifier(trackId)
        val response = if (replies) {
            // Only the official mobile endpoint may receive this client's credentials.
            http.call(
                Endpoints.TrackCommentReplies, null,
                query = mapOf(
                    "trackId" to number,
                    "commentId" to xmlyIdentifier(commentId),
                    "page" to "$page",
                    "pageSize" to "$PageSize",
                ),
            )
        } else {
            http.call(
                Endpoints.TrackComments, credentials, timestamp = clock(),
                query = mapOf(
                    "trackId" to number, "pageId" to "$page", "pageSize" to "$PageSize", "hotPageId" to "1",
                    "hotPageSize" to "0", "order" to if (hot) "1" else "0", "showVersion" to "1", "source" to "2",
                ),
            )
        }
        val data = reader.obj(response[if (replies) "data" else "comment"])
        if (reader.count(data[if (replies) "currentPage" else "pageId"]) != page.toLong()) reader.invalid()
        val total = reader.count(data[if (replies) "totalComment" else "totalCount"]) ?: reader.invalid()
        val pages = reader.count(data[if (replies) "totalPage" else "maxPageId"]) ?: reader.invalid()
        val ids = HashSet<String>()
        // Upstream XMPlus (0cdca5c / XMPLUS-10): Ximalaya may return more than 20 rows in one page.
        val items = reader.rows(data[if (replies) "replies" else "list"], MaxRowsPerPage).map { row ->
            parseRow(row, number, replies, ids)
        }
        return TrackCommentPage(items, page, page < pages, total.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
    }

    private fun parseRow(row: JsonObject, trackNumber: String, isReply: Boolean, ids: MutableSet<String>): TrackComment {
        val id = reader.id(row["id"])
        if (!ids.add(id)) reader.invalid()
        if (present(row["trackId"]) && reader.id(row["trackId"]) != trackNumber) reader.invalid()
        val content = (row["content"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: reader.invalid()
        val createdField = row[if (isReply) "createAt" else "createdAt"] ?: row["createdAt"]
        val created = reader.count(createdField)
        if (created != null && created > MaxDartMillis) reader.invalid()
        val createdText = if (created == null) reader.text(createdField) else ""
        val previews = if (isReply) emptyList() else parsePreviewReplies(row["replies"], trackNumber)
        return TrackComment(
            id = id,
            uid = commentUid(row["uid"]),
            author = reader.text(row["nickname"]),
            content = content,
            createdAtMillis = created,
            createdAtText = createdText,
            likes = if (present(row["likes"])) reader.count(row["likes"]) ?: reader.invalid() else 0L,
            liked = reader.boolean(row["liked"]) == true || reader.integer(row["likeStatus"]) == 1L,
            replyCount = if (present(row["replyCount"])) reader.countInt(row["replyCount"]) ?: reader.invalid() else 0,
            avatarUrl = reader.image(row["smallHeader"]),
            parentAuthor = reader.text(row["parentNickname"]).ifEmpty { reader.text(row["pNickName"]) },
            parentId = commentUid(row["parentId"]),
            region = reader.text(row["region"]),
            pinned = reader.boolean(row["isTop"]) == true,
            previewReplies = previews,
        )
    }

    private fun parsePreviewReplies(value: JsonElement?, trackNumber: String): List<TrackComment> {
        val array = value as? JsonArray ?: return emptyList()
        val previewIds = HashSet<String>()
        val result = mutableListOf<TrackComment>()
        for (element in array) {
            val row = element as? JsonObject ?: continue
            val parsed = runCatching { parseRow(row, trackNumber, isReply = true, ids = previewIds) }.getOrNull()
            if (parsed != null) result += parsed
            if (result.size >= MaxPreviewReplies) break
        }
        return result
    }

    private fun commentUid(value: JsonElement?): String {
        val text = reader.anyText(value)
        return if (!present(value) || text.isEmpty() || text == "0") "" else reader.id(value)
    }

    /** Posts a comment. Blank text is refused before anything is sent. */
    suspend fun create(credentials: Credentials, trackId: String, content: String) {
        val text = content.dartTrim()
        if (text.isEmpty()) throw XmlyException("empty_comment", definitive = true)
        http.call(
            Endpoints.CommentCreate, credentials,
            form = mapOf(
                "uid" to credentials.uid, "token" to credentials.token.substringAfter('&'), "setTop" to "false",
                "topExpireTime" to "0", "trackId" to xmlyIdentifier(trackId), "startTime" to "0", "synchaos" to "0",
                "endTime" to "0", "content" to text,
            ),
        )
    }

    suspend fun setLiked(credentials: Credentials, trackId: String, comment: TrackComment, liked: Boolean) {
        http.call(
            Endpoints.CommentLike, credentials,
            form = mapOf(
                "uid" to credentials.uid, "islike" to "$liked", "trackId" to xmlyIdentifier(trackId),
                "commentId" to xmlyIdentifier(comment.id), "device" to "android",
            ),
        )
    }

    /** Only the account's own comments can be deleted; anything else is refused before a request is sent. */
    suspend fun delete(credentials: Credentials, trackId: String, comment: TrackComment) {
        if (comment.uid.isEmpty() || comment.uid != credentials.uid) throw XmlyException("permission_denied", definitive = true)
        http.call(
            Endpoints.CommentDelete, credentials, timestamp = clock(),
            form = mapOf("trackId" to xmlyIdentifier(trackId), "commentId" to xmlyIdentifier(comment.id), "device" to "android"),
        )
    }

    private fun present(value: JsonElement?): Boolean = value != null && value != JsonNull

    private companion object {
        const val PageSize = 20
        const val MaxRowsPerPage = 1000
        const val MaxPreviewReplies = 3
        const val MaxPage = 250
        const val MaxDartMillis = 8_640_000_000_000_000L
    }
}