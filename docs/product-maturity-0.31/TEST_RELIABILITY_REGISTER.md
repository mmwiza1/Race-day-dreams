# 0.31 test reliability register

| Problem | Cause | Status |
| --- | --- | --- |
| Android 15 test crash seen in 0.30 | 23 test files closed and deleted the database, then a late background read reopened it in between | **Fixed.** `TestDatabase.reset` holds the lock readers need, and fails if any file is left. `TestDatabaseTest` forces the race |
| Apple dark recording test stalled twice on `main` (0.28) | Not known. It is the same steps as the light test, which passed. It has passed since without a change | Open. In 14E, record a screenshot, the app log and the visible elements when it stalls, before changing it |
| Apple taps lost after a flick | The list was still moving | Fixed in 0.29 (`scrollOn` ends at rest) |
| Apple jobs cancelled | GitHub had no free Mac. Not a test failure | Re-run on the same commit; tell it apart in the 14E summary |
| Gradle download timeout, HTTP 429 | Outside services | 14E: cache or retry downloads only, never tests |
| Emulator start | Slow without hardware support | CI waits for it already. No change |
| 44 Android test files use today's real date | A test running across midnight, or near a clock change, could differ | No failure known. Do not rewrite in bulk; give a test a fixed date when it fails or is next edited |
| Fixed waits (14 in Android tests) | Most check that something does **not** happen, which needs a wait | Keep |
| Shared state between tests | `SnapshotCache` and `Diagnostics` are process-wide; their tests already reset them | No action |
| Test order | JVM suites build their own data; no order dependence found | No action |
| Two very large backup tests (above 8 and 16 MB) | By design. They take minutes on a slow emulator | Keep |

| Upgrade script says "did not start" on a slow emulator | `am start -W` gives up after Android's fixed 10 seconds and prints `Status: timeout`. The script stops there, before its own stronger checks | Cause confirmed in 14B; proposal below for 14E |
| Two Android screen tests on the slow emulator (14B) | One lost a tap once, then passed; one long tour times out at a different step each run, on 14A code too | Watch in 14E; details in CHECKPOINT_14B_REPORT.md |

## Proposal for 14E: the upgrade start check

`verify-signed-upgrade.sh` already checks, after starting the app, that its window has focus within 60 seconds,
that the process is alive and that there is no crash. A slow start never reaches those checks.

1. Treat `Status: timeout` as "slow, not yet proven": record the time and go on to those checks, all mandatory.
2. Any other status still fails at once. So do no window, a dead process or a crash.
3. Test with a fake `adb`: started; slow then shown; slow and never shown; crashed. Only the first two pass.

The check is not removed and no failure is hidden. Nothing was changed in 14B.

No assertion was weakened, no test disabled and no timeout raised.

## Lessons for running tests here

The emulator has no hardware support. Run small groups in the background, read results as they arrive
(`am instrument -r`), and do not switch adb to root during a run: it ends the run.
