# 0.30 remediation register

Draft PR [#86](https://github.com/mmwiza1/Race-day-dreams/pull/86). Sources: technical audit PR #72
(`619465d6`) and interactive audit PR #73 (`ba9a1899`). "Resolved" means implemented and tested in
software. Nothing here has been checked on a physical device. The shared iOS Kotlin type-checks locally
for `ios_arm64`; it has **not been linked or run**, which needs release CI.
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

## Still open, unchanged by 0.30

USER-BUG-001, Android 17, physical GPS permission, Android widget device acceptance, iOS widget
distribution, physical TalkBack and VoiceOver, physical performance, iOS recording recovery, Apple CI
reliability debt, PA26-003 and PA26-004 residual limits, and the exercise and conditioning backlog.
