package io.github.marckuku.listentime.core.platform

import platform.Foundation.NSRecursiveLock

actual class PlatformLock actual constructor() {
    private val delegate = NSRecursiveLock()
    actual fun lock() = delegate.lock()
    actual fun unlock() = delegate.unlock()
}

actual class ConcurrentMap<K : Any, V : Any> actual constructor() {
    private val lock = PlatformLock()
    private val map = HashMap<K, V>()

    actual operator fun get(key: K): V? = withPlatformLock(lock) { map[key] }
    actual operator fun set(key: K, value: V) { withPlatformLock(lock) { map[key] = value } }
    actual fun put(key: K, value: V): V? = withPlatformLock(lock) { map.put(key, value) }
    actual fun remove(key: K): V? = withPlatformLock(lock) { map.remove(key) }
    actual fun getOrPut(key: K, defaultValue: () -> V): V = withPlatformLock(lock) { map.getOrPut(key, defaultValue) }
    actual fun containsKey(key: K): Boolean = withPlatformLock(lock) { map.containsKey(key) }
    actual fun clear() = withPlatformLock(lock) { map.clear() }
    actual fun snapshot(): Map<K, V> = withPlatformLock(lock) { HashMap(map) }
}

actual class ConcurrentSet<E : Any> actual constructor() {
    private val lock = PlatformLock()
    private val set = HashSet<E>()

    actual fun add(element: E): Boolean = withPlatformLock(lock) { set.add(element) }
    actual fun remove(element: E): Boolean = withPlatformLock(lock) { set.remove(element) }
    actual fun removeAll(elements: Collection<E>): Boolean = withPlatformLock(lock) { set.removeAll(elements.toSet()) }
    actual operator fun contains(element: E): Boolean = withPlatformLock(lock) { element in set }
    actual fun clear() = withPlatformLock(lock) { set.clear() }
    actual fun snapshot(): Set<E> = withPlatformLock(lock) { HashSet(set) }
}
