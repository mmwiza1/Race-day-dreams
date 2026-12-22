# 0.30 remediation register

Dispositions: Resolved, Mitigated, Open. "Device" is what only a physical device can confirm.

| Ref | Severity | Root cause | Change | Tests | Disposition | Limits / device |
| --- | --- | --- | --- | --- | --- | --- |
| PA26-007 | Medium | One saved race; the programme ended at it | Season of races with priority, state, result link and effort; one programme built by `RaceSeasonPlanner`; `Your races` screen; Race Day per race | `RaceSeason030Test` (scenarios A–H and distance/priority/gap matrix), `SeasonRepositoryContract`, `SeasonSchemaTest`, `RaceDaySelectionTest`; Android `RaceSeason030Test` and coordinator test | Implemented; Android UI tests run in 13C | Season is planned from estimates and should be rebuilt as evidence arrives |
| PA26-011 | Low | A fixed 70% exception let the long run dominate three-day weeks | Share limit by frequency and distance | `RunningPolicyMatrix030Test` | Resolved | Two-run weeks stay high by arithmetic |
| PA26-012 | Low | The session was dropped when easy days made each run too short | Distance is moved between easy runs | `RunningPolicyMatrix030Test` | Resolved | Very low volumes still have no session |
| PA26-030 | Low | Nothing between "carry on" and the 14-day bridge | Two optional returns in the weekly review | `ShortBreakReturnTest` | Resolved | Needs recorded runs; missing data stays unknown |

13B findings (PA26-008, PA26-010, UX26-004, UX26-025, UX26-031) are added with that checkpoint.
