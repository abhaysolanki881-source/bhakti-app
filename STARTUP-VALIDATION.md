# Startup loading, bug fixes, and compression validation

- App: com.aistudio.bhaktisagar.gjdwkp, version 1.0.1 (2).
- One loading gate per process startup; all five initial ad requests settle or an eight-second deadline opens the app. No repeated navigation gate.
- Required UMP consent still precedes ad requests. Failure/no-fill/missing SDK callbacks cannot block the loading gate indefinitely.
- Initialization waiters are retained; load callback state is dispatched to the main thread.
- Single-owner native/banner caches transfer once and expire after one hour.
- Real background intervals are consumed once and measured monotonically; rotations and quick returns cannot reuse a stale interval.
- Lossless release PNG crunching is enabled; redundant blanket shrinker rules were removed while SDK consumer rules, Room/data/ViewModel safeguards, and UMP rules remain.
- App source assets and data schemas are unchanged.

## Results

29/29 unit tests passed. Debug lint: 0 errors, 58 warnings. Release lint: 0 errors, 58 warnings. Debug APK and optimized release validation bundle built successfully. Bundletool validation and final package/version checks passed.

Baseline compressed DEX: 3,919,998 bytes. Updated compressed DEX: 3,696,567 bytes. DEX difference: 223,431 bytes saved.

Baseline compressed base-module payload: 49,786,333 bytes. Updated payload: 49,514,426 bytes. Payload difference: 271,907 bytes saved.

Previous signed AAB: 55,153,995 bytes. Current unsigned validation AAB: 54,613,309 bytes. These totals include build/signing metadata and are not an installed-size or Play download-size measurement.

## Distribution limits

This build used an external local Gradle init script to disable release signing only for optimization validation. The repository signing configuration still requires the registered upload key and environment-only credentials. The unsigned validation AAB must not be uploaded or distributed. The earlier signed AAB remains unchanged and does not contain this startup update; build a fresh signed AAB before distributing the new code.

No live ad-serving, physical-device runtime, in-place Play update, or 16 KB device test was performed for this update. The automated suite covers startup deadlines, request settlement, duplicate callbacks, activity recreation, cache ownership/expiry, foreground timing, existing application data/audio logic, and production ID selection. Passing these checks does not prove the entire app is bug-free.

No keystores, credential files, private keys, APKs, AABs, or ZIPs are part of the source commit. No Google Play upload/publication was performed.

SDK loading-screen guidance: https://developers.google.com/admob/android/next-gen/app-open/single-load
