# Interactive observations log (E1–E4)

Raw, dated observations taken from the published 0.26.0-test1 APK on emulator-5554 (API 28, TCG).
Each line: screen/flow · observation · screenshot. Classified later in FINDINGS_REGISTER / STRENGTHS_REGISTER.

## Profile HYB (Running + strength, Half Marathon "Spring Half" 18 Apr 2027, Finish, 3 runs Tue/Thu/Sat, gym Mon/Wed) — created through UI
- Starting path · four choices, no bouldering/climbing path (PA26-009 reproduced) · e1-hyb-01 / e0 shots
- Baseline step · "Performance-focused training" heading shown for a user with no history; the details explain it is *not yet supported*. Headline reads like an assignment → confusing wording (new, Low) · e1-hyb-02-status-why
- Baseline step · thresholds explicitly labelled "transparent product heuristics, not universal training rules" (strength: honest coaching copy) · e1-hyb-02
- Goal step · race name + platform date picker work; date picker opens on tomorrow, earlier dates disabled · e1-hyb-04/05
- Approach step · Finish / Target Time / Maximum Performance + "What do these mean?" + strategy "Distance First" · e1-hyb-06
- Week step · runs-per-week dropdown, running days and gym days grids, "Running and gym training can share a day" · e1-hyb-08
- Review · clear plain-language summary of all choices · e1-hyb-09
- Home · Today's run Easy 15 min Light; Start with Live Coach; next 7 days shows 3 runs, **gym days (Mon 21) are not marked** in the 7-day strip although the profile has gym Mon/Wed · e1-hyb-10/11
- Home · Coming up: Thu Easy 15 min, **Sat "Long run" 15 min** — long run equals the easy run in week 1 for a no-history half-marathon user (conservative low-confidence start; label "Long run" for 15 min may read oddly) · e1-hyb-11
- Home · race countdown card "124 days Spring Half", Run now / Gym now shortcuts, "How am I doing? Still learning your training 0/0" · e1-hyb-12
- Home · "Log and adjust" offers Log strength / Add weight / Not feeling 100% / Review running baseline; no bouldering entry on Home · e1-hyb-14
- Home (TalkBack descriptions) · Monday 21 Dec is announced "rest day, nothing scheduled" although Monday is a selected gym day; gym days never appear in the 7-day strip · e1-hyb-11, dump after e2-boulder-05
- Strength · onboarding gym days Mon/Wed do **not** create a strength programme; Strength shows "No strength programme" + Create programme. Gym-day selection has no visible effect on Strength · e1-hyb-15
- Strength · bouldering reachable only at Strength → scroll ×3 → More detail → Bouldering (PA26-009 reproduced: 3 scrolls + 1 tap from Strength tab, absent from Home and starting path) · e1-hyb-17, e2-boulder-01

## Bouldering live session (UI-executed)
- Live session screen: timer, Attempts/Sends/Flashes, Add problem, Finish and review · e2-boulder-02
- Add problem sheet: V-scale/Font toggle, VB–V17 grid, attempts stepper, Flash/Sent/Not sent, Save. Logging a problem = 3 taps minimum (Add, grade, Save) + (attempts−1) taps · e2-boulder-03
- Logged V2 (1 attempt, default "Sent"), V3 (3 attempts, Sent), V4 (5 attempts, Not sent) → totals 9/2/0 correct · e2-boulder-04
- Default outcome is "Sent" even at 1 attempt; a 1-attempt send is recorded as Sent rather than Flash unless the user changes it (minor semantics/UX; user can choose Flash) · e2-boulder-04
- Process kill (am kill + force-stop) mid-session → relaunch opens Home with **no indication of the unsaved climbing session**; the Bouldering screen shows "Unsaved session · In progress… · 3 problems · Resume session" and the draft is intact (draft persistence: strength; resurfacing: weak) · e2-boulder-05/06
- Finish and review: date with earlier/later day, climbing time pre-filled 5 min (elapsed), location optional, problem list; Save session → confirmation "Bouldering session saved." with summary · e2-boulder-07/08

