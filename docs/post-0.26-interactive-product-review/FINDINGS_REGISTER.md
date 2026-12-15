# Findings register — interactive product review

Source: interactive execution of the published **0.26.0-test1 / 39** APK on an Android API 28 emulator (see EMULATOR_ENVIRONMENT.md). Previous PA26 identifiers are kept; new findings use **UX26-###**. The CSV next to this file has every field.

Severity counts (new findings): High 1, Low 26, Medium 7

## New findings

| ID | Title | Class | Severity | Priority | Confidence |
|---|---|---|---|---|---|
| UX26-001 | Strength preparation never appears in live strength workouts | Confirmed functional defect | High | P1 | Medium (3/3 on one emulator configuration, API 28; not checked on API 35/36 or a phone) |
| UX26-002 | A recorded run cannot be deleted, and its distance and time cannot be corrected | Confirmed functional defect | Medium | P1 | High. This corrects the previous inventory F-027, which was based on repository tests and not the UI. |
| UX26-003 | Race feasibility verdict appears only after the plan is created and only on Plan | Usability friction | Medium | P2 | High |
| UX26-004 | Onboarding gym days create 'Strength routine' placeholders that have no workout behind them | Confirmed functional defect | Medium | P2 | High |
| UX26-005 | Interrupted sessions are not resurfaced on Home after process death or power loss | Discoverability issue | Low | P2 | High |
| UX26-006 | Run detail is very long, text-heavy and shows sections that do not apply | Usability friction | Medium | P2 | High |
| UX26-007 | Headline pace is elapsed pace, not moving pace | Usability friction | Low | P3 | High |
| UX26-008 | 'Precise location is needed' stays on screen during recording after permission was granted | Confirmed functional defect | Low | P3 | High (root cause confirmed in source) |
| UX26-009 | Location-permission denial message is shown below the fold | Usability friction | Low | P3 | High |
| UX26-010 | Warm-up countdown shown as '282 sec remaining' | Visual inconsistency | Low | P3 | High |
| UX26-011 | An invalid weight entry is rejected silently | Usability friction | Low | P2 | High |
| UX26-012 | The working-set count for one session differs between the summary and Strength history | Data consistency defect | Low | P2 | High |
| UX26-013 | An early-finished workout is labelled 'Completed' in Calendar | Visual inconsistency | Low | P3 | High |
| UX26-014 | 'Done' on a generated workout summary returns to the same preview with 'Start this workout now' | Usability friction | Low | P3 | High |
| UX26-015 | The live workout neither advances after the target sets nor shows the exercise illustration | Usability friction | Low | P3 | High |
| UX26-016 | Quick, Standard and Extended running preparation all show '1 min' for beginners | Usability friction | Low | P3 | High |
| UX26-017 | Guide header calls a mobility drill 'STRENGTH EXERCISE'; the illustration is not on the first tab | Visual inconsistency | Low | P3 | High |
| UX26-018 | Exercise search has no typo tolerance, and the keyboard hides the results | Usability friction | Low | P3 | High |
| UX26-019 | Onboarding shows 'Performance-focused training' to a user with no history | Usability friction | Low | P3 | High |
| UX26-020 | The 'no warm-up sets' message lists three possible causes instead of the real one | Usability friction | Low | P3 | High |
| UX26-021 | Programme preview appears below the fold, and 'Move this session to' offers the same date | Usability friction | Low | P3 | Medium |
| UX26-022 | Restore gives no lasting confirmation | Usability friction | Low | P3 | Medium |
| UX26-023 | Minor wording and colour mismatches in strength recovery and mobility | Visual inconsistency | Low | P3 | High |
| UX26-024 | Equipment chip wording and state are inconsistent | Visual inconsistency | Low | P3 | High |
| UX26-025 | A one-attempt climb defaults to 'Sent', not 'Flash' | Usability friction | Low | P3 | High |
| UX26-026 | The exercise library is hard to reach | Discoverability issue | Low | P3 | High |
| UX26-027 | Mobility guide summaries use one template sentence | Usability friction | Low | P3 | High |
| UX26-028 | Progress and Strength tiles break words in the middle | Visual inconsistency | Medium | P2 | High |
| UX26-029 | 'Quick workout' touch target is below 48 dp | Accessibility defect | Low | P3 | High |
| UX26-030 | A live recording cannot be discarded; an accidental Free run is saved and counted | Confirmed functional defect | Medium | P1 | High |
| UX26-031 | 'Not feeling 100%?' opens last week's coaching review, with no fatigue or illness option | Usability friction | Low | P2 | High |
| UX26-032 | Saved sets cannot be corrected or removed during a live strength workout | Usability friction | Medium | P2 | High |
| UX26-033 | Single-implement exercises are labelled 'each' (e.g. Goblet Squat '10 each') | Usability friction | Low | P3 | High |
| UX26-034 | Onboarding progress is lost if the user leaves the app; numeric baseline fields show a text keyboard | Usability friction | Low | P3 | Medium |

## Details

### UX26-001 — Strength preparation never appears in live strength workouts

