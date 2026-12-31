package io.github.marckuku.listentime.shared.listen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.account.AccountSummary
import io.github.marckuku.listentime.core.account.AccountsState
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.account_add
import io.github.marckuku.listentime.shared.generated.resources.account_empty
import io.github.marckuku.listentime.shared.generated.resources.account_expired
import io.github.marckuku.listentime.shared.generated.resources.account_hide_info
import io.github.marckuku.listentime.shared.generated.resources.account_import
import io.github.marckuku.listentime.shared.generated.resources.account_import_detail
import io.github.marckuku.listentime.shared.generated.resources.account_import_privacy
import io.github.marckuku.listentime.shared.generated.resources.account_invalid_info
import io.github.marckuku.listentime.shared.generated.resources.account_login_info
import io.github.marckuku.listentime.shared.generated.resources.account_make_primary
import io.github.marckuku.listentime.shared.generated.resources.account_manage
import io.github.marckuku.listentime.shared.generated.resources.account_mismatched_info
import io.github.marckuku.listentime.shared.generated.resources.account_network_error
import io.github.marckuku.listentime.shared.generated.resources.account_operation_error
import io.github.marckuku.listentime.shared.generated.resources.account_primary
import io.github.marckuku.listentime.shared.generated.resources.account_quota_duration
import io.github.marckuku.listentime.shared.generated.resources.account_quota_less_minute
import io.github.marckuku.listentime.shared.generated.resources.account_quota_value
import io.github.marckuku.listentime.shared.generated.resources.account_rate_limited
import io.github.marckuku.listentime.shared.generated.resources.account_read_error
import io.github.marckuku.listentime.shared.generated.resources.account_refresh
import io.github.marckuku.listentime.shared.generated.resources.account_remove
import io.github.marckuku.listentime.shared.generated.resources.account_remove_detail
import io.github.marckuku.listentime.shared.generated.resources.account_remove_title
import io.github.marckuku.listentime.shared.generated.resources.account_show_info
import io.github.marckuku.listentime.shared.generated.resources.account_verification_error
import io.github.marckuku.listentime.shared.generated.resources.account_verifying
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.reward_auto
import io.github.marckuku.listentime.shared.generated.resources.reward_auto_summary
import io.github.marckuku.listentime.shared.generated.resources.reward_claim
import io.github.marckuku.listentime.shared.generated.resources.reward_claim_detail
import io.github.marckuku.listentime.shared.generated.resources.reward_claim_title
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Shared Ximalaya account manager strictly scoped to "Me → Listen settings → Ximalaya accounts"
 * and audiobook playback auth recovery (`harness/rules/ui.md` §4.4).
 */
