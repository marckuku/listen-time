package io.github.marckuku.listentime.core.platform

/** Reentrant mutual-exclusion lock usable across JVM and Kotlin/Native. */
expect class PlatformLock() {
    fun lock()
    fun unlock()
}

inline fun <T> withPlatformLock(lock: PlatformLock, block: () -> T): T {
    lock.lock()
    return try {
        block()
    } finally {
        lock.unlock()
    }
}

/** Thread-safe map backed by ConcurrentHashMap on JVM and a locked map on Native. */
expect class ConcurrentMap<K : Any, V : Any>() {
    operator fun get(key: K): V?
    operator fun set(key: K, value: V)
    fun put(key: K, value: V): V?
    fun remove(key: K): V?
    fun getOrPut(key: K, defaultValue: () -> V): V
    fun containsKey(key: K): Boolean
    fun clear()
    fun snapshot(): Map<K, V>
}

/** Thread-safe set backed by ConcurrentHashMap keySet on JVM and a locked set on Native. */
expect class ConcurrentSet<E : Any>() {
    fun add(element: E): Boolean
    fun remove(element: E): Boolean
    fun removeAll(elements: Collection<E>): Boolean
    operator fun contains(element: E): Boolean
    fun clear()
    fun snapshot(): Set<E>
}
