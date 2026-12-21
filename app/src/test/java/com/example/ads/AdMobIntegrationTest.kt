package com.example.ads

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AdMobIntegrationTest {
    @Test
    fun buildUsesPublisherProductionUnits() {
        assertFalse(AdMobConfig.isTestMode)
        assertEquals("ca-app-pub-4890481636897653~2027648440", AdMobConfig.getAppId())
        val units = listOf(
            AdMobConfig.getAppOpenAdUnitId(), AdMobConfig.getBannerAdUnitId(),
            AdMobConfig.getInterstitialAdUnitId(), AdMobConfig.getNativeAdUnitId(),
            AdMobConfig.getRewardedAdUnitId()
        )
        assertEquals(5, units.toSet().size)
        assertEquals(listOf(
            "ca-app-pub-4890481636897653/7309950620",
            "ca-app-pub-4890481636897653/4150589766",
            "ca-app-pub-4890481636897653/6553391823",
            "ca-app-pub-4890481636897653/6843046766",
            "ca-app-pub-4890481636897653/2329086681"
        ), units)
    }

    @Test
    fun loadingBeforeConsentAndInitializationDoesNotCallSdkOrStrandRewardUi() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertFalse(AdMobManager.adsAllowed)
        var nativeDelivered = false
        var rewardFailure: String? = null
        AdMobManager.loadAppOpenAd(context)
        AdMobManager.loadInterstitialAd(context)
        AdMobManager.loadNativeAd(context) { nativeDelivered = true }
        AdMobManager.loadRewardedAd(context, onFailed = { rewardFailure = it })
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(nativeDelivered)
        assertFalse(AdMobManager.isRewardedAdLoading())
        assertNotNull(rewardFailure)
    }
}
