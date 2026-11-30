# UI Redesign v2 handoff

**Claude has taken over the redesign. Checkpoints A (review and shared foundations) and B (Strength and gym polish) are implemented. The owner visual review gate is at checkpoint B Strength.** The redesign uses `feature/rdd-ui-v2`, based on published main `ce2efe6806caca0eeb26530f1edc20e1b31944ac` (0.17.0-test1 / 30). Keep subsequent pieces on this branch in one development session. The branch has no PR.

## Eight-piece roadmap

The owner approved Pieces 1–5. The archive defines screen patterns without listing a numbered roadmap. The remaining sequence is proposed for review. Each later piece requires explicit approval.

| Piece | Focus | Expected checkpoint |
| --- | --- | --- |
| 1 | Design foundations | Completed. Publish the original six concepts, benchmark, mandatory standards and recovery notes. |
| 2 | Themes and shared components | Give Progress its own portable accent, update the default identities, and refine shared component layout and states. |
| 3 | Strength experience | Refine historical and planned logging, Gym Now, previous performance, draft and saved sets, exercise replacement context and workout review. |
| 4 | Running and Today | Refine live recording metrics, state and controls, Today, preparation, treadmill entry and recorded run review. |
| 5 | Bouldering | Refine grade, attempt, outcome and session logging, with scannable recent climbs. |
| 6 | Progress | Refine trends, comparisons and drill-downs across the supported disciplines. Preserve metric definitions and data sources. |
| 7 | Supporting flows | Refine workout generation, Exercise Library, Settings and diagnostics within the approved scope. |
| 8 | Integration and visual acceptance | Review consistency, accessibility and functional regressions across pieces. Run the verification appropriate to the approved delivery. |

## Piece 1 evidence

- The six approved PNGs in [design-reference](design-reference/) retain their original names and bytes. The [benchmark](RACE_DAY_DREAMS_DESIGN_BENCHMARK.md) links each image and describes its intended use.
- [UI design standards](UI_DESIGN_STANDARDS.md) establish the eight principles, screen patterns, eight mandatory review questions and actual-render checklist. [Repository instructions](../AGENTS.md) require both documents.
- Local checks cover archive integrity, PNG decoding, byte-for-byte image comparison, documentation links and the documentation-only diff. Actual app renders and Android/iOS testing belong to later UI pieces.

## Piece 2 changes

- Progress has an independent green accent and Settings defaults to amber. Running follows the existing blue branded or Material You primary. Strength uses violet and Bouldering plum. Explicit selections, including existing green Settings, continue to win. Reset removes only that discipline’s single key.
- The same settings repository and backup envelope carry the optional `appearance.accent.progress` key. Older backups without it use the default. Android and iOS apply the preference to the Progress page and training trends. Chart metrics keep their individual hues and semantic warnings use the error palette.
- Shared headers, panels, key metrics, primary and secondary actions, inputs, selection and disclosure use consistent spacing and colours. Long summaries and values reflow at large text sizes. Loading, empty and error examples reuse the shared components and existing data states.

## Piece 2 verification and visual review

- Android debug app and instrumentation APKs built. Debug lint, pinned formatting for changed in-scope files and handoff links passed. Nine SQLite core backup/restore tests passed. Coverage includes an old export without Progress, preservation of explicit green Settings, five independent choices, reset and unknown stored values.
- Compact Android API 28 passed five focused checks in light and two in dark at 200% text. The checks cover preference selection and relaunch, contrast of the curated palettes in both themes, unchanged chart and warning roles, component interaction and the calendar legend regression. The captures are in the `Race-Day-Dreams-UI-v2-Piece-2-Android.zip` review bundle. The older Settings picker and published large-text Progress screenshot were used for comparison.
- **Task clarity and hierarchy:** Inspected the green Progress title, metrics and primary save button. **Interaction efficiency:** The chooser toggles and resets one discipline at a time, and a separate secondary action stays visible. **Progressive disclosure:** The advanced control starts collapsed and reveals the editable notes field. **Consistency and craft:** Inspected common surfaces, matching text roles and clear selected chips in both themes. **Accessibility:** Metrics and the long title summary reflow at 200%. Enlarged text users can scroll to the input and feedback. **Functional integrity:** The relaunch and backup exercises retain the independent choices, and warnings remain semantically distinct from the active accent.
- Native iOS build and visual checks, manual screen-reader checks and the full Android/iOS matrix remain outside the verified evidence for this checkpoint. The shared UI and the iOS route mapping are included.

## Piece 3 changes

