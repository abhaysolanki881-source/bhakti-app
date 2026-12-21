# Existing screen ad placements

All 15 banner and 12 native call sites retain their existing screen locations and display conditions. Ads in lazy content request when that content is composed. No additional screen gate or placement was added.

Native placements share a lifecycle-aware loader: at most three attempts per placement instance, 10/20-second retry delays, a 20-second request timeout, main-thread state updates, and cleanup of stale or disposed results. Pausing cancels pending retries; resuming preserves remaining backoff. Native requests use the application context.

Banner placements request once per view, reuse a compatible startup banner, and retain the configured Google-optimized SDK refresh. No competing manual refresh loop was added. See [Google banner guidance](https://developers.google.com/admob/android/next-gen/banner).

The existing startup-only gate remains bounded to eight seconds and allows progress after failure/timeout. It preloads the five formats; it cannot preload every future screen placement. Subsequent screens remain usable while their configured placements load.

Ad availability depends on connectivity, consent, AdMob approval and inventory. Automated tests use fake ad requests; live fill and device behavior were not verified for this revision. A fresh signed release AAB is required before distributing these source changes; the older signed artifact was preserved.

## Placement inventory

| Screen source | Line | Component |
|---|---:|---|
| AudioScreens.kt | 354 | InlineNativeAd |
| AudioScreens.kt | 359 | BannerAdView |
| DarshanAndTempleScreens.kt | 391 | InlineNativeAd |
| DarshanAndTempleScreens.kt | 397 | BannerAdView |
| DarshanAndTempleScreens.kt | 588 | InlineNativeAd |
| DarshanAndTempleScreens.kt | 593 | BannerAdView |
| HomeScreen.kt | 711 | NativeAdCard |
| HomeScreen.kt | 737 | BannerAdView |
| JapMalaScreen.kt | 1028 | BannerAdView |
| LegalScreens.kt | 216 | BannerAdView |
| LegalScreens.kt | 363 | BannerAdView |
| MoreAndUtilityScreens.kt | 214 | NativeAdCard |
| MoreAndUtilityScreens.kt | 271 | BannerAdView |
| MoreAndUtilityScreens.kt | 548 | InlineNativeAd |
| MoreAndUtilityScreens.kt | 683 | BannerAdView |
| MoreAndUtilityScreens.kt | 786 | InlineNativeAd |
| MoreAndUtilityScreens.kt | 855 | BannerAdView |
| MoreAndUtilityScreens.kt | 978 | InlineNativeAd |
| MoreAndUtilityScreens.kt | 1054 | BannerAdView |
| MoreAndUtilityScreens.kt | 1706 | BannerAdView |
| PanchangScreen.kt | 306 | BannerAdView |
| PanchangScreen.kt | 853 | NativeAdCard |
| PanchangScreen.kt | 1106 | InlineNativeAd |
| ReadingScreens.kt | 276 | InlineNativeAd |
| ReadingScreens.kt | 419 | InlineNativeAd |
| ReadingScreens.kt | 426 | BannerAdView |
| ReadingScreens.kt | 803 | BannerAdView |

## Validation

38 unit tests passed with zero failures/errors. Debug APK assembly and release Kotlin compilation passed. Debug and release lint each reported 58 / 58 warnings respectively, with zero errors. Gradle completed successfully; KSP emitted its existing background AWT tooling exception. No signed release bundle was generated for this revision.
