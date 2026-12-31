package io.github.marckuku.listentime.core.platform

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.locks.ReentrantLock

actual class PlatformLock actual constructor() {
    private val delegate = ReentrantLock()
    actual fun lock() = delegate.lock()
    actual fun unlock() = delegate.unlock()
}

actual class ConcurrentMap<K : Any, V : Any> actual constructor() {
    private val delegate = ConcurrentHashMap<K, V>()

    actual operator fun get(key: K): V? = delegate[key]
    actual operator fun set(key: K, value: V) { delegate[key] = value }
    actual fun put(key: K, value: V): V? = delegate.put(key, value)
    actual fun remove(key: K): V? = delegate.remove(key)
    actual fun getOrPut(key: K, defaultValue: () -> V): V = delegate.computeIfAbsent(key) { defaultValue() }
    actual fun containsKey(key: K): Boolean = delegate.containsKey(key)
    actual fun clear() = delegate.clear()
    actual fun snapshot(): Map<K, V> = HashMap(delegate)
}

actual class ConcurrentSet<E : Any> actual constructor() {
    private val delegate: MutableSet<E> = ConcurrentHashMap.newKeySet()

    actual fun add(element: E): Boolean = delegate.add(element)
    actual fun remove(element: E): Boolean = delegate.remove(element)
    actual fun removeAll(elements: Collection<E>): Boolean = delegate.removeAll(elements.toSet())
    actual operator fun contains(element: E): Boolean = element in delegate
    actual fun clear() = delegate.clear()
    actual fun snapshot(): Set<E> = HashSet(delegate)
}