- Historical logging puts the session date and exercise with its last working performance above the set editor. All copied, added or changed sets are labelled as drafts until workout save succeeds. Set editing is direct and removal lives in a set-specific menu. The session summary counts the exercise blocks and sets in the draft.
- Gym Now uses the same exercise header, set row, responsive input layout and disclosure patterns. It displays acknowledged sets separately from the current entry. Optional effort and warm-up stay collapsed until needed. Prescribed and replacement exercise controls keep their existing routes and commands.
- Workout history uses the shared set rows for recorded measurements, warm-up status and entered effort. Save feedback follows the existing success callback. Persistence, timing, programme links, PB calculation, recovery and backup code are unchanged.

## Piece 3 verification and visual review

- Android debug and instrumentation APKs built. Debug lint, focused formatting and diff checks passed. All 67 focused SQLite tests passed across workout execution, associations, core backup and gym backup.
- Nine focused API 28 executions passed across the checkpoint. Light coverage includes historical copying and saving, calendar date and PB evidence, source editing and reopening, Gym Now save and explicit pause/resume, planned completion and duplicate rejection, and original evidence after exercise substitution. Historical copying, Gym Now and historical source editing also passed in dark at 200% text. Reopening confirmed preservation of the original timestamp, duration, set ID and notes.
- Reviewed compact, real Android captures of date entry, last performance, current and draft sets, optional effort, saved sets, completion and history. The before/after bundle is `Race-Day-Dreams-UI-v2-Piece-3-Android.zip`. Historical baseline captures came from the Piece 2 APK. Gym Now baseline captures came from the published canonical gallery. The light and dark Gym Now comparisons use the shared production screen in the test host.
- **Task clarity and hierarchy:** Date, exercise and last performance are grouped above the set workflow, with Add set and Save distinct. **Repeat-task efficiency:** Review and duplication retain draft values, and direct editing plus the set menu keep repetitive actions compact. **Progressive disclosure:** Set options and session details are collapsed by default. **Consistency and visual quality:** Both loggers share neutral rows, accent-led actions and a legible workflow. **Accessibility:** At 200%, inputs stack, effort chips wrap and the editing scroll targets the fields. **Functional integrity:** UI and storage checks cover save, reopen, programme association, duplicate prevention and replacement provenance.
- Native iOS rendering, manual screen-reader checks and the full device matrix remain unverified. The existing PB-history snackbar can briefly accompany the historical save confirmation.

## Piece 4 changes

- Live recording leads with the recording state, GPS status, distance, elapsed time and current pace. Pause or Resume and the separately confirmed Finish remain available while the metrics scroll. The Route view retains existing route gaps and access to the same metrics. Workout controls and GPS troubleshooting use accessible disclosures. Android exposes the existing recording report reviewer and exporter. iOS identifies the existing Settings path.
- Today links directly to the next planned run from a rest day. Workout preparation groups the planned distance or time with its briefing and keeps recovery and the timed-recovery distance caveat ahead of the Live Coach action.
- Treadmill entry uses a neutral surface, short timestamp guidance and a larger details control. Run review leads with distance and labels elapsed average pace. History identifies indoor and treadmill entries alongside their source.
- The recording engine, data and training-plan operations, Health Connect, duplicate decisions, bottom navigation and Dream Routes are unchanged.

## Piece 4 verification and visual review

- Android debug app and instrumentation APKs built. Debug lint, the pinned formatter for
  changed in-scope Kotlin and diff checks passed. Initial API 28 runs passed 29 focused
  functional checks, four dark 200% checks, and production route and timed-recovery checks.
- A 320dp test at 200% found that Compose reported width overflow for a ten-hour clock.
  The metric cards now stack at enlarged text and value text uses the available card width.
  The final build passed the original long-clock, no-overflow, no-horizontal-scroll and
  full-control visibility assertions. The final build passed 13 focused API 28 tests across
  the long-clock check, production live route and state, light and dark 200% treadmill entry,
  Today, workout preparation and recorded review. The dark capture includes the open keyboard.
- The before/after review bundle is `Race-Day-Dreams-UI-v2-Piece-4-Android.zip`. The baseline
  uses authentic published 0.17.0-test1 captures and the archived treadmill review. The
  current images use a compact API 28 device around 360dp and a separate 320dp fixture.
  Fixture values depict test workouts and routes.

