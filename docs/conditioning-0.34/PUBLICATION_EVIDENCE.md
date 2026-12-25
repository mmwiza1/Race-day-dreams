# 0.34.0-test1 / 50: publication evidence

Published 25 December 2026, 04:39 UTC, as **Latest Development Build**. No stable tag was made.

- Merge (release commit): PR #103, `999fa5628ab6f9a2391aaa87405b2d3f218a95fc`
- Build commit of every published app file: `75ad43bb17d677e4d2d485398e8324fb981acc20`
- Publishing run: [51724942142](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51724942142), attempt 1
- The two commits differ in 535 files, all in `docs/screenshots`

`main` built no app and ran no Android or iPhone suite. Merge to published: 8 minutes. Runner time on `main`: 9 minutes, none on a Mac.

## Where each result comes from

| Check | Run in | Result |
| --- | --- | --- |
| Android 9, 15 and 16 | **Reused:** [51709496361](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51709496361) | Passed. 1,042 tests in the main suite on each |
| Optimised release code, Android 15 | **Reused:** same run | Passed, 996 tests |
| iPhone shared code, 36 on-screen tests, device build | **Reused:** [51709496318](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51709496318), attempt 2 | Passed |
| Promotion rehearsal before merging | [51724698023](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51724698023) | Both platforms accepted |
| Exercise guides, formatting, release scripts | Publishing run | Passed |
| Signed update from the published 0.33, 49 to 50 | Publishing run | Passed. All 193 rows, every preference and both diagnostic events kept; database 23 to 24 adds one empty table |

The update started with four goals: active, paused, completed and archived. 0.33 cannot store blocks or saved structures, so they are
covered by the storage and backup tests instead. Behaviour and test names: `18G-VALIDATION.md`.

## Failures on the way

- **Before CI, on an emulator:** an active goal stopped new programmes and Gym Now. The fault was already in 0.33; see
  `docs/strength-goals-0.33/PUBLICATION_EVIDENCE.md`. Fixed.
- **First run** (`66102fdb0`): one test failed on all three Android versions. It used 17 as a backup version from the future, and 17 is
  current in 0.34. The test was wrong, not the app. iPhone passed.
- **Second run, device build, attempt 1:** GitHub lost contact with its Mac after 50 minutes. No compile error was reported and no log was
  kept. The same app code had built in the first run. Run again once: passed.

Runner time before merging, both full runs: about 281 minutes on Linux and 305 on Mac. About 53 of the Mac minutes were the lost machine.

## Published files, downloaded and checked again

All ten published checksums match, and so do GitHub's own digests for these 23 files. The versioned and `latest` apps are identical.
The APK is version 50, not debuggable, and signed with the release certificate `e7af758a…fd929d`. Both IPAs are intact and say 0.34.0 / 50;
only the experimental one contains the widget, with a placeholder signature. The update manifest names this APK, size,
checksum and build commit. The four pictures on the release page load.

| File | Bytes | 0.33 | Change | SHA-256 |
| --- | ---: | ---: | ---: | --- |
| APK | 37,501,401 | 37,222,873 | +278,528 (0.7%) | `d0b14d71041f7e484de0f4176bd9307dabec0e1252e23303beb7c45575afc21c` |
| Standard unsigned IPA | 63,315,114 | 62,392,620 | +922,494 (1.5%) | `e144956faf3b3bb087abca6af12fa44bb4ab72f606ea8080e43a87c4af270778` |
| Experimental widget IPA | 64,022,824 | 63,094,018 | +928,806 (1.5%) | `915e311104b288a0443b2d415ed8b44f3b8e9b7a66ef6e0c4be29e6f2ad984d7` |

## Speed, storage and battery

Middle of 50 runs on a development computer. A phone will be slower; that has not been measured.

| Work | Time |
| --- | ---: |
| Conditioning report, 1,000 workouts with blocks | 83 ms |
| Finding repeated blocks and their bests, same history | 71 ms |
| All personal records, same history | 7 ms |
| Suggesting a 60-minute workout | 1.4 ms |
| Encoding a live workout before it is saved | 0.8 ms |

**Storage:** one four-block workout with 11 exercises and 26 recorded sets takes about 10 KB as text, against 4.5 KB without its blocks.
Ordinary workouts are stored as before.
**Battery:** no measurement was made. The clock adds no background service, alarm or polling; the screen refreshes once a second only while
the workout is visible (`TIMERS.md`).

## Not proved here

Nothing was tested on a physical phone: block sounds and vibration, long locks, battery, TalkBack, VoiceOver, Health Connect with Samsung
Health, Apple Health and Android 17. USER-BUG-001 stays open. iPhone builds are unsigned. Simulations show how the rules behave, not
what training achieves.