- **Area / platform:** Strength / workout preparation (0.26 headline feature) / Android (observed); shared code
- **Class / severity / priority:** Confirmed functional defect / High / P1
- **Expected:** With Settings → Preparation suggestions = Show suggestions (Standard), a started strength workout shows the collapsed Preparation section and per-exercise suggested warm-up sets, as the Gym Now preview promises ("Optional preparation: Standard, about 2 min").
- **Actual:** In 3 of 3 strength workouts (generated bodyweight full body; generated dumbbell arms; programme Full body 1 with Back Squat) no Preparation section rendered and every exercise's Optional warm-up said "No warm-up sets are suggested … already prepared, or preparation is skipped or hidden". Running preparation renders normally.
- **Reproduce:** Fresh hybrid profile → Strength → Create programme (barbell, rack, bench) → Gym Now → Start planned workout → Start early. Look above the exercise chips and open Optional warm-up.
- **Source:** SharedGymWorkoutScreen.kt:172 (section requires state.preparation?.workoutKey == execution.id()); SharedGymNowCoordinator.kt:189-223 (catch-all sets preparation = null without logging); SharedGymWarmupGuidance.kt:55
- **Evidence:** screens e2-gym-08, e2-gym-21, e2-gym-24, e2-gym-26, e2-str-07, e2-str-08, e2-str-20-bottom; evidence/observations.md
- **Root cause:** Not established. The UI is consistent with GymNowState.preparation == null. The coordinator swallows any exception from refreshPreparation, so the published build gives no diagnostic. No test drives coordinator → live workout preparation end to end: app/src/androidTest/.../SharedGymNowCoordinatorTest.kt constructs the real coordinator but contains no preparation assertion, and the screenshot tests render PreparationSection from injected state.
- **Recommendation:** Reproduce in a debug build with logging in the catch block; fix the cause; add an end-to-end instrumentation test (start a planned workout and assert the section and a numeric ramp for Back Squat). Log rather than swallow preparation failures. (complexity: Small–Medium (cause unknown))
- **Regression test:** Instrumentation: start a generated and a programme workout with Standard preference; assert Preparation section and Back Squat ramp rows.
- **Confidence:** Medium (3/3 on one emulator configuration, API 28; not checked on API 35/36 or a phone)

### UX26-002 — A recorded run cannot be deleted, and its distance and time cannot be corrected

- **Area / platform:** Running history / activity editing / Android (UI); shared data layer
- **Class / severity / priority:** Confirmed functional defect / Medium / P1
- **Expected:** A user can delete an accidental, test or junk recording and correct an obviously wrong distance or time, with the change reflected in weekly totals.
- **Actual:** The run detail offers shoe, RPE, notes and Save only. The only removal action in the UI is 'Remove uncounted local copy' for reviewed duplicates.
- **Reproduce:** Record a short GPS run → open it from Calendar → scroll the whole detail: no Delete and no distance/time edit.
- **Source:** ActivityScreens.kt:120; SqliteActivities.kt:440-452
- **Evidence:** screens e2-run-22, e2-run-30, e2-run-31
- **Root cause:** No user-facing delete or core-field edit path exists for primary activities.
- **Recommendation:** Add Delete (with confirmation and undo) and a guarded edit of distance/time for manually entered or recorded runs; recompute week totals, PBs and shoe mileage. (complexity: Medium)
- **Regression test:** Delete a recorded run: weekly distance, PBs, shoe distance and calendar all update; backup round trip.
- **Confidence:** High. This corrects the previous inventory F-027, which was based on repository tests and not the UI.

### UX26-003 — Race feasibility verdict appears only after the plan is created and only on Plan

- **Area / platform:** Running onboarding / Home / Shared
- **Class / severity / priority:** Usability friction / Medium / P2
- **Expected:** A user whose race cannot be prepared for in time is told before 'Create my programme', and Home reflects it.
- **Actual:** Onboarding Review and Home show no warning, and Home shows a normal '124 days Spring Half' countdown. Only Plan says 'Your plan can't prepare you to run a Half Marathon by race day … every session is run/walk of up to 36 minutes'.
- **Reproduce:** New user, no running history, Half Marathon in 18 weeks, 3 runs/week → Review → Create → compare Home with Plan.
- **Source:** SharedTrainingPlanScreen.kt (readiness card); onboarding review
- **Evidence:** screens e1-hyb-09, e1-hyb-12, e2-plan-01, e2-plan-02
- **Root cause:** The readiness assessment is computed for the plan screen only.
- **Recommendation:** Show the same verdict and options on the Review step and as a Home card until the user acknowledges it. (complexity: Small)
- **Regression test:** UI test: infeasible race → Review shows the verdict; Home shows the card.
- **Confidence:** High

### UX26-004 — Onboarding gym days create 'Strength routine' placeholders that have no workout behind them

