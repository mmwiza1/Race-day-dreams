# 0.35.1 — reliability and platform parity

One release (0.35.1-test1 / 53), 26 audit findings and one owner request (OWNER-SET-01). Findings and their status live in
`../post-0.35-comprehensive-product-audit/FINDINGS.md`; this file says what was changed and how it was checked.
A finding is **not** marked resolved until it has been seen working on the platforms it affected (21D).

## 21B — functional reliability (implemented; screens not yet walked)

| ID | Cause | Change | Automated check |
| --- | --- | --- | --- |
| FUNC-04 | Practice was refused while saved workouts were still being read, without a message | `SharedGymNowCoordinator.review` reads first, then opens or says why not | `CriticalJourneysTest`: first press before loading; restart and part completion |
| FUNC-05 | The iPhone widget pages drew their parts on top of each other | Both are ordinary scrolling pages (`CoachPage`) | iPhone walk in 21D |
| UX-08 | iPhone used one long form that ignored the choice just made | Four shared steps, `SharedGoalSetup` over `GoalSetup`; new `IosRoute.Goals` | `GoalSetupTest`, `Reliability0351ScreenTest` |
| FUNC-01 | HYROX was not offered as a first goal | Offered at setup; then the race form, then the programme | `CarryOver030Test`, `GoalSetupTest` |
| NAV-01, NAV-04, NAV-05 | Each screen looked up a strength workout by date in its own way | One rule, `strengthDestination(id)`: recorded, planned or missing | `Reliability0351Test`, updated calendar, plan and dashboard tests |
| NAV-06 | Plan drew a week only from a running plan | The same week from the strength programme; running stays an offer | `Reliability0351ScreenTest` |
| FUNC-02 | "Create a gym programme" opened the older six-week generator | Every create button opens the current generator | `PrimaryFocusOnboardingTest`, `Release05UiTest` |
| DOC-01 | Safety text existed only in the Android page | Shared `FitnessGuidanceCard` on both | `Reliability0351ScreenTest` |
| ACC-05 | An empty box lost its name on Android | Weight and repetitions always have a description | Accessibility tree in 21D |
| DATA-02 | Goal pages read RPE only | They read effort as Progress does | `StrengthGoals` tests; walk in 21D |
| UI-06 | Android's older personal best form showed exception text | It uses the shared form and its messages | `WeeklyUxTest`, `HistoricalPbFormTest` |
| UX-01 | Home treated a missing plan as a rest day | Home offers the plan, or the HYROX race | walk in 21D |
| UX-06 | Home counted down to the nearest race | The main race leads; a nearer one is named below | walk in 21D |
| UX-07 | One label for each kind of run | No intensity warning on easy runs; strides by count; a short first long run is "Easy endurance run" | `Reliability0351Test`, `RunningCoachingReviewContractTest` |

## 21C — platform parity and daily use (implemented; screens not yet walked)

| ID | Cause | Change | Automated check |
| --- | --- | --- | --- |
| FUNC-07 | iPhone had its own short planned-run page | Android's page on both: move, skip, log by hand, link, cool-down, purpose. Strides are named instead of a second "Run" | shared suites; walk in 21D |
| FUNC-06 | iPhone opened the programme builder, not the programme | The programme's own page comes first, with its weeks and sessions | walk in 21D |
| PRIV-01 | iPhone had no deletion | "Delete all app data" on both; see below | `AppleLocalDataDeletionTest`, `IosAppRuntimeTest`, `NativeShellTests` |
| PRIV-02 | Android named only part of what it removed and gave no result | One explanation, warning colour, backup offer, result message, back to the start | `UpgradePathTest.deletingAllAppDataLeavesNothingBehind`, `Parity0351ScreenTest` |
| NAV-07 | Strength rows did nothing; runs, strength and climbs were in separate or missing lists | One "Recorded workouts" list by date; every row opens | `Parity0351Test`, `RecordedWorkoutPresentationTest`, `ActivityHistoryReadinessTest` |
| NAV-08 | Only Home named an unfinished workout | The Strength tab shows the same card | `CriticalJourneysTest` (restart on the real schema), `Parity0351ScreenTest` |
| ACC-06 | A merged group inside a button left an unnamed button and loose text on iPhone | Rows are one named control | accessibility tree in 21D |
| UI-07 | Fixed links above every gym page, two back controls, clipped tab, names written twice | Links removed (they are on the Strength tab); one Back; tabs wrap; muscle and equipment under each name | `Parity0351ScreenTest`; walk in 21D |
| UI-09 | iPhone listed all 14 routines in Plan | One card, as on Android | walk in 21D |
| UI-10 | Dates, pace and distance were formatted in several places on iPhone | One formatter for each: "26 Dec 2026", "5:49/km", "14.5 km" | `IosHostPresentationTest` |

### OWNER-SET-01 — Settings (owner request, beyond the 26 findings)

Nine categories, one list (`SettingsCategory`) and one header component on both platforms: Training; Health and connected data; Reminders;
Appearance; Widgets; Training words; Data and storage; Privacy, safety and licences; App updates. The bar reads "Settings". Reminders and
App updates are new to the iPhone page. An iPhone app cannot install its own update, so that section shows the installed version and the
release page. Checks: `Parity0351Test`, `Parity0351ScreenTest`, `SettingsRefinementTest`. Before and after screenshots: 21D.

### What "Delete all app data" does

- Removes the whole database (goals, races, plans, programmes, runs, strength, conditioning, HYROX, climbing, bests, health readings, body
  measurements, check-ins, drafts, saved workouts, import history and exclusions), stored choices, widget choices and contents, reminders,
  temporary copies and diagnostics. It is refused while a run is being recorded.
- The request is written down first and crossed off last. If the app stops part-way, the next start finishes the deletion before opening data.
- Kept on Android, and said so in the message: update checks and the phone-colour choice (they describe the installation, not the person).
  A random timer number is also kept; it identifies nobody.
- Not touched, and said so: Apple Health, Health Connect, Samsung Health, saved backups, phone permissions.
- Nothing is imported again until the person reconnects: iPhone's import choices are cleared; Android, where permission outlives the data,
  waits until health data is asked for.

### Parity after 21C

| Area | Android | iPhone |
| --- | --- | --- |
| Planned run: move, skip, log, link | Yes | Yes (new) |
| Programme page | Yes | Yes (new) |
| Recorded workouts in one list | Yes | Yes |
| Filtered history (kind, dates, search) | Yes | Strength only; not in this release's findings |
| Reminders in Settings | Yes | Yes (new) |
| Delete all app data | Yes | Yes (new) |
| App updates | Checks and installs | Version and release page (platform limit) |

## Kept for compatibility until 0.36

- **Older six-week gym blocks** stay readable, movable and changeable (`GymProgrammeScreen`, `GymSessionScreen`, `AppleLegacyProgramme`).
  Nothing new is created there from an empty start. 0.36 consolidates the programme builders and removes this path.
- **Android's native goal form** (`OnboardingView`) keeps drawing the same four steps with the same rules, saved draft and goal. The shared
  form replaces it in the 0.38 forms programme.
