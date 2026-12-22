# 0.29 remediation register

Published in 0.29.0-test1 / 44 (see [PUBLICATION_EVIDENCE.md](PUBLICATION_EVIDENCE.md)). PR [#84](https://github.com/mmwiza1/Race-day-dreams/pull/84), branch
`feature/0.29-user-experience-accessibility`. Sources: technical audit PR #72 (`619465d6`) and
interactive audit PR #73 (`ba9a1899`), whose wording takes precedence. Dispositions: **Resolved**,
**Already resolved**, **Mitigated**, **Partially resolved**, **Deferred**, **Blocked**.

"Resolved" means implemented and tested in software. Nothing here has been checked on a physical
device. iOS changes compiled and passed the simulator tests in release CI. Screenshot numbers refer to [screenshots/README.md](screenshots/README.md).

## 12A: navigation, onboarding and running

| Ref | Sev. | Still present in 0.28? Root cause | Change | Tests | Platform | Disposition | Limits / device check |
|---|---|---|---|---|---|---|---|
| PA26-009 | Medium | Yes. No bouldering starting choice; entry was inside a Strength list and hidden until a climb existed. | "Go bouldering" starting choice; Bouldering quick start on the strength Home; the Strength card is always shown. | `SharedStartingPathTest`, `SharedBoulderingScreenTest`, `UserExperience029Test` (journey). Shot 01. | Both | Resolved | No new tab, by design. |
| PA26-016 | Low | Yes. Complete export was wired only on the recording screen. | Settings → Data and storage exports a complete backup and restores either kind (type detected). Moved out of the recorder, which points to Settings. | `UserExperience029Test` (Settings), Java and Kotlin wording suites. Shot 09. | Android | Resolved | Check with a real document picker and a large archive. |
| PA26-029 | Low | Yes. Headline depended on observations, not on whether a change was recommended. | One reading: an adjustment is suggested / worth a look / on track / still learning / review completed. | Domain `UserExperience029Test`, `PresentationProjectionContractTest` | Both | Resolved | No fatigue policy change. |
| UX26-003 | Medium | Yes. The verdict was calculated only from a saved plan. | The same `PlanFeasibility` verdict, reasons and options on the goal Review step, and on Home until acknowledged. Saving stays possible. | `OnboardingReviewTest`, domain `UserExperience029Test`, `UserExperience029LayoutTest`. Shots 12, 13. | Both | Resolved | The acknowledgement lapses when the goal or verdict changes. |
| UX26-005 | Low | Yes. Each recorder kept its own recovery state; Home read none. | One Home card for unfinished runs, workouts and climbs, read from the existing stores. It opens each item's own review; nothing is discarded automatically. | `UnfinishedWorkContract` (SQLite on JVM; iOS subclass uncompiled), `UserExperience029Test`. Shot 02. | Both | Resolved | The Strength dashboard still shows only the bouldering draft. Check after a real process kill. |
| UX26-006 | Medium | Yes. Every section was open, including ones that do not apply. | Summary first; empty HR and insufficient durability hidden; comparison, notes and management collapsed. No metric removed. | `UserExperience029Test` (page height), `CoachingScreenshotTest` steps updated. Shot 04. | Both | Resolved | See MEASUREMENTS.md. |
| UX26-007 | Low | Yes. Elapsed pace was the only headline. | Paused runs lead with moving time and average moving pace, with elapsed time and pace labelled beneath; history rows match. | `RunAndSetup029Test`, `RunSummaryPresentationTest` | Both | Resolved | Measurement definitions unchanged. |
| UX26-009 | Low | Yes. The denial message was at the bottom of the recorder. | Notice at the top: allow, open settings, log an indoor run, or not now. | `UserExperience029LayoutTest`. Shot 14. | Android; iOS wording | Resolved | Real permission dialogs need a device. |
| UX26-010 | Low | Yes. | Countdowns read m:ss. | `RunAndSetup029Test` | Both | Resolved | - |
| UX26-016 | Low | Yes. The beginner cap makes the levels identical. | Levels that would do the same thing are one choice, explained. | Domain `UserExperience029Test`, `UserExperience029LayoutTest`. Shots 15, 16. | Both | Resolved | Beginner cap (F26-25) unchanged. |
| UX26-019 | Low | Yes. | "What shapes your first plan" until a goal exists. | Covered by the setup journey | Android | Resolved | - |
| UX26-022 | Low | Yes. Only a passing message. | A dialog that stays until closed, with run, workout and climbing counts, or the reason and that existing data is unchanged. | `BackupRestoreFeedbackTest` (real restore, changed, damaged and wrong files); `NativeShellTests` restore tests; domain and storage tests | Both | Resolved | Refused files named a storage fault on Android and iOS gave no confirmation; both fixed. Physical file pickers need a device check. |
| UX26-034 | Low | Yes. Setup answers lived in memory. | Baseline draft saved after each edit, setup resumes at the step left, explicit "Start setup again", numeric keyboards. | `RunAndSetup029Test`, `UserExperience029Test` (relaunch after each field). Shot 03. iOS goal answers: `GoalFormDraftTest`, `GoalDraftCoordinatorTest`, `AppleGoalDraftCoordinatorTest` (file reopened after each change), `NativeShellTests`. | Both | Resolved | iOS uses the shared `onboarding_draft` record Android already used. |
| Extra | - | Treadmill logging was reachable only from the recorder. | Run Now offers "Treadmill run", opening the existing form with no location request. | `UserExperience029Test`. Shot 05. | Both | Resolved | Same data model; no invented route or splits. |

## 12B: library, accessibility and visual consistency

| Ref | Sev. | Still present in 0.28? Root cause | Change | Tests | Platform | Disposition | Limits / device check |
|---|---|---|---|---|---|---|---|
| PA26-020 | Low | Yes. Two actions with near-identical names do different things. | Relabelled "Copy all sets from last time" and "Fill in last working weight and reps". | `CoachingInteractionTest`, `CoachingScreenshotTest` steps updated | Android | Resolved | Relabelled rather than merged, because one copies every set and one fills the entry row. |
| UX26-017 | Low | Yes. Fixed header text; artwork on the second tab. | Header names the kind of movement; Overview opens with the picture, a plain summary and a link to the steps and muscles. | `UserExperience029LayoutTest`. Shots 10, 11. | Both | Resolved | - |
| UX26-018 | Low | Yes. Exact and substring matching only. | When nothing matches directly, similar spellings are offered and labelled as similar. Search and scrolling put the keyboard away. | `LibraryDiscovery029Test`, `UserExperience029LayoutTest`. Shot 08. | Both | Resolved | Under four letters must match exactly; the first letter must agree. |
| UX26-023 | Low | Yes. | Recovery banner uses the secondary container colour; "5-minute mobility" and "10-minute mobility". | `LibraryDiscovery029Test` (titles) | Both | Resolved | Banner colour has no automated assertion. |
| UX26-026 | Low | Yes. The library was in a secondary list. | "Exercises" beside Gym programme; "Exercise library" in Gym Now, without starting a workout. | `UserExperience029Test`. Shot 06. | Both | Resolved | - |
| UX26-027 | Low | Yes. 49 generated summaries. | All 49 rewritten in plain words; a catalogue test rejects the template. | `LibraryDiscovery029Test` | Both | Resolved | Wording only; no exercise or prescription changed. |
| UX26-028 | Medium | Yes. Columns were chosen by text size, not by whether words fit. | Shared `wordsFit` check: figures, week summary, hero actions and quick starts stack when a word would not fit. | `UserExperience029LayoutTest` (320 to 411 dp, text ×1 to ×2). Shots 07, 17, 18. | Both | Resolved | - |
| UX26-029 | Low | **No.** The tile's minimum was already 72 dp in the audited commit; the audit measured a tile cut off by the bottom of the screen (bounds end at the viewport edge). | Regression assertion for size and role. | `UserExperience029Test` | Both | Already resolved | - |