- **Area / platform:** Hybrid onboarding / Plan / Strength / Shared
- **Class / severity / priority:** Confirmed functional defect / Medium / P2
- **Expected:** Gym days chosen in onboarding either create a usable strength plan or are not presented as planned workouts.
- **Actual:** Plan shows 'Strength routine · View strength workout' on Mon/Wed, while Strength says 'No strength programme'. 'View strength workout' opens a blank past-workout form ('Planned strength · 16 December 2026') pre-filled with Back Squat and dated the 15th. Until a programme is created, Home's 7-day strip and its accessibility text call the gym day a 'rest day'. Once a programme exists (R2 journey), the strip correctly announces 'Strength session planned' and credits an early-started session to its planned day.
- **Reproduce:** Hybrid onboarding with gym Mon/Wed → Plan → week view → Strength routine → View strength workout.
- **Source:** CalendarData.kt:112,225; SharedTrainingPlanScreen.kt:587; SharedActivityCalendarScreen.kt:85
- **Evidence:** screens e1-hyb-11, e1-hyb-15, e2-plan-04, e2-plan-05, e2-plan-06
- **Root cause:** Onboarding stores gym-day placeholders, but no programme is generated from them.
- **Recommendation:** Offer 'Create a strength programme for these days' from the placeholder (pre-filled days), or generate a starter programme. Do not open a back-dated log form. Show onboarding gym days in the Home strip even before a programme exists. (complexity: Medium)
- **Regression test:** Hybrid onboarding → placeholder leads to programme creation; Home strip marks gym days.
- **Confidence:** High

### UX26-005 — Interrupted sessions are not resurfaced on Home after process death or power loss

- **Area / platform:** Recording recovery (run, climbing, strength) / Android
- **Class / severity / priority:** Discoverability issue / Low / P2
- **Expected:** After a crash or reboot, Home tells the user that an unfinished run, climbing session or workout is waiting.
- **Actual:** Data is kept in every case, but Home and the Strength dashboard give no hint. The recovery card is shown only inside Live Coach (run), Bouldering (climb) or Gym Now (strength).
- **Reproduce:** Start a run, climb or workout → kill -9 or cold-boot the device → relaunch.
- **Source:** Home screen composition; RecordingStore recovery summary
- **Evidence:** screens e2-run-18..21, e2-boulder-05/06, e2-str-21/22
- **Root cause:** The recovery state is read only by each discipline's own screen.
- **Recommendation:** Add one Home banner 'Unfinished run/workout/session: Review'. (complexity: Small)
- **Regression test:** Instrumentation: create an unfinished draft for each type → Home shows the banner.
- **Confidence:** High

### UX26-006 — Run detail is very long, text-heavy and shows sections that do not apply

- **Area / platform:** Running history / run detail / Shared
- **Class / severity / priority:** Usability friction / Medium / P2
- **Expected:** The key result (distance, time, pace, route, splits) is at the top; methodology text is collapsible; irrelevant cards are hidden.
- **Actual:** About 20 screen-heights of content for a 0.6 km run, including 'Long-run durability: insufficient detailed run data' and several disclaimers.
- **Reproduce:** Record or recover a short run → open its detail → scroll to the end.
- **Source:** SharedRunDurabilityCard.kt:24 and the run detail composition
- **Evidence:** screens e2-run-22..31
- **Root cause:** Every analysis card is rendered regardless of relevance.
- **Recommendation:** Hide cards that do not apply (durability on non-long runs); collapse methodology; keep a summary-first layout. (complexity: Small–Medium)
- **Regression test:** Screenshot test: short easy run detail fits key metrics on the first screen.
- **Confidence:** High

### UX26-007 — Headline pace is elapsed pace, not moving pace

- **Area / platform:** Run detail / calendar list / Shared
- **Class / severity / priority:** Usability friction / Low / P3
- **Expected:** The headline pace matches what runners and competitors show (moving pace), with elapsed pace secondary.
- **Actual:** Headline '7:28/km elapsed average pace' for a run whose moving pace was about 6:06/km. It is explained in small text.
- **Reproduce:** Record with a pause → compare the headline with moving time.
- **Source:** Run summary formatting
- **Evidence:** screens e2-run-22, e2-cal-02
- **Root cause:** Deliberate choice of elapsed pace.
- **Recommendation:** Show moving pace as the headline when a pause exists, or both, clearly labelled. (complexity: Small)
- **Regression test:** Unit test of the summary label with a paused run.
- **Confidence:** High

### UX26-008 — 'Precise location is needed' stays on screen during recording after permission was granted

- **Area / platform:** GPS recording / Android
- **Class / severity / priority:** Confirmed functional defect / Low / P3
- **Expected:** The message disappears once permission is granted and recording starts.
- **Actual:** The denial message stays next to 'GPS ready' for the whole run.
- **Reproduce:** Deny location → tap Start again → Allow → record.
- **Source:** RecordingScreen.kt:17-19,35 (`recovery` is set on denial and never cleared on grant)
- **Evidence:** screens e2-run-11..16
- **Root cause:** State not reset on success.
- **Recommendation:** Clear `recovery` when the permission result grants fine location. (complexity: Small)
- **Regression test:** Compose test: deny then grant → message hidden.
- **Confidence:** High (root cause confirmed in source)

### UX26-009 — Location-permission denial message is shown below the fold

- **Area / platform:** GPS recording / Android
- **Class / severity / priority:** Usability friction / Low / P3
- **Expected:** After denial, the explanation and the alternative (treadmill log) are visible without scrolling.
- **Actual:** The only message sits at the very bottom of the screen; the visible part looks unchanged.
- **Reproduce:** Start GPS recording → Deny.
- **Source:** RecordingScreen.kt
- **Evidence:** screens e2-run-08, e2-run-09
- **Root cause:** The message slot is at the end of the column.
- **Recommendation:** Show a snackbar or a top banner. (complexity: Small)
- **Regression test:** UI test after denial: the message is displayed on screen.
- **Confidence:** High

