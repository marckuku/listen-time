package io.github.marckuku.listentime.shared.listen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import io.github.marckuku.listentime.core.account.AccountSummary
import io.github.marckuku.listentime.core.account.AccountsState
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.core.model.Credentials
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.core.protocol.GeetestProof
import io.github.marckuku.listentime.core.protocol.SmsChallenge
import io.github.marckuku.listentime.core.protocol.XmlyLogin
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedBottomInset
import io.github.marckuku.listentime.shared.SharedDetailScrollColumn
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.account_add
import io.github.marckuku.listentime.shared.generated.resources.account_checked
import io.github.marckuku.listentime.shared.generated.resources.account_device
import io.github.marckuku.listentime.shared.generated.resources.account_empty
import io.github.marckuku.listentime.shared.generated.resources.account_expired
import io.github.marckuku.listentime.shared.generated.resources.account_hide_info
import io.github.marckuku.listentime.shared.generated.resources.account_import
import io.github.marckuku.listentime.shared.generated.resources.account_import_detail
import io.github.marckuku.listentime.shared.generated.resources.account_import_privacy
import io.github.marckuku.listentime.shared.generated.resources.account_input_too_long
import io.github.marckuku.listentime.shared.generated.resources.account_invalid_info
import io.github.marckuku.listentime.shared.generated.resources.account_login_info
import io.github.marckuku.listentime.shared.generated.resources.account_make_primary
import io.github.marckuku.listentime.shared.generated.resources.account_manage
import io.github.marckuku.listentime.shared.generated.resources.account_mismatched_info
import io.github.marckuku.listentime.shared.generated.resources.account_name
import io.github.marckuku.listentime.shared.generated.resources.account_network_error
import io.github.marckuku.listentime.shared.generated.resources.account_operation_error
import io.github.marckuku.listentime.shared.generated.resources.account_options
import io.github.marckuku.listentime.shared.generated.resources.account_primary
import io.github.marckuku.listentime.shared.generated.resources.account_quota_duration
import io.github.marckuku.listentime.shared.generated.resources.account_quota_less_minute
import io.github.marckuku.listentime.shared.generated.resources.account_quota_value
import io.github.marckuku.listentime.shared.generated.resources.account_rate_limited
import io.github.marckuku.listentime.shared.generated.resources.account_read_error
import io.github.marckuku.listentime.shared.generated.resources.account_refresh
import io.github.marckuku.listentime.shared.generated.resources.account_reimport
import io.github.marckuku.listentime.shared.generated.resources.account_remove
import io.github.marckuku.listentime.shared.generated.resources.account_remove_detail
import io.github.marckuku.listentime.shared.generated.resources.account_remove_title
import io.github.marckuku.listentime.shared.generated.resources.account_show_info
import io.github.marckuku.listentime.shared.generated.resources.account_uncertain
import io.github.marckuku.listentime.shared.generated.resources.account_verification_error
import io.github.marckuku.listentime.shared.generated.resources.account_verifying
import io.github.marckuku.listentime.shared.generated.resources.account_write_error
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_retry
import io.github.marckuku.listentime.shared.generated.resources.action_send
import io.github.marckuku.listentime.shared.generated.resources.captcha_browser_done
import io.github.marckuku.listentime.shared.generated.resources.captcha_browser_fail
import io.github.marckuku.listentime.shared.generated.resources.captcha_browser_hint
import io.github.marckuku.listentime.shared.generated.resources.captcha_browser_loading
import io.github.marckuku.listentime.shared.generated.resources.captcha_browser_ready
import io.github.marckuku.listentime.shared.generated.resources.captcha_browser_start
import io.github.marckuku.listentime.shared.generated.resources.captcha_failed
import io.github.marckuku.listentime.shared.generated.resources.captcha_title
import io.github.marckuku.listentime.shared.generated.resources.login_error_captcha
import io.github.marckuku.listentime.shared.generated.resources.login_error_challenge
import io.github.marckuku.listentime.shared.generated.resources.login_error_code
import io.github.marckuku.listentime.shared.generated.resources.login_error_mobile
import io.github.marckuku.listentime.shared.generated.resources.login_error_quick
import io.github.marckuku.listentime.shared.generated.resources.login_error_sms_send
import io.github.marckuku.listentime.shared.generated.resources.login_error_sms_verify
import io.github.marckuku.listentime.shared.generated.resources.login_phone_code
import io.github.marckuku.listentime.shared.generated.resources.login_phone_code_hint
import io.github.marckuku.listentime.shared.generated.resources.login_phone_intro
import io.github.marckuku.listentime.shared.generated.resources.login_phone_number
import io.github.marckuku.listentime.shared.generated.resources.login_phone_title
import io.github.marckuku.listentime.shared.generated.resources.login_phone_verified
import io.github.marckuku.listentime.shared.generated.resources.login_phone_verify
import io.github.marckuku.listentime.shared.generated.resources.login_resend
import io.github.marckuku.listentime.shared.generated.resources.login_resend_in
import io.github.marckuku.listentime.shared.generated.resources.login_send
import io.github.marckuku.listentime.shared.generated.resources.login_send_confirm_detail
import io.github.marckuku.listentime.shared.generated.resources.login_send_confirm_title
import io.github.marckuku.listentime.shared.generated.resources.reward_auto
import io.github.marckuku.listentime.shared.generated.resources.reward_auto_detail
import io.github.marckuku.listentime.shared.generated.resources.reward_auto_enable
import io.github.marckuku.listentime.shared.generated.resources.reward_auto_summary
import io.github.marckuku.listentime.shared.generated.resources.reward_auto_title
import io.github.marckuku.listentime.shared.generated.resources.reward_claim
import io.github.marckuku.listentime.shared.generated.resources.reward_claim_detail
import io.github.marckuku.listentime.shared.generated.resources.reward_claim_title
import io.github.marckuku.listentime.shared.generated.resources.reward_paused
import io.github.marckuku.listentime.shared.generated.resources.reward_paused_error
import io.github.marckuku.listentime.shared.generated.resources.reward_rejected_error
import io.github.marckuku.listentime.shared.generated.resources.reward_resume
import io.github.marckuku.listentime.shared.generated.resources.reward_resume_confirm
import io.github.marckuku.listentime.shared.generated.resources.reward_resume_detail
import io.github.marckuku.listentime.shared.generated.resources.reward_resume_title
import io.github.marckuku.listentime.shared.ui.SharedInlineActionButton
import io.github.marckuku.listentime.shared.ui.SharedMenu
import io.github.marckuku.listentime.shared.ui.SharedMenuItem
import io.github.marckuku.listentime.shared.ui.SharedSettingsAvatarBadge
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSlidingSegments
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsGroup
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsRow
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private enum class AddAccountMethod { Phone, Import }
private enum class AccountRewardPrompt { Claim, Resume, AutoClaim }

