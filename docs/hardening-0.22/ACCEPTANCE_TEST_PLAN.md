# 0.22 acceptance test plan

This document proposes future tests. The Part 5A results are in the [investigation](PART_5A_INVESTIGATION.md). Use deterministic IDs, test stores and latches rather than timing-only double taps. Use synthetic data for adverse cases. Compare direct SQL effects and published domain/UI evidence.

| Checkpoint and scenario | Required evidence |
| --- | --- |
| **5B · travel, DST and rollover** | Re-run H22-01 with +10 recorded Monday and −8 device Sunday. Assert Calendar, History and weekly running presentation agree under the approved rule. Include explicit UTC, missing Apple offset, legacy native/GPX Z, east/west travel, DST repeated/gap hour, midnight and Monday foreground return. Compare dates/loads and 0.20 simulations; existing date-only strength and race dates stay stable. Test H22-03 after plan start without changing feasibility rating. |
| **5B · manual and treadmill** | Deliver the same unlinked form action twice before the first write returns, another after commit but failed publication, and a deliberately separate identical run. If a fix is needed, observe exactly one activity per submission and two for distinct submissions. Repeat planned/treadmill and invalid input, then import matching Health Connect/Apple Health evidence and verify count, source, plan/PB/shoe effects. |
| **5B · native finish and interruption** | Fake a writing pause between staging and finish, cancel before commit and after commit and before UI publication. Retry Finish, recreate the screen, relaunch after kill and double tap. Exactly one recorded identity, recoverable staged evidence, correct button/navigation status and no live sensors after finish. Run iOS test on simulator or Native host and cover Android notification finish, offline location, mono time, reduced precision and multiple sessions. |
| **5B · strength, climbing, coaching** | Exercise save changes draft only. Repeated Finish saves once; failed write retains draft; failed refresh is distinguishable from failed write. Edit or delete actuals, timed/distance set and substitution, confirm planned links and correct PB history. Repeat bouldering finish/edit/delete and planned workout/regeneration/proposal acceptance. Stable source identity and intact historical versions. |
| **5B · provider and invalid evidence** | Run exact-window 1/10/50 and unchanged stable-token counters, permission loss and recovery, failed transaction, replay, unknown metric deletion and authorized known withdrawal. Retain Fitbit/RDD comparison, source annotations, count-both and canonical choices, preserve manual/native/partial/time-only records and optional body failure independence. For suspected malformed summaries characterize before proposing eligibility. Never use an arbitrary pace as the primary validity rule. |
| **5B · destructive and failure boundaries** | In test data, cancel/confirm local delete, exercise discard, shoe removal, backup replace, reset and unfinished sessions. Hold a staged provider response across restore and reset. Verify default and custom settings, activities, imported source identity, plans, notes, duplicate choices and strength drafts after re-handshake. Inject disk-full, malformed/archive mismatch, no document access, cancellation, readback failure and rollback; surface truthfully with original data preserved. Run current and older supported formats and verify SQLite integrity. |
| **5C · reminder and lifecycle** | Post notices for two workout IDs, tap out of order from cold and warm hosts, rotate/background and repeat. Revalidate a completed/deleted/moved/replaced plan, permission revocation, timezone/DST/boot and update. Expect one valid destination or neutral fallback, never starting a workout automatically. Apple relay/host teardown and listener counts require native evidence before fixes. |
| **5C · update reliability** | Manifest rejected for stale version, invalid metadata/hash, mismatched signer and malformed size. During signed upgrade see original data intact. Retry downloadable update after cancellation, declined install permission, cancelled installer and limited storage; no repeated polling or residual .part files. Announcements and retry remain accessible at 200%. |
| **5D · packaging** | Compare exact ZIP-entry bytes and ABI, signed config, app package and minSdk. Repeat runtime tests on the optimized **release** APK as appropriate, including illustrated exercises, offline Dream Routes, permissions/Health Connect, workout history, audio, backup and full upgrade. Run Android API 28/35/36 and verify the actual changed dependency selection before accepting. Tool/OS restrictions, code coverage and debug APK results alone cannot validate a shrunken artifact. |
| **5E · final integration** | Existing complete JVM/retained/Native/UI and Android platform checks, canonical source SHA, same-key representative in-place upgrade from signed 0.21, published checksums, code/version, pinned signer, manifest and matching iOS artifacts. If provider logic is touched rerun zero scan/aggregate/hydration/write invariants and local saves during delayed fetch. No new stable tag. |

