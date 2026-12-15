"""Development-only data for the post-0.26 interactive product review.

Generates FINDINGS_REGISTER.md and FINDINGS_REGISTER.csv in
docs/post-0.26-interactive-product-review/. Not part of the application.
Run: python3 scripts/audit/review_findings.py
"""
import csv
import os

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "docs", "post-0.26-interactive-product-review")

COLS = ["ID", "Title", "Area", "Platform", "Classification", "Severity", "Priority",
        "Expected", "Actual", "Reproduction", "Source", "Evidence", "Root cause",
        "Recommendation", "Complexity", "Regression test", "Confidence"]

# New findings from interactive execution of the published 0.26.0-test1 APK.
NEW = [
    ["UX26-001", "Strength preparation never appears in live strength workouts",
     "Strength / workout preparation (0.26 headline feature)", "Android (observed); shared code", "Confirmed functional defect", "High", "P1",
     "With Settings → Preparation suggestions = Show suggestions (Standard), a started strength workout shows the collapsed Preparation section and per-exercise suggested warm-up sets, as the Gym Now preview promises (\"Optional preparation: Standard, about 2 min\").",
     "In 3 of 3 strength workouts (generated bodyweight full body; generated dumbbell arms; programme Full body 1 with Back Squat) no Preparation section rendered and every exercise's Optional warm-up said \"No warm-up sets are suggested … already prepared, or preparation is skipped or hidden\". Running preparation renders normally.",
     "Fresh hybrid profile → Strength → Create programme (barbell, rack, bench) → Gym Now → Start planned workout → Start early. Look above the exercise chips and open Optional warm-up.",
     "SharedGymWorkoutScreen.kt:172 (section requires state.preparation?.workoutKey == execution.id()); SharedGymNowCoordinator.kt:189-223 (catch-all sets preparation = null without logging); SharedGymWarmupGuidance.kt:55",
     "screens e2-gym-08, e2-gym-21, e2-gym-24, e2-gym-26, e2-str-07, e2-str-08, e2-str-20-bottom; evidence/observations.md",
     "Not established. The UI is consistent with GymNowState.preparation == null. The coordinator swallows any exception from refreshPreparation, so the published build gives no diagnostic. No test drives coordinator → live workout preparation end to end: app/src/androidTest/.../SharedGymNowCoordinatorTest.kt constructs the real coordinator but contains no preparation assertion, and the screenshot tests render PreparationSection from injected state.",
     "Reproduce in a debug build with logging in the catch block; fix the cause; add an end-to-end instrumentation test (start a planned workout and assert the section and a numeric ramp for Back Squat). Log rather than swallow preparation failures.",
     "Small–Medium (cause unknown)", "Instrumentation: start a generated and a programme workout with Standard preference; assert Preparation section and Back Squat ramp rows.", "Medium (3/3 on one emulator configuration, API 28; not checked on API 35/36 or a phone)"],
    ["UX26-002", "A recorded run cannot be deleted, and its distance and time cannot be corrected",
     "Running history / activity editing", "Android (UI); shared data layer", "Confirmed functional defect", "Medium", "P1",
     "A user can delete an accidental, test or junk recording and correct an obviously wrong distance or time, with the change reflected in weekly totals.",
     "The run detail offers shoe, RPE, notes and Save only. The only removal action in the UI is 'Remove uncounted local copy' for reviewed duplicates.",
     "Record a short GPS run → open it from Calendar → scroll the whole detail: no Delete and no distance/time edit.",
     "ActivityScreens.kt:120; SqliteActivities.kt:440-452",
     "screens e2-run-22, e2-run-30, e2-run-31",
     "No user-facing delete or core-field edit path exists for primary activities.",
     "Add Delete (with confirmation and undo) and a guarded edit of distance/time for manually entered or recorded runs; recompute week totals, PBs and shoe mileage.",
     "Medium", "Delete a recorded run: weekly distance, PBs, shoe distance and calendar all update; backup round trip.", "High. This corrects the previous inventory F-027, which was based on repository tests and not the UI."],
    ["UX26-003", "Race feasibility verdict appears only after the plan is created and only on Plan",
     "Running onboarding / Home", "Shared", "Usability friction", "Medium", "P2",
     "A user whose race cannot be prepared for in time is told before 'Create my programme', and Home reflects it.",
     "Onboarding Review and Home show no warning, and Home shows a normal '124 days Spring Half' countdown. Only Plan says 'Your plan can't prepare you to run a Half Marathon by race day … every session is run/walk of up to 36 minutes'.",
     "New user, no running history, Half Marathon in 18 weeks, 3 runs/week → Review → Create → compare Home with Plan.",
     "SharedTrainingPlanScreen.kt (readiness card); onboarding review",
     "screens e1-hyb-09, e1-hyb-12, e2-plan-01, e2-plan-02",
     "The readiness assessment is computed for the plan screen only.",
     "Show the same verdict and options on the Review step and as a Home card until the user acknowledges it.",
     "Small", "UI test: infeasible race → Review shows the verdict; Home shows the card.", "High"],
    ["UX26-004", "Onboarding gym days create 'Strength routine' placeholders that have no workout behind them",
     "Hybrid onboarding / Plan / Strength", "Shared", "Confirmed functional defect", "Medium", "P2",
     "Gym days chosen in onboarding either create a usable strength plan or are not presented as planned workouts.",
     "Plan shows 'Strength routine · View strength workout' on Mon/Wed, while Strength says 'No strength programme'. 'View strength workout' opens a blank past-workout form ('Planned strength · 16 December 2026') pre-filled with Back Squat and dated the 15th. Home's 7-day strip and TalkBack text call the gym day a 'rest day'.",
     "Hybrid onboarding with gym Mon/Wed → Plan → week view → Strength routine → View strength workout.",
     "CalendarData.kt:112,225; SharedTrainingPlanScreen.kt:587; SharedActivityCalendarScreen.kt:85",
     "screens e1-hyb-11, e1-hyb-15, e2-plan-04, e2-plan-05, e2-plan-06",
     "Onboarding stores gym-day placeholders, but no programme is generated from them.",
     "Offer 'Create a strength programme for these days' from the placeholder (pre-filled days), or generate a starter programme. Do not open a back-dated log form. Include gym days in the Home strip.",
     "Medium", "Hybrid onboarding → placeholder leads to programme creation; Home strip marks gym days.", "High"],
    ["UX26-005", "Interrupted sessions are not resurfaced on Home after process death or power loss",
     "Recording recovery (run, climbing, strength)", "Android", "Discoverability issue", "Low", "P2",
     "After a crash or reboot, Home tells the user that an unfinished run, climbing session or workout is waiting.",
     "Data is kept in every case, but Home and the Strength dashboard give no hint. The recovery card is shown only inside Live Coach (run), Bouldering (climb) or Gym Now (strength).",
     "Start a run, climb or workout → kill -9 or cold-boot the device → relaunch.",
     "Home screen composition; RecordingStore recovery summary",
     "screens e2-run-18..21, e2-boulder-05/06, e2-str-21/22",
     "The recovery state is read only by each discipline's own screen.",
     "Add one Home banner 'Unfinished run/workout/session: Review'.",
     "Small", "Instrumentation: create an unfinished draft for each type → Home shows the banner.", "High"],
    ["UX26-006", "Run detail is very long, text-heavy and shows sections that do not apply",
     "Running history / run detail", "Shared", "Usability friction", "Medium", "P2",
     "The key result (distance, time, pace, route, splits) is at the top; methodology text is collapsible; irrelevant cards are hidden.",
     "About 20 screen-heights of content for a 0.6 km run, including 'Long-run durability: insufficient detailed run data' and several disclaimers.",
     "Record or recover a short run → open its detail → scroll to the end.",
     "SharedRunDurabilityCard.kt:24 and the run detail composition",
     "screens e2-run-22..31",
     "Every analysis card is rendered regardless of relevance.",
     "Hide cards that do not apply (durability on non-long runs); collapse methodology; keep a summary-first layout.",
     "Small–Medium", "Screenshot test: short easy run detail fits key metrics on the first screen.", "High"],
    ["UX26-007", "Headline pace is elapsed pace, not moving pace",
     "Run detail / calendar list", "Shared", "Usability friction", "Low", "P3",
     "The headline pace matches what runners and competitors show (moving pace), with elapsed pace secondary.",
     "Headline '7:28/km elapsed average pace' for a run whose moving pace was about 6:06/km. It is explained in small text.",
     "Record with a pause → compare the headline with moving time.", "Run summary formatting", "screens e2-run-22, e2-cal-02",
     "Deliberate choice of elapsed pace.", "Show moving pace as the headline when a pause exists, or both, clearly labelled.", "Small", "Unit test of the summary label with a paused run.", "High"],
    ["UX26-008", "'Precise location is needed' stays on screen during recording after permission was granted",
     "GPS recording", "Android", "Confirmed functional defect", "Low", "P3",
     "The message disappears once permission is granted and recording starts.",
     "The denial message stays next to 'GPS ready' for the whole run.",
     "Deny location → tap Start again → Allow → record.",
     "RecordingScreen.kt:17-19,35 (`recovery` is set on denial and never cleared on grant)",
     "screens e2-run-11..16", "State not reset on success.", "Clear `recovery` when the permission result grants fine location.", "Small", "Compose test: deny then grant → message hidden.", "High (root cause confirmed in source)"],
    ["UX26-009", "Location-permission denial message is shown below the fold",
     "GPS recording", "Android", "Usability friction", "Low", "P3",
     "After denial, the explanation and the alternative (treadmill log) are visible without scrolling.",
     "The only message sits at the very bottom of the screen; the visible part looks unchanged.",
     "Start GPS recording → Deny.", "RecordingScreen.kt", "screens e2-run-08, e2-run-09",
     "The message slot is at the end of the column.", "Show a snackbar or a top banner.", "Small", "UI test after denial: the message is displayed on screen.", "High"],
    ["UX26-010", "Warm-up countdown shown as '282 sec remaining'",
     "Live run guidance", "Shared", "Visual inconsistency", "Low", "P3",
     "Shown as 4:42 remaining.", "Raw seconds.", "Start a planned run with a warm-up step.",
     "SharedActiveRunPanel.kt:692", "screen e2-run-11", "The formatter uses seconds.", "Use the shared m:ss formatter.", "Small", "Unit test of the label.", "High"],
    ["UX26-011", "An invalid weight entry is rejected silently",
     "Live strength logging", "Shared", "Usability friction", "Low", "P2",
     "An invalid value is highlighted and explained.",
     "The numeric keyboard allows '-', ',' and '.' anywhere. With '6034-.' the ✓ button does nothing and no message appears.",
     "Live workout → type 60, then -. in the kg field → ✓.", "Shared gym set row input", "screen e2-str-14",
     "The parser rejects the value without feedback.", "Show inline error text and disable ✓ with a reason; filter input to one decimal separator.", "Small", "Compose test: invalid load shows the error and nothing is saved.", "High"],
    ["UX26-012", "The working-set count for one session differs between the summary and Strength history",
     "Strength analytics consistency", "Shared", "Data consistency defect", "Low", "P2",
     "The same session reports the same working-set count everywhere.",
     "Summary: '4 working sets' (drop set counted); Strength dashboard: 'Back Squat · 3 working sets · 1,110 kg volume', where the volume includes the drop set. The live card read '4 of 3 working sets'.",
     "Log 3 sets + 1 drop set → finish → compare the summary with the Strength dashboard history card.",
     "SharedGymWorkoutScreen.kt (summary); Strength dashboard history card", "screens e2-str-23, e2-str-26, e2-str-28-history-3sets",
     "Different definitions of 'working set' for drop sets in two presenters.",
     "Pick one rule (count a drop set as a stage of its parent set, or as a set) and use it in every presenter; show 'incl. 1 drop set'.", "Small", "Presenter test: one session with a drop set → identical counts on the summary, dashboard and Progress.", "High"],
    ["UX26-013", "An early-finished workout is labelled 'Completed' in Calendar",
     "Calendar", "Shared", "Visual inconsistency", "Low", "P3",
     "Calendar says 'Partially completed', like the summary.", "'Completed'.", "Finish a workout early → Calendar.", "CalendarData.kt",
     "screen e2-cal-02", "Calendar does not read the partial status.", "Use the partial-completion status.", "Small", "Calendar entry test.", "High"],
    ["UX26-014", "'Done' on a generated workout summary returns to the same preview with 'Start this workout now'",
     "Gym Now", "Shared", "Usability friction", "Low", "P3",
     "Done returns to Strength or Home.", "It returns to the preview, so it is easy to start a duplicate.",
     "Design a workout for me → do it → Done.", "Gym Now navigation", "screen e2-gym-17", "The back stack keeps the preview.", "Pop to the Gym Now hub or show the preview as completed.", "Small", "Navigation test.", "High"],
    ["UX26-015", "The live workout neither advances after the target sets nor shows the exercise illustration",
     "Live strength logging", "Shared", "Usability friction", "Low", "P3",
     "After the prescribed sets, a 'Next: Bench Press' affordance appears; the card shows the exercise thumbnail.",
     "A further empty set row appears; the card uses a generic dumbbell glyph.", "Complete 3/3 sets in a programme workout.", "SharedGymWorkoutScreen.kt",
     "screens e2-gym-12, e2-str-15, e2-str-17", "Not designed.", "Add a next-exercise button when the target is met; reuse the guide thumbnail.", "Small", "UI test after the target sets.", "High"],
    ["UX26-016", "Quick, Standard and Extended running preparation all show '1 min' for beginners",
     "Running preparation", "Shared", "Usability friction", "Low", "P3",
     "Either the modes differ or the user is told why they are the same.",
     "Three chips with identical durations; the choice looks meaningless (documented intentional behaviour F26-25).",
     "Beginner easy run → Optional preparation.", "Running preparation policy", "screen e2-run-02",
     "Intentional safety cap for beginners.", "Collapse to one option with 'Kept gentle while you build up', or explain on the chips.", "Small", "UI test for a beginner: a single option is shown.", "High"],
    ["UX26-017", "Guide header calls a mobility drill 'STRENGTH EXERCISE'; the illustration is not on the first tab",
     "Exercise guide", "Shared", "Visual inconsistency", "Low", "P3",
     "The label matches the exercise type; the illustration is visible on open.",
     "Half-Kneeling Ankle Rock shows 'STRENGTH EXERCISE'; the artwork and muscle map are on 'How to do it'.",
     "Running preparation → Guide.", "Shared exercise guide header", "screens e2-run-04, e2-run-05", "Fixed header label.", "Use the category (Mobility/Activation); show the thumbnail on Overview.", "Small", "Screenshot test.", "High"],
    ["UX26-018", "Exercise search has no typo tolerance, and the keyboard hides the results",
     "Exercise library", "Shared", "Usability friction", "Low", "P3",
     "'squatt' finds squats; results stay visible.",
     "0 matches (with helpful text); after typing, the keyboard covers all but the first result and the search action does not dismiss it.",
     "Library → search 'squatt'.", "SharedExerciseBrowseScreen.kt", "screens e2-lib-search-*", "Exact substring/alias matching only.",
     "Add simple fuzzy matching (edit distance 1–2); hide the keyboard on the search action.", "Small", "Search unit test with typos.", "High"],
    ["UX26-019", "Onboarding shows 'Performance-focused training' to a user with no history",
     "Onboarding", "Shared", "Usability friction", "Low", "P3",
     "The heading reflects the user's state.", "The heading reads like an assignment; the details then say it is not supported yet.",
     "New user → baseline step.", "Onboarding baseline step", "screen e1-hyb-02-status-why", "Heading text.", "Change to neutral wording.", "Small", "Screenshot test.", "High"],
    ["UX26-020", "The 'no warm-up sets' message lists three possible causes instead of the real one",
     "Strength preparation", "Shared", "Usability friction", "Low", "P3",
     "One specific reason.", "'already prepared, or preparation is skipped or hidden'.", "Any live strength workout (see UX26-001).",
     "SharedGymWarmupGuidance.kt:55", "screen e2-gym-14", "A generic fallback for sets == null.", "Pass the actual reason to the guidance.", "Small", "Unit test per reason.", "High"],
    ["UX26-021", "Programme preview appears below the fold, and 'Move this session to' offers the same date",
     "Strength programme creation", "Shared", "Usability friction", "Low", "P3",
     "The preview scrolls into view; the move picker excludes the current date.",
     "No auto-scroll; the move option lists 16 December for a session on 16 December.", "Create programme → Generate; open tomorrow's session.",
     "Programme wizard and session sheet", "screens e2-prog-create-05..09", "Layout and date list.", "Scroll to the preview; filter the current date.", "Small", "UI test.", "Medium"],
    ["UX26-022", "Restore gives no lasting confirmation",
     "Backup and restore", "Android", "Usability friction", "Low", "P3",
     "After 'Validate and replace', a persistent confirmation shows what was restored.",
     "No confirmation was visible 8 s later (a snackbar may have been missed).", "Settings → Restore → choose the file → Validate and replace.",
     "Settings data section", "screens e3-settings-09, e3-settings-10", "Transient feedback only.", "Show a result dialog with counts (runs, workouts, sessions).", "Small", "UI test.", "Medium"],
    ["UX26-023", "Minor wording and colour mismatches in strength recovery and mobility",
     "Strength", "Shared", "Visual inconsistency", "Low", "P3",
     "Reassuring messages use neutral or positive colours; a mobility routine offered after a gym session is not titled 'runner'.",
     "The 'Your saved sets are safe' banner uses the error colour; after a squat session the shortcut opens '5-minute runner mobility'.",
     "Recover a workout; finish → Optional mobility.", "Shared gym recovery banner; mobility routine titles", "screens e2-str-23, e2-str-27",
     "Colour role and title reuse.", "Use the secondary container colour; give the routine a neutral title.", "Small", "Screenshot test.", "High"],
    ["UX26-024", "Equipment chip wording and state are inconsistent",
     "Gym Now / programme wizard", "Shared", "Visual inconsistency", "Low", "P3",
     "The same equipment names and casing everywhere; a chip's state matches the summary.",
     "The wizard uses lower-case names, Gym Now uses title case; deselecting the only chip 'Bodyweight' shows it unselected while the summary says 'Bodyweight only'.",
     "Compare the programme wizard with the Gym Now designer.", "Equipment chip components", "screens e2-gym-04, e2-prog-create-03", "Two label sources.", "Share one label source; keep the implicit chip visibly selected.", "Small", "Screenshot test.", "High"],
    ["UX26-025", "A one-attempt climb defaults to 'Sent', not 'Flash'",
     "Bouldering logging", "Shared", "Usability friction", "Low", "P3",
     "With 1 attempt, the default outcome is Flash.", "'Sent' (the user can change it).", "Add problem → keep 1 attempt.", "Bouldering problem sheet", "screen e2-boulder-04",
     "The default is fixed.", "Default to Flash when attempts = 1.", "Small", "Unit test.", "High"],
    ["UX26-026", "The exercise library is hard to reach",
     "Exercise library", "Shared", "Discoverability issue", "Low", "P3",
     "The library is one tap from Strength and reachable from Gym Now.",
     "Strength → scroll → More detail → Train → Exercises. No entry in the Gym Now hub.", "Look for the library from Strength and Gym Now.", "Strength dashboard More detail list", "screens e2-lib-01, e2-str-28-history-3sets",
     "Placed in a secondary list.", "Add a top-level 'Exercises' shortcut beside Gym programme.", "Small", "Navigation test.", "High"],
]

