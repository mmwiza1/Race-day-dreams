# 0.30 implementation and validation report

PR [#86](https://github.com/mmwiza1/Race-day-dreams/pull/86), branch
`feature/0.30-hybrid-coaching-bouldering`, from 0.29.0-test1 / 44. Published as 0.30.0-test1 / 45:
[PUBLICATION_EVIDENCE.md](PUBLICATION_EVIDENCE.md). Per finding: [REMEDIATION_REGISTER.md](REMEDIATION_REGISTER.md). Policy and sources:
[POLICY_DECISIONS.md](POLICY_DECISIONS.md). Data: [ARCHITECTURE_NOTES.md](ARCHITECTURE_NOTES.md).
Simulations: [simulation/README.md](simulation/README.md). Figures: [MEASUREMENTS.md](MEASUREMENTS.md).
Renders: [screenshots/README.md](screenshots/README.md). Device and release checks:
[ACCEPTANCE_CHECKLISTS.md](ACCEPTANCE_CHECKLISTS.md).

## Outcome

| Status | Findings |
| --- | --- |
| Resolved in software | PA26-007, 008, 010, 011, 012, 030; UX26-004, 025, 031 |
| Preserved | PA26-025 |
| Deferred or blocked | None |

## Final review results

Five defects or gaps were found and fixed before release: see "Final review" in the
[register](REMEDIATION_REGISTER.md).

**Three close halves, three athletes** ([simulation/season-review.md](simulation/season-review.md)). Each
athlete has 12 recorded weeks, available days as listed, and aims to finish.

| Athlete | Longest run planned | Biggest training week | Week of 9 May (training + race) | Week of 16 May | Week of 30 May |
| --- | --- | --- | --- | --- | --- |
| 22 km a week, 3 runs | 16.0 km | 34.0 km | 12.8 + 21.1, all easy | 5.7 + 21.1 | 10.8 + 21.1 |
| 32 km a week, 4 runs | 16.0 km | 41.5 km | 18.6 + 21.1, one race-pace session on Tuesday | 5.2 + 21.1 | 10.2 + 21.1 |
| 43 km a week, 4 runs | 21.0 km | 55.8 km | 25.2 + 21.1, one race-pace session on Tuesday | 7.0 + 21.1 | 13.8 + 21.1 |

- *Race-pace session, week of 3 May:* Tuesday, five days before the B race and twelve before the A race. It
  stays only when that week, race included, is no bigger than a recent training week.
- *Taper:* the two days after it are shorter and easy. *Recovery:* no hard or long run from 10 to 29 May.
- *Strength:* fewer sets from four days before a B half, seven before the A race, and for seven days after
  each. No session is removed.
- These races are closer than usual practice. The app says so for both pairs and gives alternatives.

**Long runs (PA26-011).** On the audit's own runners, an experienced three-day 5K or 10K runner had
58% of the week in the long run at the median and 70% at most, over 50% in 29 of 29 weeks. Now it is 50% at
most, in 0 of 29. Weekly distance is the same (37.1 km mean); the other runs grew from 7.5 to 9.3 km.
Half and marathon runners on three days keep up to 60%, because long races need the long run.

**Notes.** "Keep" quiets only a repeated weekly clash. Over 72 athletes, every note about a race, recovery
after one or a week without an easier day still reached Home before its day (`HybridSeason030Test`).

## Release CI history

| Commit | Result | Cause and fix |
| --- | --- | --- |
| `98735325d` | Apple shared tests did not compile; Android cancelled by the next push | A new test used `minusWeeks`, which the iOS date type does not have. The test now uses days. |
| `309c004bf` | Same 4 of 1,004 Android tests failed on API 28, 35 and 36; Apple device build and Apple shared tests passed | One test expected backup format 14 (now 15). Three expected a single "Today" on Home, where a same-day coordination note can carry the same label; they now check the page title. |

On both commits GitHub first cancelled the Apple shared job after 15 minutes because no macOS runner was
free. No test ran in those attempts; the job was run again on the same commit. No test was removed, skipped
or given a longer timeout. The final run is recorded in `PUBLICATION_EVIDENCE.md`.

## Three half marathons: 9 May (B), 16 May (A), 30 May (B)

**Before:** the profile held one race, and the programme ended there. **Now**, one programme (km):

| Week from | Runs |
| --- | --- |
| 26 April | Race pace 8.5; easy 8.5; easy 8.5; long 16.0 |
| 3 May | Race pace 7.8; easy 6.2; easy 4.6; **race, 9 May** |
| 10 May | Easy 5.2; **main race, 16 May** |
| 17 May | Easy 5.1; easy 5.1; easy 5.1 |
| 24 May | Easy 5.1; easy 5.1; **race, 30 May** |

The app also explains that 16 May falls in the recovery from 9 May. It never moves or downgrades a race.

## Validation on 22 December 2026

### Executed locally

| Check | Result |
| --- | --- |
| `:sharedDomain`, `:sharedStorage`, `:sharedUi` JVM tests | 988, 736 and 105 passed; none failed |
| Java suites | 48 of 48 |
| Android debug and test APKs | Built |
| Formatting, schema, upgrade-snapshot and Android gate scripts | Passed |
| Shared iOS Kotlin type-check for `ios_arm64`, with the `sharedUi` tests | No errors. SQLite interop stubbed; not linked or run |
| Upgrade from the published 0.29 (re-signed with a test key) | Passed; see MEASUREMENTS.md |

### Executed on the API 28 emulator

| Class | Result |
| --- | --- |
| `HybridCoaching030Test` (app journeys with relaunches), `HybridCoaching030LayoutTest`, `RaceSeason030Test` | 3 of 3, 3 of 3, 1 of 1 |
| `SharedRunningPlanCoordinatorTest`, `SharedTrainingPlanScreenTest` | 5 of 5, 6 of 6 |
| `SharedHomeScreenTest`, `SharedCalendarScreenTest`, `SharedBoulderingScreenTest` | 10 of 10, 3 of 3, 4 of 4 |
| `FeatureNavigationTest`, `BackupRestoreFeedbackTest`, `TrainingWidgetIntegrationTest` | 2 of 2, 4 of 4, 3 of 3 |
| Whole `data` package except one test | 418 of 418 |
| `GymExecutionBackupTest#testBoundedRetainedStrengthHistoryAboveOldEightMiBLimitRoundTrips` | Passed alone in 287 s; an earlier run was stopped after about 3 minutes |

The final review re-ran `HybridCoaching030Test` (3 of 3, with a rebuilt programme added to the check-in
journey). Everything else above ran before the final review and is repeated by release CI.

Classes ran in groups over the day, not in one pass. Later app edits after a class ran were limited to the
colour of the race note.

**Failures met and their causes**

- Test mistakes, corrected: a duplicate race in the seed, a shadowed name, steps that assumed the tab bar
  or the wrong calendar day, and wording for a different conflict.
- App gap, fixed: Home did not name a chosen strength day when a run or climb was also planned.
- Contract list not updated in 13B, corrected: the `check-in` route in `FeatureNavigationTest`.
- Fixtures not updated in 13A, corrected: tests that build an old database by removing newer tables did not
  remove the five new ones, and one test's "future" backup version was 15, now the current one. The
  migration itself was not at fault.
- CI list not updated, corrected: the three new Android classes were missing from the focused list in
  `multiplatform.yml`, which `test-android-gate.py` rejects.
- Test mistake in the final pass, corrected: a step looked for "Your options" after it had opened and
  become "Hide details". That one test was re-run and passed.
- Emulator: `SharedBoulderingScreenTest` hung twice on worn emulator storage, then failed once behind
  Android's own "System UI isn't responding" dialog. It passed 4 of 4 once both were cleared, with no
  change to the test or the climbing code.

**Existing tests changed.** None was removed or loosened. Five retained plans changed with the running
policy; each changed week was read first ([simulation/README.md](simulation/README.md)).

### Not executed locally

Release CI and the publication run later covered the first three; see PUBLICATION_EVIDENCE.md. Physical
devices remain.

- **iOS:** nothing was linked or run. Release CI must build it and run the simulator tests.
- **Release CI:** API 35 and 36, the optimised build and canonical screenshots.
- **Authentic upgrade:** needs the production key.
- **Physical devices:** nothing in 0.30 has been checked on one.

## Observations left alone

- Plan shows "This week" above any week being viewed; the line below it names the real week. Older than 0.30.
- Action rows keep their button and text as separate accessibility nodes. Older than 0.30; on the
  TalkBack checklist.