| Design check | Actual render and interaction review |
| --- | --- |
| Task clarity | The recording badge and GPS label establish state. Pause or Resume stays visible beside or above the separate Finish action. The confirmation names what will be saved. |
| Visual hierarchy | As in both running references, distance leads and elapsed time and current pace follow. The plan card leads with the target and briefing. Recorded review uses the same order for elapsed metrics with explicit time semantics. |
| Interaction efficiency | Tapping the next run opens its details from Today. The treadmill path starts with distance and duration and offers an optional start time and notes. |
| Progressive disclosure | Workout controls and GPS troubleshooting expand on request. Android opens the existing diagnostics reviewer and exporter. |
| Consistency | The running accent and Material 3 shapes carry across light and dark, and the neutral history and input surfaces match other disciplines. |
| Visual quality | Compared the compact Statistics, Route, paused and Finish states, the plan and recorded summary, and the keyboard-open treadmill form. Used the benchmark's distance and action hierarchy with the app's offline route outline. |
| Accessibility | The full `10:28:14` clock, `42.20 km` distance and both actions fit at 320dp and 200%. Secondary values and preparation content scroll. The existing shell can abbreviate the app name at this size. |
| Functional integrity | Route switching preserves the staged point sequence and recorder state. Finish requires a second action. Treadmill saves retain the plan link and source, carry no GPS route and count once with an overlapping provider copy. |

Native iOS, physical GPS, manual TalkBack/VoiceOver and wallpaper-derived accents on Android
12 or later remain unverified. The focused checkpoint leaves the full device matrix and
canonical gallery refresh for integration.

## Piece 5 changes

- Bouldering opens with start or resume and recent sessions. Charts and grade preferences remain
  available below. History rows show the time, sends, attempts and hardest grade as entered.
- The live session puts the timer, attempt/send/flash totals and the main Add problem action
  ahead of the climb list. Each row pairs its grade and attempts with a labelled outcome.
  Optional location and notes use a disclosure.
- The problem editor highlights the selected grade, uses checked chips and keeps the labelled
  attempt stepper and the first-attempt flash rule. Session review keeps editable date, time
  and notes. Validation feedback appears above Save and successful completion is shown in
  the saved-session view. The coordinator, grade definitions and storage contracts are unchanged.

## Piece 5 verification and visual review

- Android debug app and instrumentation APKs built. Debug lint, pinned Kotlin formatting,
  diff and documentation-link checks passed. Six SQLite climbing tests passed, covering
  draft retention, history, corrections, deletion, grade preferences and separation from lifting.
- API 28 passed three focused interaction tests in light and the full logging journey in
  dark at 320dp and 200% text with a configured violet accent. The first light run exposed
  a history target whose text and action were separate in the test. The revised labelled
  row passed reopening and correction. Visual review also led to a tighter standard-text
  layout for the session figures. The fifth instrumentation test passed through the production
  Strength-to-Bouldering route and captured light, dark and enlarged text.
- The review bundle is `Race-Day-Dreams-UI-v2-Piece-5-Android.zip`. The before captures use
  the published Android gallery. The after captures use real Android screens with synthetic
  training records. The normal light interaction viewport is about 360dp.

| Design check | Actual render and interaction review |
| --- | --- |
| Task clarity | Start/Resume and Add problem are visible entry points. The saved header and acknowledgement follow persisted completion. |
| Visual hierarchy | The reference's prominent grade, attempts and outcomes appear together in the editor and climb rows. Live totals sit above the list and beside each other where they fit. |
| Interaction efficiency | The attempt stepper stays available while recording the outcome. History rows open the exact recorded session with one tap. |
| Progressive disclosure | Session location and notes are available behind Session details during logging. The short session figures lead the live view. |
| Consistency | The same Material 3 controls, shapes and spacing are used throughout. Light uses plum. The dark fixture verifies the configured violet roles. |
| Visual quality | Compared empty, active, grade selection, attempts, recent problems, saved, history and validation captures with the approved Bouldering reference and the previous app. |
| Accessibility | Selected and disabled choices expose their state in UI tests. The grade grid, figures, labelled history row and save feedback reflow or scroll at 320dp and 200%, with editor actions remaining reachable. |
| Functional integrity | The journey verifies draft resume, the first-attempt flash rule, retained original grades after a preference change, corrected duration after validation, saving, history reopening, correction and deletion. |

Native iOS builds and renders, manual TalkBack/VoiceOver and wallpaper-derived colours
remain unverified. The full device matrix and canonical gallery refresh remain integration work.

## Phase 5A · Visual remediation

The owner requested a substantial visual redesign of Phases 2–5. The earlier
functional improvements remain the baseline. Their visual acceptance is pending.
All six approved images were reviewed alongside the published app and the current branch.

- 5A.1 implementation `76a2af5045ba965a644f1ac7d9bfedd8fe412b90` adds the neutral activity header,
  differentiated action roles and tabular metric typography. The existing Strength
  header and previous-set action demonstrate the foundation in both themes. The
  debug build and two API 28 historical logging tests passed. The table and dense
  logging workspace followed in 5A.2. [Before, target and after](design-review/5a-1-foundations/README.md).

### 5A.2 Strength

