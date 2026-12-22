# 0.29 implementation and validation report

Draft PR [#84](https://github.com/mmwiza1/Race-day-dreams/pull/84), branch
`feature/0.29-user-experience-accessibility`, from main `5cf44044d` (0.28.0-test1 / 43). No version
change, release CI, merge or publication. Per-finding detail:
[REMEDIATION_REGISTER.md](REMEDIATION_REGISTER.md). Decisions:
[DESIGN_AND_ACCESSIBILITY_DECISIONS.md](DESIGN_AND_ACCESSIBILITY_DECISIONS.md). Before and after:
[MEASUREMENTS.md](MEASUREMENTS.md). Renders: [screenshots/](screenshots/README.md). Device and release
checks: [ACCEPTANCE_CHECKLISTS.md](ACCEPTANCE_CHECKLISTS.md).

## Outcome

| Status | Findings |
| --- | --- |
| Resolved | PA26-009, 016, 020, 029; UX26-003, 005, 006, 007, 009, 010, 016, 017, 018, 019, 022, 023, 026, 027, 028, 034; treadmill entry |
| Partially resolved | None (UX26-022 and UX26-034 were completed at 13A, below) |
| Already resolved | UX26-029 (the audit measured a tile cut off by the screen edge) |
| Deferred or blocked | None |

## Validation on 21 December 2026

### Executed locally

| Suite | Result |
| --- | --- |
| Java suites (`scripts/test-domain.sh`) | 48 of 48 |
| `:sharedDomain`, `:sharedStorage`, `:sharedUi` JVM tests | 1,923 passed |
| Android debug and test APKs | Built |
| Formatting and Android gate script | Pass |

### Executed on the API 28 emulator

| Class | Result |
| --- | --- |
| `UserExperience029Test` (app journeys with relaunches) | 6 of 6 |
| `UserExperience029LayoutTest` | 7 of 7 |
| `SharedBoulderingScreenTest` | 4 of 4 |
| `SharedExerciseDetailTest`, `SharedExerciseBrowseScreenTest` | 4 of 4, 5 of 5 |
| `SharedDashboardScreenTest`, `SharedHomeScreenTest`, `StrengthTodayScreenTest` | 13 of 13, 10 of 10, 2 of 2 |
| `Release05UiTest` | 4 of 4 (one rerun alone after its steps were corrected) |
| `OnboardingReviewTest`, `SharedStartingPathTest`, `FeatureNavigationTest`, `RecordedWorkoutPresentationTest`, `AppUpdatesCardTest`, `RunSummaryPresentationTest` | Passed at 12A |
| `GymNowScreenTest` | 15 of 16; the rowing test crashed the emulator |
| `CoachingInteractionTest` | 5 of 8 passed; 2 crashed the emulator, 1 not run (below) |
| `CoachingScreenshotTest` | 3 of the 4 cases with changed steps passed; the fourth crashed the emulator. The other 35 were not run |

Classes ran in small groups on fresh emulators over the day, not in one pass. Later edits after a class
ran were limited to the preparation header shape, one button's style and test steps.

**Emulator lock-ups.** Android's display process stops responding in four tests, which are
**inconclusive locally and must pass in release CI**:

| Test | Same on earlier source? |
| --- | --- |
| `CoachingInteractionTest#actualRunFormPreservesPrescriptionAndShowsPurposeScore` | Yes, on 0.28 |
| `CoachingInteractionTest#historicalDraftKeepsMultipleExercisesUntilWorkoutFinishes` | Yes, on 0.28 |
| `GymNowScreenTest#manualRowingAndCariocaSaveOnlyTheEnteredMeasurements` | Yes, since 0.27 |
| `CoachingScreenshotTest#capturesCurrentBuildScreensAndVerifiesCoachingNavigation` | Not checked |

`imperialActualDistanceConvertsOnceWithoutChangingPrescription` uses the same run form as the first
and was not run.

**Existing tests changed.** No test was removed. Steps follow new labels, moved controls and the
sections that now start collapsed. Expected values changed only where the briefed behaviour did:
moving time and pace first on paused runs, no heart-rate section without heart-rate data, the
bouldering card always shown, a fifth starting choice, and the new backup wording.

### Not executed

- **iOS:** `AppleExerciseLibrary`, `AppleGymScreen`, `AppleHistoryScreen`, `AppleRecordingScreen`,
  `AppleRunningPlan`, `IosScreens` and the 13A files changed. They were type-checked on Linux, which
  cannot build or run Kotlin/Native for iOS. Release CI must compile them and run the shared and
  simulator tests.
- **Android API 35 and 36, the optimised build and the canonical screenshots:** release CI.
- **Signed 0.28 → 0.29 upgrade:** release step.

## Release preparation (13A and 13B)

**UX26-034, iOS goal answers.** The form writes the existing shared `onboarding_draft` record after
every change, in the document Android already uses, so no new store or schema was added. An unfinished
setup reopens the form with its answers. Saving removes the draft in the same transaction as the goal;
"Discard these answers" removes it without saving. A second tap while saving is ignored, and saving a
goal does not create a programme.

**UX26-022, restore result.** End-to-end tests found two defects, both fixed:

- **Android:** a changed or wrong file was reported as a storage fault that suggested resetting local
  data. The file's own problem is now shown. No data was changed by the old behaviour.
- **iOS:** a successful restore gave no confirmation. Both results now use one alert.

The Android result no longer closes on a tap beside it. Closing a refused restore also no longer
leaves "Delete local data" on screen on a phone without a profile. Backup formats are unchanged.

| Step | Android | iOS |
| --- | --- | --- |
| Find it | Settings → Data and storage | Same |
| Choose a file | System document picker | System document picker |
| Before replacing | One confirmation; file checked afterwards | File checked first, then one confirmation |
| Success | Counts of runs, workouts and climbs; stays until OK | Same |
| Refused | Reason, and that nothing was replaced | Same |

**GPS run detail.** See MEASUREMENTS. `GpsRunDetailTest` covers order, collapsed sections, a corrected
run and ×2 dark text.

**Corrected GPS runs (defect present since 0.27, fixed).** Correcting a recorded run's distance removed
its splits, but the next read attached the raw recording again, so the old splits, kilometre markers and
coaching samples returned beside the new distance on both platforms. The earlier test used a manual run,
which has no recording. Reads now leave the recording detached when the stored distance differs from its
own last point by more than the form's rounding (`RecordedDistance`). The recording itself is kept, and
runs corrected in 0.27 or 0.28 are repaired without a migration. The form also no longer treats its own
rounded distance as a correction when only the time is changed. Five shared fixtures and one Android
fixture stored a distance their points did not reach; they now agree, with the same assertions.

**Upgrade fixture.** The signed upgrade check now also carries a corrected run, a deleted import, a
workout with an edited and a removed set, an unfinished workout, an onboarding draft, the import state
and the diagnostic history. Placed launcher widgets belong to the launcher and are not demonstrated.

### Release CI findings (22 December 2026)

First full run on `1ee8debee` (runs 50964812626 and 50964812788). No assertion was removed and no time
limit was raised.

- **Android 28/35/36.** The four tests that were inconclusive locally, and the previously unexecuted
  related test, passed on all three levels. Three older tests failed because they still followed 0.28
  screens (bouldering entry, durability card without data, exercise library entry). Corrected.
- **Apple device build and shared Apple tests** passed, as did the new goal-answer and successful-restore
  simulator tests.
- **Apple simulator UI: eight failures.** In seven, the last tap had no effect. All seven were the first
  tap after a flick scroll; none of the other 369 taps in the run was lost. The same loss appears in 0.27
  and 0.28 runs that failed (for example 50654105406 and 50833562634). The page-scrolling code and the
  libraries are unchanged since 0.28. The likely cause is that the page was still gliding, so the tap
  only stopped it. The test helpers now scroll with a drag that ends at rest. This cause is inferred
  from the logs, so tapping soon after a flick is also on the physical iPhone checklist.
- **The eighth**, minimising a recording, used up its five minutes because XCTest waited 60 seconds for
  "idle" several times. The same stall is in the 0.27 and 0.28 runs. It remains Apple CI reliability debt.

Second full run on `ff4e50d49` (runs 50975939015 and 50975939008):

- **Apple simulator UI: 27 of 28 passed**, including the damaged-backup check, every test that had lost a
  tap and both minimise-recording tests. The other failure came from the new drag: it started on the open
  number pad. It now starts above an open keyboard.
- **Android 35 and 36:** all 996 tests passed (one skipped by design). The upgrade check on 35 then failed because the
  new assertion compared the setup draft with an `Optional` holding the same text. The data had survived.
  Corrected and passed locally on API 28.
- **Android 28** did not reach its tests: the formatter download was refused with HTTP 429 three times.

Third full run on `491d3c2df` (runs 50987241203 and 50987241289): every mandatory check passed. This
supersedes the "unverified" iOS, API 35/36 and size notes elsewhere in this report. Merge, signed upgrade,
sizes and published files: [PUBLICATION_EVIDENCE.md](PUBLICATION_EVIDENCE.md).

## Regression scope

Apart from corrected GPS runs (above), no calculation, coaching, recovery, marathon, Health Connect,
widget or analytics rule changed. Their
shared and Java suites above pass. Device interaction for those areas was not repeated.

## Compatibility and size

- No schema change or migration. New state uses existing settings rows (`baseline.draft`, the
  readiness acknowledgement). Older backups restore as before, covered by the storage suites.
- No new dependency or image. Release APK size has not been measured; release CI will give it.
- Performance: see MEASUREMENTS. The emulator runs on software CPU emulation, so no device claim is made.

## Defects found during validation

- The preparation header named a level ("Standard") that beginners are not offered. Fixed.
- At large text, the preparation header's round ends cut the first letters of wrapped lines. Found by
  looking at the renders, not by the automated word check. Fixed.
- The exercise guide had two filled buttons. "Steps, muscles and tips" is now outlined.

## Design benchmark review (from the renders)

| Question | Answer |
| --- | --- |
| Task clarity | Yes. Starting choices and Run now say what each does (01, 05). |
| Visual hierarchy | Yes. Run detail opens on distance, time and pace (04). |
| Interaction efficiency | Yes. Library, treadmill and unfinished work are one or two taps away. |
| Progressive disclosure | Yes. Comparison, notes and management are collapsed on run detail. |
| Consistency | Yes. Existing colours, cards and headers are used; no new visual language. |
| Visual quality | Yes in the renders reviewed. The unfinished-work card is plainer than the hero below it. |
| Accessibility | Partly shown: enlarged text, target size and roles are tested; TalkBack and VoiceOver need a device. |
| Functional integrity | Yes on Android for the journeys run; iOS is unverified. |

## Limitations

- The Strength screen shows only an unfinished climb; Home shows all three kinds.
- The library entry adds one row to the Strength header, so the period buttons sit lower.
- Physical-device acceptance is outstanding for every item, including all carried-over items.
