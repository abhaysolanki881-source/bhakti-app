# Bhakti Sagar 1.0.1 (versionCode 2)

Application ID: `com.aistudio.bhaktisagar.gjdwkp`.

## Changes

- Keep the existing Kotlin app, UI, resources, and Room database version/name.
- Use the publisher AdMob App ID and all five production ad units in every build variant.
- Gate ad requests on consent and completed SDK initialization.
- Prevent overlapping full-screen ads and immediately consume displayed instances.
- Give each native placement its own ad with disposal cleanup; show available native icon/media assets.
- Size adaptive banners using available layout width and add required UMP privacy choices in Settings.
- Use LocalActivity for ad navigation and privacy form access.
- Release signing reads KEYSTORE_PATH, STORE_PASSWORD, and KEY_PASSWORD; the default key filename is bhakti-sagar-new-upload.jks, alias upload.
- Add the Gradle 9.3.1 wrapper and AdMob regression tests.

## Validation

The matching local app source passed all 17 unit tests and release lint (0 errors, 58 warnings), and produced a signed release AAB. jarsigner, bundletool, package/version/release metadata, and the signer certificate were checked. The final AAB had its manifest/signature ZIP entries ordered first for JAR-stream compatibility, without changing any of its 187 entry contents. The original and final signatures both verified. No in-place app update or user-data deletion was performed.

## Build and signing

Provide the existing new upload keystore locally and set KEYSTORE_PATH, STORE_PASSWORD, and KEY_PASSWORD securely in the build process environment. Do not put passwords into commands saved to shell history, source files, properties files, or Git.

Run `gradlew.bat :app:testDebugUnitTest :app:lintRelease :app:bundleRelease --no-daemon --no-configuration-cache` on Windows, or the equivalent `./gradlew` command on other systems. The output is `app/build/outputs/bundle/release/app-release.aab`.

Private keystores, local credential files, and signed application binaries are not included in this source commit. A debug keystore must be provided locally for debug builds; release builds must use the registered upload key.

## Upload hold

The new upload key becomes active on December 23, 2026 at 1:59 PM in the timezone shown in Play Console. Keep the Google Play Console UPLOAD certificate comparison pending until activation. Do not upload, submit, or publish to Google Play without explicit approval.

## Startup reliability and size update

On process startup, a branded loading screen waits for all five initial ad requests to settle, with an eight-second fallback. Consent is still required before ad requests; failure/no-fill/timeout cannot block startup indefinitely. Subsequent screen navigation is not gated. Native and banner startup caches transfer ownership once and expire after one hour. Cold-start completion does not automatically show a late full-screen ad.

Initialization callbacks are retained while consent/SDK initialization is in flight. Ad-load state changes are posted to the main thread. Warm-start timing uses a monotonic clock and consumes each background interval once, preventing an old quick-return interval from triggering an ad on rotation.

Release PNG crunching is enabled, and redundant blanket keep rules for directly referenced app ad/service classes and SDK APIs are removed. SDK consumer rules and existing ViewModel/Room/data safeguards remain. Audio, image source assets, UI features, and stored data schemas are unchanged.

The signed AAB fingerprint in `release/1.0.1/verification.json` belongs to the previous release candidate (`a527cf7`), not these new startup changes. Build validation for this update is recorded separately. A new signed release is required before distributing this source update.

## Existing screen-placement loading update

All 15 existing banner and 12 existing native call sites keep their placement and conditional visibility. Native placements now use a per-placement lifecycle-aware loader: no overlapping requests, up to three attempts, 10/20-second retry backoff, a 20-second request timeout, and late-result disposal. Pausing stops scheduled retries while an already loaded ad is retained. Screen disposal removes lifecycle observers, pending retries, and owned ad resources. Native requests use application context.

Banner views load once when their screen resumes, reuse a compatible startup prefetch, rebuild for width changes, and keep the AdMob unit’s configured Google-optimized automatic refresh. No second manual banner refresh loop is added. No navigation loading gate or new ad placements were introduced. Existing full-screen ad event wiring remains unchanged.

An ad request or retry cannot guarantee fill or account approval. Native list ads load when their lazy item is composed; inactive/uncomposed pages do not eagerly request all ads. A freshly signed release is still required before distributing these source changes.
