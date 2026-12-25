# 18G: what was checked and where

Every line names the tests that would fail if it broke. Results of the runs are in `PUBLICATION_EVIDENCE.md`.

| Behaviour | Evidence |
| --- | --- |
| Ordinary strength workouts, programmes and history unchanged | `StrengthBaseline034Test` (4,050 requests against 0.33), `OwnerSessions034Test.anOrdinaryWorkoutHasNoBlocks`, `WorkoutStructureJsonTest.anOrdinaryWorkoutKeepsItsOriginalFields`, `UpgradePathTest` |
| Supersets keep each exercise's result; circuits keep whole and part rounds | `WorkoutStructure034Test`, `Conditioning034ScreenTest` |
| EMOM and intervals never credit work by themselves | `elapsedIntervalsAreNeverCredited`, `severalIntervalsPassUnseenAndNoneIsCredited`, `emomAmrapAndSupersetsRunOnTheirOwnClocks` |
| Ladders keep their order and loads | `ladderKeepsEachStepAndItsLoad`, `aTimedCircuitKeepsWholeAndPartRoundsAndSummarisesOnce` |
| A clock survives pauses, closing the app and lost time | `pausesAndLostTimeAreNotBlockTime`, `intervalClockIsAPureFunctionOfTime`, `openAndFinishedWorkoutsSurviveStorage` |
| Time is counted once, and a mixed workout is one workout | `clockedBlocksAreTimedOnceWhateverTheyHold`, `aMixedWorkoutIsOneWorkoutAndItsRoundsAreNotStrengthSets` (includes the health app entry) |
| Bests compare only the same effort; an unfinished race is never the fastest | `ConditioningAnalytics034Test` |
| Units, several measurements, unknown is not zero | `ExerciseMeasurements034Test`, `SetDetailsJsonTest`, `GymSetDetailsJsonTest` |
| Plan by time: sharing, locked blocks, mixed lengths, finishers, over and spare time, templates | `SessionPlan034Test`, `WorkoutLayout034Test`, `Conditioning034ScreenTest` |
| The owner's four sessions, built, done, corrected, repeated and logged afterwards | `OwnerSessions034Test` |
| Suggestions respect races, pain, recovery, equipment, level and strength days | `Conditioning034SimulationTest` (24,192 requests), `18F-SIMULATIONS.md` |
| Complete backup of templates, blocks, part rounds, corrections and measurements | `WorkoutBlocksJsonTest.aCompleteBackupRestoresTemplatesBlocksPartRoundsAndEveryMeasurement`, `UserBackupDataJsonTest`, `SharedBackupEnvelopeTest` |
| Update from the published 0.33 file with goals active, paused, completed and archived | `UpgradePathTest`, `scripts/upgrade-fixture.json` |
| Light, dark and double-size text on the new screens | `Conditioning034ScreenTest` |

## Not in the update fixture

0.33 cannot store blocks or saved structures, so an update has none to keep. Their storage and backup are tested on their own, above.
Imported health readings are left out of backups by design. Other exclusions are listed with reasons in `scripts/upgrade-fixture.json`.

## Only a phone can show

Block sounds and vibration in a gym, battery use over a long workout, TalkBack and VoiceOver on real devices, and health app entries.
See `TEST_BUILD.md`.

## First full run (`66102fdb0`)

- iPhone: the simulator suite and the device build passed (run 51698905219).
- Android 9, 15 and 16: one failure each, the same test. `BodyMeasurementsRepositoryTest` used 17 as a backup version from the future, and 0.34 made 17 current. The app was right to accept it. The test now uses the app's own version plus one.
- `scripts/test-evidence.py` treats a changed Android test as a difference for the iPhone suite, so both suites run again on the corrected commit. The rule was left as it is.
