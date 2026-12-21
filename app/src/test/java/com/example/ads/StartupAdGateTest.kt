package com.example.ads

import org.junit.Assert.*
import org.junit.Test

class StartupAdGateTest {
    @Test fun waitsForAllFiveRequestsToSettle() {
        val gate = StartupAdGate()
        assertTrue(gate.start())
        StartupAdFormat.entries.dropLast(1).forEach { assertFalse(gate.settle(it)) }
        assertFalse(gate.complete)
        assertTrue(gate.settle(StartupAdFormat.entries.last()))
        assertTrue(gate.complete)
    }
    @Test fun failedOrUnavailableAdsCanCompleteTheSameGate() {
        val gate = StartupAdGate()
        gate.start()
        StartupAdFormat.entries.forEach { gate.settle(it) }
        assertTrue(gate.complete)
    }
    @Test fun duplicateCallbacksCannotFinishEarly() {
        val gate = StartupAdGate()
        gate.start()
        repeat(8) { assertFalse(gate.settle(StartupAdFormat.BANNER)) }
        assertFalse(gate.complete)
    }
    @Test fun deadlineOrConsentFailureOpensGateAndIgnoresLateCallbacks() {
        val gate = StartupAdGate()
        gate.start()
        assertTrue(gate.finish())
        StartupAdFormat.entries.forEach { assertFalse(gate.settle(it)) }
        assertFalse(gate.finish())
        assertTrue(gate.complete)
    }
    @Test fun activityRecreationDoesNotRestartTheWait() {
        val gate = StartupAdGate()
        assertTrue(gate.start())
        assertFalse(gate.start())
        gate.finish()
        assertFalse(gate.start())
        assertTrue(gate.complete)
    }
}
