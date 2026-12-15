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

## Settings, backup and restore (UI-executed)
- Settings groups: Training; Health and connected data; Reminders; Appearance and updates; Data and storage; Privacy/safety/licences · e3-settings-04
- **PA26-016 reproduced**: Settings → Data and storage offers the JSON backup only ("does not include detailed GPS routes… Use Complete backup in Record a run…"). The complete backup is not in Settings · e3-settings-05/06
- Export local backup → system file picker (Downloads, default name race-day-dreams-backup.json) → SAVE → snackbar "Backup saved to the file you selected. Keep it somewhere you trust." File 246,913 bytes written · e3-settings-07/08
- Restore: Choose backup → file → dialog "Replace local app data from this backup? The file is validated before changes are made…" → Validate and replace. No lasting confirmation was visible 8 s later (snackbar likely missed) · e3-settings-09/10
- After same-device restore: Progress overview still shows 1 run, 1 workout and 1 climbing session; the recorded run's route is still drawn (route samples were not removed by a JSON restore on the same device) · e2-prog-01, e3-restore-run-route
- Merge restore is not supported (stated honestly)

## Progress and Calendar (UI-executed)
- Progress Overview: Running / Strength training / Bouldering tabs, "this week" tiles for all three disciplines, reporting period chips 4 weeks / 12 weeks / 6 months / 1 year (bouldering **is** integrated in Progress) · e2-prog-01
- Progress Running: distance with honest comparison text "no earlier 4 weeks to compare", weekly trend Distance/Time/Pace · e2-prog-02
- Calendar List: Strength history + Recorded runs; **no bouldering session** in the Calendar although one was saved today (PA26-008 reproduced) · e2-cal-01/02
- Calendar shows the early-finished bodyweight workout as "Completed" while the summary called it "partially completed" (wording inconsistency, Low) · e2-cal-02
- Run list card headline pace is elapsed pace "7:28/km elapsed average pace" · e2-cal-02

## Plan tab (UI-executed)
- Header: Half Marathon · Week 1 of 18 · Foundation · Started 15 Dec 2026 · Race day 18 April 2027 · e2-plan-01
- **Race readiness verdict**: "Your plan can't prepare you to run a Half Marathon by race day. We don't have enough recent running history to plan distances, so every session is run/walk of up to 36 minutes." "Why and your options" lists: add recent running, choose a later race, build to 10K first, add a running day, or run/walk with professional advice (honest and actionable) · e2-plan-01/02
- **This verdict is shown only after the programme is created and only on the Plan tab**: onboarding's Review step (e1-hyb-09) and Home give no feasibility warning before "Create my programme" (new, Medium: expectation/discoverability). The same user sees "124 days Spring Half" countdown on Home as if on track
- Week 10 of 18 (15–21 Feb 2027): Easy 23 min ×2, Long run 27 min (key session) with 5 min warm-up and 6 min cool-down; Strength routine shown on Mon/Wed — **gym days do appear in Plan's week view** but not in Home's 7-day strip (refines the Home finding) · e2-plan-04/05
- Week view: "No session planned · Your day, your choice" for free days; Mobility this week section · e2-plan-05
- Week navigation with Previous/Next arrows works; tapping next 9 times needs 9 taps (no week picker) (Low)
- **Plan "Strength routine" has no content**: Plan week shows "Strength routine · View strength workout" on the onboarding gym days, while the Strength tab says "No strength programme". "View strength workout" opens a blank historical log form "Planned strength · 16 December 2026. Log what you actually did." pre-filled with **Back Squat** (a barbell lift for a user who never chose equipment) and a session date of **15 December** (today) instead of the planned 16th. The plan promises a strength session it cannot describe (new, Medium; related to the Home strip and Strength-tab findings — one root cause: onboarding gym days create placeholder plan entries but no strength programme) · e2-plan-06

## Programme workout "Full body 1" — live logging efficiency (published APK, 15 Dec 2026)

