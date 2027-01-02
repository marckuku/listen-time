package io.github.marckuku.listentime.shared

import io.github.marckuku.listentime.core.account.AccountRepository
import io.github.marckuku.listentime.core.account.AccountsState
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Runs the opt-in listening-time reward loop for every host that uses [AppGraph]. */
internal class SharedRewardScheduler(private val accounts: AccountRepository, scope: CoroutineScope) {
    private val nudge = Channel<Unit>(Channel.CONFLATED)

    init {
        scope.launch {
            accounts.state.map { (it as? AccountsState.Ready)?.autoClaim == true }
                .distinctUntilChanged().filter { it }.collect { nudge.send(Unit) }
        }
        scope.launch {
            try {
                accounts.load()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // The next state update or scheduled round can recover once the store is available.
            }
            while (true) {
                withTimeoutOrNull(Interval) { nudge.receive() }
                round()
            }
        }
    }

    private suspend fun round() {
        val state = accounts.state.value as? AccountsState.Ready ?: return
        if (!state.autoClaim) return
        for (account in state.accounts) {
            if (account.rewardPaused || account.expired) continue
            try {
                accounts.topUp(account.identity)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // The next scheduled round retries this account without affecting others.
            }
        }
    }

    private companion object { val Interval = 5.minutes }
}