private const val MaxMobileLength = 19
private const val MaxCodeLength = 8
private const val MinCodeLength = 4

private fun normalizeAsciiDigits(raw: String, allowLeadingPlus: Boolean): String = buildString(raw.length) {
    for (ch in raw) {
        val mapped = when (ch) {
            in '0'..'9' -> ch
            in '\uFF10'..'\uFF19' -> ('0'.code + (ch.code - '\uFF10'.code)).toChar()
            '+', '\uFF0B' -> if (allowLeadingPlus && isEmpty()) '+' else null
            else -> null
        }
        if (mapped != null) append(mapped)
    }
}

/**
 * Shared Ximalaya account manager strictly scoped to "Me → Listen settings → Ximalaya accounts"
 * and audiobook playback auth recovery (`harness/rules/ui.md` §4.4).
 *
 * Mirrors Android `AccountScreens` + `PhoneLoginScreen` + `PhoneLoginSession`:
 * - Phone SMS login with Geetest v4 security check, 3-minute cooldown confirmation, and 10-minute code verification;
 * - Login info paste import fallback;
 * - Primary account switch, listening-time refresh, auto/manual reward claim, and account removal.
 */
@Composable
fun SharedXimalayaAccountPanel(
    graph: AppGraph,
    onBeforeAccountMutation: suspend (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by graph.accounts.state.collectAsState()
    val palette = rememberSharedSettingsPalette()
    val scope = rememberCoroutineScope()

    val hasAccounts = (state as? AccountsState.Ready)?.accounts?.isNotEmpty() == true
    var showAddForm by rememberSaveable { mutableStateOf(false) }
    var addMethod by rememberSaveable { mutableStateOf(AddAccountMethod.Phone) }
    var makePrimary by rememberSaveable { mutableStateOf(true) }

    // Phone SMS login state (all sensitive values stay strictly in memory)
    var mobile by remember { mutableStateOf("") }
    var smsCode by remember { mutableStateOf("") }
    var smsChallenge by remember { mutableStateOf<SmsChallenge?>(null) }
    var verifiedCandidate by remember { mutableStateOf<Credentials?>(null) }
    var pendingProof by remember { mutableStateOf<GeetestProof?>(null) }
    var captchaJob by remember { mutableStateOf<Job?>(null) }
    val smsCodeFocusRequester = remember { FocusRequester() }

    LaunchedEffect(smsChallenge) {
        if (smsChallenge != null) {
            delay(120)
            runCatching { smsCodeFocusRequester.requestFocus() }
        }
    }

    // Import credentials state
    var importText by remember { mutableStateOf("") }
    var showRawInput by remember { mutableStateOf(false) }
    var recoveryTarget by remember { mutableStateOf<AccountSummary?>(null) }

    var busy by remember { mutableStateOf(false) }
    var feedbackError by remember { mutableStateOf<StringResource?>(null) }
    var pendingRemove by remember { mutableStateOf<AccountSummary?>(null) }
    var pendingRewardPrompt by remember { mutableStateOf<Pair<AccountRewardPrompt, AccountSummary?>?>(null) }

    // Lazy session avatar cache matching Android AccountViewModel
    val avatars = remember { mutableStateMapOf<String, String>() }
    val requestedAvatars = remember { mutableSetOf<String>() }
    LaunchedEffect(state) {
        val ready = state as? AccountsState.Ready ?: return@LaunchedEffect
        val present = ready.accounts.map { it.identity }.toSet()
        avatars.keys.retainAll(present)
        requestedAvatars.retainAll(present)
        for (account in ready.accounts) {
            if (account.expired || !requestedAvatars.add(account.identity)) continue
            val credentials = graph.accounts.credentials(account.identity) ?: continue
            launch {
                val url = runCatching {
                    withContext(Dispatchers.Default) { graph.profile.avatar(credentials) }
                }.getOrNull()
                if (!url.isNullOrBlank() && account.identity in requestedAvatars) {
                    avatars[account.identity] = url
                }
            }
        }
    }

    fun clearPhoneSession() {
        captchaJob?.cancel()
        captchaJob = null
        graph.login.clear()
        mobile = ""
        smsCode = ""
        smsChallenge = null
        verifiedCandidate = null
        pendingProof = null
    }

    DisposableEffect(Unit) {
        onDispose { clearPhoneSession() }
    }

    val currentMobile by rememberUpdatedState(mobile)
    val immediateCooldown = graph.login.smsCooldownSeconds(mobile)
    val tickerActive = smsChallenge != null || immediateCooldown > 0
    val cooldownSeconds by produceState(immediateCooldown, tickerActive, smsChallenge) {
        value = graph.login.smsCooldownSeconds(currentMobile)
        if (!tickerActive) return@produceState
        while (true) {
            val remaining = graph.login.smsCooldownSeconds(currentMobile)
            value = remaining
            val pending = smsChallenge
            if (pending != null && !busy && graph.login.challengeRemainingSeconds(pending.id) == 0) {
                graph.login.clear()
                smsChallenge = null
                smsCode = ""
                feedbackError = Res.string.login_error_challenge
            }
            if (remaining <= 0 && smsChallenge == null) break
            delay(1.seconds)
        }
    }

    fun mapAccountError(code: String?): StringResource = when (code) {
        "invalid_credentials" -> Res.string.account_invalid_info
        "credential_mismatch" -> Res.string.account_mismatched_info
        "input_too_long" -> Res.string.account_input_too_long
        "rate_limited", "sms_cooldown" -> Res.string.account_rate_limited
        "network", "network_error", "http_error", "timeout" -> Res.string.account_network_error
        "login_expired", "login_required" -> Res.string.account_expired
        "uncertain" -> Res.string.account_uncertain
        "reward_paused" -> Res.string.reward_paused_error
        "reward_rejected" -> Res.string.reward_rejected_error
        "verification_failed", "invalid_quota", "invalid_json", "invalid_response", "protocol", "response_too_large" ->
            Res.string.account_verification_error
        "account_read_failed" -> Res.string.account_read_error
        "account_write_failed" -> Res.string.account_write_error
        "invalid_mobile" -> Res.string.login_error_mobile
        "invalid_code" -> Res.string.login_error_code
        "sms_verify_rejected" -> Res.string.login_error_sms_verify
        "sms_send_rejected" -> Res.string.login_error_sms_send
        "quick_login_rejected" -> Res.string.login_error_quick
        "invalid_captcha", "captcha_reused" -> Res.string.login_error_captcha
        "challenge_expired", "challenge_invalid" -> Res.string.login_error_challenge
        else -> Res.string.account_operation_error
    }

    fun startCaptchaCheck() {
        if (busy || captchaJob != null || verifiedCandidate != null || cooldownSeconds > 0) return
        if (!XmlyLogin.validPhone(mobile)) {
            feedbackError = Res.string.login_error_mobile
            return
        }
        feedbackError = null
        val lang = Locale.current.language
        captchaJob = scope.launch {
            try {
                val copy = SharedCaptchaCopy(
                    title = getString(Res.string.captcha_title),
                    loading = getString(Res.string.captcha_browser_loading),
                    ready = getString(Res.string.captcha_browser_ready),
                    startButton = getString(Res.string.captcha_browser_start),
                    done = getString(Res.string.captcha_browser_done),
                    failed = getString(Res.string.captcha_browser_fail),
                )
                when (val outcome = runSharedGeetestCaptcha(lang, copy)) {
                    is SharedCaptchaOutcome.Success -> pendingProof = outcome.proof
                    SharedCaptchaOutcome.Cancelled -> Unit
                    SharedCaptchaOutcome.Failed -> feedbackError = Res.string.captcha_failed
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                feedbackError = Res.string.captcha_failed
            } finally {
                captchaJob = null
            }
        }
    }

    fun confirmSendSms() {
        val proof = pendingProof ?: return
        pendingProof = null
        scope.launch {
            busy = true
            feedbackError = null
            try {
                graph.login.clear()
                smsChallenge = null
                smsCode = ""
                smsChallenge = graph.login.sendSms(mobile, proof)
            } catch (e: XmlyException) {
                feedbackError = mapAccountError(e.code)
            } catch (_: Throwable) {
                feedbackError = Res.string.account_operation_error
            } finally {
                busy = false
            }
        }
    }

    fun verifySmsAndSignIn() {
        val pending = smsChallenge
        if (pending == null && verifiedCandidate == null) return
        scope.launch {
            busy = true
            feedbackError = null
            try {
                val credentials = verifiedCandidate ?: graph.login.verifySms(requireNotNull(pending).id, smsCode).also {
                    verifiedCandidate = it
                    smsChallenge = null
                    smsCode = ""
                    mobile = ""
                }
                onBeforeAccountMutation(null)
                graph.accounts.importCredentials(credentials, makePrimary = !hasAccounts || makePrimary)
                clearPhoneSession()
                showAddForm = false
            } catch (e: XmlyException) {
                if (e.code == "challenge_invalid" || e.code == "challenge_expired") {
                    smsChallenge = null
                    smsCode = ""
                }
                feedbackError = mapAccountError(e.code)
            } catch (_: Throwable) {
                feedbackError = Res.string.account_operation_error
            } finally {
                busy = false
            }
        }
    }

    val formVisible = showAddForm || recoveryTarget != null || (state is AccountsState.Ready && !hasAccounts)

    val bottomInset = LocalSharedBottomInset.current
    SharedDetailScrollColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        bottomInset = bottomInset,
        includeTopPadding = false,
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
            if (hasAccounts) {
                Button(
                    onClick = {
                        if (recoveryTarget != null) {
                            recoveryTarget = null
                            importText = ""
                            showAddForm = false
                        } else {
                            showAddForm = !showAddForm
                            if (!showAddForm) clearPhoneSession()
                        }
                        feedbackError = null
                    },
                    enabled = !busy,
                ) {
                    Icon(SharedIcons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(Res.string.account_add))
                }
            }
        }

        if (busy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        if (feedbackError != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        SharedIcons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(feedbackError!!),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        }

        if (formVisible) {
            val activeRecovery = recoveryTarget
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.cardSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (activeRecovery != null) {
                        val reimportLabel = stringResource(Res.string.account_reimport)
                        val recoveryAccountLabel = stringResource(Res.string.account_name, activeRecovery.uid)
                        val recoveryHeader = "$reimportLabel · $recoveryAccountLabel"
                        Text(
                            text = recoveryHeader,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    } else {
                        SharedSlidingSegments(
                            labels = listOf(
                                stringResource(Res.string.login_phone_title),
                                stringResource(Res.string.account_import),
                            ),
                            selected = if (addMethod == AddAccountMethod.Phone) 0 else 1,
                            onSelect = { idx ->
                                if (!busy) {
                                    addMethod = if (idx == 0) AddAccountMethod.Phone else AddAccountMethod.Import
                                    feedbackError = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    when (if (activeRecovery != null) AddAccountMethod.Import else addMethod) {
                        AddAccountMethod.Phone -> {
                            val awaitingCode = smsChallenge != null
                            val signInPending = verifiedCandidate != null

                            Text(
                                text = stringResource(
                                    if (signInPending) Res.string.login_phone_verified else Res.string.login_phone_intro,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            if (!signInPending) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    SharedXmTextField(
                                        value = mobile,
                                        onValueChange = { raw ->
                                            if (!busy && !awaitingCode) {
                                                val filtered = normalizeAsciiDigits(raw, allowLeadingPlus = true)
                                                    .take(MaxMobileLength)
                                                if (filtered != mobile) mobile = filtered
                                                if (feedbackError != null) feedbackError = null
                                            }
                                        },
                                        label = stringResource(Res.string.login_phone_number),
                                        leadingIcon = SharedIcons.Outlined.Phone,
                                        enabled = !busy && !awaitingCode && captchaJob == null,
                                        isError = feedbackError == Res.string.login_error_mobile,
                                        keyboardType = KeyboardType.Phone,
                                        autoCorrect = false,
                                        imeAction = ImeAction.Done,
                                        onImeAction = ::startCaptchaCheck,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (!awaitingCode) {
                                        SharedInlineActionButton(
                                            label = if (cooldownSeconds > 0) {
                                                stringResource(Res.string.login_resend_in, cooldownSeconds)
                                            } else {
                                                stringResource(Res.string.login_send)
                                            },
                                            enabled = !busy && captchaJob == null && mobile.isNotEmpty() && cooldownSeconds == 0,
                                            primary = true,
                                            onClick = ::startCaptchaCheck,
                                        )
                                    }
                                }
                            }

                            if (awaitingCode) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    SharedXmTextField(
                                        value = smsCode,
                                        onValueChange = { raw ->
                                            if (!busy) {
                                                val filtered = normalizeAsciiDigits(raw, allowLeadingPlus = false)
                                                    .take(MaxCodeLength)
                                                if (filtered != smsCode) smsCode = filtered
                                                if (feedbackError != null) feedbackError = null
                                            }
                                        },
                                        label = stringResource(Res.string.login_phone_code),
                                        leadingIcon = SharedIcons.Outlined.ChatBubbleOutline,
                                        supportingText = stringResource(Res.string.login_phone_code_hint),
                                        enabled = !busy,
                                        keyboardType = KeyboardType.NumberPassword,
                                        autoCorrect = false,
                                        imeAction = ImeAction.Done,
                                        onImeAction = {
                                            if (smsCode.length >= MinCodeLength) verifySmsAndSignIn()
                                        },
                                        focusRequester = smsCodeFocusRequester,
                                        modifier = Modifier.weight(1f),
                                    )
                                    SharedInlineActionButton(
                                        label = if (cooldownSeconds > 0) {
                                            stringResource(Res.string.login_resend_in, cooldownSeconds)
                                        } else {
                                            stringResource(Res.string.login_resend)
                                        },
                                        enabled = !busy && captchaJob == null && cooldownSeconds == 0,
                                        primary = false,
                                        onClick = ::startCaptchaCheck,
                                    )
                                }
                            }

                            if (hasAccounts) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(Res.string.account_make_primary),
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    SharedXmSwitch(
                                        checked = makePrimary,
                                        enabled = !busy,
                                        onCheckedChange = { makePrimary = it },
                                    )
                                }
                            }

                            if (awaitingCode || signInPending) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Spacer(Modifier.weight(1f))
                                    TextButton(
                                        onClick = {
                                            clearPhoneSession()
                                            if (hasAccounts) showAddForm = false
                                        },
                                        enabled = !busy,
                                    ) {
                                        Text(stringResource(Res.string.action_cancel))
                                    }
                                    Button(
                                        enabled = !busy && (signInPending || smsCode.length >= MinCodeLength),
                                        onClick = ::verifySmsAndSignIn,
                                    ) {
                                        Text(
                                            stringResource(
                                                if (busy) Res.string.account_verifying else Res.string.login_phone_verify,
                                            ),
                                        )
                                    }
                                }
                            }
                        }

                        AddAccountMethod.Import -> {
                            Text(
                                text = stringResource(Res.string.account_import_detail),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            SharedXmTextField(
                                value = importText,
                                onValueChange = { importText = it },
                                label = stringResource(Res.string.account_login_info),
                                visualTransformation = if (showRawInput) VisualTransformation.None else PasswordVisualTransformation(),
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (hasAccounts && activeRecovery == null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .sharedQuietClickable(enabled = !busy) { makePrimary = !makePrimary }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Checkbox(
                                        checked = makePrimary,
                                        onCheckedChange = null,
                                        enabled = !busy,
                                    )
                                    Text(
                                        text = stringResource(Res.string.account_make_primary),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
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
                                if (hasAccounts || activeRecovery != null) {
                                    TextButton(
                                        onClick = {
                                            importText = ""
                                            showAddForm = false
                                            recoveryTarget = null
                                            feedbackError = null
                                        },
                                        enabled = !busy,
                                    ) {
                                        Text(stringResource(Res.string.action_cancel))
                                    }
                                }
                                Button(
                                    enabled = !busy && importText.isNotBlank(),
                                    onClick = {
                                        scope.launch {
                                            busy = true
                                            feedbackError = null
                                            try {
                                                val recId = activeRecovery?.identity
                                                onBeforeAccountMutation(recId)
                                                graph.accounts.importCredentials(
                                                    input = importText.trim(),
                                                    makePrimary = if (recId != null) false else (!hasAccounts || makePrimary),
                                                    recoveryIdentity = recId,
                                                )
                                                importText = ""
                                                showAddForm = false
                                                recoveryTarget = null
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
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.account_read_error),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    OutlinedButton(
                        enabled = !busy,
                        onClick = {
                            scope.launch {
                                busy = true
                                feedbackError = null
                                try {
                                    graph.accounts.load()
                                } catch (e: XmlyException) {
                                    feedbackError = mapAccountError(e.code)
                                } catch (_: Throwable) {
                                    feedbackError = Res.string.account_read_error
                                } finally {
                                    busy = false
                                }
                            }
                        },
                    ) {
                        Text(stringResource(Res.string.action_retry))
                    }
                }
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
                    SharedSplicedSettingsGroup {
                        item { shape ->
                            val toggleAutoClaim: (Boolean) -> Unit = { enabled ->
                                if (enabled) {
                                    pendingRewardPrompt = AccountRewardPrompt.AutoClaim to null
                                } else {
                                    scope.launch {
                                        busy = true
                                        feedbackError = null
                                        try {
                                            graph.accounts.setAutoClaim(false)
                                        } catch (e: XmlyException) {
                                            feedbackError = mapAccountError(e.code)
                                        } catch (_: Throwable) {
                                            feedbackError = Res.string.account_operation_error
                                        } finally {
                                            busy = false
                                        }
                                    }
                                }
                            }
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.Redeem,
                                tone = SharedSettingsTone.Listen,
                                title = stringResource(Res.string.reward_auto),
                                supporting = stringResource(Res.string.reward_auto_summary),
                                checked = current.autoClaim,
                                enabled = !busy,
                                onClick = { toggleAutoClaim(!current.autoClaim) },
                                trailing = {
                                    SharedXmSwitch(
                                        checked = current.autoClaim,
                                        enabled = !busy,
                                        onCheckedChange = null,
                                    )
                                },
                            )
                        }
                    }

                    for (account in current.accounts) {
                        AccountSummaryCard(
                            account = account,
                            avatarUrl = avatars[account.identity],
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
                            onClaim = { pendingRewardPrompt = AccountRewardPrompt.Claim to account },
                            onResume = { pendingRewardPrompt = AccountRewardPrompt.Resume to account },
                            onReimport = {
                                clearPhoneSession()
                                recoveryTarget = account
                                importText = ""
                                showAddForm = true
                                feedbackError = null
                            },
                            onRemove = { pendingRemove = account },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(LocalSharedBottomInset.current))
    }

    if (captchaJob != null) {
        XmAlertDialog(
            onDismissRequest = {
                captchaJob?.cancel()
                captchaJob = null
            },
            properties = DialogProperties(dismissOnClickOutside = false),
            title = { Text(stringResource(Res.string.captcha_title)) },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                    Text(
                        text = stringResource(Res.string.captcha_browser_hint),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = {
                        captchaJob?.cancel()
                        captchaJob = null
                    },
                ) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }

    if (pendingProof != null) {
        XmAlertDialog(
            onDismissRequest = { pendingProof = null },
            title = { Text(stringResource(Res.string.login_send_confirm_title)) },
            text = { Text(stringResource(Res.string.login_send_confirm_detail, mobile.takeLast(4))) },
            confirmButton = {
                TextButton(onClick = ::confirmSendSms) {
                    Text(stringResource(Res.string.action_send))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingProof = null }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }

    pendingRewardPrompt?.let { (prompt, target) ->
        val (titleRes, detailText, actionRes) = when (prompt) {
            AccountRewardPrompt.AutoClaim -> Triple(
                Res.string.reward_auto_title,
                stringResource(Res.string.reward_auto_detail),
                Res.string.reward_auto_enable,
            )
            AccountRewardPrompt.Claim -> Triple(
                Res.string.reward_claim_title,
                stringResource(Res.string.reward_claim_detail, target?.uid.orEmpty()),
                Res.string.reward_claim,
            )
            AccountRewardPrompt.Resume -> Triple(
                Res.string.reward_resume_title,
                stringResource(Res.string.reward_resume_detail, target?.uid.orEmpty()),
                Res.string.reward_resume_confirm,
            )
        }
        XmAlertDialog(
            onDismissRequest = { pendingRewardPrompt = null },
            title = { Text(stringResource(titleRes)) },
            text = { Text(detailText) },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(actionRes),
                    primary = true,
                    onClick = {
                        pendingRewardPrompt = null
                        scope.launch {
                            busy = true
                            feedbackError = null
                            try {
                                when (prompt) {
                                    AccountRewardPrompt.AutoClaim -> graph.accounts.setAutoClaim(true)
                                    AccountRewardPrompt.Claim -> target?.let { graph.accounts.claimOnce(it.identity) }
                                    AccountRewardPrompt.Resume -> target?.let { graph.accounts.resumeRewards(it.identity) }
                                }
                            } catch (e: XmlyException) {
                                feedbackError = mapAccountError(e.code)
                            } catch (_: Throwable) {
                                feedbackError = Res.string.account_operation_error
                            } finally {
                                busy = false
                            }
                        }
                    },
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    onClick = { pendingRewardPrompt = null },
                )
            },
        )
    }

    pendingRemove?.let { target ->
        val targetDisplayName = stringResource(Res.string.account_name, target.uid)
        XmAlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text(stringResource(Res.string.account_remove_title)) },
            text = { Text(stringResource(Res.string.account_remove_detail, targetDisplayName)) },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.account_remove),
                    danger = true,
                    enabled = !busy,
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
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    onClick = { pendingRemove = null },
                )
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountSummaryCard(
    account: AccountSummary,
    avatarUrl: String?,
    busy: Boolean,
    onRefresh: () -> Unit,
    onSetPrimary: () -> Unit,
    onClaim: () -> Unit,
    onResume: () -> Unit,
    onReimport: () -> Unit,
    onRemove: () -> Unit,
) {
    val palette = rememberSharedSettingsPalette()
    var menuExpanded by remember { mutableStateOf(false) }
    val displayName = stringResource(Res.string.account_name, account.uid)
    val remainingSec = account.quota.remainingSeconds.coerceAtLeast(0L)
    val totalMinutes = remainingSec / 60L
    val quotaText = if (remainingSec in 1L..59L) {
        stringResource(Res.string.account_quota_less_minute)
    } else {
        stringResource(Res.string.account_quota_duration, (totalMinutes / 60L).toString(), (totalMinutes % 60L).toString())
    }
    val checkedLabel = formatSharedDateTime(account.quota.checkedAt.toEpochMilliseconds())

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.cardSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            SharedSettingsAvatarBadge(
                initial = account.uid.take(1),
                url = avatarUrl,
                tone = if (account.expired || account.rewardPaused) SharedSettingsTone.Danger else SharedSettingsTone.Listen,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleSmall.sharedTabular(),
                    fontWeight = FontWeight.Medium,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (account.primary) {
                        Text(
                            text = stringResource(Res.string.account_primary),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (account.deviceHint.isNotBlank()) {
                        Text(
                            text = stringResource(Res.string.account_device, account.deviceHint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = stringResource(Res.string.account_quota_value, quotaText),
                    style = MaterialTheme.typography.bodyMedium.sharedTabular(),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (account.expired) {
                    Text(
                        text = stringResource(Res.string.account_expired),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else if (checkedLabel.isNotBlank()) {
                    Text(
                        text = stringResource(Res.string.account_checked, checkedLabel),
                        style = MaterialTheme.typography.bodySmall.sharedTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (account.rewardPaused) {
                    Text(
                        text = stringResource(Res.string.reward_paused),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Box {
                IconButton(onClick = { menuExpanded = true }, enabled = !busy) {
                    Icon(
                        SharedIcons.Outlined.MoreVert,
                        contentDescription = stringResource(Res.string.account_options, displayName),
                    )
                }
                SharedMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    if (!account.primary) {
                        SharedMenuItem(
                            text = stringResource(Res.string.account_make_primary),
                            icon = SharedIcons.Outlined.Star,
                            onClick = {
                                menuExpanded = false
                                onSetPrimary()
                            },
                        )
                    }
                    SharedMenuItem(
                        text = stringResource(Res.string.account_refresh),
                        icon = SharedIcons.Outlined.Refresh,
                        onClick = {
                            menuExpanded = false
                            onRefresh()
                        },
                    )
                    if (account.rewardPaused) {
                        SharedMenuItem(
                            text = stringResource(Res.string.reward_resume),
                            icon = SharedIcons.Filled.PlayArrow,
                            onClick = {
                                menuExpanded = false
                                onResume()
                            },
                        )
                    } else {
                        SharedMenuItem(
                            text = stringResource(Res.string.reward_claim),
                            icon = SharedIcons.Outlined.Redeem,
                            onClick = {
                                menuExpanded = false
                                onClaim()
                            },
                        )
                    }
                    SharedMenuItem(
                        text = stringResource(Res.string.account_reimport),
                        icon = SharedIcons.Outlined.Key,
                        onClick = {
                            menuExpanded = false
                            onReimport()
                        },
                    )
                    SharedMenuItem(
                        text = stringResource(Res.string.account_remove),
                        icon = SharedIcons.Outlined.Delete,
                        destructive = true,
                        onClick = {
                            menuExpanded = false
                            onRemove()
                        },
                    )
                }
            }
        }
    }
}