### UX26-010 — Warm-up countdown shown as '282 sec remaining'

- **Area / platform:** Live run guidance / Shared
- **Class / severity / priority:** Visual inconsistency / Low / P3
- **Expected:** Shown as 4:42 remaining.
- **Actual:** Raw seconds.
- **Reproduce:** Start a planned run with a warm-up step.
- **Source:** SharedActiveRunPanel.kt:692
- **Evidence:** screen e2-run-11
- **Root cause:** The formatter uses seconds.
- **Recommendation:** Use the shared m:ss formatter. (complexity: Small)
- **Regression test:** Unit test of the label.
- **Confidence:** High

### UX26-011 — An invalid weight entry is rejected silently

- **Area / platform:** Live strength logging / Shared
- **Class / severity / priority:** Usability friction / Low / P2
- **Expected:** An invalid value is highlighted and explained.
- **Actual:** The numeric keyboard allows '-', ',' and '.' anywhere. With '6034-.' the ✓ button does nothing and no message appears.
- **Reproduce:** Live workout → type 60, then -. in the kg field → ✓.
- **Source:** Shared gym set row input
- **Evidence:** screen e2-str-14
- **Root cause:** The parser rejects the value without feedback.
- **Recommendation:** Show inline error text and disable ✓ with a reason; filter input to one decimal separator. (complexity: Small)
- **Regression test:** Compose test: invalid load shows the error and nothing is saved.
- **Confidence:** High

### UX26-012 — The working-set count for one session differs between the summary and Strength history

- **Area / platform:** Strength analytics consistency / Shared
- **Class / severity / priority:** Data consistency defect / Low / P2
- **Expected:** The same session reports the same working-set count everywhere.
- **Actual:** Summary: '4 working sets' (drop set counted); Strength dashboard: 'Back Squat · 3 working sets · 1,110 kg volume', where the volume includes the drop set. The live card read '4 of 3 working sets'.
- **Reproduce:** Log 3 sets + 1 drop set → finish → compare the summary with the Strength dashboard history card.
- **Source:** SharedGymWorkoutScreen.kt (summary); Strength dashboard history card
- **Evidence:** screens e2-str-23, e2-str-26, e2-str-28-history-3sets
- **Root cause:** Different definitions of 'working set' for drop sets in two presenters.
- **Recommendation:** Pick one rule (count a drop set as a stage of its parent set, or as a set) and use it in every presenter; show 'incl. 1 drop set'. (complexity: Small)
- **Regression test:** Presenter test: one session with a drop set → identical counts on the summary, dashboard and Progress.
- **Confidence:** High

### UX26-013 — An early-finished workout is labelled 'Completed' in Calendar

- **Area / platform:** Calendar / Shared
- **Class / severity / priority:** Visual inconsistency / Low / P3
- **Expected:** Calendar says 'Partially completed', like the summary.
- **Actual:** 'Completed'.
- **Reproduce:** Finish a workout early → Calendar.
- **Source:** CalendarData.kt
- **Evidence:** screen e2-cal-02
- **Root cause:** Calendar does not read the partial status.
- **Recommendation:** Use the partial-completion status. (complexity: Small)
- **Regression test:** Calendar entry test.
- **Confidence:** High

### UX26-014 — 'Done' on a generated workout summary returns to the same preview with 'Start this workout now'

- **Area / platform:** Gym Now / Shared
- **Class / severity / priority:** Usability friction / Low / P3
- **Expected:** Done returns to Strength or Home.
- **Actual:** It returns to the preview, so it is easy to start a duplicate. Reproduced again in journey S1: three Back taps were needed to reach Strength, and the bottom bar is hidden in this sub-flow.
- **Reproduce:** Design a workout for me → do it → Done.
- **Source:** Gym Now navigation
- **Evidence:** screens e2-gym-17, e4-s1-17-saved, e4-b1-01 to e4-b1-04
- **Root cause:** The back stack keeps the preview.
- **Recommendation:** Pop to the Gym Now hub or show the preview as completed. (complexity: Small)
- **Regression test:** Navigation test.
- **Confidence:** High

### UX26-015 — The live workout neither advances after the target sets nor shows the exercise illustration

- **Area / platform:** Live strength logging / Shared
- **Class / severity / priority:** Usability friction / Low / P3
- **Expected:** After the prescribed sets, a 'Next: Bench Press' affordance appears; the card shows the exercise thumbnail.
- **Actual:** A further empty set row appears; the card uses a generic dumbbell glyph.
- **Reproduce:** Complete 3/3 sets in a programme workout.
- **Source:** SharedGymWorkoutScreen.kt
- **Evidence:** screens e2-gym-12, e2-str-15, e2-str-17
- **Root cause:** Not designed.
- **Recommendation:** Add a next-exercise button when the target is met; reuse the guide thumbnail. (complexity: Small)
- **Regression test:** UI test after the target sets.
- **Confidence:** High

### UX26-016 — Quick, Standard and Extended running preparation all show '1 min' for beginners