- Implementation `3489046d76a0b2c4f46a868d621f8da2aa17ff79` gives the exercise and
  current set a dedicated workspace. Draft and actual sets use separate columns
  for previous performance, load and the exercise-specific measurement. Historical
  rows open for editing and compact menus support duplication and removal. Bodyweight,
  timed and distance exercise rows follow their own measurements.
- Gym Now and planned workouts keep the next-set editor, planned progress and
  existing workout controls. Saved set and history reviews share the same data
  presentation. Programmes, actual-set data and all storage contracts are unchanged.
- [Strength review](design-review/5a-2-strength/README.md) includes published,
  target and actual redesign frames, the compact interaction states and verification.
  The published gallery has no matching dark historical-draft or completion frame.
  The debug app and instrumentation build, lint, scoped formatting, 48 focused JVM
  storage tests and 14 API 28 scenario and theme combinations passed. Native iOS,
  physical devices and manual TalkBack/VoiceOver remain unverified.

## Claude takeover · checkpoints A and B

Claude continued from Codex checkpoint `fcbdd470`. The direction is a calm, data-first
gym logger in the class of Hevy and Strong, on Material 3 with the existing discipline
colours, bottom navigation, Dream Routes and Material You preserved.

### A · review and shared foundations

- Codex's 5A.1/5A.2 work kept the functionality but still read as stacked cards and
  form fields; the live set was separate from the sets around it and every control
  had similar weight.
- The top bar uses icon actions (Back, Settings) with full screen-reader labels.
  New vector glyphs: back, settings, check, plus, swap, trophy, notes and tune.
- Shared Strength components: workout title with status pill and caption, a hero
  exercise card, tonal chip actions, headline stat tiles and a disclosure row.

### B · Strength and gym polish

- **Set table with inline entry.** One table holds previous performance, saved sets
  and the set being entered. The entry row has compact cells and a tick that
  stays outlined until every value is entered (pressing it early still explains
  what is missing). Saved, draft and previous rows have distinct ticks. Below 280 dp
  or at 150%+ text the table becomes labelled stacked rows.
- **Exercise hero card.** Name, last time, progress, and for programme sessions a
  one-line target such as "Target 3 × 6 reps · RIR 3". Swap and equipment actions
  sit inside the card. At large text the last-time line stacks.
- **Gym Now workspace.** One live clock, In progress/Paused status and the workout
  origin in plain words. An exercise strip appears only with several exercises,
  and the current exercise is shown selected, not disabled. Repeat/Use last time
  prefills the entry row. Effort, warm-up, rest and exercise details are
  collapsed or compact. The rest timer is a neutral strip.
- **Completion.** A "Workout saved" summary with exercises, working sets and active
  time, then each exercise's best set and its saved table.
- **Past workouts.** Compact date pill, the same hero card and table, copied-draft
  hint, Duplicate previous set, and plain-language history cards with personal-best
  markers.
- Behaviour, storage, programmes, PB calculations, Health Connect, backups and GPS
  are unchanged. Genuine new-PR callouts in the Gym Now summary are deferred: the
  live workout state holds only the last ten sessions, so it shows a factual best
  set per exercise instead.

### Evidence and verification

- [Before, target and after review](design-review/claude-ab-strength/README.md):
  realistic three-exercise workout, programme session, past-workout logging and
  early start, in light, dark and 200% text.
- Implementation `1fe42c45df50120c68aecc17f38f483a3f39f1ea`. Debug app and
  instrumentation builds, scoped formatting and the Strength prescription JVM tests
  pass. On an API 28 software emulator, the multi-exercise Gym Now, historical
  logging, planned-session and early-start tests passed in light, dark and 200%.
  The emulator's system process repeatedly crashed under software emulation; affected
  runs were repeated after a cold restart. The full CI suite has not run on this
  branch. Native iOS, physical devices and manual TalkBack/VoiceOver remain unverified.

### Owner decision on A and B

On 29 November the owner visually approved checkpoints A and B and set the Strength
quality as the minimum benchmark for the remaining redesign. Checkpoint C (Running
and Today) is authorised; pause for visual approval after C before Bouldering.

### Phase 8 integration follow-ups (not blockers)

- Verify current-set and finish-workout accessibility in larger workouts with several
  exercises and four or more sets per exercise.
- Keep historical draft and permanently saved set states unmistakably distinct.
- Confirm "Authored session" is fixture data, not developer terminology shown to users.
- Review the density of the exercise card and the optional rest-timer section.
- Deferred enhancement: genuine personal-best notifications in the Gym Now summary,
  using the authoritative PB data source rather than the bounded recent history.

## Claude checkpoint C · Running and Today

Direction: live running is a dedicated running computer, not a page of cards. The same
figure system is reused before, during and after a run, and on Today.