- Strength preparation absent again (3/3 strength workouts: bodyweight Gym Now, dumbbell arms Gym Now, programme Full body 1 with Back Squat). The per-exercise "Optional warm-up" expander shows no suggested sets even though the preference is "Show suggestions (Standard)" and the Gym Now preview promised "Optional preparation: Standard, about 2 min". Running preparation renders, so the defect is strength-only. Root cause not established; no end-to-end test covers coordinator → live strength preparation (instrumentation tests render PreparationSection in isolation). (e2-str-07/08, e2-str-20-bottom)
- First set: tap kg, type, tap reps, type, tap ✓ = 5 actions, 0 screen transitions, 2 mandatory fields. (e2-str-09/10)
- "Repeat · 60 × 5" pre-fills the next row; one more ✓ tap saves it = 2 actions per repeated set. (e2-str-11/12)
- Invalid kg input: the numeric keyboard accepts "-", "," and "." anywhere; "6034-." was accepted into the field and pressing ✓ silently did nothing — no error text, no field highlight (dump confirms no validation message). User-assisted recovery only. (e2-str-14)
- Correcting the value required clearing the field manually; backspace from a mid-field cursor left "60-34-." (keyboard/cursor behaviour, emulator AOSP keyboard).
- Pressing system Back with the keyboard closed leaves the live workout to Gym Now → "Planned workouts" with a "Full body 1 · 3 recorded sets · active — Continue workout / Discard unfinished workout" card. Data preserved; resumption one tap. Good. (e2-str-16, e2-str-17)
- After 3/3 target working sets the exercise does not advance; a 4th empty row is offered. No prompt to move to Bench Press.
- Drop set: toggle chip "Drop set" applies to the next saved row; 45 × 6 saved as set 4 labelled "Drop set". 1 extra tap. Clear and correct. (e2-str-18/19)
- Bottom of the exercise: Warm-up and effort (optional), optional rest timer (suggested 2 min 30 s), Optional warm-up, Exercise details, Pause workout, Finish and save workout, Discard unfinished workout. (e2-str-20)
- **Emulator power-off during the workout** (the host worker restarted; the emulator was cold-booted without a snapshot — equivalent to a device power loss): after reboot the Strength dashboard showed no sign of the unfinished workout; Gym Now showed "Full body 1 · 4 recorded sets · active · Recorded evidence is safe… any interruption is kept as a gap · Review unfinished workout". All 4 sets including the drop set were intact; state "Recovered" with a banner "Your saved sets are safe. Time while the workout was interrupted isn't counted." (strong data safety; resurfacing only in Gym Now) · e2-str-21..23
- The recovered banner uses the error-container (pink/red) colour for a reassuring message (Low, visual) · e2-str-23
- Exercise card reads "Exercise 1 of 4 · 4 of 3 working sets" after a drop set (drop set counted toward the target) · e2-str-23
- Finish early dialog → summary: 1 exercise, **4 working sets**, active 0:09:21, "Best 60 kg total × 5 reps", drop set row labelled · e2-str-25/26
- **Working-set count disagrees between screens for the same session**: summary "4 Working sets" (drop set counted) vs Strength dashboard history card "Back Squat · 3 working sets · 1,110 kg volume" (volume 1,110 = 60×5+60×5+60×4+45×6 includes the drop set). One screen counts the drop set as a working set, the other does not, while both include it in volume (new, Low/Medium analytics consistency) · e2-str-26, e2-str-28-history-3sets
- Optional mobility shortcut after a lower-body strength session opens "5-minute runner mobility" (Ankle rocks 8 each side, 1 of 4, illustration, tip, Back/Next) — good guided flow; title says "runner" after a gym session (Low wording) · e2-str-27

## Exercise library (UI-executed)
- Entry: Strength → scroll → More detail → Train → Exercises ("Search, favourite and manage"). Not reachable from Gym Now hub (Gym Now has no library entry) · e2-lib-01
- Library: search, muscle chips All/Chest/Back/Legs/Arms…, Filters, For you / Favourites / Recent, "A few useful starting points" with thumbnails, "In your programme" tag · e2-lib-01
- Search "RDL" → 3 matches (alias works) · "zottman" → Zottman Curl · "Q-Rope" → 14 · "rower" → Rowing machine · "carioca" → Carioca · "squatt" → **0 matches** with helpful empty-state text (no typo tolerance, Low) · e2-lib-search-*
- Rowing machine is labelled "Quads & Glutes · Conditioning" in the list (muscle label for a full-body conditioning machine; acceptable but narrow)
- After typing, the soft keyboard covers all but the first result; the keyboard's search action does not dismiss it (Low)

## Published APK artwork packaging (automated, actual artifact)
- The published 0.26 APK (29,576,214 bytes) contains 397 WebP resources (names obfuscated by resource shrinking). All **377/377** `guide_*.webp` files in the production source are present byte-for-byte in the APK (SHA-256 match). Combined with the previous audit's automated 382-entry catalogue sweep on the identical production source (`git diff 3ac6a252 -- app sharedDomain sharedUi` empty): 382 guides, 0 contradictions, 0 duplicate names, 0 alias collisions.
