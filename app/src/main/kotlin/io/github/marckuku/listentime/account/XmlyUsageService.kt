package io.github.marckuku.listentime.account

import io.github.marckuku.listentime.core.account.UsageService
import io.github.marckuku.listentime.core.model.Credentials
import io.github.marckuku.listentime.core.model.Quota
import io.github.marckuku.listentime.core.model.ReadPolicy
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.core.protocol.XmlyQuotaClient
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/** The server calls billing needs, with the strictness settlement wants: no waiting out a rate limit, ten seconds at most. */
class XmlyUsageService(private val client: XmlyQuotaClient) : UsageService {
    override suspend fun quota(credentials: Credentials): Quota = try {
        withTimeout(QuoteTimeout) { withContext(ReadPolicy(rateLimitRetries = 0)) { client.queryQuota(credentials) } }
    } catch (timeout: TimeoutCancellationException) {
        throw XmlyException("network_error", cause = timeout)
    }

    override suspend fun debit(credentials: Credentials, seconds: Int, newDevice: Boolean): Quota = try {
        // Bounded like the quote: a write that never answers would hold billing forever. An unknown outcome is the
        // ledger's business, since it reads the balance back before spending again.
        withTimeout(QuoteTimeout) {
            withContext(ReadPolicy(rateLimitRetries = 0)) { client.debit(credentials, seconds, newDevice) }
        }
    } catch (timeout: TimeoutCancellationException) {
        throw XmlyException("network_error", cause = timeout)
    }

    private companion object {
        val QuoteTimeout = 10.seconds
    }
}