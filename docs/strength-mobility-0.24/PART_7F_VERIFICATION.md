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

## Second release-gate results

- [Android run 48673296324](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48673296324) passed formatting and guidance. All three emulator jobs reached instrumentation. Two catalogue screenshot checks failed on each API because they expected the old flat guide text and assumed an exercise alias result was already composed in a lazy list. API 28 also timed out in two programme captures after clicking through the builder at 200% font scale.
- The catalogue tests now assert the structured Common mistakes text, exercise the Alternatives disclosure, and scroll results to the retained lunge and renamed thruster. The programme captures wait until their navigation actions are enabled. Programme history passed in all three display modes on API 28. A local replacement run then timed out while the accepted review action was still visibly preparing its durable preview. Only that preview wait has a 60-second test budget. The replacement test subsequently passed in light, dark and 200% text, including revision and history safeguards. Screenshot and bounds assertions are retained. The three previously failing 200% exercise detail captures passed on a 540 × 1,200 API 28 AOSP software emulator. This local run selected those three cases. The committed test retains its full catalogue and all three display modes.
- [Apple run 48673296316](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48673296316) passed the unsigned iPhone build. GitHub annotated the separate shared-test job as losing hosted-runner communication. The simulator tests require a successful rerun on the candidate. A runner disconnect gives no simulator test result. The downloaded unsigned iPhone archive reported `org.racedaydreams.ios`, bundle version `0.24.0` and build `37`. Both unsigned device checksums matched, and the archive contained 302 production guide WebPs with no development reference or review paths.

## Android gate and Apple retry

- [Android run 48747585140](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48747585140) passed on `bc352d1129a73045d59bfcc2637d44ff33d607f4`. Each of API 28, 35 and 36 passed 921 cases, with one fixture-only skip. Optimised API 35 passed 876 with one fixture-only skip. The separately invoked API 35 fixture preserved data through a same-key upgrade and rejected downgrade and foreign signatures.
- Canonical screenshot commit `c8558d7d1e14b3545a159bba54d5f801a8116349` adds only generated files under `docs/screenshots/`. Its fingerprint recomputes from the current source and `source-commit.txt` points to the tested head. Reviewed the actual compact captures for the stretched-muscle pattern and Gym Now wrapping at 200% text.
- The [release APK](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48747585140/artifacts/16507073559) and [upgrade fixture](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48747585140/artifacts/16508176228) are from the verified Android gate. Re-signing the APK locally kept its archive contents identical, matched the pinned certificate, and verified the non-debuggable setting. The separate production-signed 0.23 → 0.24 upgrade then passed on the local API 28 AOSP emulator.
- [Apple run 48747585200](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48747585200) passed 1,451 Kotlin/Native tests, shared UI and verified simulator startup. The iPhone and universal simulator builds compiled. The device job failed at artifact upload, so only that job was retried for the same app source. The simulator job hit its 110-minute job limit during XCTest. Its partial result showed Xcode launch/termination timeouts and a concrete historical-workout test issue. The text field and result button both exposed “Bench Press”. The test now explicitly taps the exercise result button. Simulator job budget is 150 minutes, with existing suite and per-test limits intact.
- The Apple verification rerun uses the existing multiplatform workflow on the updated test head. The production tree and the Android screenshot fingerprint are unchanged. Reuse the full Android matrix and canonical capture already verified above.

## Local signed candidate measurements

The non-debuggable local release-signed APK is 25,770,844 bytes, compared with the published 0.23 APK at 22,912,796 bytes. The local candidate grows by 2,858,048 bytes (12.474%). Packaged illustration bytes grow from 12,000,072 to 14,447,774, measured by matching compiled resource names to APK entries. Compressed DEX grows by 390,436 bytes and native libraries stay at 37,392 bytes. Both APKs contain the same bird dog bytes. The build files add no new dependency for anatomy.

## Production-signed upgrade

