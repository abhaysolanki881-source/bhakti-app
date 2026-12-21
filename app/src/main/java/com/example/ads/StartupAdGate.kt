package com.example.ads

internal enum class StartupAdFormat { APP_OPEN, BANNER, INTERSTITIAL, NATIVE, REWARDED }

/** Tracks one process startup. Failure is settled too; missing callbacks use the deadline. */
internal class StartupAdGate {
    var started = false
        private set
    var complete = false
        private set
    private val pending = StartupAdFormat.entries.toMutableSet()

    fun start(): Boolean {
        if (started) return false
        started = true
        return true
    }

    fun settle(format: StartupAdFormat): Boolean {
        if (!started || complete) return false
        pending.remove(format)
        return if (pending.isEmpty()) finish() else false
    }

    fun finish(): Boolean {
        if (!started || complete) return false
        complete = true
        pending.clear()
        return true
    }
}
