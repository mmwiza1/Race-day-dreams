# 13. Proposed plan

**Nothing here has been done.** Each stage is one pull request, can be used alone and can be undone alone. No app version changes.

## Stage 1. Keep results, remove repeats (option A)

| Change | Where |
| --- | --- |
| Use evidence on pull requests, **one job at a time**: that job passed, with every needed step, and nothing it depends on changed. The rest of the run may have failed | `test-evidence.py`, both workflows |
| Android-only files cannot affect iPhone jobs. iPhone on-screen tests and shared tests cannot affect the iPhone release files | The safe lists |
| Fast job first: scripts, formatting, schema, host tests, guidance, all Android test compiles, iPhone `sharedDomain` test compile on Linux. **Everything expensive needs it**, Macs too | Both workflows |
| Guard tests once. Full suite carries on after a guard fails. The job still fails | `run-android-gate.sh` |
| Remove the old bootstrap job, the second run of the domain suites and pictures in the log | `android.yml` |
| Recording test: print its timing and app log in the job log. Count each job once in usage reports | Test and a script |

## Stage 2. Order and one gate

| Change | Where |
| --- | --- |
| Android 15 first. Then Android 9, 16, optimised and both Macs, side by side | Workflow `needs` |
| The same Android 15 job can be asked for on a draft, once, and its result is reused | Label or manual start |
| Split the optimised suite from the Android 15 job, so that one can be repeated without the other | `android.yml` |
| Decide what a pull request needs, from the safe list. A changed app version means everything | New script with tests |
| `release-gate`, as in [section 5](05-GITHUB-REQUIREMENTS.md#one-gate) | New final job |
| Pictures offered as a file instead of a robot commit | `canonical-screenshots` |
| With your approval: `CoachingScreenshotTest` on Android 15 only, unless looks or versions changed | Gate script |

**Shadow period.** For one release the new decision and gate only report. Everything still runs. They take effect if they never leave out a job that failed.

## Stage 3. Assurance

`assurance.yml` from the walks workflow; the campaign record; a check that every route is in the inventory; the text for `AGENTS.md`; the report section.

## Stage 4. Settings, by the owner

Protect `main`: no force-push, no deletion, `release-gate` required, no reviewer required. Read-only default permission. Signing key in a `release` environment limited to `main`.
Actions named by commit. This comes last, because the gate must first be proved and the picture commit solved.

## Proof that good cases pass

| Case | Expected |
| --- | --- |
| Clean release candidate | Every suite runs once. Gate passes. `main` promotes everything |
| A second push that changes one iPhone test | Android and iPhone files proved. Only iPhone tests run |
| A document | Fast job and gate only. Mergeable |
| Android-only screen | No Mac. The gate names the reason |
| A Mac job cancelled because no Mac was free | Only that job is asked for again |

## Proof that bad cases are refused

Every row becomes a script test with made-up GitHub answers. Rows marked * are also tried on a throw-away pull request that is never merged.

| Bad case | What stops it |
| --- | --- |
| Needed evidence is missing* | The gate has a list of expected jobs. Absent is not "passed" |
| A needed test failed, or was cancelled* | Only `success` counts |
| A job was skipped because an earlier one failed* | `skipped` counts only with "not affected", which the gate works out itself |
| A shared file changed but the iPhone jobs did not run | The gate's own answer differs from what ran, so it fails |
| A new, unknown folder changed | Not on the safe list: everything is needed |
| Evidence from before a relevant change, over 14 days old, or from a failed job | `test-evidence.py` refuses |
| Reused files from another build, or changed files | Commit, version, build settings, and checksums differ: `release-artifacts.py` refuses |
| Schema or backup changed without its migration check | Schema number or backup format changed: Android 9, 15 and 16, optimised and upgrade rehearsal are needed. No label can remove them |
| Unsigned, wrongly signed or debuggable app | Publishing compares the certificate with the known one, on `main` |
| Wrong version, package or file | Existing publishing checks; the file is downloaded again and compared |
| Update loses rows | The signed upgrade counts them before and after |
| A pull request asks for the key | It is never given: only `main` jobs have it |
| The gate itself fails to run | Required check stays missing: no merge |

## Going back

- Each stage is one commit on `main`, undone with one revert. The older rules run everything, so going back is always the safe direction.
- One switch, `RDD_FULL_VALIDATION`, makes the decision script answer "everything" at once.
- Go back at once if a published version has a fault that a left-out check would have caught, or if the gate passes something it should refuse.

## Measure

After two releases, compare with [replay.csv](data/replay.csv): full tries, minutes, time to green, jobs reused, faults found after each stage. If option C has not saved at least 20%, or
one fault slipped through, reconsider.