# Previous PA26 findings: interactive reproduction status.
PREVIOUS = [
    ["PA26-001", "Reproduced", "'Full body · 4 exercises · about 20 min' and 'Arms · 4 exercises · about 20 min' equal the request; 4×2 sets with 1 min rest is about 12–15 min.", "e2-gym-05, e2-gym-19", "Unchanged (Medium)"],
    ["PA26-002", "Partially reproduced", "Sessions look short of the request; the equipment wording shows for the Q-Rope case. A timed run was not measured.", "e2-gym-05/06", "Unchanged (Medium)"],
    ["PA26-003", "Reproduced", "Q-Rope only → Bodyweight Squat, Push-Up, Prone Y Raise, Plank; 'No upper-body pulling exercise fits this selection'.", "e2-gym-05/06", "Raise visibility: the user selected a puller and got none (Medium)"],
    ["PA26-028", "Reproduced", "Dumbbells + Arms: 'Find alternative to Hammer Curl' → 'No compatible alternative fits…' although Zottman Curl exists.", "e2-gym-19/20", "Unchanged (Medium)"],
    ["PA26-009", "Reproduced", "No climbing path in onboarding; Bouldering is 3 scrolls + 1 tap deep in Strength.", "e1-hyb-01, e1-hyb-17, e2-boulder-01", "Unchanged (Medium)"],
    ["PA26-008", "Reproduced", "A saved bouldering session is absent from Calendar; Home has no climbing entry. Progress does integrate bouldering.", "e2-cal-01/02, e2-prog-01", "Narrowed: Progress integration exists (Medium)"],
    ["PA26-016", "Reproduced", "Settings offers the JSON backup only; it points to 'Complete backup in Record a run'.", "e3-settings-05/06", "Unchanged (Low)"],
    ["PA26-025", "Not reproducible interactively in the audit window", "Needs a completed race and a plan change the next day; the emulator date cannot be advanced safely without corrupting time-based state. Domain evidence from PA26 stands.", "—", "Unchanged (High)"],
    ["PA26-026", "Not reproduced interactively", "Needs a marathon plan regeneration close to race day.", "—", "Unchanged (Medium)"],
    ["PA26-027", "Not reproduced interactively", "Needs several weeks of light-dumbbell history.", "—", "Unchanged (Medium)"],
    ["PA26-007", "Reproduced (by inspection of the UI)", "Onboarding and Plan accept one race; there is no 'add another race' action.", "e1-hyb-04, e2-plan-01", "Unchanged (Medium)"],
    ["PA26-029", "Not reproduced", "The weekly review needs a completed week of history.", "—", "Unchanged (Low)"],
    ["F26-27", "Blocked by UX26-001", "Strength preparation does not render at all, so empty Quick preparation for arms-only cannot be observed.", "e2-gym-21", "Superseded in practice by UX26-001"],
    ["F26-28", "Blocked by UX26-001", "As above for short, limited-equipment sessions.", "e2-gym-26", "Superseded in practice by UX26-001"],
    ["PA26-005, 019, 023", "Not applicable (iOS)", "No iOS simulator is available in this environment.", "—", "Unchanged"],
    ["F-027 (inventory)", "Corrected", "Activity deletion is not available in the UI (see UX26-002).", "e2-run-30/31", "Raised to a finding"],
]


