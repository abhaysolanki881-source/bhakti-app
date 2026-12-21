package com.example.ads

/** A cache transfers ownership exactly once; abandoned/expired entries are destroyed. */
internal class SingleUseAdCache<T>(
    private val maxAgeMs: Long,
    private val now: () -> Long,
    private val destroy: (T) -> Unit
) {
    private var value: T? = null
    private var loadedAt = 0L

    fun put(ad: T) {
        clear()
        value = ad
        loadedAt = now()
    }

    fun take(): T? {
        val ad = value ?: return null
        value = null
        if (now() - loadedAt >= maxAgeMs) {
            destroy(ad)
            return null
        }
        return ad
    }

    fun clear() {
        val old = value
        value = null
        old?.let(destroy)
    }
}