- **Area / platform:** Running preparation / Shared
- **Class / severity / priority:** Usability friction / Low / P3
- **Expected:** Either the modes differ or the user is told why they are the same.
- **Actual:** Three chips with identical durations; the choice looks meaningless (documented intentional behaviour F26-25).
- **Reproduce:** Beginner easy run → Optional preparation.
- **Source:** Running preparation policy
- **Evidence:** screen e2-run-02
- **Root cause:** Intentional safety cap for beginners.
- **Recommendation:** Collapse to one option with 'Kept gentle while you build up', or explain on the chips. (complexity: Small)
- **Regression test:** UI test for a beginner: a single option is shown.
- **Confidence:** High

### UX26-017 — Guide header calls a mobility drill 'STRENGTH EXERCISE'; the illustration is not on the first tab

- **Area / platform:** Exercise guide / Shared
- **Class / severity / priority:** Visual inconsistency / Low / P3
- **Expected:** The label matches the exercise type; the illustration is visible on open.
- **Actual:** Half-Kneeling Ankle Rock shows 'STRENGTH EXERCISE'; the artwork and muscle map are on 'How to do it'.
- **Reproduce:** Running preparation → Guide.
- **Source:** Shared exercise guide header
- **Evidence:** screens e2-run-04, e2-run-05
- **Root cause:** Fixed header label.
- **Recommendation:** Use the category (Mobility/Activation); show the thumbnail on Overview. (complexity: Small)
- **Regression test:** Screenshot test.
- **Confidence:** High

### UX26-018 — Exercise search has no typo tolerance, and the keyboard hides the results

- **Area / platform:** Exercise library / Shared
- **Class / severity / priority:** Usability friction / Low / P3
- **Expected:** 'squatt' finds squats; results stay visible.
- **Actual:** 0 matches (with helpful text); after typing, the keyboard covers all but the first result and the search action does not dismiss it.
- **Reproduce:** Library → search 'squatt'.
- **Source:** SharedExerciseBrowseScreen.kt
- **Evidence:** screens e2-lib-search-*
- **Root cause:** Exact substring/alias matching only.
- **Recommendation:** Add simple fuzzy matching (edit distance 1–2); hide the keyboard on the search action. (complexity: Small)
- **Regression test:** Search unit test with typos.
- **Confidence:** High

### UX26-019 — Onboarding shows 'Performance-focused training' to a user with no history

- **Area / platform:** Onboarding / Shared
- **Class / severity / priority:** Usability friction / Low / P3
- **Expected:** The heading reflects the user's state.
- **Actual:** The heading reads like an assignment; the details then say it is not supported yet.
- **Reproduce:** New user → baseline step.
- **Source:** Onboarding baseline step
- **Evidence:** screen e1-hyb-02-status-why
- **Root cause:** Heading text.
- **Recommendation:** Change to neutral wording. (complexity: Small)
- **Regression test:** Screenshot test.
- **Confidence:** High

### UX26-020 — The 'no warm-up sets' message lists three possible causes instead of the real one

- **Area / platform:** Strength preparation / Shared
- **Class / severity / priority:** Usability friction / Low / P3
- **Expected:** One specific reason.
- **Actual:** 'already prepared, or preparation is skipped or hidden'.
- **Reproduce:** Any live strength workout (see UX26-001).
- **Source:** SharedGymWarmupGuidance.kt:55
- **Evidence:** screen e2-gym-14
- **Root cause:** A generic fallback for sets == null.
- **Recommendation:** Pass the actual reason to the guidance. (complexity: Small)
- **Regression test:** Unit test per reason.
- **Confidence:** High

### UX26-021 — Programme preview appears below the fold, and 'Move this session to' offers the same date

- **Area / platform:** Strength programme creation / Shared
- **Class / severity / priority:** Usability friction / Low / P3
- **Expected:** The preview scrolls into view; the move picker excludes the current date.
- **Actual:** No auto-scroll; the move option lists 16 December for a session on 16 December.
- **Reproduce:** Create programme → Generate; open tomorrow's session.
- **Source:** Programme wizard and session sheet
- **Evidence:** screens e2-prog-create-05..09
- **Root cause:** Layout and date list.
- **Recommendation:** Scroll to the preview; filter the current date. (complexity: Small)
- **Regression test:** UI test.
- **Confidence:** Medium

### UX26-022 — Restore gives no lasting confirmation

- **Area / platform:** Backup and restore / Android
- **Class / severity / priority:** Usability friction / Low / P3
- **Expected:** After 'Validate and replace', a persistent confirmation shows what was restored.
- **Actual:** No confirmation was visible 8 s later (a snackbar may have been missed).
- **Reproduce:** Settings → Restore → choose the file → Validate and replace.
- **Source:** Settings data section
- **Evidence:** screens e3-settings-09, e3-settings-10
- **Root cause:** Transient feedback only.
- **Recommendation:** Show a result dialog with counts (runs, workouts, sessions). (complexity: Small)
- **Regression test:** UI test.
- **Confidence:** Medium

### UX26-023 — Minor wording and colour mismatches in strength recovery and mobility

