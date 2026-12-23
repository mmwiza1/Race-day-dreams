# 0.30 remediation register

Published in 0.30.0-test1 / 45 ([evidence](PUBLICATION_EVIDENCE.md)). PR [#86](https://github.com/mmwiza1/Race-day-dreams/pull/86). Sources: technical audit PR #72
(`619465d6`) and interactive audit PR #73 (`ba9a1899`). "Resolved" means implemented and tested in
software. Release CI compiled and linked the iOS app and ran its shared and simulator tests. Nothing here
has been checked on a physical device.
Shot numbers refer to [screenshots/README.md](screenshots/README.md).

| Ref | Sev. | Reproduced in 0.29; root cause | Change and why | Tests | Commits | Platform | Shots | Disposition | Limits and device checks |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| PA26-007 | Medium | Yes. The profile held one race and the programme ended there. | A season of races with priority, state, linked run and effort. One coordinated programme. Conflicts are explained; nothing is moved or downgraded. | `RaceSeason030Test` (scenarios A–H and matrix), `SeasonRepositoryContract`, `SeasonSchemaTest`, `RaceDaySelectionTest`; Android `RaceSeason030Test`, `SharedRunningPlanCoordinatorTest`, `HybridCoaching030Test` | `84c18d231` `10fc5fcca` `38ebbc9cf` `f0991bce5` | Both | 07–09 | Resolved | Built from estimates: rebuild as evidence arrives. Target times are never promised. |
| PA26-008 | Medium | Yes. Climbing was read only by its own screens. | Climbing on Home, Calendar, week strip, widget and in hybrid notes. Planned climbing days. No load or energy is invented. | `Hybrid030Test`, `HybridSeason030Test`, `HybridCoaching030Test` | `6dea30522` | Both | 11, 15 | Resolved | Notes use a one-day spacing rule, which is product policy. |
| PA26-010 | Low | Yes. A problem had no identity beyond its session. | Climber-made projects with linked attempts, send, history, archive and unlinking. No merging by name or grade. | `Hybrid030Test`, `SeasonRepositoryContract`, `HybridCoaching030Test` | `10fc5fcca` `6dea30522` | Both | 10, 14 | Resolved | Attempts made before logging are unknown, and the app says so. |
| PA26-011 | Low | Yes. A fixed 70% exception. | Long-run share limited by frequency and distance. | `RunningPolicyMatrix030Test`, `CoachingTestSuite` | `c3efb3036` | Both | – | Resolved | Two-run weeks stay high by arithmetic. |
| PA26-012 | Low | Yes. The session was dropped when each run became short. | Distance moves between easy runs instead. | `RunningPolicyMatrix030Test`, `CoachingTestSuite` | `c3efb3036` | Both | – | Resolved | Very low volumes still have no session. |
| PA26-030 | Low | Yes. Nothing between "carry on" and the 14-day bridge. | Two optional returns in the weekly review. | `ShortBreakReturnTest` | `c3efb3036` | Both | – | Resolved | Needs recorded runs. |
| UX26-004 | Medium | Yes. A weekday preference was drawn as a workout, and the week strip called it rest. | "Strength day · no programme yet" on Home, Plan, Calendar and widget, with "Create a strength programme" using those days. No blank past-workout form. | `Hybrid030Test`, `SharedCalendarScreenTest`, `HybridCoaching030Test` | `6dea30522` | Both | 02 | Resolved | – |
| UX26-025 | Low | Yes. The default was fixed at Sent. | One successful attempt defaults to Flash; a project tried before never does; the climber can change it. | `Hybrid030Test`, `SharedBoulderingScreenTest`, `HybridCoaching030Test` | `6dea30522` | Both | 12, 13 | Resolved | "Flash" means as recorded. Old records are unchanged. |
| UX26-031 | Low | Yes. The entry opened last week's review. | A one-question check-in with reversible choices for today or tomorrow. | `Hybrid030Test`, `HybridSeason030Test`, `HybridCoaching030Test` | `6dea30522` | Both | 03–06 | Resolved | Not medical advice. Check wording with real users. |

PA26-025 (0.27) is preserved: its rules run for every race in the season, in `RaceSeason030Test`.

## Found during 0.30

| Issue | Change |
| --- | --- |
| Hybrid notes for set training days would appear almost daily (up to 110 of 112 days in simulation) | "Keep" covers the weekly pattern; Home looks three days ahead. At most 15 of 112 days now |
| Saved plans in the Java suite were not updated with 13A | Every changed week read, then five fixtures updated (`simulation/README.md`) |
| The signed upgrade check would have opened a schema 21 seed in the published schema 20 app | The seed is first returned to the published schema; the check now also requires the saved race to reach the season |

## Final review, before publication

| Issue | Change | Tests |
| --- | --- | --- |
| A rebuilt programme silently dropped accepted check-in changes | Changes are kept, reapplied or explained, with undo (ARCHITECTURE_NOTES) | `CarryOver030Test` (database file reopened after each action), `Hybrid030Test`, `HybridCoaching030Test` |
| After a race date passed, the single goal still named that race although another was ahead, and editing it could add a second race | The goal is worked out from the season on every read | `SeasonRepositoryContract` on JVM and Apple |
| The weekly review could suggest a return at 85% to someone whose last answer was unwell or in pain | No return or progression until they say it has passed | `ShortBreakReturnTest` |
| At about 22 km a week, a half marathon plus that week's training exceeded any training week (36.4 against 34.0 km) and kept a race-pace session | The race week stays within the biggest recent week and is easy | `SeasonReview030Test` |
| Strength was at full volume four days before a B half marathon, while running was already easing | Both now ease for the same days | `SeasonReview030Test`, `HybridSeason030Test` |

## Still open, unchanged by 0.30

USER-BUG-001, Android 17, physical GPS permission, Android widget device acceptance, iOS widget
distribution, physical TalkBack and VoiceOver, physical performance, iOS recording recovery, Apple CI
reliability debt, the Android test isolation debt (PUBLICATION_EVIDENCE), PA26-003 and PA26-004 residual limits, and the exercise and conditioning backlog.