- **Live run** (`SharedActiveRunPanel`, shared with iOS):
  - Identity row: run tile, "Live run" heading, and a RECORDING or PAUSED status pill
    with a GPS quality dot.
  - The distance leads at a fixed physical size beside an accent bar. Elapsed time and
    current pace follow in a divided split row.
  - A structured-workout step card shows step number, kind, remaining distance or time,
    progress, target pace and the next step. The existing pace-range gauge follows.
  - Active time, average pace and heart rate sit in one divided strip.
  - Pause/Resume and Finish & save are pinned 64 dp pills with icons. When paused,
    Resume becomes primary.
  - Paused is unmistakable: tertiary pill, banner, dimmed distance and pace. Elapsed
    time stays bright because it keeps counting.
  - Statistics/Route switching, the route outline, workout details, Dream Route,
    troubleshooting and finish approval are unchanged. All labels, tags and recorder
    commands are preserved.
- **Record a run:** a running header, then one "Ready to run" start card with a 72 dp
  start action. Workout notes, privacy and treadmill entry follow, then an "Audio and
  haptics" section. Permission and start logic are unchanged.
- **Run summary:** the post-run summary reuses the live hero distance and split figures;
  recorded heart rate is a divided strip. Text and semantics are unchanged.
- **Today:** hero figures use tabular headline digits and the primary hero action is a
  64 dp pill, so Today and the live screen read as one system for every discipline.
- **Shared fix:** the Android `CheckRow` is now one toggleable, left-aligned row (it
  previously centred its label in a text button) across all 23 uses.
- New glyphs: pause, stop, timer, gauge and heart.
- Evidence: [Running and Today review](design-review/claude-c-running/README.md).
  Implementation `554522016c7050c231a75581d28eb08224db845e`. Review flows pass in light, dark and 200%, and the existing
  live-panel, run-summary and recorded-workout tests pass on the API 28 emulator. The
  full GymNowScreenTest class did not complete within its time limit. Full CI, native
  iOS, physical devices and manual screen-reader checks remain unverified.

### Owner decision on C

On 29 November the owner visually approved checkpoint C, subject to two refinements made
before checkpoint D:
- Pause/Resume is always the filled primary control. Finish & save is a distinct outlined
  action that keeps its confirmation.
- In the route view, a compact distance, elapsed-time and pace strip sits above the
  route, so the figures stay glanceable without scrolling. The offline route itself is
  unchanged.

Checkpoint D (Bouldering) is authorised after those refinements. Pause for approval
after D.

### Phase 8 integration follow-ups from C (not blockers)

- Re-run the full GymNowScreenTest class, which did not complete within its limit.
- Verify checkbox-row interaction and accessibility on every screen using `CheckRow`.
- Verify paused-state metric contrast in light and dark modes.
- Verify long-duration clocks, marathon distances, imperial units and compact devices.
- Confirm treadmill entry and recovery guidance stay consistent with the redesigned
  running experience.
- Verify physical-device GPS recording, background recording and native iOS.
- Review Today density, and keep meaningful actions prominent on rest days.

## Claude checkpoint D · Bouldering

Direction: the live bouldering session uses the same running-computer system as Running,
in the Bouldering colour (default plum, violet when chosen as in the approved reference).
Logging a problem takes a grade tap, an attempts count and one outcome.

- **Live session** (`SharedBoulderingSession`, shared with iOS):
  - an identity row with the bouldering peak and a LIVE SESSION pill;
  - climbing time as the hero figure, then attempts, sends and flashes in a divided strip;
  - a 64 dp "Add problem" primary pill and an outlined "Finish and review";
  - recent problems that lead with a distinct outcome disc. Flash is a filled spark,
    sent a tonal tick and not sent an outlined cross; the outcome is also written out.
    The grade is large.
- **Problem editor:**
  - the selected grade leads;
  - a large round −/+ attempts stepper;
  - full-width outcome choices with their marks, full labels and a single tick.
  Flash stays unavailable after the first attempt.
- **Home and history:** the hero uses the peak glyph, and recent sessions lead with their
  hardest send as a grade tile. Saved sessions and the Strength dashboard's Bouldering
  card share the peak identity.
- **Unchanged:** the data model (one record per problem: grade, attempts, outcome, name),
  grade systems and conversions, analytics, review validation, corrections and deletion,
  and all tags and labels. The reference's per-attempt tick and cross chips were not
  copied, because attempts are stored as a count, not individually.
- Evidence: [Bouldering review](design-review/claude-d-bouldering/README.md). Implementation
  `37c82184b6660f19ce33a8ad5464c5cc06ce76ba`. The full SharedBoulderingScreenTest class and the review flow in light, dark and
  200% pass on the API 28 emulator. Full CI, native iOS, physical devices and manual
  screen-reader checks remain unverified.

