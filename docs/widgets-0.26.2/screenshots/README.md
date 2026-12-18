# Widget review and local verification

## Verification

- The Android debug APK assembled at `2c5739c669a0de216ed9c3bd9b77d15da11d03c6` with package `org.racedaydreams`, min API 28 and the existing `0.26.1-test1 / 40` metadata. It measures 71,175,240 bytes. Nineteen named widget XML resources account for 11,529 compressed bytes in this APK. This excludes widget code and changes to the unified resource table. A matched release APK comparison remains a release check.
- All 71 shared UI unit tests passed, including seven widget scenarios for scheduling, prescriptions, completion, signature selection, substitutions, cache validity and missing references. An initial timed-workout fixture used empty notes, which the existing authored-workout model rejects. The corrected fixture passed.
- The project references, iOS plists, entitlement separation and shell embedding script passed static checks. Linux has no Xcode, iOS Simulator or WidgetKit renderer. The native extension and preview fixtures are in `iosApp/TrainingWidget`. Apple compilation, iOS screenshots and device signing remain outstanding.
- The earlier disposable Android 9 / API 28 emulator captures were held in temporary storage and were lost on workspace restart. The exact redesign source is preserved remotely. Recreate native launcher captures for light hybrid, dark strength, rest, empty and 200% font size using synthetic data. Owner and physical validation are pending. [Widget design and acceptance](../IMPLEMENTATION.md)
