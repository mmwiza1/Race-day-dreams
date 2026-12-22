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
| Resolved | PA26-009, 016, 020, 029; UX26-003, 005, 006, 007, 009, 010, 016, 017, 018, 019, 023, 026, 027, 028; treadmill entry |
| Partially resolved | UX26-022 (dialog not tested end to end), UX26-034 (iOS goal answers not kept across termination) |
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
  `AppleRunningPlan` and `IosScreens` changed and are **not compiled**. Linux cannot build
  Kotlin/Native for iOS. Release CI must compile them and run the shared and simulator tests.
- **Android API 35 and 36, the optimised build and the canonical screenshots:** release CI.
- **Signed 0.28 → 0.29 upgrade:** release step.

## Regression scope

No calculation, coaching, recovery, marathon, Health Connect, widget or analytics rule changed. Their
shared and Java suites above pass. Device interaction for those areas was not repeated.

## Compatibility and size

- No schema change or migration. New state uses existing settings rows (`baseline.draft`, the
  readiness acknowledgement). Older backups restore as before, covered by the storage suites.
- No new dependency or image. Release APK size has not been measured; release CI will give it.
- No performance claim is made: the emulator runs on software CPU emulation.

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
