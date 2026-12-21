package com.example.ads

import org.junit.Assert.*
import org.junit.Test

class ForegroundTrackerTest {
    @Test fun quickReturnIsConsumedAndCannotBecomeARotationAdLater() {
        var now = 0L
        val tracker = ForegroundTracker { now }
        tracker.onBackgrounded()
        now = 100
        assertEquals(100L, tracker.consumeBackgroundDurationMs())
        now = 5000
        assertNull(tracker.consumeBackgroundDurationMs())
    }
    @Test fun onlyANewBackgroundEventCreatesAnotherWarmStart() {
        var now = 0L
        val tracker = ForegroundTracker { now }
        assertNull(tracker.consumeBackgroundDurationMs())
        tracker.onBackgrounded()
        now = 4000
        assertEquals(4000L, tracker.consumeBackgroundDurationMs())
        assertNull(tracker.consumeBackgroundDurationMs())
        tracker.onBackgrounded()
        now = 9000
        assertEquals(5000L, tracker.consumeBackgroundDurationMs())
    }
    @Test fun clearingAnAdOverlayDoesNotLeaveAFalseBackgroundInterval() {
        val tracker = ForegroundTracker { 5000L }
        tracker.onBackgrounded()
        tracker.clear()
        assertNull(tracker.consumeBackgroundDurationMs())
    }
}
