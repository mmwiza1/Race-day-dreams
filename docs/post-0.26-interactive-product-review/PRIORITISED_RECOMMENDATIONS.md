# Prioritised recommendations

Based on interactive findings (UX26-###), reproduced PA26 findings and competitor research. Recommendations are not assigned to release versions. Complexity is an engineering estimate (Small ≈ under 1 day, Medium ≈ 1–3 days, Large ≈ over 3 days).

## 1. Essential correctness fixes

| # | Recommendation | Findings | Benefit | Complexity | Regression risk | Validation | Device testing |
|---|---|---|---|---|---|---|---|
| 1.1 | **Make strength preparation appear.** Reproduce with logging in `SharedGymNowCoordinator.refreshPreparation`, fix the cause, stop swallowing exceptions, and add an end-to-end instrumentation test (planned and generated workout → Preparation section and Back Squat ramp). | UX26-001; unblocks F26-27/28 | Delivers the 0.26 headline feature to strength users; restores trust in the preview's promise | Small–Medium (cause unknown) | Low | New instrumentation test on API 28/35/36 | Yes: S24 and iPhone |
| 1.2 | **Run delete and core-field edit.** Delete with confirmation and undo; guarded edit of distance/time; recompute weekly totals, PBs and shoe mileage. | UX26-002 | Basic history hygiene that every competitor offers | Medium | Medium (aggregates, PBs, backup) | Repository + UI tests; backup round trip | Recommended |
| 1.3 | **Equipment-aware generation:** let Q-Rope/rower selections produce matching exercises; populate alternatives from the full catalogue for dumbbell arms; show the estimated, not the requested, duration. | PA26-003, PA26-028, PA26-001/002 | Makes Gym Now's main differentiator credible | Medium | Medium | Existing generation suites + new equipment cases | No |
| 1.4 | **Consistent working-set definition** for drop sets across the summary, history and Progress. | UX26-012 | Analytics trust | Small | Low | Presenter tests | No |
| 1.5 | **Post-race recovery and marathon phase on regeneration** (from PR #72). | PA26-025, PA26-026 | Prevents a materially wrong prescription | Medium | Medium | Coaching simulations | No |
| 1.6 | **Light-dumbbell progression** (from PR #72). | PA26-027 | Home lifters can progress | Small | Low | Progression tests | No |
| 1.7 | **Discard a live recording.** Add 'Discard recording' to the recorder's Finish dialog and prompt before saving a run under 100 m. | UX26-030 (with UX26-002) | Stops accidental runs becoming permanent training data and polluting weekly counts | Small | Low | Instrumentation: start → discard → no activity stored | Recommended (S24) |

## 2. High-value quality-of-life improvements (low effort)

| # | Recommendation | Findings | Complexity |
|---|---|---|---|
| 2.1 | Show the race feasibility verdict on onboarding Review and as a Home card. | UX26-003 | Small |
| 2.2 | Turn onboarding gym days into a "Create your strength programme for Mon/Wed" step, or a starter programme; never open a back-dated log form; show gym days in the Home strip. | UX26-004 | Medium |
| 2.3 | A Home banner for any unfinished run, workout or climbing session. | UX26-005 | Small |
| 2.4 | Inline validation for load and reps; one decimal separator. | UX26-011 | Small |
| 2.5 | A "Next exercise" affordance after the target sets; exercise thumbnail on the live card. | UX26-015 | Small |
| 2.6 | Clear the stale location message; show the denial message on screen; m:ss countdown. | UX26-008/009/010 | Small |
| 2.7 | Done → Gym Now hub, not the generated preview. | UX26-014 | Small |
| 2.8 | Move the complete backup into Settings; show a restore result dialog. | PA26-016, UX26-022 | Small |
| 2.10 | Edit or remove a saved set during the live workout (same ⋮ menu as the history editor); label the set check mark. | UX26-032 | Small–Medium |
| 2.11 | Persist an in-progress onboarding draft; numeric keyboards on the baseline fields. | UX26-034 | Small |
| 2.12 | Offer a treadmill/manual log in Run now, not only below the fold on Live Coach. | R1 journey (F-025) | Small |
| 2.9 | Exercise library shortcut on Strength and Gym Now; illustration on the guide Overview tab; correct category label. | UX26-026, UX26-017 | Small |

## 3. Coaching improvements

| # | Recommendation | Findings | Complexity |
|---|---|---|---|
| 3.1 | Multiple race goals (A/B races) with taper/recovery interplay. | PA26-007 | Large |
| 3.2 | One preparation option for beginners when the modes are identical, with the reason shown. | UX26-016 / F26-25 | Small |
| 3.4 | Make 'Not feeling 100%?' offer a short tired/unwell/sore adjustment (1–3 days lighter) or rename it to what it opens. | UX26-031 | Small–Medium |
| 3.5 | Default the runs-per-week step to the baseline's value (the R1 baseline said 2; the wizard preselected 3). | R1 journey | Small |
| 3.3 | Label week-1 "Long run" sessions as "Longer easy run" when they equal the easy run. | R1 journey | Small |

## 4. Analytical improvements

| # | Recommendation | Findings | Complexity |
|---|---|---|---|
| 4.1 | Moving pace as the headline when a pause exists (elapsed secondary). | UX26-007 | Small |
| 4.2 | Calendar shows partial completion. | UX26-013 | Small |
| 4.3 | Put climbing sessions in Calendar and the weekly load picture. | PA26-008 | Medium |

## 5. Visual and usability improvements

| # | Recommendation | Findings | Complexity |
|---|---|---|---|
| 5.1 | **Summary-first run detail:** hide cards that do not apply; collapse methodology text. | UX26-006 | Small–Medium |
| 5.2 | Climbing on the starting path and on Home. | PA26-009 | Small |
| 5.3 | Fuzzy search; dismiss the keyboard on search. | UX26-018 | Small |
| 5.4 | Wording and colour fixes: onboarding "Performance-focused"; neutral recovery banner; "runner mobility" title; equipment casing; Flash default at 1 attempt; specific "no warm-up" reason. | UX26-019/020/023/024/025 | Small |
| 5.6 | Drop the ' each' suffix for single-implement exercises (Goblet Squat '10 each'). | UX26-033 | Small |
| 5.5 | Large-text and dark-mode issues from E3 (see FINDINGS_REGISTER). | E3 | Small |

## 6. Competitive feature gaps (optional; decide deliberately)

| # | Gap | Competitors | Recommendation |
|---|---|---|---|
| 6.1 | Climbing projects, sessions per wall/board, project timelines | KAYA, Vertical-Life, Crimpd | Consider lightweight "projects" (PA26-010) only if climbing becomes a primary audience |
| 6.2 | Plate calculator, supersets, RPE-based autoregulation tables | Strong, Hevy, StrengthLog | Supersets are the most requested logger feature; plate calculator is Small |
| 6.3 | Structured workouts sent to watches; live segments on a watch | Garmin, Runna, TrainingPeaks | Large; only with Wear OS / watchOS investment |
| 6.4 | Social feed, clubs, segments | Strava, NRC | **Do not implement** (see below) |

## 7. Technical maintenance

- End-to-end instrumentation tests for coordinator → screen paths (the gap that let UX26-001 ship).
- Log, rather than swallow, exceptions in UI coordinators.
- Keep the interactive audit harness (`scripts/audit/ui.py`) development-only.

## 8. Optional future development

| # | Idea | Rationale | Recommendation |
|---|---|---|---|
| 8.1 | Colour-circuit grades for climbing gyms | Many beginner gyms grade by colour; B1 could only choose Ungraded | Consider with 6.1 |
| 8.2 | Beginner glossary for climbing and strength terms (send, flash, RPE) | B1/S1 met jargon without explanation; the in-dialog flash definition shows the pattern works | Small; worth doing |
| 8.3 | Short-term fatigue adjustment as a general feature across disciplines | Extends 3.4 | Decide after 3.4 |
| 8.4 | Health Connect import of treadmill runs from gym equipment | Removes manual entry for R1-type users | Only after physical validation of Health Connect |

## Low-effort, high-value

1.1, 1.4, 1.7, 2.1, 2.3, 2.4, 2.5, 2.6, 2.7, 2.11, 2.12, 4.1, 5.1 and 5.6 are each Small and address frequently encountered issues.

## Expensive with limited benefit

- Watch apps (6.3) before the phone basics (delete/edit, preparation) are complete.
- A full climbing training suite (6.1) for a currently secondary discipline.

## What should not be implemented

- **Social networks, feeds, kudos or leaderboards.** They conflict with the privacy-first, account-free proposition and only copy Strava.
- **Subscriptions, advertising or cloud accounts merely because competitors use them.** The free, offline, local-backup model is a leading competitive position (ST-13).
- **Softening the race-readiness verdict.** Surface it earlier, but keep its honesty (ST-02).
- **Removing the methodology explanations.** Collapse them; do not delete them (ST-03).