### Owner decision on D

On 29 November the owner visually approved checkpoint D and the two Running corrections.
These items were handled before checkpoint E:

- **Problem dialog compacted at standard text sizes:**
  - a one-line selected-grade heading;
  - a single "Grade" label;
  - the attempts stepper inline with its label;
  - the three outcome choices side by side where width allows (stacked at large text).
  Grade systems, grade options, outcome rules, 48 dp targets and storage are unchanged.
- **200% evidence defect fixed.** The 200% runs emulated large text with a composition
  density override. Dialogs open in their own window and take the device font scale
  instead, so the Bouldering grade and attempts dialogs and the Running finish dialog were
  captured at 100% (byte-identical to dark). 200% runs now set the device font scale to
  2.0, and both capture helpers refuse to save 200% evidence otherwise. The real app is
  unaffected: its large text comes from the device setting, which dialogs inherit.

### Phase 8 integration follow-ups from D (not blockers)

- Test larger climbing sessions: many problems, long names, both grade systems and long
  durations.
- Capture the Strength dashboard Bouldering card in dark and at 200%; its test has a fixed
  light theme.

## Claude checkpoint E · Progress and analytics

Direction: Progress leads with the answer. For the chosen period it gives the headline
figure, how it changed against the equivalent previous period, and exactly which dates are
compared. Charts and supporting figures follow, then drill-downs. All numbers come from the
existing authoritative calculations (`DashboardAnalytics`, `ClimbingAnalytics`); the new
code only presents and compares them.

- **Period headline** (`PeriodHeadline`), in the Progress green:
  - the metric and period, a large figure and a detail line;
  - a comparison pill against the previous period;
  - both date ranges.
  Running uses distance (tagged `kpi-Distance`); Bouldering uses sends.
- **Comparisons** (`Comparison`, `ComparisonPill`):
  - an arrow and words, never colour alone, with green only when the change is an
    improvement (a lower pace is better);
  - tiles show the change alone, with the full sentence read to screen readers;
  - the section caption names the comparison period;
  - with no earlier history, the screen says so instead of showing a pill.
- **Running:**
  - the headline, then the existing weekly trend explorer and its run drill-down;
  - average pace, longest run (drill-down to the run), consistency and plan completion;
  - consistency counts weeks of the period with a run, from the existing weekly series.
- **Strength:** stays chart-first (exercise progression with recorded heaviest sets and
  estimated 1RM), then workouts, working sets with change, recorded-best improvements and
  programme completion. No tonnage.
- **Bouldering:** a new tab, shown only when climbing sessions exist. It has:
  - a sends headline;
  - sessions, highest send, flashes and send rate (sends ÷ problems tried);
  - grade distribution and hardest send by week, reusing the Bouldering charts;
  - an "Open bouldering sessions" drill-down.
  Android and iOS now pass climbing sessions into Progress; the iOS Kotlin compiles.
- **Empty state:** with no runs, a card explains what to do and what will appear, instead
  of an empty chart.
- **Tabs:** four tabs scroll; three tabs wrap long labels instead of truncating them.
- Evidence: [Progress review](design-review/claude-e-progress/README.md). Implementation
  `571bbf3df5e84625c8218d8f312b22a5b83359b6`. ProgressReviewTest (light, dark, 200%), SharedDashboardScreenTest (14) and
  TrainingTrendsScreenTest (8) pass on the API 28 emulator, and the iOS Kotlin compiles.
  Full CI, running natively on iOS, physical devices and manual screen-reader checks remain
  unverified.

### Owner decision on E

The owner approved E with seven refinements, applied without redesigning Progress again:

1. **Compact top.** A one-line `CompactScreenHeader`, tabs reading "Strength" (announced
   "Strength training") and one period row, so the first figure appears sooner.
2. **Change, not judgement.** Every comparison pill is neutral (`better = null`). More mileage,
   sets or sessions is not automatically an improvement. Genuine personal records keep their
   positive recognition.
3. **Units.** Average pace and its change use `DisplayUnits.pace` with the person's metric
   or imperial choice (`runningPaceAndItsComparisonUseThePersonsUnits` asserts "/mi").
4. **Thin history.** A zero previous value gives no percentage. Missing earlier history says
   "no earlier … to compare". Partial current weeks are marked "in progress".
   `ProgressComparisonTest` (common) covers zero previous, rounding, level and neutral
   verdicts.
5. **Hybrid Overview.** Running, strength and climbing this week side by side, then a
   Running, Strength and Bouldering section each. The Bouldering section shows only with
   climbing history and has no charts.
