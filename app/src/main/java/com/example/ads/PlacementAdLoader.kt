package com.example.ads

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log

/** One active placement: no parallel requests, bounded backoff, and explicit ownership. */
internal class PlacementAdLoader<T : Any>(
    private val request: (onLoaded: (T) -> Unit, onFailed: () -> Unit) -> Unit,
    private val destroy: (T) -> Unit,
    private val onAdChanged: (T?) -> Unit = {},
    private val handler: Handler = Handler(Looper.getMainLooper()),
    private val now: () -> Long = SystemClock::elapsedRealtime
) {
    private var active = false
    private var disposed = false
    private var loading = false
    private var generation = 0
    private var attempts = 0
    private var nextAttemptAt = 0L
    private var ad: T? = null
    private var timeout: Runnable? = null
    private val retry = Runnable { loadIfReady() }

    fun resume() {
        if (disposed) return
        active = true
        schedule()
    }

    fun pause() {
        active = false
        handler.removeCallbacks(retry)
    }

    fun close() {
        if (disposed) return
        disposed = true
        active = false
        generation++
        handler.removeCallbacks(retry)
        timeout?.let(handler::removeCallbacks)
        timeout = null
        ad?.let(::release)
        ad = null
        onAdChanged(null)
    }

    private fun schedule() {
        handler.removeCallbacks(retry)
        if (!active || disposed || loading || ad != null || attempts >= MAX_ATTEMPTS) return
        handler.postDelayed(retry, (nextAttemptAt - now()).coerceAtLeast(0L))
    }

    private fun loadIfReady() {
        if (!active || disposed || loading || ad != null || attempts >= MAX_ATTEMPTS) return
        if (now() < nextAttemptAt) { schedule(); return }
        attempts++
        loading = true
        val token = ++generation
        timeout = Runnable { failed(token) }.also { handler.postDelayed(it, REQUEST_TIMEOUT_MS) }
        try {
            request(
                { value -> onMain { loaded(token, value) } },
                { onMain { failed(token) } }
            )
        } catch (error: Exception) {
            Log.w(TAG, "Placement ad request failed", error)
            failed(token)
        }
    }

    private fun loaded(token: Int, value: T) {
        if (disposed || token != generation || !loading) {
            // A duplicate callback must not destroy the ad already owned by this placement.
            if (ad !== value) release(value)
            return
        }
        timeout?.let(handler::removeCallbacks)
        timeout = null
        loading = false
        ad = value
        onAdChanged(value)
    }

    private fun failed(token: Int) {
        if (disposed || token != generation || !loading) return
        timeout?.let(handler::removeCallbacks)
        timeout = null
        loading = false
        generation++ // Reject a success delivered after failure/timeout.
        val delay = INITIAL_RETRY_MS * (1L shl (attempts - 1))
        nextAttemptAt = now() + delay.coerceAtMost(MAX_RETRY_MS)
        schedule()
    }

    private fun release(value: T) {
        runCatching { destroy(value) }.onFailure { Log.w(TAG, "Ad cleanup failed", it) }
    }

    private fun onMain(block: () -> Unit) {
        if (Looper.myLooper() == handler.looper) block() else handler.post(block)
    }

    private companion object {
        const val TAG = "PlacementAdLoader"
        const val MAX_ATTEMPTS = 3
        const val INITIAL_RETRY_MS = 10_000L
        const val MAX_RETRY_MS = 60_000L
        const val REQUEST_TIMEOUT_MS = 20_000L
    }
}
