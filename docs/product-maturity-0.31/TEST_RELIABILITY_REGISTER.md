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

No assertion was weakened, no test disabled and no timeout raised.

## Lessons for running tests here

The emulator has no hardware support. Run small groups in the background, read results as they arrive
(`am instrument -r`), and do not switch adb to root during a run: it ends the run.
