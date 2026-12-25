# 0.33.0-test1 / 49: publication evidence

Published 24 December 2026, 21:07 UTC, as **Latest Development Build**. No stable tag was made.

- Merge (release commit): PR #101, `f0396f2108724edd32743a02617797b90835f59a`
- Build commit of every published app file: `6a08598bed3fd74b0fe8dfd1167f5062ef75b0fd`
- Publishing run: [51666056039](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51666056039), attempt 1
- The two commits differ in 535 files, all in `docs/screenshots`

## First release from reused files

`main` ran no Android or iPhone suite and built no app. It found the pull request's files, checked them and published them.

| | 0.32 | 0.33 |
| --- | ---: | ---: |
| Runner minutes on `main`, all jobs | 66 | 8 |
| of which Mac | 42.5 | 0 |
| Merge to published | about 46 min | 7 min |

## Where each result comes from

| Check | Run in | Result |
| --- | --- | --- |
| Android 9, 15 and 16 | **Reused:** [51634550447](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51634550447) | Passed. 1,031 tests in the main suite on each, and the 25-test suite before it |
| Optimised release code, Android 15 | **Reused:** same run | Passed |
| iPhone shared code, 36 on-screen tests, device build | **Reused:** [51634550448](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51634550448), attempt 4 | Passed |
| Promotion rehearsal before merging | [51665889727](https://github.com/mmwiza1/Race-day-dreams/actions/runs/51665889727) | Both platforms accepted, 42 seconds |
| Exercise guides, formatting, release scripts | Publishing run | Passed |
| Signed update from the published 0.32, 48 to 49 | Publishing run | Passed. All 189 rows, every preference and both diagnostic events kept; database 22 to 23 adds one empty table |

**What the signed update cannot show:** 0.32 has no goals table, so no goal can exist before the update. It proves that none is
invented. Goals in every state, priority and history are covered by the storage and backup tests on all three Android versions.

## Failures on the way

- **Before CI, on an emulator:** a new Android install had no goals table, and Android accepted a version 16 backup without its
  goals section. Both fixed; details in `IMPLEMENTATION_PLAN.md`.
- **First run** (`13f069221`): one test of 1,031 failed on all three Android versions. Unchanged goals counted as changed. Fixed.
- **iPhone, attempt 1:** `testRecordingMinimisesAndReturnsToTheSameRunDark` went over its 5-minute limit. The simulator waited 60 seconds
  after each tap for an animation. 0.33 does not touch recording. Run again once: passed in 142 seconds with no such wait.
- **iPhone, attempts 2 and 3** never started: GitHub had no free Mac for 15 minutes. No step ran.

The cause of the recording stall is still unknown. New observations are in `docs/product-maturity-0.31/TEST_RELIABILITY_REGISTER.md`.

## Published files, downloaded and checked again

All ten published checksums match, and so do GitHub's own digests for these 23 files. The versioned and `latest` apps are identical.
The APK is version 49, signed with the release certificate `e7af758a…fd929d`. Both IPAs are intact and say 0.33.0 / 49; only the
experimental one contains the widget, and it has the same placeholder signature as in 0.32. The update manifest names this APK, size,
checksum and build commit. The four pictures on the release page load.

| File | Bytes | 0.32 | Change | SHA-256 |
| --- | ---: | ---: | ---: | --- |
| APK | 37,222,873 | 37,075,417 | +147,456 (0.4%) | `f035e3b7ae928ce8fb856f39df1a904989ca4c7070cd32a958f0b2009e74afaa` |
| Standard unsigned IPA | 62,392,620 | 61,918,556 | +474,064 (0.8%) | `4f9fbf173367864781772e14c133ed6f87b2efd1d219056d1b23788be6aad8c9` |
| Experimental widget IPA | 63,094,018 | 62,616,466 | +477,552 (0.8%) | `512d7e475d860d00dca8603d5cd62a95944724f6ffbbbcfa1c9cbad054522131` |

The increase is code: 0.33 adds no dependency and no pictures to the app.

**Speed**, on a development computer with 1,000 workouts and 12,000 sets (middle of 50 runs): reading a goal 22 ms, advice for one
planned exercise 22 ms, choosing goals for Gym Now 11 ms. A phone will be slower; that has not been measured.
**Storage:** one small record for each goal, limited to 512 KB. Workouts are referred to, not copied.

## Not proved here

Nothing was tested on a physical phone. Goal screens have not been checked by a person using TalkBack or VoiceOver. Android 17, Health
Connect with Samsung Health and Apple Health remain open, and so does USER-BUG-001. iPhone builds are unsigned.
Simulations show what the coaching advises, not what an athlete will achieve.

## Found after publication (24 December 2026)

- **An active strength goal stopped new programmes and Gym Now suggestions** with "Choose 1–20 recent actual workouts." Goals asked
  storage for 100 workouts and storage allowed 20. No record was changed or lost. With every goal paused, both work. Fixed in 0.34.
- Why it was missed: the unit test used a stand-in for storage that had no limit, and no test on a device generated a workout while a
  goal was active. Both now exist (`anActiveGoalStillGetsASuggestion`, `anActiveGoalStillGetsAProgramme`).
