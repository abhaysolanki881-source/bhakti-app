package com.example.ads

/** Consumes each real background interval once; rotations cannot reuse a stale interval. */
internal class ForegroundTracker(private val now: () -> Long) {
    private var backgroundedAt: Long? = null

    fun onBackgrounded() { backgroundedAt = now() }

    fun consumeBackgroundDurationMs(): Long? {
        val startedAt = backgroundedAt ?: return null
        backgroundedAt = null
        return (now() - startedAt).coerceAtLeast(0L)
    }

    fun clear() { backgroundedAt = null }
}