- **Area / platform:** Strength / Shared
- **Class / severity / priority:** Visual inconsistency / Low / P3
- **Expected:** Reassuring messages use neutral or positive colours; a mobility routine offered after a gym session is not titled 'runner'.
- **Actual:** The 'Your saved sets are safe' banner uses the error colour; after a squat session the shortcut opens '5-minute runner mobility'.
- **Reproduce:** Recover a workout; finish → Optional mobility.
- **Source:** Shared gym recovery banner; mobility routine titles
- **Evidence:** screens e2-str-23, e2-str-27
- **Root cause:** Colour role and title reuse.
- **Recommendation:** Use the secondary container colour; give the routine a neutral title. (complexity: Small)
- **Regression test:** Screenshot test.
- **Confidence:** High

### UX26-024 — Equipment chip wording and state are inconsistent

- **Area / platform:** Gym Now / programme wizard / Shared
- **Class / severity / priority:** Visual inconsistency / Low / P3
- **Expected:** The same equipment names and casing everywhere; a chip's state matches the summary.
- **Actual:** The wizard uses lower-case names, Gym Now uses title case; deselecting the only chip 'Bodyweight' shows it unselected while the summary says 'Bodyweight only'.
- **Reproduce:** Compare the programme wizard with the Gym Now designer.
- **Source:** Equipment chip components
- **Evidence:** screens e2-gym-04, e2-prog-create-03
- **Root cause:** Two label sources.
- **Recommendation:** Share one label source; keep the implicit chip visibly selected. (complexity: Small)
- **Regression test:** Screenshot test.
- **Confidence:** High

### UX26-025 — A one-attempt climb defaults to 'Sent', not 'Flash'

- **Area / platform:** Bouldering logging / Shared
- **Class / severity / priority:** Usability friction / Low / P3
- **Expected:** With 1 attempt, the default outcome is Flash.
- **Actual:** 'Sent' (the user can change it). Journey B1: VB with 1 attempt and 'Sent' gave Flashes 0, although the dialog itself says 'A flash is a send on the first attempt'.
- **Reproduce:** Add problem → keep 1 attempt.
- **Source:** Bouldering problem sheet
- **Evidence:** screens e2-boulder-04, e4-b1-14 to e4-b1-19
- **Root cause:** The default is fixed.
- **Recommendation:** Default to Flash when attempts = 1. (complexity: Small)
- **Regression test:** Unit test.
- **Confidence:** High

### UX26-026 — The exercise library is hard to reach

- **Area / platform:** Exercise library / Shared
- **Class / severity / priority:** Discoverability issue / Low / P3
- **Expected:** The library is one tap from Strength and reachable from Gym Now.
- **Actual:** Strength → scroll → More detail → Train → Exercises. No entry in the Gym Now hub.
- **Reproduce:** Look for the library from Strength and Gym Now.
- **Source:** Strength dashboard More detail list
- **Evidence:** screens e2-lib-01, e2-str-28-history-3sets
- **Root cause:** Placed in a secondary list.
- **Recommendation:** Add a top-level 'Exercises' shortcut beside Gym programme. (complexity: Small)
- **Regression test:** Navigation test.
- **Confidence:** High

### UX26-027 — Mobility guide summaries use one template sentence

- **Area / platform:** Exercise guides (mobility) / Shared
- **Class / severity / priority:** Usability friction / Low / P3
- **Expected:** Each mobility summary describes the stretch in plain words, like the strength summaries do.
- **Actual:** World's Greatest Stretch, Pigeon, Couch Stretch, Deep Squat Hold and Adductor Rockback all read 'X uses controlled range to practise …' (for example '…to practise hip external rotation stretch').
- **Reproduce:** Open any of the mobility guides above → How to do it.
- **Source:** Mobility catalogue entries (summary field)
- **Evidence:** screens guides/g35, g49–g52; evidence/guide-review.md
- **Root cause:** Generated summary wording for the 0.25 mobility batch.
- **Recommendation:** Rewrite the summary sentence for the mobility entries; the steps below are already specific. (complexity: Small (content only))
- **Regression test:** Catalogue lint: reject the template phrase.
- **Confidence:** High

### UX26-028 — Progress and Strength tiles break words in the middle

- **Area / platform:** Progress overview, Strength dashboard / Android (observed); shared layout
- **Class / severity / priority:** Visual inconsistency / Medium / P2
- **Expected:** Numbers and units stay whole; a narrow tile wraps between words or stacks the tiles, as it already does at 200% text.
- **Actual:** The three 'this week' tiles split words: '2 workout/s' in dark theme at default text size on a 411 dp wide screen; '2 worko/uts' and '1 sessio/n' at 360 dp with 130% text. The Strength buttons show 'Gym programm/e'. At 200% text the tiles stack vertically and read correctly.
- **Reproduce:** Record two strength workouts → Progress → Overview. Or set Display size small/360 dp and Font size 130%.
- **Source:** SharedDashboards.kt this-week tile row; Strength dashboard action row
- **Evidence:** screens e3-dark-progress, e3-compact-progress, e3-compact-strength, e3-font200-progress
- **Root cause:** Fixed three-column row with no minimum width or word-level wrapping; the stacked layout only triggers at very large font scales.
- **Recommendation:** Switch to the stacked layout earlier (by available width per tile), or shorten values ('2 sessions' → '2'); keep words unbroken. (complexity: Small)
- **Regression test:** Screenshot tests at 360 dp × 1.3 and 411 dp × 1.0 with plural values.
- **Confidence:** High