- Upgraded the actual published 0.23.0-test1 / 36 APK over its existing installation to a production-signed copy of the exact API 35 candidate above. Both identify as `org.racedaydreams` and match signing certificate SHA-256 `e7af758a8ff6732ee5fd2e19ab34a85bad1d283ec8b277d83813d7c66afd929d`. The candidate is 0.24.0-test1 / 37 and non-debuggable.
- The existing `verify-signed-upgrade.sh` check passed. App UID and first-install time stayed the same. The fixture's 45 rows across 70 tables and both preference files were identical immediately after installation and preserved after startup. SQLite integrity passed before and after, with zero foreign-key violations. The fixture includes a custom exercise and the established representative activity, strength, programme, annotation and preference data.
- The exact CI-sourced candidate signed for this local test measures 25,770,844 bytes, SHA-256 `a3f906bcf1cef189f3b26c1a0bf75f2e1d3f5d12d80f07280b0a14fba20e72e1`. Publication must verify its own released file. This rehearsal does not establish the final downloadable hash.
- [Multiplatform retry 48797581029](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48797581029) runs the corrected XCTest at `ea153b6a5c505ed5dbdaa35ef88d149cf723fe0d`. Android performance, packaging and screenshot inputs remain identical to the verified Android run. The device artifact-upload retry is attempt 2 of [48747585200](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48747585200/attempts/2).

## Second simulator attempt

[Run 48797581029](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48797581029) passed focused Android, 1,451 Kotlin/Native cases, 113 shared UI cases and simulator startup. XCTest passed 24 of 25 cases. The workout suite passed four of five, the favourite passed, all 18 native-shell tests passed, and the lifecycle case passed. In the historical-workout test, the corrected selector reached the Bench Press set form and entered the load. Repetitions use the standard keyboard, whose `more` key opens the number layout. The test now switches layouts when the first digit is absent and scrolls upwards to verify and capture the newly added set. Production code is unchanged. The simulator suite still requires a green result.

The targeted Apple device retry passed. The unsigned iPhone archive, IPA and universal simulator archive checksums matched. Each contains 302 production guide WebPs and identifies as `org.racedaydreams.ios`, version `0.24.0`, build `37`. No development artwork or review paths were found. The archives identify synthetic merge `981a04d6`, with the verified app tree from `bc352d11` and base `524a3357`.

## iOS historical deletion correction

[Run 48815451801](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48815451801) progressed through saving a historical workout, finding its PB, editing the load, and the Keep and Delete confirmations. It failed the final records-screen assertion. The iOS editor called Back twice with the same route entry. The coordinator intentionally ignores callbacks from an entry already popped, leaving the deleted workout detail above the list.

The editor now waits for the existing transactional delete and snapshot publication. Its completion returns to the originating screen in one stack operation, skipping only the matching deleted detail if it is the immediate parent. Failed persistence leaves the editor open. Native coordinator tests cover the matching detail, repeated callbacks and an unrelated detail. The Android SQLite failure-injection test covers unchanged data on failure and committed state at completion. The XCTest asserts the return to Strength records and the recalculated working-set records. The four focused Android persistence tests passed on a local API 28 emulator.

The corrected production head is `95cf15e80f402055be633c529007634cea4b738e`.

- [Android run 48860033974, attempt 2](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48860033974/attempts/2) is green. Each API reports 923 tests, including one fixture-only skip. Optimised API 35 reports 878, also with one fixture-only skip. API 36 alone was retried after Maven returned HTTP 429 during the pinned formatter download. Formatting, guidance, and all 530 required canonical captures passed. The bot's `8b26cc59` commit exclusively updates `docs/screenshots/` with a matching source fingerprint. Reviewed the updated compact Android workout, workload and striped anatomy captures.
- The authentic 0.23 → 0.24 signed upgrade passed again on the exact [new API 35 APK](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48860033974/artifacts/16567680346) and [fixture](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48860033974/artifacts/16567725282). All 45 rows, both preference files, UID and first-install time survived. The exact locally signed candidate is 25,770,844 bytes, SHA-256 `3d6f56641d4a1e007180a9bc342cc564775f13c6c3df59fb257bc8cb73f6133a`. The pinned certificate, package identity, version and non-debuggable configuration passed. The rolling public release still needs its own artifact checks.
- [Apple run 48860033861](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48860033861) passed 1,451 Kotlin/Native tests, 115 shared UI tests including both new navigation regressions, simulator startup, and the unsigned iPhone and universal simulator jobs. Downloaded and verified the device ZIP, IPA and simulator ZIP, each at bundle version `0.24.0 / 37` with 302 production guide WebPs and no development-art paths.
- The 75-minute XCTest step timed out. Its [result bundle](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48860033861/artifacts/16573420055) shows existing cases affected by Xcode launch, termination and idling failures. Historical logging did not progress to the corrected delete on that run and failed after a slow set-entry sequence. The complete simulator UI gate is pending a selective retry of the same Apple job.

## Simulator runner checkpoint