## Gym Now — Design a workout for me (UI-executed)
- Gym Now hub: Start open workout / Start planned workout / Design a workout for me / Quick workout. "Start planned workout" is offered although no programme exists (check result) · e2-gym-01
- Designer: time 20/30/45/60/75, 20 equipment chips incl. Endless rope machine, **Q-Rope**, Medicine ball, Weight plate, **Rowing machine**; focus, muscle groups, goal, experience, advanced preferences · e2-gym-02/03
- **PA26-003 reproduced**: equipment = Q-Rope only (Bodyweight deselected), 20 min, Full body, General fitness, Beginner → workout is Bodyweight Squat, Push-Up, Prone Y Raise, Plank (all "Equipment: Bodyweight"), and the screen says "No upper-body pulling exercise fits this selection" although the Q-Rope is a pulling device and has catalogue exercises · e2-gym-05/06
- **PA26-001 reproduced**: header "4 exercises · about 20 min" equals the requested time; 4 × 2 sets with 1 min rest is ≈ 12–15 min of work · e2-gym-05
- Alternatives (bodyweight): "Find alternative to Prone Y Raise" → one alternative (Scapular Push-Up) with honest explanation "Previous loads do not transfer" · e2-gym-07
- Equipment chip deselection: tapping "Bodyweight" when it is the only chip switches the label to "No equipment / Bodyweight only" — but the chip itself displays unselected while the summary says bodyweight only (minor state-label ambiguity) · e2-gym-04

## Live strength workout (UI-executed, bodyweight session from the designer)
- Start: header timer, exercise chips, target "2 × 8–12 reps · RPE 5–8/10", Swap exercise, "Equipment busy?" · e2-gym-08
- Logging cost: first set = tap reps field + type + tap ✓ (3 actions). "Repeat · ×10" pre-fills the next set, which still needs ✓ (2 taps per repeated set). Moving to next exercise = 1 tap on chip (no auto-advance after target sets; an extra empty set 3 row appears) · e2-gym-09..12
- Exercise card icon is a generic dumbbell glyph even for Push-Up/Squat (the illustration is not shown in the live card) · e2-gym-12
- Per-exercise "Optional warm-up": for Push-Up says "No warm-up sets are suggested… it follows a movement you have already prepared, **or** preparation is skipped **or** hidden" — the message lists three possible causes instead of the actual one (UX wording) · e2-gym-14
- Warm-up rule text "Warm-up sets do not count as working sets, PBs, volume or progression evidence" (strength: clear analytics semantics) · e2-gym-14
- Finish with unrecorded prescribed sets → dialog "Finish this workout early? … marked as partially completed. Your original prescription is retained." Keep training / Finish early and save (strength: safe partial save) · e2-gym-15
- Summary: 2 exercises, 3 working sets, 0:05:33 active, per-exercise "Best" values, "You can edit this workout later", Optional 5-minute mobility routine, Done · e2-gym-16
- Uiautomator cannot dump while the live workout clock ticks with the keyboard open (tooling limitation; coordinate taps used)
- After Done on the summary, the app returns to the same suggested-workout preview with 'Start this workout now' again (not to Strength/Home) — easy to start a duplicate session · e2-gym-17
- **PA26-028 reproduced**: Dumbbells + Arms, 20 min → Dumbbell Overhead Extension, Hammer Curl, Dumbbell Curl, …; 'Find alternative to Hammer Curl' → 'No compatible alternative fits the chosen equipment and target.' although the catalogue has other dumbbell curl variants (e.g. Zottman, concentration, incline curls) · e2-gym-19/20
- PA26-001 again: 'Arms · 4 exercises · about 20 min' (= requested) · e2-gym-19
- **Preparation section absent from live Gym Now workouts (new, UX26 candidate)**: in both generated workouts (bodyweight full body; dumbbell arms) the 0.26 collapsed "Preparation" section never appears above the exercise chips, although Settings → Training → Preparation suggestions = "Show suggestions (Standard)" (e3-settings-03) and the preview promised "Optional preparation: Standard, about 2 min … You can change or skip it once you start" (e2-gym-19). The first exercise's "Optional warm-up" shows the `sets == null` text. Both are consistent with `GymNowState.preparation == null`. Source: `SharedGymWorkoutScreen.kt:172` renders the section only when `state.preparation?.workoutKey == execution.id()`; `SharedGymNowCoordinator.kt:216-222` catches every exception from `refreshPreparation` and sets preparation = null with no log, so the published build gives no diagnostic. Root cause **not established**. Observed 2/2 generated workouts on the API 28 emulator · e2-gym-08, e2-gym-21, e2-gym-24, e2-gym-26