### UX26-029 — 'Quick workout' touch target is below 48 dp

- **Area / platform:** Gym Now hub / Android (observed)
- **Class / severity / priority:** Accessibility defect / Low / P3
- **Expected:** Every action is at least 48 × 48 dp.
- **Actual:** 'Quick workout' measures 992 × 103 px (≈ 37 dp high at 440 dpi). All other controls checked on the five tabs, Gym Now designer and Settings met 48 dp.
- **Reproduce:** Strength → Gym now → measure 'Quick workout' in the accessibility tree.
- **Source:** Gym Now hub text button
- **Evidence:** evidence/a11y/gym-now-hub.xml
- **Root cause:** Text button without minimum height.
- **Recommendation:** Apply the 48 dp minimum height used elsewhere (CoachSpace.Touch). (complexity: Small)
- **Regression test:** Touch-target assertion in the existing accessibility test.
- **Confidence:** High

### UX26-030 — A live recording cannot be discarded; an accidental Free run is saved and counted

- **Area / platform:** Run now / live recorder / Android (observed); shared recorder UI
- **Class / severity / priority:** Confirmed functional defect / Medium / P1
- **Expected:** A user who starts a recording by mistake can discard it, and a run with no distance is not counted as a training run.
- **Actual:** 'Free run' starts GPS recording with one tap. The Finish dialog offers only 'Save recorded run' or 'Keep recording'; nothing on the recorder discards. Saving gave a permanent 0.0 km, 2 min 39 s run. Progress then showed 'Running this week: 2 runs' and Home's 'Last run' became '0.0 km'. With UX26-002, the user has no way to remove it.
- **Reproduce:** Home → Run now → Free run (recording starts) → Finish → the only choices are Save or Keep recording → Save → Progress and Home.
- **Source:** Live recorder finish dialog; Progress this-week run count; Home 'Your training' card
- **Evidence:** screens e4-r2-02 to e4-r2-08
- **Root cause:** The recorder has no discard path, and run counts do not filter zero-distance sessions.
- **Recommendation:** Add 'Discard recording' (with confirmation) to the Finish dialog; optionally warn when saving a run under 100 m. Delivering UX26-002 (delete) also covers this case after the fact. (complexity: Small)
- **Regression test:** Instrumentation: start a Free run → Discard → no activity is stored; a run under 100 m prompts before saving.
- **Confidence:** High

### UX26-031 — 'Not feeling 100%?' opens last week's coaching review, with no fatigue or illness option

- **Area / platform:** Home → Log and adjust / Android (observed); shared
- **Class / severity / priority:** Usability friction / Low / P2
- **Expected:** 'Not feeling 100%? Adjust this week safely' lets the user say they are tired, ill or sore and offers a lighter version of this week.
- **Actual:** It opens 'Weekly coaching review — Week of 7 December 2026', which reported 0.0 km and '0 of 0 planned runs' (the prior week). The only actions are 'Keep original plan' and 'Report a training break'. A short-term 'feeling rough' adjustment is not offered.
- **Reproduce:** Hybrid profile with a programme → Home → Log and adjust → Not feeling 100%?
- **Source:** Home 'Log and adjust' entry; weekly coaching review screen
- **Evidence:** screens e4-r2-09-not-feeling, e4-r2-10-review-bottom
- **Root cause:** The entry reuses the weekly review, which reviews the last completed week.
- **Recommendation:** Either rename the entry to what it opens or add a short 'tired / unwell / sore' choice that lightens the next 1–3 days without a full training break. (complexity: Small (rename) to Medium (new adjustment))
- **Regression test:** UI test: the entry's destination matches its label.
- **Confidence:** High

### UX26-032 — Saved sets cannot be corrected or removed during a live strength workout

- **Area / platform:** Strength / live workout logging / Android (observed); shared
- **Class / severity / priority:** Usability friction / Medium / P2
- **Expected:** A user who mistypes a weight or reps can tap a saved set in the live workout to correct or remove it.
- **Actual:** Saved set rows show the values and an unlabelled check mark; tapping the row or the check does nothing. The only route to a correction is to finish the workout and edit it from history (two-level save: 'Save exercise' then 'Finish workout').
- **Reproduce:** Gym Now or planned workout → save a set → tap the saved row or its check mark.
- **Source:** Live strength workout set table; history editor
- **Evidence:** screens e4-s2 series, e4-s3 series, e4-s1-13-set-saved
- **Root cause:** The live set table renders saved sets as read-only.
- **Recommendation:** Make saved rows editable in place (same ⋮ 'Remove set' menu as the history editor) and label the check mark for accessibility. (complexity: Small to Medium)
- **Regression test:** UI test: edit and remove a saved set in a live workout; values propagate to the summary.
- **Confidence:** High

### UX26-033 — Single-implement exercises are labelled 'each' (e.g. Goblet Squat '10 each')

