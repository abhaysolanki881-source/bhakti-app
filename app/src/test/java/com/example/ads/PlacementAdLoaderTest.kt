package com.example.ads

import android.os.Looper
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PlacementAdLoaderTest {
    private fun advance(ms: Long = 0) = shadowOf(Looper.getMainLooper()).idleFor(ms, TimeUnit.MILLISECONDS)

    @Test fun failureRetriesAfterBackoffAndSuccessStopsRequests() {
        val callbacks = mutableListOf<Pair<(String) -> Unit, () -> Unit>>()
        val changed = mutableListOf<String?>()
        val loader = PlacementAdLoader<String>({ loaded, failed -> callbacks.add(loaded to failed) }, {}, changed::add)
        loader.resume(); advance()
        assertEquals(1, callbacks.size)
        callbacks[0].second()
        advance(9999); assertEquals(1, callbacks.size)
        advance(1); assertEquals(2, callbacks.size)
        callbacks[1].first("ready")
        advance(120000)
        assertEquals(2, callbacks.size)
        assertEquals(listOf("ready"), changed)
        loader.close()
    }

    @Test fun retriesAreBoundedEvenAfterRepeatedResumeEvents() {
        var attempts = 0
        val loader = PlacementAdLoader<String>({ _, failed -> attempts++; failed() }, {})
        loader.resume(); advance(90000)
        repeat(5) { loader.resume(); advance(1000) }
        assertEquals(3, attempts)
        loader.close()
    }

    @Test fun pausingStopsRetriesAndResumePreservesRemainingBackoff() {
        val callbacks = mutableListOf<Pair<(String) -> Unit, () -> Unit>>()
        val loader = PlacementAdLoader<String>({ loaded, failed -> callbacks.add(loaded to failed) }, {})
        loader.resume(); advance(); callbacks[0].second()
        advance(2000); loader.pause(); advance(5000)
        assertEquals(1, callbacks.size)
        loader.resume(); advance(2999)
        assertEquals(1, callbacks.size)
        advance(1); assertEquals(2, callbacks.size)
        loader.close()
    }

    @Test fun aSuccessfulInflightAdSurvivesPauseWithoutAnotherRequest() {
        val callbacks = mutableListOf<(String) -> Unit>()
        val changed = mutableListOf<String?>()
        val destroyed = mutableListOf<String>()
        val loader = PlacementAdLoader<String>({ loaded, _ -> callbacks.add(loaded) }, destroyed::add, changed::add)
        loader.resume(); advance(); loader.pause()
        callbacks[0]("ready"); advance(50000)
        loader.resume(); advance()
        assertEquals(1, callbacks.size)
        assertEquals(listOf("ready"), changed)
        assertTrue(destroyed.isEmpty())
        loader.close(); assertEquals(listOf("ready"), destroyed)
    }

    @Test fun disposalDestroysLateAdsAndCannotScheduleAnotherRequest() {
        val callbacks = mutableListOf<(String) -> Unit>()
        val destroyed = mutableListOf<String>()
        val changed = mutableListOf<String?>()
        val loader = PlacementAdLoader<String>({ loaded, _ -> callbacks.add(loaded) }, destroyed::add, changed::add)
        loader.resume(); advance(); loader.close()
        callbacks[0]("late"); advance(120000)
        loader.resume(); advance()
        assertEquals(1, callbacks.size)
        assertEquals(listOf("late"), destroyed)
        assertTrue(changed.filterNotNull().isEmpty())
    }

    @Test fun timeoutRejectsTheOldResultAndAllowsTheNextAttempt() {
        val callbacks = mutableListOf<(String) -> Unit>()
        val destroyed = mutableListOf<String>()
        val changed = mutableListOf<String?>()
        val loader = PlacementAdLoader<String>({ loaded, _ -> callbacks.add(loaded) }, destroyed::add, changed::add)
        loader.resume(); advance(20000)
        callbacks[0]("expired")
        assertEquals(listOf("expired"), destroyed)
        advance(10000); assertEquals(2, callbacks.size)
        callbacks[1]("fresh"); advance(90000)
        assertEquals(listOf("fresh"), changed)
        loader.close()
    }

    @Test fun duplicateCallbacksCannotDestroyTheAdAlreadyDisplayed() {
        var attempts = 0
        lateinit var loaded: (Any) -> Unit
        lateinit var failed: () -> Unit
        val destroyed = mutableListOf<Any>()
        val value = Any()
        val loader = PlacementAdLoader<Any>({ success, failure -> attempts++; loaded = success; failed = failure }, destroyed::add)
        repeat(5) { loader.resume() }; advance()
        loaded(value); loaded(value); failed(); advance(90000)
        assertEquals(1, attempts)
        assertTrue(destroyed.isEmpty())
        loader.close(); loader.close()
        assertEquals(listOf(value), destroyed)
    }

    @Test fun synchronousSdkErrorsAreRetriedAndNeverEscapeToTheScreen() {
        var attempts = 0
        val loader = PlacementAdLoader<String>({ _, _ -> attempts++; throw IllegalStateException("simulated SDK failure") }, {})
        loader.resume(); advance(120000)
        assertEquals(3, attempts)
        loader.close()
    }

    @Test fun backgroundCallbacksAreDeliveredToUiStateOnMainThread() {
        lateinit var loaded: (String) -> Unit
        val changed = mutableListOf<String?>()
        val loader = PlacementAdLoader<String>({ success, _ -> loaded = success }, {}, changed::add)
        loader.resume(); advance()
        Thread { loaded("ready") }.apply { start(); join() }
        assertTrue(changed.isEmpty())
        advance()
        assertEquals(listOf("ready"), changed)
        loader.close()
    }
}
