package io.github.marckuku.listentime.shared.listen

actual suspend fun runSharedGeetestCaptcha(
    language: String,
    copy: SharedCaptchaCopy,
): SharedCaptchaOutcome = SharedCaptchaOutcome.Failed
