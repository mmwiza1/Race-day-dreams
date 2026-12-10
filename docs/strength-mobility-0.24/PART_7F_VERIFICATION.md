# 0.24 Part 7F verification

Owner authorised release integration on 10 December 2026. Starting head fbc73644 on PR #66. Published baseline is 0.23.0-test1 / 36, sourced from main 524a3357. This record tracks the 0.24.0-test1 / 37 candidate until verification is complete.

## Pre-CI review

- Main is an ancestor of the approved branch. Reviewed the cumulative diff and release changes. Release key configuration and the pinned certificate remain intact.
- All 56 preferred independently approved illustration bytes match their mapped production files. The production bird dog matches main. The running routine resolves its lunge slot through the bodyweight walking-lunge identity. The iOS project includes the Android guidance resource folder. Reference masters and review images live under docs.
- The exercise audit, guide completeness, anatomy and asset provenance checks are the release evidence for the 311 built-in exercises and 14 routines. Packaged source provenance currently covers 302 distinct WebP assets totalling 14,447,774 bytes. Runtime counts and APK contents are verified on the assembled build.
- The known label-sensitive Android flows retain assertions on visible wording and saved values. Bench press and back squat remain total kilograms. The substitution regression checks per-dumbbell load. The mixed split squat regression checks separate per-side reps and an explicit total-weight choice.
- Stored basis and qualitative settings leave numeric PB inputs unchanged. New saved sets carry their selected basis and older unstamped sets remain unstamped. F24-32 predates 0.24 because mixed equipment shares a PB history using the raw numbers. For example, 20 kg each and 40 kg total retain different stored numbers and qualified labels, while the combined PB timeline compares the raw values. An equipment-aware redesign stays in 0.25.
- Fixed carrying another set's setting into an edit of an existing blank setting on Android. Repeating a known load in Gym Now now copies the stored load basis with the numeric value.

## Local automated evidence

- Passed 768 shared-domain, 706 shared-storage, 26 shared-health and 54 shared-UI JVM/unit tests with no reported failures or skipped cases. The retained Java runner executed 51 suites. The guidance audit reported 311 of 311 exercise and 14 of 14 routine visual guides.
- Verified all 302 packaged guide asset hashes and checked the 12 release-note tests and five upgrade-snapshot tests.
- The authentic 0.23 APK is 22,912,796 bytes, SHA-256 `4893dbf752a55af11e385e2cb946229e613c8e5390d580fb535e89751ffbc91f`. APK signature verification matches the repository pin.
- Linux cannot compile or run Apple targets. The ready-PR Apple workflow provides Kotlin/Native, simulator UI and unsigned iPhone coverage. The historical-log XCTest exercises logging, derived records, edit, deletion cancellation and confirmation.

## First release-gate results

- Android run 48671703661 stopped before emulator testing on APIs 28, 35 and 36. The draft coverage guard correctly detected that the 7D `GymSetDetailsJsonTest` was absent from the draft inventory. The inventory now includes the class and all 28 gate self-tests pass locally. Formatting and guidance passed on the first run.
- Apple run 48671703784 exposed three JVM-only `Instant.plusSeconds` calls in common Kotlin tests. These now use the existing portable epoch factory. Test values and assertions are preserved. The fresh exact head must pass Apple CI.
- The API 28 software emulator passed the historical strength form and set-editing tests. Its host QEMU watchdog stopped the earlier emulator during the substitution test, so that attempt provides no result for the substitution. CI remains the source of required platform test outcomes.

## Local signed candidate measurements

The non-debuggable local release-signed APK is 25,770,844 bytes, compared with the published 0.23 APK at 22,912,796 bytes. The local candidate grows by 2,858,048 bytes (12.474%). Packaged illustration bytes grow from 12,000,072 to 14,447,774, measured by matching compiled resource names to APK entries. Compressed DEX grows by 390,436 bytes and native libraries stay at 37,392 bytes. Both APKs contain the same bird dog bytes. The build files add no new dependency for anatomy.

## Device and accessibility acceptance

Visual evidence should identify the environment, theme and text scale. Automated semantics, emulator screenshots and simulator screenshots do not establish device screen-reader behaviour.

Physical checklist:

1. On Android with TalkBack, log a per-dumbbell set, then a drop set. Check the exercise heading, load and rep labels, readout for saved rows, timer status and enlarged text wrapping.
2. On iPhone with VoiceOver and accessibility Dynamic Type, log a past session, reopen it, edit it and confirm deletion. Check label focus order, confirmation focus and historical PB navigation.
3. On both platforms, use light and dark themes. Open a mobility guide at default and enlarged text and confirm the striped stretch regions, legend text and spoken description distinguish the muscle roles.
4. Expand and collapse a muscle-workload row. On a populated PB or body-weight chart, activate Next point and Previous point. Confirm the summary and selected value are announced and ordinary swipe navigation remains usable.

## Outstanding verification

Record focused local results, final CI and screenshot links, signed upgrade evidence, packaged APK size, and release artifact hashes before closing this record. This checkpoint does not carry forward the 0.23 Apple CI exception.
