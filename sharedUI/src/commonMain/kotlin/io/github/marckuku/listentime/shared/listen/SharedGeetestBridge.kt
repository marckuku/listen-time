package io.github.marckuku.listentime.shared.listen

import io.github.marckuku.listentime.core.protocol.GeetestProof

sealed interface SharedCaptchaOutcome {
    data class Success(val proof: GeetestProof) : SharedCaptchaOutcome
    data object Cancelled : SharedCaptchaOutcome
    data object Failed : SharedCaptchaOutcome
}

data class SharedCaptchaCopy(
    val title: String,
    val loading: String,
    val ready: String,
    val startButton: String,
    val done: String,
    val failed: String,
)

/**
 * Runs the official Geetest v4 security check required by Ximalaya SMS login (`XmlyLogin.CaptchaId`).
 * Desktop opens a short-lived loopback page in the system browser (zero embedded WebView RAM overhead).
 */
expect suspend fun runSharedGeetestCaptcha(
    language: String,
    copy: SharedCaptchaCopy,
): SharedCaptchaOutcome
