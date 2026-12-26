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

## Kept for compatibility until 0.36

- **Older six-week gym blocks** stay readable, movable and changeable (`GymProgrammeScreen`, `GymSessionScreen`, `AppleLegacyProgramme`).
  Nothing new is created there from an empty start. 0.36 consolidates the programme builders and removes this path.
- **Android's native goal form** (`OnboardingView`) keeps drawing the same four steps with the same rules, saved draft and goal. The shared
  form replaces it in the 0.38 forms programme.
