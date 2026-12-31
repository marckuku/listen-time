package io.github.marckuku.listentime.core.ai

import io.github.marckuku.listentime.core.platform.wrapOkHttpClient
import java.io.File
import okhttp3.OkHttpClient

/** JVM/Android compatibility factory accepting [java.io.File]. */
fun AiSettingsStore(rootDir: File): AiSettingsStore = AiSettingsStore(rootDir.absolutePath)

/** JVM/Android compatibility factory accepting an existing [OkHttpClient]. */
fun OpenAiCompatClient(
    settings: AiSettingsStore,
    baseHttpClient: OkHttpClient,
): OpenAiCompatClient = OpenAiCompatClient(settings, wrapOkHttpClient(baseHttpClient))
