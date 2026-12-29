# 15. Stage 1: what changed and how it was proved

28 December 2026, pull request #121. No app code, app version or release changed. The rules are in [TESTING_AND_ASSURANCE.md](../TESTING_AND_ASSURANCE.md).

## What changed

| Before | Now |
| --- | --- |
| Two workflows decided separately what to run | One plan (`validation-plan.py`) and one [`Release gate`](../../scripts/release-gate.py) |
| A failure made the next push repeat everything | Results are kept one job at a time ([`test-evidence.py`](../../scripts/test-evidence.py)) |
| Mistakes in shared iPhone code were found on a Mac | The Linux compile check finds them first |
| Guard tests and the picture tour ran on several Android versions | Guards run once; the picture tour runs on Android 15. System-specific parts stay on every version |
| A universal iPhone simulator app was published | It is no longer published. The internal build and its tests stay |
| Any infrastructure change could start the whole app suite | Only the checks that use the changed tool |

## Proof on GitHub

| Case | Run | Result |
| --- | --- | --- |
| A mandatory test fails, another is cancelled | [52378661188](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52378661188) | The gate **refused**, naming Android 15 and the iPhone tests. Nothing was published |
| Next push after a failure | [52391767015](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52391767015) | Five results reused, two jobs started: the two that had not passed. Android 15 passed. An iPhone test failed, so the gate **refused again** |
| The iPhone job alone, again | same run, attempts 2 to 4 | Twice GitHub had no Mac free and cancelled the job before it began; the gate **refused** both times. On attempt 4 every iPhone test passed, including the one that stalled, and the gate **passed**. It lists each reused result with its job |

- **Android 15:** one of 1,011 optimised tests failed (`HistoricalStrengthForm031Test`). The same source passed it three times elsewhere in that run. It is listed as an unreliable test to correct in 0.39
  ([failure history](04-FAILURE-HISTORY.md)).
- **iPhone tests:** GitHub had no Mac free for 15 minutes and cancelled the job before it began. On the next push one of the screen tests failed: `NativeShellTests.testRecordingMinimisesAndReturnsToTheSameRunLight`. Each check in it passed, but the simulator four times
  waited a full minute for an "animations complete" signal, and the test passed its five-minute limit. The dark version of the same test passed. The same stall was seen in 0.24 and 0.28.

## Proof with made-up cases

The script tests run in every plan. They cover: a failed, cancelled, skipped, missing or unreadable job; evidence that is too old, from a fork, from another job or with a skipped test step; changed source,
dependencies, job definitions and unclassified files; documents only; each group of tools; an app file mixed into a tool change; and a base that cannot be read. In every doubtful case the check runs
or the gate refuses.

The Linux iPhone check was tried with planted mistakes: `String.format`, `java.io.File`, illegal test names, an `expect` without an `actual`, and a wrong type in a screen test. It found all of them.

## Runner time

Both runs, every attempt, counted once by `ci-report.py`:

| Measure | Value |
| --- | --- |
| Linux / Mac / together | 202 / 201 / 403 minutes |
| First device or Mac job to the last job | 5.1 hours, much of it waiting for a Mac |
| Failed jobs | 2 tests (Android 15, iPhone) and 4 correct refusals by the gate: 141 minutes |
| Never given a machine | 3 |
| Copies of finished jobs left out | 12 (172 minutes) |
| Billed | nothing: public repository |

Device test steps, same source kind: Android 9 took 26 minutes (36 before) and Android 16 took 23 (37 before). One run is not an average.

## Limits

- **Linux cannot check** Swift, the SQLite binding, linking, packaging or behaviour on an iPhone. The Mac jobs stay mandatory for app changes.
- **Not yet used for real:** publishing without the simulator app, and promoting files under the new per-job rule. Their scripts are tested; the first proof is the 0.39 publication. Verify the published files then.
- **The iPhone job is long** (about 80 minutes) and one stalled screen test repeats all of it. Keeping the results of its parts separately is worth considering in the five-release review.
- **The Android 15 pictures and the upgrade rehearsal** share one job with the tests, so one failed test repeats all of it.
- **GitHub can run out of Macs.** The gate refuses, correctly. Repeat only that job.
- **The grouping of tools** was traced by hand. A new or unlisted script starts everything until someone classifies it.
- `main` is not protected until the owner follows [GITHUB_SETTINGS.md](../assurance/GITHUB_SETTINGS.md).
- The 0.38 release still offers its simulator app. Pull request #114 links to it in three files.

## Undo

Revert the merge commit of #121 on `main`. The old workflows and scripts return together, and no app data, release or signing setting is involved. To keep the new system but stop all reuse, set the
repository variable `RDD_FULL_VALIDATION` to `true`.