6. **Evidence.** The earlier dark `progress-bouldering.png` and `progress-bouldering-charts.png`
   were byte-identical: at 100% text the grade distribution already fits the first frame, so
   the second capture never scrolled. That capture is removed; the hardest-send-by-week chart
   has its own frame (`progress-bouldering-progression`).
7. **Preserved.** Calculations, records, periods, drill-downs and discipline colours are
   unchanged. No aggregate tonnage.

## Claude checkpoint F · Supporting screens

Direction: bring the workout builder and programme screens up to the Strength logger and the
approved `03_workout_builder_light.png`. Settings keeps its amber identity. Screens that
already met the benchmark were reviewed and left alone.

- **Gym Now builder** (`SharedGymNowScreen`, `GymComposition`):
  - the generated workout's title leads, with exercise count and minutes;
  - "Edit workout choices" and "Regenerate" are compact chips;
  - each exercise is a `GeneratedExerciseCard`: library thumbnail (Android), bold name,
    equipment, a `PrescriptionBadge` ("3 × 8–10"), the target, and a Replace chip
    announced as "Find alternative to X";
  - a 64 dp Start workout pill; the reasoning stays below.
- **Programme preview and dated workout** (`SharedStrengthGenerationScreen`):
  - each slot is a card with a number tile, bold name, prescription badge and instructions;
  - actions are `NamedChipAction`s (Edit, Progression, Swap, Move up/down, Remove), each
    announcing the exercise it acts on;
  - the generation, activation and draft logic is unchanged.
- **Exercise Library:** bold exercise names. Search, filters, thumbnails and detail tabs
  already met the benchmark.
- **Settings** (Android and iOS):
  - an amber settings disc in the title;
  - one line explaining the grouping;
  - a glyph for each preference group (`ExpandableSection(glyph = …)`).
  The groups and their contents are unchanged.
- **Not changed in F:** Calendar, activity history and details,
  Recovery, the race-day experience, Dream Routes, Diagnostics and the remaining dialogs.
  They already use the shared components from A–E, and changing them now would be redesign
  without benefit. They have no fresh F captures; they rely on earlier evidence and are
  listed for the Phase 8 visual sweep.
- **Evidence:** [Supporting screens review](design-review/claude-f-supporting/README.md),
  from GymNowScreenTest, StrengthGenerationScreenTest and the new
  `SupportingScreensReviewTest` (full app, so Settings shows its real amber route colour).
  In light, dark and 200%, all review captures pass, as do StrengthGenerationScreenTest (20),
  SettingsRefinementTest (3) and ExerciseLibraryDesignTest (3). The full GymNowScreenTest
  class, full CI, native iOS, physical devices and manual screen readers remain unverified.
- **Phase 8 follow-ups from F:** the first plain-language target line repeats the
  prescription badge on builder and programme cards (shared target text, joins the card
  density item); a fresh visual sweep of Calendar, history, Recovery, race day, Dream Routes
  and Diagnostics.

### Owner decision on F

The owner visually approved F and the Progress refinements (subject to final technical
verification) and authorised checkpoint G: final integration and release verification.

## Claude checkpoint G · Phase 8 integration and release verification

Every Phase 8 follow-up from A–F is tracked in the
[Phase 8 verification matrix](UI_REDESIGN_V2_PHASE8.md); nothing recorded earlier was dropped.

### Visual refinements

- **Exercise cards (generated workout, programme, custom builder):**
  - the sets × reps badge, read to screen readers as the full instruction;
  - one line of short facts ("Rest 1 min 30 s · Moderate to hard effort", "RIR",
    "Body weight"), from the new domain `StrengthPrescriptionText.supportingFacts`;
  - every full sentence, the exact target, the weight reference and the effort scale behind
    "Training details" (`SharedCompactWorkoutTarget`). Nothing is dropped.
  The standalone plain-language target (`SharedPlainWorkoutTarget`) is unchanged elsewhere.
- **Arranging an exercise:** Move up, Move down and Remove are one compact cluster of named
  48 dp icon buttons (`ArrangeActions`); still a single tap each.
- **Start:** a Start chip at the top of a generated workout; the full Start action stays after
  the cards.
- **Equipment selector:** programme equipment chips grouped under headings with "N of M"
  counts. Options, meaning and generation are unchanged.
- **Custom "Build a workout" cards** match the approved exercise card.
- **Strength cards (`Tile.Strength`)** use the Strength discipline colour (and any chosen
  Strength colour) instead of the theme's tertiary teal; the storage card is neutral.
- **Calendar list view** uses the same header as Week and Month.
- **Checkbox and radio rows:** shoe, race-result, assessment (checkbox and distance radios),
  manual-baseline, custom-exercise and logger warm-up rows are one toggleable/selectable target
  each (previously a checkbox plus a separate text button).