## Part 5B executed evidence

See the [5B implementation record](PART_5B_IMPLEMENTATION.md) for what ran on each platform. The API 35 draft job passed the stable changes-feed work counters, delayed-provider and backup suites. The compact API 28 tests used the corrected form and inspected copy at 200% in the Plan view. The complete release gate stays with 5E. The recorded-date tests treat explicit source offsets as authoritative and unknown offsets as device-local. The Apple SQLite cancellation probe covers only the persistence/return boundary, and existing Apple UI coverage does not deterministically cancel the active recorder immediately after commit.

## Part 5C executed evidence

See the [5C implementation record](PART_5C_IMPLEMENTATION.md). `ReminderRoutingTest` exercises real deliveries and their own content intents for two workouts, cold and running hosts, repeated taps, recreation, background with a moved workout, completed, replaced and deleted workouts, and a notification posted by the previous build. `UpdateNotificationRoutingTest` covers the update notification from cold, running and previous-build states. Permission, quiet-hour and time-zone rejection remain covered by the existing reminder tests. The Apple host teardown scenario could not be produced through a supported lifecycle; no Apple listener-count evidence was gathered and no Apple fix was made.

## Part 5D executed evidence

See the [5D implementation record](PART_5D_IMPLEMENTATION.md#verification). The draft gate's focused instrumented classes (875 tests) ran against the R8-optimised `optimisedTest` build on CI emulators at API 28, 35 and 36. They cover Health Connect zero-work refresh and aggregate counters, Strength and Gym Now, recording, routing, backup and Dream Routes. The exact release APK was compared for badging and components, then launched in place over seeded 0.21 data. In a test-signed in-place upgrade from the 0.21 source, the optimised code read back an identical data fingerprint. SQLite integrity and foreign-key checks passed. The authentic signed 0.21 → candidate upgrade is deferred to 5E.

## Part 5E executed evidence

See the [5E release record](PART_5E_RELEASE.md).

- **Main CI on `ebd22263`:**
  - 919 debug instrumented tests at each of API 28, 35 and 36;
  - the API 35 optimised gate, 876 tests across 166 classes;
  - the test-signed upgrade gate;
  - Apple shared and device jobs.
- **Published artifacts, downloaded and verified:** checksums, the versioned and `latest` copies are byte-identical, the pinned v3 signer, versionCode 35, the APK is not debuggable, and the manifest and build info match.
- **Authentic signed upgrade (API 28 emulator):** published signed 0.21 → published signed 0.22 installed in place. Every row was preserved, integrity was `ok` with 0 foreign-key violations, and the app launched with no crash.

The optimised gate covers code compiled from the same source; it is not a complete test of the distributed binary. Physical-device checks below remain open.

## Physical checks still open

- Galaxy S24 outdoor GPS and locked-screen continuity, including pre-run readiness, permission change, interruption and battery state. Compare evidence and distance against an independent source. Keep time-only and partial recordings honest.
- Galaxy S24 Samsung Health save followed by foreground open/return when the run is visible through Health Connect. Time writer publication separately from provider and app delivery. Record startup, navigation and battery on comparable workloads without exporting owner health data.
- Physical iPhone installation with proper signing, device-only HealthKit/BLE, background recording and stopwatch elapsed time, timer and reminder delivery, and long background periods for H22-06. Confirm TalkBack and VoiceOver and compact enlarged-text flows on physical devices. Keep hardware observations separate from 0.21 emulator timings.
- Galaxy S24 reminder and update notification taps from the shade and lock screen, with the app stopped, backgrounded and open, including after a signed upgrade.
