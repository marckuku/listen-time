package io.github.marckuku.listentime.shared.settings

import io.github.marckuku.listentime.core.data.KeyValueStore
import io.github.marckuku.listentime.core.media.MediaStreamCache
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Content sections that can be independently toggled and ordered as the startup landing page (mirrors Android `ContentPreference`). */
enum class SharedContentModule(val id: String) {
    Listen("listen"),
    Music("music"),
    Book("book"),
    ;

    companion object {
        fun fromId(id: String?): SharedContentModule? = entries.firstOrNull { it.id == id }
    }
}

/** Active content module visibility and startup default tab; always keeps at least one module enabled. */
data class SharedContentModules(
    val enabled: Set<SharedContentModule> = SharedContentModule.entries.toSet(),
    val first: SharedContentModule = SharedContentModule.Listen,
) {
    fun normalized(): SharedContentModules {
        val safeEnabled = enabled.ifEmpty { setOf(SharedContentModule.Listen) }
        val safeFirst = if (first in safeEnabled) first else SharedContentModule.entries.first { it in safeEnabled }
        return SharedContentModules(enabled = safeEnabled, first = safeFirst)
    }

    fun toggle(module: SharedContentModule): SharedContentModules {
        val next = if (module in enabled) {
            if (enabled.size <= 1) return this
            enabled - module
        } else {
            enabled + module
        }
        return copy(enabled = next).normalized()
    }

    fun withFirst(module: SharedContentModule): SharedContentModules =
        if (module in enabled) copy(first = module) else this
}

/** Persists enabled content modules, startup preference, and last selected top-level tab across restarts. */
class SharedContentModulesStore(private val store: KeyValueStore) {
    private val mutableState = MutableStateFlow(read())
    val state: StateFlow<SharedContentModules> = mutableState.asStateFlow()

    fun set(next: SharedContentModules) {
        val normalized = next.normalized()
        mutableState.value = normalized
        store.edit {
            putString(KeyEnabled, normalized.enabled.joinToString(",") { it.id })
            putString(KeyFirst, normalized.first.id)
        }
    }

    fun toggle(module: SharedContentModule) = set(mutableState.value.toggle(module))

    fun setFirst(module: SharedContentModule) = set(mutableState.value.withFirst(module))

    fun lastTab(): String? = store.getString(KeyLastTab, null)

    fun setLastTab(tabName: String) {
        store.edit { putString(KeyLastTab, tabName) }
    }

    private fun read(): SharedContentModules {
        val rawEnabled = store.getString(KeyEnabled, null)
        val parsed = rawEnabled
            ?.split(',')
            ?.mapNotNull { SharedContentModule.fromId(it.trim()) }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: SharedContentModule.entries.toSet()
        val first = SharedContentModule.fromId(store.getString(KeyFirst, null)) ?: SharedContentModule.Listen
        return SharedContentModules(enabled = parsed, first = first).normalized()
    }

    private companion object {
        const val KeyEnabled = "enabled_modules"
        const val KeyFirst = "first_module"
        const val KeyLastTab = "last_tab"
    }
}

/** Persists configurable LRU disk cache byte limits for audiobook episodes and music streams. */
class SharedCacheLimitsStore(private val store: KeyValueStore) {
    private val mutableEpisodeLimit = MutableStateFlow(
        store.getLong(KeyEpisodeLimit, MediaStreamCache.DefaultMaxBytes).coerceAtLeast(MediaStreamCache.MinLimitBytes),
    )
    val episodeLimitBytes: StateFlow<Long> = mutableEpisodeLimit.asStateFlow()

    private val mutableMusicLimit = MutableStateFlow(
        store.getLong(KeyMusicLimit, MediaStreamCache.DefaultMaxBytes).coerceAtLeast(MediaStreamCache.MinLimitBytes),
    )
    val musicLimitBytes: StateFlow<Long> = mutableMusicLimit.asStateFlow()

    fun setEpisodeLimitBytes(bytes: Long) {
        val safe = bytes.coerceAtLeast(MediaStreamCache.MinLimitBytes)
        mutableEpisodeLimit.value = safe
        store.edit { putLong(KeyEpisodeLimit, safe) }
    }

    fun setMusicLimitBytes(bytes: Long) {
        val safe = bytes.coerceAtLeast(MediaStreamCache.MinLimitBytes)
        mutableMusicLimit.value = safe
        store.edit { putLong(KeyMusicLimit, safe) }
    }

    companion object {
        val LimitOptionsBytes: List<Long> = listOf(
            256L * 1024L * 1024L,
            512L * 1024L * 1024L,
            1024L * 1024L * 1024L,
            2048L * 1024L * 1024L,
            4096L * 1024L * 1024L,
        )
        private const val KeyEpisodeLimit = "episode_limit_bytes"
        private const val KeyMusicLimit = "music_limit_bytes"
    }
}
