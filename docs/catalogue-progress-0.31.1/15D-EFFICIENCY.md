# 15D: faster CI, upgrade data and widget text

## Test evidence reuse

`main` can now reuse a passed **Android** suite as well as the iPhone one. Rules: `docs/DEVELOPMENT_WORKFLOW.md`, "Reusing test
evidence". Code: `scripts/test-evidence.py`, with tests for changed source, tests, dependencies, build files, resources,
fixtures and workflow, for skipped, failed, missing, old and forked runs, and for unknown files. When in doubt it runs the suite.

Other savings, none of which removes a check:

| Change | Before |
| --- | --- |
| Device-independent tests run in one Android job | Ran three times with the same answer |
| Lint and the release build run in one Android job | Ran three times |
| The publish job relies on the guide check it already requires | Ran it again |

**Tried and undone:** iPhone packaging on Apple silicon. It needed the same scarce Macs as the iPhone tests, and GitHub
cancelled it before it started, twice. It is back on Intel, where it takes about 42 minutes alongside the other jobs.

**A gap closed:** ready pull requests did not run the shared Kotlin tests on the JVM, including the coaching simulations. Only
the draft check did, and checkpoint pushes skip that. They are now part of the required Android suite.

**Baseline:** release run 51389030750 (0.31) took 63 minutes. In 0.31.1 the Android jobs on `main` fell from 162 to 16 minutes, but the whole release still takes about an hour because of iPhone packaging (`PUBLICATION_EVIDENCE.md`).

## Upgrade test data (TD-11)

| | 0.31 | 0.31.1 |
| --- | --- | --- |
| Tables with real data | 53 of 74 | **69 of 74**, plus one in a second seed |

Added through the app's own repositories and read back: assessment, run feedback, waiting plan change, race checklist, workout
matched to a plan, progression choice, unfinished and unreviewed programmes, milestone, heart rate reading, and an old run
whose route was removed.

Not in the main seed:

| Table | Why |
| --- | --- |
| `strength_programme_current` | Only one kind of programme can be current. A second seed in `verify-android-upgrade.sh` covers it |
| `gym_rest_timers` | Lasts minutes; an update ends it |
| `preserved_best_efforts` | Written only when an older backup is restored |
| `plan_adjustments`, `training_plans` | No current code writes them |

The second seed runs on test builds. The signed check against the published app uses the main seed.

## Widget text

At large text settings, words now grow up to the size asked for (28 dp at most). Secondary lines go first. Numbers were already large and
keep their limits. If the words do not fit, the earlier layout is used.

- **Checked:** every Android page, style, theme and size at 200%, off-device; nothing cut off. 716 of 1,746 pictures changed. At
  normal text nothing changed visibly.
- **Fixed:** a second session could disappear from a small widget's text. The heading now counts it.
- **Not full 200% everywhere:** a widget cannot scroll. Long names, three sessions side by side and the week plan still grow less.
  The spoken description is always complete.
- iPhone uses the same rules. The code is compiled by Xcode in 15F; no iPhone has shown it.