The selective Apple simulator retry in [run 48860033861, attempt 2](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48860033861/attempts/2) again reached the 75-minute limit. The historical test encountered a 60-second Xcode event-loop delay before typing, then did not find the exercise result. Its earlier attempt reached set entry. Native shell tests also exceeded their individual budgets. The corrected deletion still requires a passing end-to-end result.

The existing simulator job now uses GitHub's Apple Silicon macOS 26 runner with the same pinned Xcode 26.6 build `17F113`. The arm64 shared tests and all existing XCTest groups run through the same workflow and time limits. The historical test waits for keyboard readiness and for the exercise result before closing the keyboard. Runtime code, the unsigned device build job and all Android gate inputs are unchanged. [GitHub macOS 26 Arm64 image](https://github.com/actions/runner-images/blob/main/images/macos/macos-26-arm64-Readme.md)

## Device and accessibility acceptance

On a 540 × 1,200 API 28 AOSP emulator, the catalogue navigation capture passed in light, dark and 200% text. The mobility guide test passed in the same three modes. It checks the composed description of target muscle roles. The actual figure-four captures show readable guidance and visible diagonal stripes at app scale in both themes and at 200% text. The AOSP image has no installed TalkBack service. The semantics checks and rendered screenshots do not establish physical-device screen-reader behaviour.

Physical checklist:

1. On Android with TalkBack, log a per-dumbbell set, then a drop set. Check the exercise heading, load and rep labels, readout for saved rows, timer status and enlarged text wrapping.
2. On iPhone with VoiceOver and accessibility Dynamic Type, log a past session, reopen it, edit it and confirm deletion. Check label focus order, confirmation focus and historical PB navigation.
3. On both platforms, use light and dark themes. Open a mobility guide at default and enlarged text and confirm the striped stretch regions, legend text and spoken description distinguish the muscle roles.
4. Expand and collapse a muscle-workload row. On a populated PB or body-weight chart, activate Next point and Previous point. Confirm the summary and selected value are announced and ordinary swipe navigation remains usable.

## Outstanding verification

Record focused local results, final CI and screenshot links, signed upgrade evidence, packaged APK size, and release artifact hashes before closing this record. This checkpoint does not carry forward the 0.23 Apple CI exception.

### Apple Silicon simulator checkpoint

[Run 48951566328](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48951566328)
passed focused Android, Kotlin/Native, shared UI, simulator startup and all five workout
persistence XCTest cases. The historical test verified saving the 40 kg set, editing it to 42 kg,
keeping it when deletion was cancelled, then deleting it and returning to recalculated Strength
records. The favourite and lifecycle tests also passed.

The shell gate failed. The reminder setup retained two of the three intended running days.
The light interaction tour did not open the native result date picker after a tap. The dedicated
builder test did not find the saved exercise preview. The corresponding dark interaction tour
and standalone result-date test passed. The light recording test hit its existing five-minute
limit during repeated Xcode app-idle waits, while the dark case passed. The full result bundle
retains the individual test evidence. [XCTest results](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48951566328/artifacts/16609424529)

The test-only follow-up checks which running days were selected, verifies the maximum
repetitions survive keyboard dismissal, and brings the tested buttons into view before tapping.
The original assertions, suite coverage and time limits are retained. The exact causes of the
two missed dialog actions remain unconfirmed. Merge remains gated on a passing suite.

### Verified PR head and merge

- Final PR head: `471fc4376dc9ea23e1cbe6b8c7e44c1111e71162`. Android production code,
  packaging and screenshot inputs are identical to the passing ready-PR source `95cf15e8`.
  The final canonical screenshot fingerprint was recomputed and matched.
- Apple Silicon passed 1,451 Kotlin/Native tests, 115 shared UI tests, simulator startup and all
  25 XCTest cases. XCTest covered five persistence cases, the separately executed favourite
  case, 18 native-shell cases and the lifecycle case. The earlier iPhone build and universal
  simulator archive passed on the same application code. The rendered iPhone 17 Pro simulator
  captures of logging a past workout, the 40 kg × 5 strength record, the native deletion alert,
  and the empty strength records after deletion were inspected. The shared screenshots include
  light and dark modes. [Final simulator run](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48958911490/attempts/1) ·
  [XCTest bundle](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48958911490/artifacts/16613127443) ·
  [Shell screenshots](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48958911490/artifacts/16612977695)
- The Android-only retry passed after a single visibility assertion failed in the Gym Now
  open-workout pause/resume case. The full ready matrix had passed that case with the same
  app and Android test source. The retry changed no code. [Selective retry](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48958911490/attempts/2)