def write():
    os.makedirs(OUT, exist_ok=True)
    with open(os.path.join(OUT, "FINDINGS_REGISTER.csv"), "w", newline="") as f:
        w = csv.writer(f)
        w.writerow(COLS)
        w.writerows(NEW)
    sev = {}
    for r in NEW:
        sev[r[5]] = sev.get(r[5], 0) + 1
    lines = ["# Findings register — interactive product review", "",
             "Source: interactive execution of the published **0.26.0-test1 / 39** APK on an Android API 28 emulator "
             "(see EMULATOR_ENVIRONMENT.md). Previous PA26 identifiers are kept; new findings use **UX26-###**. "
             "The CSV next to this file has every field.", "",
             "Severity counts (new findings): " + ", ".join(f"{k} {v}" for k, v in sorted(sev.items())), "",
             "## New findings", "",
             "| ID | Title | Class | Severity | Priority | Confidence |", "|---|---|---|---|---|---|"]
    for r in NEW:
        lines.append(f"| {r[0]} | {r[1]} | {r[4]} | {r[5]} | {r[6]} | {r[16]} |")
    lines += ["", "## Details", ""]
    for r in NEW:
        lines += [f"### {r[0]} — {r[1]}", "",
                  f"- **Area / platform:** {r[2]} / {r[3]}",
                  f"- **Class / severity / priority:** {r[4]} / {r[5]} / {r[6]}",
                  f"- **Expected:** {r[7]}", f"- **Actual:** {r[8]}", f"- **Reproduce:** {r[9]}",
                  f"- **Source:** {r[10]}", f"- **Evidence:** {r[11]}", f"- **Root cause:** {r[12]}",
                  f"- **Recommendation:** {r[13]} (complexity: {r[14]})",
                  f"- **Regression test:** {r[15]}", f"- **Confidence:** {r[16]}", ""]
    lines += ["## Previous findings: interactive reproduction", "",
              "| Finding | Status | What the user sees | Evidence | Severity after review |", "|---|---|---|---|---|"]
    for r in PREVIOUS:
        lines.append("| " + " | ".join(r) + " |")
    with open(os.path.join(OUT, "FINDINGS_REGISTER.md"), "w") as f:
        f.write("\n".join(lines) + "\n")


if __name__ == "__main__":
    write()
