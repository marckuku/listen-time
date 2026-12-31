package io.github.marckuku.listentime.shared.listen

actual suspend fun runSharedGeetestCaptcha(
    language: String,
    title: String,
    doneMessage: String,
): SharedCaptchaOutcome = SharedCaptchaOutcome.Failed
