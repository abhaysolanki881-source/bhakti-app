package com.example.ads


/**
 * Centralized AdMob configuration for Bhakti Sagar.
 *
 * Uses the publisher-provided production IDs in every build variant.
 */
object AdMobConfig {

    // Production App and Ad Unit IDs
    const val PROD_APP_ID = "ca-app-pub-4890481636897653~2027648440"
    const val PROD_APP_OPEN_AD_UNIT_ID = "ca-app-pub-4890481636897653/7309950620"
    const val PROD_BANNER_AD_UNIT_ID = "ca-app-pub-4890481636897653/4150589766"
    const val PROD_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-4890481636897653/6553391823"
    const val PROD_NATIVE_AD_UNIT_ID = "ca-app-pub-4890481636897653/6843046766"
    const val PROD_REWARDED_AD_UNIT_ID = "ca-app-pub-4890481636897653/2329086681"

    const val isTestMode: Boolean = false

    fun getAppId(): String = PROD_APP_ID

    fun getAppOpenAdUnitId(): String = PROD_APP_OPEN_AD_UNIT_ID

    fun getBannerAdUnitId(): String = PROD_BANNER_AD_UNIT_ID

    fun getInterstitialAdUnitId(): String = PROD_INTERSTITIAL_AD_UNIT_ID

    fun getNativeAdUnitId(): String = PROD_NATIVE_AD_UNIT_ID

    fun getRewardedAdUnitId(): String = PROD_REWARDED_AD_UNIT_ID
}
