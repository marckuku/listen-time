package io.github.marckuku.listentime.core.book.engine

import io.github.marckuku.listentime.core.book.model.BaseBookSource
import io.github.marckuku.listentime.core.platform.ConcurrentMap
import io.github.marckuku.listentime.core.platform.PlatformLock
import io.github.marckuku.listentime.core.platform.currentTimeMillis
import io.github.marckuku.listentime.core.platform.withPlatformLock
import kotlinx.coroutines.delay

/**
 * Per-source request rate limiter ported from Legado's `ConcurrentRateLimiter`.
 *
 * `concurrentRate` supports two formats:
 * - `"count/intervalMs"` (e.g. `"2/1000"` = at most 2 requests per 1000 ms)
 * - `"intervalMs"` (e.g. `"500"` = at most 1 request per 500 ms)
 * Blank or `"0"` means unlimited (zero locking overhead).
 */
object BookRateLimiter {

    internal data class ParsedRate(
        val accessLimit: Int,
        val intervalMs: Long,
    )

    private class WindowRecord(
        var windowStartMs: Long,
        var accessLimit: Int,
        var intervalMs: Long,
        var count: Int,
    ) {
        val lock = PlatformLock()
    }

    private val records = ConcurrentMap<String, WindowRecord>()

    internal fun parseRate(raw: String?): ParsedRate? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed == "0") return null
        val slash = trimmed.indexOf('/')
        return if (slash > 0) {
            val limit = trimmed.substring(0, slash).trim().toIntOrNull() ?: return null
            val interval = trimmed.substring(slash + 1).trim().toLongOrNull() ?: return null
            if (limit <= 0 || interval <= 0L) null else ParsedRate(limit, interval)
        } else {
            val interval = trimmed.toLongOrNull() ?: return null
            if (interval <= 0L) null else ParsedRate(1, interval)
        }
    }

    /**
     * Attempts to reserve one slot for [key] under [rate].
     * Returns `0L` when immediately permitted, or the positive milliseconds to wait before retrying.
     */
    internal fun tryAcquire(
        key: String,
        rate: ParsedRate,
        nowMs: Long = currentTimeMillis(),
    ): Long {
        var created = false
        val record = records.getOrPut(key) {
            created = true
            WindowRecord(
                windowStartMs = nowMs,
                accessLimit = rate.accessLimit,
                intervalMs = rate.intervalMs,
                count = 1,
            )
        }
        if (created) return 0L
        return withPlatformLock(record.lock) {
            if (record.accessLimit != rate.accessLimit || record.intervalMs != rate.intervalMs) {
                record.accessLimit = rate.accessLimit
                record.intervalMs = rate.intervalMs
                record.windowStartMs = nowMs
                record.count = 1
                return@withPlatformLock 0L
            }
            val nextWindowMs = record.windowStartMs + record.intervalMs
            if (nowMs >= nextWindowMs) {
                record.windowStartMs = nowMs
                record.count = 1
                0L
            } else if (record.count < record.accessLimit) {
                record.count++
                0L
            } else {
                (nextWindowMs - nowMs).coerceAtLeast(1L)
            }
        }
    }

    suspend fun acquire(source: BaseBookSource?) {
        val key = source?.getKey()?.takeIf { it.isNotBlank() } ?: return
        val rate = parseRate(source.concurrentRate) ?: return
        while (true) {
            val waitMs = tryAcquire(key, rate)
            if (waitMs <= 0L) return
            delay(waitMs)
        }
    }

    fun clear(sourceKey: String) {
        records.remove(sourceKey)
    }
}
