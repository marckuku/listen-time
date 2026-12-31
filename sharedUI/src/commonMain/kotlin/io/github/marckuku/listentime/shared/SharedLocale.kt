package io.github.marckuku.listentime.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import io.github.marckuku.listentime.core.data.KeyValueStore
import io.github.marckuku.listentime.core.designsystem.LocalAppLocale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Cross-platform application language setting (`STD-03`). */
enum class AppLocaleOption(val tag: String) {
    System(""),
    Chinese("zh-CN"),
    English("en"),
    ;

    companion object {
        fun fromTag(tag: String?): AppLocaleOption = when {
            tag.isNullOrBlank() -> System
            tag.startsWith("zh", ignoreCase = true) -> Chinese
            else -> English
        }
    }
}

/** Updates OS/JVM default locale where supported so Compose Multiplatform resources resolve immediately. */
expect fun applyPlatformLocale(tag: String)

/** Persists and broadcasts language changes for instant hot-switching without app restart. */
class LocaleController(private val store: KeyValueStore) {
    private val mutableOption = MutableStateFlow(AppLocaleOption.fromTag(store.getString(LocaleKey, null)))
    val option: StateFlow<AppLocaleOption> = mutableOption.asStateFlow()

    init {
        val initial = mutableOption.value
        if (initial != AppLocaleOption.System) {
            applyPlatformLocale(initial.tag)
        }
    }

    fun select(option: AppLocaleOption) {
        if (mutableOption.value == option) return
        mutableOption.value = option
        store.edit {
            if (option == AppLocaleOption.System) remove(LocaleKey) else putString(LocaleKey, option.tag)
        }
        applyPlatformLocale(option.tag)
    }

    private companion object {
        const val LocaleKey = "locale_tag"
    }
}

/**
 * Provides reactive [LocalAppLocale] so changing language recomposes shared Compose Multiplatform strings
 * immediately while preserving navigation state and form drafts.
 */
@Composable
fun ProvideSharedLocale(
    option: AppLocaleOption,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalAppLocale provides option.tag) {
        key(option.tag) {
            content()
        }
    }
}
