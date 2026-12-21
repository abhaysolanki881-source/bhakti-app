package com.example.ads

import org.junit.Assert.*
import org.junit.Test

class SingleUseAdCacheTest {
    @Test fun transfersOwnershipOnceWithoutDestroyingTheDisplayedAd() {
        val destroyed = mutableListOf<String>()
        val cache = SingleUseAdCache<String>(100, { 0L }, destroyed::add)
        cache.put("ad")
        assertEquals("ad", cache.take())
        assertNull(cache.take())
        cache.clear()
        assertTrue(destroyed.isEmpty())
    }
    @Test fun expiredAdsAreDestroyedAndNotDisplayed() {
        var now = 0L
        val destroyed = mutableListOf<String>()
        val cache = SingleUseAdCache<String>(100, { now }, destroyed::add)
        cache.put("old")
        now = 100
        assertNull(cache.take())
        assertEquals(listOf("old"), destroyed)
    }
    @Test fun replacingAndClearingUnusedAdsDoesNotLeakOrDoubleDestroy() {
        val destroyed = mutableListOf<String>()
        val cache = SingleUseAdCache<String>(100, { 0L }, destroyed::add)
        cache.put("first")
        cache.put("second")
        cache.clear()
        cache.clear()
        assertEquals(listOf("first", "second"), destroyed)
    }
}
