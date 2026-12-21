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
class StartupDeadlineTest {
    @Test fun missingSdkCallbacksCannotBlockTheAppPastEightSeconds() {
        assertTrue(AdMobManager.startStartupDeadline())
        shadowOf(Looper.getMainLooper()).idleFor(7999, TimeUnit.MILLISECONDS)
        assertFalse(AdMobManager.startupComplete)
        shadowOf(Looper.getMainLooper()).idleFor(1, TimeUnit.MILLISECONDS)
        assertTrue(AdMobManager.startupComplete)
        assertFalse(AdMobManager.startStartupDeadline())
    }
}
