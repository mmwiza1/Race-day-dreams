# 0.31 test reliability register

| Problem | Cause | Status |
| --- | --- | --- |
| Android 15 test crash seen in 0.30 | 23 test files closed and deleted the database, then a late background read reopened it in between | **Fixed.** `TestDatabase.reset` holds the lock readers need, and fails if any file is left. `TestDatabaseTest` forces the race |
| Apple recording test stalls: 0.23, 0.28, and 23 and 24 December 2026 | Not known. After "Return to recording" the simulator waits 60 s per tap for "App animations complete". **Not only dark:** run 51450432508 stalled in light mode while dark passed. In the runs checked, the older banner version has never stalled, so the iOS 26 tab-bar return control is the first thing to examine | Open. It has always passed later without a change. CI keeps a screenshot and app log; this session could not download them (blocked host) |
| The same Apple recording stall, 27 December 2026 (0.36, run 52141359812) | Light mode again: the 5-minute limit was reached. All other iPhone tests in that run passed, and the whole suite passed on the next run (52151987092). 0.36 does not change recording | **Open**, as above |
| Apple taps lost after a flick | The list was still moving | Fixed in 0.29 (`scrollOn` ends at rest) |
| Apple jobs cancelled | GitHub had no free Mac. Not a test failure | Re-run on the same commit; tell it apart in the 14E summary |
| Gradle download timeout, HTTP 429 | Outside services | **Mitigated.** Downloads only are retried, never tests |
| Emulator start | Slow without hardware support | CI waits for it already. No change |
| 44 Android test files use today's real date | A test running across midnight, or near a clock change, could differ | No failure known. Do not rewrite in bulk; give a test a fixed date when it fails or is next edited |
| Fixed waits (14 in Android tests) | Most check that something does **not** happen, which needs a wait | Keep |
| Shared state between tests | `SnapshotCache` and `Diagnostics` are process-wide; their tests already reset them | No action |
| Test order | JVM suites build their own data; no order dependence found | No action |
| Two very large backup tests (above 8 and 16 MB) | By design. They take minutes on a slow emulator | Keep |

| Upgrade script says "did not start" on a slow emulator | `am start -W` gives up after Android's fixed 10 seconds and prints `Status: timeout`. The script stops there, before its own stronger checks | **Corrected in 14E** as proposed below; `scripts/test-release-tools.py` covers it |
| Android 15, 27 December 2026 (0.36, runs 52141359824 and 52151987054): `GpsRunDetailTest#aCorrectedRunShows…` failed with "performMeasureAndLayout called during measure layout", then with "multithreaded access to SnapshotStateObserver" | **A fault in the test setup.** The page loads its data on background threads. Compose's default test dispatcher carries on in that thread, so the page was laid out from two threads. The app itself always returns to the main thread | **Corrected** for this test with `StandardTestDispatcher`, as the Dream artwork tests already do; checks unchanged. It is now in `GpsRunCorrectionTest`. Use the same setting if another test shows either message, but not in a test that scrolls: scrolls then run one step late and `performScrollTo` never ends The older single failure of `representativeRunIsCaptured` on Android 15 is on the same page and may have the same cause. Whether this also explains the crash left open in 0.34.1 is not proven |
| Android 15, optimised build, 27 December 2026 (0.36, run 52165481132): `Reliability0351ScreenTest#theGoalSteps…` did not leave step 1 | **Likely cause:** the test typed a date and tapped at once, while the keyboard was opening and moving the page. The same test passed on Android 9, 15 and 16 in the same run, and the page has not changed since 0.35.1 | **Corrected:** the test closes the keyboard after typing, as the other form tests do; checks unchanged |
| Two Android screen tests on the slow emulator (14B) | One lost a tap once, then passed; one long tour times out at a different step each run, on 14A code too | Both passed on CI emulators for 9, 15 and 16. Details in CHECKPOINT_14B_REPORT.md |
| **0.39 update** of the Apple recording stall, the Android 15 run page and the unfinished strength set | Now in [25D](../technical-maturity-0.39/25D-RELIABILITY.md): what is confirmed, suspected and unknown | iPhone: 0 stuck in 320 returns, against 3 in 262. Partly resolved |

## Proposal for 14E: the upgrade start check

`verify-signed-upgrade.sh` already checks, after starting the app, that its window has focus within 60 seconds,
that the process is alive and that there is no crash. A slow start never reaches those checks.

1. Treat `Status: timeout` as "slow, not yet proven": record the time and go on to those checks, all mandatory.
2. Any other status still fails at once. So do no window, a dead process or a crash.
3. Test with a fake `adb`: started; slow then shown; slow and never shown; crashed. Only the first two pass.

The check is not removed and no failure is hidden. Nothing was changed in 14B.

No assertion was weakened, no test disabled and no timeout raised.

## 14E: what the first full run found

Run on `6ae24a523`; the repeat on `da3ad9752` had each of these fixed.

| Failure | Kind | Fix |
| --- | --- | --- |
| Android 16: process crash after 41 tests | **App defect** (PM31-14), older than 0.31 | Background saves handle a closed database |
| Android 9: widget pages with centred text not drawn | **App defect** (PM31-16), new in 0.31 | Centring moved into the layout file |
| Android 9 and 15: the navigation test's list of screens | Test out of date | The three widget settings screens were added |
| iPhone: shared tests did not compile | Test used a JVM-only date call | Uses the shared date factory; tests are now compiled for iPhone locally |
| One Apple job cancelled before it started | Outside cause: no free Mac | Requested again |

The iPhone UI tests on `da3ad9752`: 33 of 36 passed. All 36 passed on `c2dc39ead`.

| Failure | Kind | Fix |
| --- | --- | --- |
| Past workout: could not reach **Weight (kg)** | **App defect** (PM31-17) | The field has a spoken name on iPhone |
| Training words: no **Settings** button | New test, wrong start: the first-run choice has no Settings action | The test opens a tab first, like the others |
| Progress went back to its top after a tab switch | **Cause not proven.** Navigation code has not changed since 0.30, and the test passed in every earlier run checked (4). A lost Calendar tap would look the same, because tapping Progress again scrolls to the top by design | The test now proves Calendar opened first, so a repeat shows which it is. It passed on `c2dc39ead` |

## Lessons for running tests here

The emulator has no hardware support. Run small groups in the background, read results as they arrive
(`am instrument -r`), and do not switch adb to root during a run: it ends the run.
