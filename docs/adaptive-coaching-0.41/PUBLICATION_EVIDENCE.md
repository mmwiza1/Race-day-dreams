# 0.41.0-test1 / 59: publication evidence

Published 30 December 2026, 20:44 UTC, as **Latest Development Build**. No stable tag was made.

- Release: PR #131, `e6ee4866612f45a5b836848953b1336ab58bfa40`
- Android files built and tested from `de4ab3eef`; iPhone files from `fac11e74a`. Only tests, scripts, pictures and documents changed after them
- Publishing run: [52835434499](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52835434499), attempt 1, about six minutes. It built no app and repeated no Android or iPhone suite

## Where each result comes from

| Check | Run | Result |
| --- | --- | --- |
| Shared and storage tests on the computer | [52815955331](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52815955331) | 2,451 passed, and the older suites |
| Android 9, 15 and 16 | Same run | Passed. 1,007 in each main suite (1 left out by its own condition), 31 in the first group; on Android 15 also the optimised release code |
| iPhone shared code and on-screen tests | Same run | Passed. 1,922 shared, 241 screen tests, and the app tests |
| iPhone release files | **Reused:** [52792735656](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52792735656) | That job passed. The run as a whole failed, on outdated tests |
| Rehearsal | [52835215866](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52835215866) | Both platforms accepted |
| Signed update from the published 0.40.0, 58 to 59 | Publishing run | Passed. All 277 rows, every preference and 6 diagnostic events kept; database 26 to 27 |
| Backup | Storage tests in 52815955331 | Formats 1 to 20 read; restored journeys passed |
| iPhone walks | 52769785122, 52805290872, 52818754267, 52827311827 | Pictures read. **Not seen: the Dream Route card** ([OUT-02](../assurance/OUTSTANDING.md)) |
| Release pictures | 52815955331 | The check asked for new ones. 28 of 531 differ visibly; 12 of these were opened and are right |

**Nothing was tried on a real phone.**

## Published files

Downloaded again from the public links; each matched its checksum. All carry 0.41.0 / 59. No simulator app was published.

| File | Bytes | Change from 0.40 | SHA-256 |
| --- | --- | --- | --- |
| Android APK, release key `e7af758a…fd929d` | 37,951,958 | +212,992 (+0.56%) | `fdf9e610156570b8fd68f2b9f0e136b7f17dda40831e111d21e1f93defe65f10` |
| iPhone, unsigned | 65,589,003 | +677,018 (+1.04%) | `6830c2f70f474e6690111cf5a46e0f01de7b48b43b6d5a507cd43eade0cee739` |
| iPhone with widgets, unsigned, experimental | 66,313,393 | +681,754 (+1.04%) | `c1ec27e595db4223cf31a619b786d4e8e0c012142b566fc1c94543fd69411ce0` |

## What went wrong on the way

| Where | Cause | Outcome |
| --- | --- | --- |
| Two release runs stopped early | iPhone version not raised, one unused function; older coaching suites not run locally first | Corrected. The local script now runs the older suites too |
| Third run: about 15 Android tests a version, 2 iPhone tests | Written for 0.40 wording, database 26 and backup 19; one Files picker ignored a tap | Tests brought up to date. Each still demands the result |
| iPhone walks, four times | Two missed the Dream Route switch below the edge; once the simulator did not open the app; twice no Mac was free | The card stays open. These sessions were for pictures only, which the policy advises against |
| C1-05, a first 5K plan | Planned for 0.41 and forgotten in checkpoint H; the final comparison with the list came after publication | Open as [OUT-07](../assurance/OUTSTANDING.md) |
| Release notes | "Hard runs and hard leg days are kept apart" was wrong for strength first | Corrected on 30 December, after publication |

**For the next release:** before the first full run, run `scripts/test-domain.sh` and search the Android and iPhone tests for every wording, database and backup number that changed. Compare every finding planned for the release with the code *before* the merge.

## CI efficiency

```text
CI efficiency, 0.41.0-test1
- Machine time, release checks: 274 Linux + 224 Mac = 498 min. Walks: 158 + 215 min. Publishing: 6 min. Small checks and the rehearsal are not in these figures
- Money: nothing (public repository)
- Runs of the release checks: 4, of which 1 passed. Failed jobs: 213 min
- Results reused: iPhone release files in the last run; everything in main
- Checks left out: none
- Compared with 0.40 (632 + 193 min of checks): 57% less Linux, 16% more Mac, 40% less together. Walks: 25% more, nearly all on Macs
```

## Product assurance

```text
Product assurance
- Last comprehensive assurance: campaign 001 on 0.39.0, December 2026
- Published versions since: 2 of 5
- Important changes since: how strength, running and conditioning plans develop; places, bands, lengths; timers; exercise search; database 27
- Gaps: no phone results; the longest simulated year does not feed back HYROX or bouldering results
- Risk signs: none new. OUT-01 passed, its cause is still not proven
- Recommended now? A full campaign: no. A small one for coaching and storage: yes, after 0.42, as already planned
- Why: 0.41 is large, but its coaching was compared with 0.40 over a simulated year and its storage was tested end to end. What is missing is real use, and a campaign on simulators cannot give that
```