- **Area / platform:** Strength / set display wording / Android (observed); shared
- **Class / severity / priority:** Usability friction / Low / P3
- **Expected:** A one-dumbbell exercise reads '10 kg' (or '10 kg dumbbell'), because only one implement is held.
- **Actual:** The saved set, the workout summary ('Best 10 kg each × 8 reps') and history show '10 each' for Goblet Squat. Analytics are correct (volume 80 kg = 10 × 8), so only the wording misleads.
- **Reproduce:** Gym Now → Design a workout (dumbbells) → Goblet Squat → save 10 × 8.
- **Source:** SetDetailsPolicy.kt:177-183 (loadSuffix maps every EACH_IMPLEMENT basis to ' each'); StrengthSetFacts.kt singleImplement list
- **Evidence:** screens e4-s1-13-set-saved, e4-s1-17-saved, e4-b1-05-scroll
- **Root cause:** The suffix depends on the load basis, not on whether the exercise uses one implement.
- **Recommendation:** Suppress or reword the suffix for single-implement exercises. (complexity: Small)
- **Regression test:** Unit test: loadSuffix for goblet-squat is not ' each'.
- **Confidence:** High

### UX26-034 — Onboarding progress is lost if the user leaves the app; numeric baseline fields show a text keyboard

- **Area / platform:** Onboarding / running baseline / Android (observed); shared
- **Class / severity / priority:** Usability friction / Low / P3
- **Expected:** Partly completed onboarding resumes where the user left it; number fields open the numeric keypad.
- **Actual:** System Back during the baseline step closed the app, and relaunching restarted at 'Make today yours' with entries lost. The baseline km and runs fields opened the alphabetic keyboard. (Other numeric fields, such as treadmill distance and set kg, correctly show the numeric keypad.)
- **Reproduce:** Fresh install → Train for a race → baseline step → system Back → relaunch.
- **Source:** Onboarding host; baseline text fields
- **Evidence:** screens e4-r1 series
- **Root cause:** Onboarding state is not persisted across process exit; keyboardType not set on the baseline fields.
- **Recommendation:** Persist the in-progress onboarding draft; set KeyboardType.Decimal/Number on baseline fields. (complexity: Small)
- **Regression test:** UI test: relaunch resumes onboarding; field keyboard type.
- **Confidence:** Medium

## Previous findings: interactive reproduction

| Finding | Status | What the user sees | Evidence | Severity after review |
|---|---|---|---|---|
| PA26-001 | Reproduced | 'Full body · 4 exercises · about 20 min' and 'Arms · 4 exercises · about 20 min' equal the request; 4×2 sets with 1 min rest is about 12–15 min. | e2-gym-05, e2-gym-19 | Unchanged (Medium) |
| PA26-002 | Partially reproduced | Sessions look short of the request; the equipment wording shows for the Q-Rope case. A timed run was not measured. | e2-gym-05/06 | Unchanged (Medium) |
| PA26-003 | Reproduced | Q-Rope only → Bodyweight Squat, Push-Up, Prone Y Raise, Plank; 'No upper-body pulling exercise fits this selection'. | e2-gym-05/06 | Raise visibility: the user selected a puller and got none (Medium) |
| PA26-028 | Reproduced | Dumbbells + Arms: 'Find alternative to Hammer Curl' → 'No compatible alternative fits…' although Zottman Curl exists. Reproduced again in journey S1: Standing Single-Arm Staggered-Stance Dumbbell Row with dumbbells selected → 'No compatible alternative'. | e2-gym-19/20, e4-s1-09-replace | Unchanged (Medium); encountered in 2 of 2 replace attempts |
| PA26-009 | Reproduced | No climbing path in onboarding; Bouldering is 3 scrolls + 1 tap deep in Strength. | e1-hyb-01, e1-hyb-17, e2-boulder-01 | Unchanged (Medium) |
| PA26-008 | Reproduced | A saved bouldering session is absent from Calendar; Home has no climbing entry. Progress does integrate bouldering. | e2-cal-01/02, e2-prog-01 | Narrowed: Progress integration exists (Medium) |
| PA26-016 | Reproduced | Settings offers the JSON backup only; it points to 'Complete backup in Record a run'. | e3-settings-05/06 | Unchanged (Low) |
| PA26-025 | Not reproducible interactively in the audit window | Needs a completed race and a plan change the next day; the emulator date cannot be advanced safely without corrupting time-based state. Domain evidence from PA26 stands. | — | Unchanged (High) |
| PA26-026 | Not reproduced interactively | Needs a marathon plan regeneration close to race day. | — | Unchanged (Medium) |
| PA26-027 | Not reproduced interactively | Needs several weeks of light-dumbbell history. | — | Unchanged (Medium) |
| PA26-007 | Reproduced (by inspection of the UI) | Onboarding and Plan accept one race; there is no 'add another race' action. | e1-hyb-04, e2-plan-01 | Unchanged (Medium) |
| PA26-029 | Not reproduced | The weekly review needs a completed week of history. | — | Unchanged (Low) |
| F26-27 | Blocked by UX26-001 | Strength preparation does not render at all, so empty Quick preparation for arms-only cannot be observed. | e2-gym-21 | Superseded in practice by UX26-001 |
| F26-28 | Blocked by UX26-001 | As above for short, limited-equipment sessions. | e2-gym-26 | Superseded in practice by UX26-001 |
| PA26-005, 019, 023 | Not applicable (iOS) | No iOS simulator is available in this environment. | — | Unchanged |
| F-027 (inventory) | Corrected | Activity deletion is not available in the UI (see UX26-002). | e2-run-30/31 | Raised to a finding |