@Composable
fun SharedXimalayaAccountPanel(
    graph: AppGraph,
    onBeforeAccountMutation: suspend (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by graph.accounts.state.collectAsState()
    val scope = rememberCoroutineScope()

    var showImport by rememberSaveable { mutableStateOf(false) }
    var importText by rememberSaveable { mutableStateOf("") }
    var showRawInput by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var feedbackError by remember { mutableStateOf<StringResource?>(null) }
    var pendingRemove by remember { mutableStateOf<AccountSummary?>(null) }
    var pendingClaim by remember { mutableStateOf<AccountSummary?>(null) }

    fun mapAccountError(code: String?): StringResource = when (code) {
        "invalid_credentials" -> Res.string.account_invalid_info
        "credential_mismatch" -> Res.string.account_mismatched_info
        "rate_limited" -> Res.string.account_rate_limited
        "network", "timeout" -> Res.string.account_network_error
        "login_expired" -> Res.string.account_expired
        "verification_failed" -> Res.string.account_verification_error
        else -> Res.string.account_operation_error
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.account_manage),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    showImport = !showImport
                    feedbackError = null
                },
                enabled = !busy,
            ) {
                Icon(SharedIcons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(Res.string.account_add))
            }
        }

        if (feedbackError != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(feedbackError!!),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        if (showImport) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.account_import),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(Res.string.account_import_detail),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = importText,
                        onValueChange = { importText = it },
                        label = { Text(stringResource(Res.string.account_login_info)) },
                        visualTransformation = if (showRawInput) VisualTransformation.None else PasswordVisualTransformation(),
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = stringResource(Res.string.account_import_privacy),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = { showRawInput = !showRawInput }) {
                            Text(
                                stringResource(
                                    if (showRawInput) Res.string.account_hide_info else Res.string.account_show_info,
                                ),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        TextButton(
                            onClick = {
                                importText = ""
                                showImport = false
                                feedbackError = null
                            },
                            enabled = !busy,
                        ) {
                            Text(stringResource(Res.string.action_cancel))
                        }
                        Button(
                            enabled = !busy && importText.isNotBlank(),
                            onClick = {
                                scope.launch {
                                    busy = true
                                    feedbackError = null
                                    try {
                                        onBeforeAccountMutation(null)
                                        graph.accounts.importCredentials(importText.trim(), makePrimary = true)
                                        importText = ""
                                        showImport = false
                                    } catch (e: XmlyException) {
                                        feedbackError = mapAccountError(e.code)
                                    } catch (_: Throwable) {
                                        feedbackError = Res.string.account_operation_error
                                    } finally {
                                        busy = false
                                    }
                                }
                            },
                        ) {
                            Text(
                                stringResource(
                                    if (busy) Res.string.account_verifying else Res.string.account_import,
                                ),
                            )
                        }
                    }
                }
            }
        }

        when (val current = state) {
            AccountsState.Loading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            AccountsState.Unavailable -> Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(Res.string.account_read_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
            is AccountsState.Ready -> {
                if (current.accounts.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(Res.string.account_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(Res.string.reward_auto),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = stringResource(Res.string.reward_auto_summary),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = current.autoClaim,
                                enabled = !busy,
                                onCheckedChange = { enabled ->
                                    scope.launch {
                                        runCatching { graph.accounts.setAutoClaim(enabled) }
                                    }
                                },
                            )
                        }
                    }

                    for (account in current.accounts) {
                        AccountSummaryCard(
                            account = account,
                            busy = busy,
                            onRefresh = {
                                scope.launch {
                                    busy = true
                                    feedbackError = null
                                    try {
                                        graph.accounts.refreshQuota(account.identity)
                                    } catch (e: XmlyException) {
                                        feedbackError = mapAccountError(e.code)
                                    } catch (_: Throwable) {
                                        feedbackError = Res.string.account_operation_error
                                    } finally {
                                        busy = false
                                    }
                                }
                            },
                            onSetPrimary = {
                                scope.launch {
                                    busy = true
                                    feedbackError = null
                                    try {
                                        onBeforeAccountMutation(account.identity)
                                        graph.accounts.setPrimary(account.identity)
                                    } catch (e: XmlyException) {
                                        feedbackError = mapAccountError(e.code)
                                    } finally {
                                        busy = false
                                    }
                                }
                            },
                            onClaim = { pendingClaim = account },
                            onRemove = { pendingRemove = account },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(48.dp))
    }

    pendingClaim?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingClaim = null },
            title = { Text(stringResource(Res.string.reward_claim_title)) },
            text = { Text(stringResource(Res.string.reward_claim_detail, target.uid)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingClaim = null
                        scope.launch {
                            busy = true
                            feedbackError = null
                            try {
                                graph.accounts.claimOnce(target.identity)
                            } catch (e: XmlyException) {
                                feedbackError = mapAccountError(e.code)
                            } catch (_: Throwable) {
                                feedbackError = Res.string.account_operation_error
                            } finally {
                                busy = false
                            }
                        }
                    },
                ) {
                    Text(stringResource(Res.string.reward_claim))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingClaim = null }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }

    pendingRemove?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text(stringResource(Res.string.account_remove_title)) },
            text = { Text(stringResource(Res.string.account_remove_detail, target.uid)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRemove = null
                        scope.launch {
                            busy = true
                            feedbackError = null
                            try {
                                onBeforeAccountMutation(target.identity)
                                graph.accounts.remove(target.identity)
                            } catch (e: XmlyException) {
                                feedbackError = mapAccountError(e.code)
                            } finally {
                                busy = false
                            }
                        }
                    },
                ) {
                    Text(
                        text = stringResource(Res.string.account_remove),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemove = null }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun AccountSummaryCard(
    account: AccountSummary,
    busy: Boolean,
    onRefresh: () -> Unit,
    onSetPrimary: () -> Unit,
    onClaim: () -> Unit,
    onRemove: () -> Unit,
) {
    val totalMinutes = (account.quota.remainingSeconds / 60L).coerceAtLeast(0L)
    val quotaText = if (totalMinutes == 0L) {
        stringResource(Res.string.account_quota_less_minute)
    } else {
        stringResource(Res.string.account_quota_duration, (totalMinutes / 60L).toString(), (totalMinutes % 60L).toString())
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = account.uid,
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (account.primary) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = stringResource(Res.string.account_primary),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(Res.string.account_quota_value, quotaText),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (account.expired) {
                        Text(
                            text = stringResource(Res.string.account_expired),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                IconButton(onClick = onRefresh, enabled = !busy) {
                    Icon(
                        SharedIcons.Outlined.Refresh,
                        contentDescription = stringResource(Res.string.account_refresh),
                    )
                }
                IconButton(onClick = onRemove, enabled = !busy) {
                    Icon(
                        SharedIcons.Outlined.Delete,
                        contentDescription = stringResource(Res.string.account_remove),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!account.primary) {
                    OutlinedButton(onClick = onSetPrimary, enabled = !busy) {
                        Text(stringResource(Res.string.account_make_primary))
                    }
                }
                OutlinedButton(onClick = onClaim, enabled = !busy) {
                    Text(stringResource(Res.string.reward_claim))
                }
            }
        }
    }
}
