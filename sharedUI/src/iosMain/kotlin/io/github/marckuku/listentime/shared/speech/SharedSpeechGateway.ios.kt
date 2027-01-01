package io.github.marckuku.listentime.shared.speech

import io.github.marckuku.listentime.core.ai.AiSettingsStore
import io.github.marckuku.listentime.core.ai.LlmClient
import io.github.marckuku.listentime.core.data.AppDirectories
import io.github.marckuku.listentime.core.data.KeyValueStoreFactory
import kotlinx.coroutines.CoroutineScope

actual fun createSharedSpeechGateway(
    directories: AppDirectories,
    kvFactory: KeyValueStoreFactory,
    scope: CoroutineScope,
    aiSettings: AiSettingsStore,
    aiClient: LlmClient,
): SharedSpeechGateway = UnsupportedSharedSpeechGateway