## Running preparation and guides (UI-executed)
- Planned Easy run details: "Before you run" (+), Start with Live Coach, collapsed "Optional preparation · Standard · 1 min · Not started", "View optional cool-down" · e2-run-01
- **Running preparation renders** (so the missing preparation above is strength-specific) · e2-run-02
- Beginner: Quick · 1 min, Standard · 1 min, Extended · 1 min, Skip — three mode chips with identical durations; F26-25 behaviour (intentional) but on screen the choice looks meaningless (UX friction, Low) · e2-run-02
- Content: Ankle rocks 8 each side + Guide link; disclaimer "not a medical assessment or a guarantee against injury"; "Kept gentle while you build up"; "Your workout begins with its own warm-up segment… No extra jog is added, so no running is counted twice" (strength: transparent accounting) · e2-run-03
- Guide link opens Half-Kneeling Ankle Rock; header label says "STRENGTH EXERCISE" for a mobility drill (minor terminology); the Overview tab has no illustration — the artwork and muscle map are on "How to do it" (discoverability, Low) · e2-run-04/05
- Illustration quality on device is high and consistent with the athlete style · e2-run-05

## GPS recording (UI-executed with `adb emu geo fix` synthetic route — NOT physical GPS evidence)
- Route: straight line northwards, one fix every 2 s, 6 m per fix (≈ 5:33/km)
- Live Coach entry: "Ready for your workout", Start GPS recording, battery-optimisation explanation with Allow / Not now (clear, honest) · e2-run-06
- Permission **deny**: no crash; the only message ("Precise location is needed to record genuine distance. Other features remain available.") is at the very bottom of the screen, below the fold; a treadmill-log alternative is offered · e2-run-08/09
- Second request shows "Don't ask again"; Allow → recording starts · e2-run-10
- **Stale message**: after permission was granted, "Precise location is needed…" stays visible on the live run screen next to "GPS ready" for the whole recording (new, Low) · e2-run-11..16
- Warm-up step countdown shown as "282 sec remaining" rather than minutes:seconds (Low) · e2-run-11
- Distance 0.17 km after 29 fixes (expected 0.174) and pace 5:34/km (expected 5:33): correct · e2-run-12
- Pause: banner "Recording is paused. Active time stops until you resume; elapsed time keeps counting"; distance frozen while the feed kept moving ~160 m; resume did **not** add the paused movement (correct) · e2-run-13/14
- Background (HOME for 40 s): ongoing notification "Recording your run … PAUSE" action; distance continued correctly (0.31 → 0.58 km for 45 fixes = 270 m) · e2-run-16/17
- **Process kill** (`kill -9` while recording): the process restarted; relaunch opens Home with **no indication** of the interrupted run (same pattern as bouldering). Opening Start with Live Coach shows "Your recorded portion is safe · Retained elapsed 0:04:28 · Active 0:03:39 · 216 GPS observations… GPS will not restart automatically" with Recover recorded portion / Discard (strong data safety, weak resurfacing) · e2-run-18..21
- Recovered run detail: 0.6 km (expected ≈ 0.58), elapsed 0:04:28, moving 0:03:39; **headline pace is elapsed pace 7:28/km** (moving pace would be 6:06/km) — explained in small text, differs from most competitors (Low) · e2-run-22
- Route drawing: start/finish, direction arrow, explicit pause gap left blank (not joined): correct · e2-run-23
- Run detail is very long (≈ 20 scrolls) and text-heavy: multiple methodology disclaimers, "Long-run durability: insufficient detailed run data" shown for a 0.6 km easy run, splits section explaining why splits are unavailable (UX density, Medium) · e2-run-24..31
- Dream Route Tokyo: 0.60 km of 42.20 km, 1% complete, landmarks, attribution (delightful, offline) · e2-run-26
- Completion assessment: "You completed less than prescribed. That is useful evidence, not a failure." (supportive tone) · e2-run-28
- End of detail: shoe assignment, RPE 0–10, notes, Save. **No delete action and no edit of distance/time** for a recorded run. Source confirms: the only UI removal paths are "Remove uncounted local copy" for reviewed duplicates (`ActivityScreens.kt:120`, `SqliteActivities.kt:440-452`). An accidental or junk recording cannot be removed by the user (new, Medium; corrects previous inventory F-027 "Activity editing and deletion — Executed", which was based on repository tests, not the UI) · e2-run-30/31
- Not executable on the emulator: poor-accuracy fixes, delayed batches and stationary drift (`geo fix` cannot set horizontal accuracy or batch delivery); screen lock was not simulated beyond HOME/background