- [PR #66](https://github.com/mmwiza1/Race-day-dreams/pull/66) was squash-merged as
  `1f493bc916e2082534b1dcf4470ef1b350785737`. A complete Git tree comparison
  found no differences between the tested PR head and main. The post-merge workflow started
  automatically. [Main publication run](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48967869324)

### Published development build

The [0.24.0-test1 / 37 Latest Development Build](https://github.com/mmwiza1/Race-day-dreams/releases/tag/development)
is published from `1f493bc916e2082534b1dcf4470ef1b350785737`. The rolling tag, published build
information and in-app update manifest all name this commit. [Main CI and publication](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48967869324/attempts/3)

- Android APIs 28, 35 and 36 passed with 923 cases per API in the complete suite, including one
  intentional fixture-only skip per API, plus 25 preliminary persistence cases per API. The
  optimised API 35 suite passed with 878 cases including one fixture-only skip. Lint, formatting,
  guide completeness, upgrade rehearsal and canonical screenshot checks passed. The main
  [API 35 retry](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48967869324/attempts/2)
  retained the same Gym Now assertion. The first optimised job failed at `GymNowScreenTest.kt:178`
  on the saved-set row's visibility after the saved set was observed in state. The unchanged retry
  passed. The exact cause of the intermittent visibility remains unconfirmed.
- Main Apple verification passed 1,451 Kotlin/Native, 115 shared UI, all 25 XCTest cases and
  simulator startup. The unsigned iPhone and universal simulator builds passed. The pre-merge
  captures and the manual physical-device checklist above remain the visual and accessibility record.
- The publisher verified both release signatures, then the first upgrade attempt lost the emulator
  connection at `adb root`, before either install. A publisher-only retry of the same source
  passed. It installed the actual published signed 0.23.0-test1 APK, seeded representative
  data, and used `adb install -r` with the exact signed APK it subsequently published. The
  original UID and first-install time were retained. All 45 existing rows across 70 tables
  and fixture preferences survived the installation and the candidate's successful startup.
  SQLite integrity and foreign-key checks were clean. [Signed upgrade and publication job](https://github.com/mmwiza1/Race-day-dreams/actions/runs/48967869324/job/150648993949)
- Independently downloaded files verified against the published checksums and build information.
  The Android package is `org.racedaydreams`, version 0.24.0-test1 / 37, non-debuggable,
  and signed with the pinned certificate SHA-256
  `e7af758a8ff6732ee5fd2e19ab34a85bad1d283ec8b277d83813d7c66afd929d`.
  Its rolling alias is byte-identical. The manifest matches the APK's package, URL, size, digest,
  signing certificate, version and commit. Downloaded iOS builds use `org.racedaydreams.ios`,
  version 0.24.0 / build 37, and their rolling aliases match their versioned files.
- The signed APK grew from **22,912,796** to **25,770,844** bytes, an increase of **2,858,048
  bytes (12.474%)**. Packaged artwork grew by 2,447,702 compressed bytes and DEX by 390,448
  compressed bytes. The native libraries remained at 37,392 compressed bytes. Both downloaded
  APKs contain the same bird dog artwork bytes. Development-only artwork is absent.

| Download | SHA-256 |
| --- | --- |
| [Android APK](https://github.com/mmwiza1/Race-day-dreams/releases/download/development/Race-Day-Dreams-0.24.0-test1.apk) | `8880bf298530edc509ee78c10036206cf93d8d82855483bc76d8d8302c5d8815` |
| [Universal iOS Simulator](https://github.com/mmwiza1/Race-day-dreams/releases/download/development/Race-Day-Dreams-0.24.0-test1-ios-simulator.zip) | `bb61cad66f22ced807e2ad447b350b63821d21c5fc18160cd469372520250603` |
| [Unsigned iPhone ZIP](https://github.com/mmwiza1/Race-day-dreams/releases/download/development/Race-Day-Dreams-0.24.0-test1-iphoneos-unsigned.zip) | `4117c01772da9a089c4eecd17f2686c767a38fc6f149205454e16d8268659536` |
| [Unsigned iPhone IPA](https://github.com/mmwiza1/Race-day-dreams/releases/download/development/Race-Day-Dreams-0.24.0-test1-unsigned.ipa) | `c0a08b398de842695d621e2cff055b5c3c729a17cc564bbc2415f410ab1f1f23` |

TalkBack, VoiceOver, physical-device Dynamic Type and physical iPhone acceptance are outstanding.
Deferred work remains F24-23, F24-30, F24-32, F24-34, F24-35 and issue #65.
