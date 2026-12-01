# Part 3A implementation checkpoint

Status — partial implementation, unverified. Release authorisation covers completion, final gates,
merge and publication. No additional owner approval is needed to continue.

Recovered remote head fa886a8b. Parts 2 and 3 are preserved. The worktree is /tmp/rdd-020,
on feature/0.20-coaching-correctness. A normal worktree checkout in /workspace failed with
"No space left on device". The root filesystem has approximately 42 MB available, so this
checkout and its build outputs use /tmp. Preserve commits remotely before the environment ends.

## Findings

The historical logger's exercise name receives the remaining width after two unconstrained
text buttons containing the full exercise name. At narrow widths those actions consume the row.
The proposed layout uses a labelled overflow menu and moves it below the name at enlarged text.

The existing switchExercise handler calls draftBlocks before changing exercises and retains
explicitly added sets. It blocks changing exercises with an unsubmitted or edited set.
Silent loss in that handler was not demonstrated. This does not establish navigation or
process-death protection for the whole historical form.

## Work in progress

- Exercise actions are compact Edit/Remove menu items with exercise-specific accessibility labels.
- Save exercise commits entered sets into the existing saveable workout draft and acknowledges it.
- Add another exercise reuses the existing picker.
- Saved draft exercise rows are separate from the current entry.
- Finish workout asks to include a current unsaved exercise, then requires the final finish action.
- One saveable workout ID is reused across final-save retries.
- Session deletion moves under Workout options with explicit confirmation.

These changes need actual compilation, regression tests and visual inspection before being treated
as complete. Existing UI tests still need their final-save labels and explicit draft-save steps
updated while preserving persistence assertions.

## Remaining required work

1. Finish and verify draft dirty-state handling, Save/Discard/Cancel switching, navigation and
   interruption safeguards. Check editing an existing saved row, same-exercise repeated entry,
   removals, validation failures and totals.
2. Confirm Gym Now paused timed-set test root cause using logs and focused reproduction. No
   timeout increase or assertion removal has been made.
3. Verify fa886a8b on Kotlin/Native. Investigate the iOS persistence XCTest timeout and preserve
   result bundles with targeted workflow changes justified by evidence.
4. Capture historical logger long names, light/dark and 200%, and manual baseline confirmation.
5. Run focused storage, backup and UI journeys, then full integrated Android/iOS release gates.
6. Verify version code 33 availability, prepare 0.20.0-test1 metadata and release notes, use one PR,
   squash merge only after green exact-source checks and verify signed publication and upgrade.

## Validation

git diff --check passed. Compilation was started with the cached SDK/JDK and offline Gradle,
using /tmp build outputs. It completed successfully in 3m 29s (44 tasks), recorded in /tmp/rdd-020-compile.log.
Implementation checkpoint is b84b771665128a1b575f5857b4178e9b86fcc8b0.
No focused test, renderer or CI pass is claimed. No app version or workflow was changed.
Physical GPS acceptance from 0.19 remains outstanding.
