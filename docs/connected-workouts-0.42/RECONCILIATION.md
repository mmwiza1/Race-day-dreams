# Every requirement of 0.42

Checked before the merge. **Done** needs a proof; anything else needs the owner's word. States: open, done, partly, unverified, deferred by the owner.

| ID | Requirement | State | Proof |
| --- | --- | --- | --- |
| A1 | 0.41 reconciled; wrong sentence corrected or reported | partly | [README](README.md): the release page itself cannot be edited from here |
| A2 | Research with four levels of certainty | done | [RESEARCH](RESEARCH.md) |
| A3 | Baseline and plan before changes | done | [ARCHITECTURE](ARCHITECTURE.md) |
| B1 | C1-05: first 5K prepared for the time it takes | done | [COACHING](COACHING.md), `FirstFiveK042Test` |
| B2 | Occasional missed runs do not shrink the plan; repeated ones may | done | [COACHING](COACHING.md), `FirstFiveK042Test`, `RunningYear041Test` |
| B3 | Plateau advice rarer, grounded, actionable | done | [COACHING](COACHING.md), `StrengthMonths041Test` |
| B4 | Strength first: conflicts reduced, explained, alternatives offered; three scenarios compared | done | [COACHING](COACHING.md), `Priorities042Test` |
| B5 | No new coaching redesign | done | Bands and no equipment stay an open improvement; nothing else was added |
| C1 | Imported workout holds every listed fact; missing differs from zero | done | `ImportedWorkout`, `WorkoutMeasures`; contract tests |
| C2 | Provider facts and athlete entries apart; refresh never overwrites | done | Provider facts and `ImportedAnswers` stored apart; merge tests |
| C3 | Change, deletion, unavailable source defined | done | `ImportedWorkoutMerge`: edited, re-identified, deleted, hidden refusal; tests |
| C4 | Safe repeatable migration and backup; all older data kept | done | Storage 28, backup 21; migration tests, upgrade fixture seeded (signed upgrade runs in K) |
| D1 | Android kinds mapped, original kept, athlete can refine | done | `HealthConnectGymSource`; answer `kind`; "Other workout" waits for the athlete |
| D2 | First, incremental, historical, repeated import; changes, deletions, permissions, interruption, bad markers, odd records | done | `GymWorkoutImportTest` (12), `HealthConnectGymSourceTest` (9), `GymImport042Test` (6) |
| D3 | Optional reading missing never stops a workout | done | A refused or broken reading is marked unread; the workout is saved |
| D4 | Samsung scenario: what is proven how | done | [Table](IMPORT.md) |
| D5 | Foreground-only refusals recover | done | Marker kept, tried again after 2 minutes on the next opening; no background permission |
| E1 | iPhone equivalent; only readings attached to the workout | done | `HealthKitGymSource`: samples attached to the workout, or by the same source strictly during it. Compiled here; runs on Apple in K |
| E2 | Signing and both iPhone files unchanged | open |  |
| F1 | Add exercise details in the present form, all listed measurements | done | `HistoricalStrengthFormTest`; the same form as other past workouts |
| F2 | All block formats; saved or planned workout as a start, never as done | done | `HistoricalStarts`, `HistoricalBlocks`; a start only fills a reminder list |
| F3 | Partial details without invented results | done | `RememberedExercise`: never a set, record or volume; `ImportedWorkoutsContract` |
| F4 | Draft survives; no duplicates on retry | done | Draft store tests; saving twice and saving after a source deletion each give one workout |
| G1 | Measurements shown clearly, active and total calories apart | done | `ImportedWorkoutSection`; unknown values are left out, never zero |
| G2 | Cards only where they say something, swipe and buttons | done | `GymAnalysis` uses the run cards; no card without data |
| G3 | Heart rate limits respected and explained | done | Shown beside the chart; heart rate is read by no coaching rule |
| G4 | Heart rate per part only with real times | done | `WorkoutAnalysisTest`: only parts timed by the watch |
| G5 | Same analytics as native workouts | done | Same `StrengthSession`, `StrengthVolume` and `DashboardAnalytics` |
| H1 | Suggested plan link, confirm, change, remove | done | `ImportedPlanMatch`, `linkImported`; `WorkoutAnalysisTest` |
| H2 | Four kinds of completeness kept apart | done | `WorkoutDetail`; `WorkoutAnalysisTest` |
| H3 | Recovery with uncertainty; optional effort and focus | done | `HybridCoordination`, `TrainingRecovery`, `GymPattern`; `WorkoutAnalysisTest` |
| H4 | Duplicates in the five listed cases | done | `ImportedWorkoutsContract`, `GymImport042Test`; questions in history and Health |
| H5 | No circular writing | done | `ImportedWorkoutsContract`: imports never written; a workout the health app has is not added |
| I1 | Present screens, no new tab; source shown | done | Home, history, record, Strength, week overview |
| I2 | Settings: choice, permissions, state, limits | done | `GymImportPanel` under Health and recovery on both phones |
| I3 | Accessibility list | done | `ImportedWorkout042ScreenTest`: names, 48 dp, 200% text, 320 dp, tablet, dark (runs in K) |
| C1-05 | First 5K prepared for the time it takes | done | See B1 |
| C1-08 | Readable column on wide screens | done | `readableWidth`; `ImportedWorkout042ScreenTest` at tablet width (runs in K) |
| C1-09 | Known notices in build tools | deferred by the owner | Owner, 30 Dec 2026, question answered "Fix C1-20 in 0.42"; none of them is in the app |
| C1-20 | Backup above 32 MB | done | `LongBackup`; damage, equality and memory tests; [growth table](backup-growth.tsv) |
| C1-30 | Overhead Dumbbell Lunge picture | deferred by the owner | Owner, 30 Dec 2026, same answer; waits for the next approved artwork batch |
| J1 | Release reconciliation in the gate | done | `release-requirements.py` in the gate, `RequirementsTest`; rules in TESTING_AND_ASSURANCE |
| J2 | Patch release principle | done | AGENTS.md, Testing and assurance |
| J3 | 373 walk minutes explained and process corrected | done | [Minutes, causes and corrections](EFFICIENCY.md); `check-walks.py` |
| J4 | Outdated tests found before the full run; consumption measured | done | `before-full-run.sh`, `outdated-tests.py`; [causes](EFFICIENCY.md). No earlier rule was loosened |
| K1 | 20 synthetic scenarios, both platforms | open |  |
| K2 | Owner gym session | open |  |
| K3 | Coaching compared with 0.41 | open |  |
| K4 | Real storage journeys and update from 0.41 | open |  |
| K5 | Backup and privacy | open |  |
| K6 | Phone checklist for Samsung | open |  |
| K7 | GPS untouched | open |  |
| K8 | Missing exercises updated | open |  |
| K9 | Focused assurance and recommendation | open |  |
| K10 | Final reconciliation before the merge | open |  |
| K11 | Publication and evidence | open |  |