- **Draft sets** show an outlined note mark; saved sets keep the solid tick.

### Visual sweep

Actual renders, from the app's own screenshot tests at the CI display size (540 × 1200, density
210) on the local API 28 emulator, were inspected for:
- Calendar (list, week, month), the training plan, the weekly review and a planned workout;
- Today and the rest day, run detail and comparison, the recorded route and warm-up;
- Recovery (light, dark, 200%), Strength analytics and PB history, the programme builder,
  preview and custom exercise;
- Gym Now, live bouldering, Bouldering home (dark), live running (paused, route, narrow 200%);
- running records, trends and heart rate, body weight, and Dream Routes (London, Tokyo, dark,
  200%).

Confirmed inconsistencies (teal Strength cards, old custom-builder cards, the Calendar list
header) were fixed. Race day, shoes, data sources, run recording and treadmill follow a system
crash in the local main screenshot test (see below), so their final renders are reviewed from
the CI canonical gallery.

### Test investigations (local API 28 emulator, software rendering)

- **Gym Now builder screenshot:** the logger names the current exercise twice since checkpoint
  B (switcher chip and heading); `alignHeading` now aligns the heading. Test-only.
- **Future revision screenshot:** revision preview appears after 20.5 s (light, cold), 15.5 s
  (dark) and 12.7 s (200%) with a temporary timing probe; the test then passes in all modes. The
  committed 20 s wait is unchanged; CI is the deciding run.
- **Run summaries screenshot:** the recorded route appears after 50.5 s (first, cold), 6.0 s
  and 1.3 s; the page is usable while it loads. The route code is unchanged since main.
- **Main screenshot test:** aborts with "System has crashed". The crash buffer shows
  `FATAL EXCEPTION IN SYSTEM PROCESS: FinalizerWatchdogDaemon — SurfaceControl.finalize() timed
  out after 10 seconds` in `system_server`: a platform graphics stall on the software-rendered
  emulator, not an application exception.
- **`ArrayIndexOutOfBoundsException` (F):** printed once in the instrumentation stream of one
  dark Gym Now run; the frames were written and the test passed on re-run. It has not recurred in
  any later run with raw output kept.

## Claude checkpoint G.1 · Final polish, integration and release

The owner approved G and authorised G.1 (final refinements, hardening, merge and the
0.18.0-test1 development release) without a further approval gate, subject to green checks and
no release-blocking defect.

- **Screens:** Shoes, Run now, Run Analysis, Health Connect data sources, Diagnostics (Android
  and iOS) and treadmill logging now use `ScreenHeader`, the new shared `PrimaryAction` (pill,
  discipline accent or the route's primary in Settings), `Panel`, `ActionGroup`/`ActionRow` and
  bold headings. Run Analysis puts its findings before the score disclosures. Text that tests
  and people rely on is unchanged. Evidence: [G.1 review](design-review/claude-g1-final/README.md).
- **Dream Routes:** at font scale ≥ 1.4 the art is a band above the titles, never under them.
- **Recorded route:** a "Preparing your route map…" placeholder while the projection loads.
- **iOS tests:** per-test empty database through `RDD_UI_TEST_DATABASE` (validated
  `uitest-…sqlite` name; the person's database is never opened, moved or deleted), location
  permission reset where a test asks for it, a startup wait, a navigation assertion after the
  first tab tap, distinct simulated GPS fixes, and populated Progress asserted after the run
  that creates it. Tests no longer depend on order.
- **Android `ArrayIndexOutOfBoundsException`:** not reproduced in three local repeats with raw
  output and logcat, nor in any CI log. Recorded, not a blocker.
- **Version:** 0.18.0-test1 / 31 (`app/build.gradle`, iOS `Info.plist`), notes in
  [RELEASE_0_18_0.md](RELEASE_0_18_0.md).
- Results, merge and release verification: [final report](UI_REDESIGN_V2_FINAL_REPORT.md).

## Next safe step

Checkpoints A–F are approved. Checkpoint G (integration and release verification) is complete on
pull request #56: full CI matrix green on `91cdd3d0` (Android API 28/35/36, shared, iOS
simulator build and UI tests, gallery `0c0ae815`). Read the
[final report](UI_REDESIGN_V2_FINAL_REPORT.md) and the [Phase 8 matrix](UI_REDESIGN_V2_PHASE8.md).
Stop for the owner's final review. Open decisions: the sweep findings (Shoes, Run now, Run
Analysis, data sources) and the unexplained iOS intermittent on `42048fa1`. Do not merge, bump
the version or publish a release without the owner's explicit authorisation. Use the
[continuation guide](../CONTINUE_CODEX.md).
