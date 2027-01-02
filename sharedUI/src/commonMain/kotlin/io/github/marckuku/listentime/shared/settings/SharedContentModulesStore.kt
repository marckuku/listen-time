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

/** Sentinel source key representing aggregate search across multiple enabled catalog plugins (matches Android `AggregateSearchSource`). */
const val SharedAggregateSearchSource = "__all__"

data class SharedMusicBrowsePrefsSnapshot(
    val source: String?,
    val searchSource: String,
    val aggregateScope: Set<String>?,
)

/**
 * Persists the user's chosen music browse source (Recommend / Charts), search source (aggregate or single plugin),
 * and custom aggregate search scope across app restarts, matching Android `MusicBrowsePreferences` 1:1.
 */
class SharedMusicBrowsePrefs(private val store: KeyValueStore) {
    private val mutableSource = MutableStateFlow(store.getString(SourceKey, null))
    val source: StateFlow<String?> = mutableSource.asStateFlow()

    private val mutableSearchSource = MutableStateFlow(
        store.getString(SearchSourceKey, SharedAggregateSearchSource) ?: SharedAggregateSearchSource,
    )
    val searchSource: StateFlow<String> = mutableSearchSource.asStateFlow()

    private val mutableAggregateScope = MutableStateFlow<Set<String>?>(readAggregateScope())
    val aggregateScope: StateFlow<Set<String>?> = mutableAggregateScope.asStateFlow()

    fun selectSource(platform: String) {
        mutableSource.value = platform
        store.edit { putString(SourceKey, platform) }
    }

    fun selectSearchSource(sourceKey: String) {
        mutableSearchSource.value = sourceKey
        store.edit { putString(SearchSourceKey, sourceKey) }
    }

    fun setAggregateScope(platforms: Set<String>) {
        val copy = platforms.toSet()
        mutableAggregateScope.value = copy
        store.edit { putString(AggregateScopeKey, copy.joinToString(ScopeDelimiter)) }
    }

    fun exportSnapshot(): SharedMusicBrowsePrefsSnapshot = SharedMusicBrowsePrefsSnapshot(
        source = mutableSource.value,
        searchSource = mutableSearchSource.value,
        aggregateScope = mutableAggregateScope.value,
    )

    fun restoreSnapshot(snapshot: SharedMusicBrowsePrefsSnapshot) {
        store.edit {
            if (snapshot.source != null) putString(SourceKey, snapshot.source) else remove(SourceKey)
            putString(SearchSourceKey, snapshot.searchSource)
            if (snapshot.aggregateScope != null) {
                putString(AggregateScopeKey, snapshot.aggregateScope.joinToString(ScopeDelimiter))
            } else {
                remove(AggregateScopeKey)
            }
        }
        mutableSource.value = snapshot.source
        mutableSearchSource.value = snapshot.searchSource
        mutableAggregateScope.value = snapshot.aggregateScope?.toSet()
    }

    private fun readAggregateScope(): Set<String>? {
        if (!store.contains(AggregateScopeKey)) return null
        val raw = store.getString(AggregateScopeKey, null) ?: return null
        return raw.split(ScopeDelimiter).filter { it.isNotBlank() }.toSet()
    }

    private companion object {
        const val SourceKey = "source"
        const val SearchSourceKey = "search_source"
        const val AggregateScopeKey = "aggregate_scope"
        const val ScopeDelimiter = "\u001F"
    }
}
