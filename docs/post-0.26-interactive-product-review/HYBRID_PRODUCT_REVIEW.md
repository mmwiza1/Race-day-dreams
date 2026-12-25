# Hybrid training — interactive product review

HYB profile (half marathon plus gym Mon/Wed) created through the UI. Then, also through the UI: a run, a climbing session, two generated gym sessions, a strength programme and a programme workout. Published APK, API 28 emulator.

## Observed cross-discipline behaviour

| Interaction | Observation | Evidence |
|---|---|---|
| Onboarding "Running and gym training can share a day" | Gym days can be chosen next to run days | e1-hyb-08 |
| Gym days before a programme exists | Plan shows "Strength routine" placeholders; Home strip and TalkBack text call the day a rest day; Strength says "No strength programme" (UX26-004) | e1-hyb-11/15, e2-plan-04…06 |
| After creating a programme | Home "Your next 7 days · 4 planned: 2 runs, 2 strength" shows strength days | e2-resume-after-restart |
| Gym Now "Start planned workout" | "Start early" dialog for tomorrow's session; workout tagged "From your programme" | e2-str-01…06 |
| Progress overview | Running, strength and bouldering "this week" tiles together; period chips | e2-prog-01 |
| Calendar | Runs and strength listed; climbing missing (PA26-008) | e2-cal-02 |
| Spontaneous vs planned | "Spontaneous training stays separate from planned sessions" (Gym Now); early-finished workout keeps the prescription | e2-gym-01, e2-str-26 |
| Recovery guidance after a squat session | Not observable within one emulator day; PA26 domain evidence applies | — |

## What works well

- Running, strength and climbing data coexist without cross-contamination. The strength session did not complete or alter the planned run, and the climbing session did not change strength volume. PBs stayed within their discipline.
- One Progress overview with all three disciplines and consistent period selection.
- A clear policy for spontaneous training: it is kept separate, and the plan is not silently rewritten.

## What does not work well

- The hybrid promise starts poorly: gym days chosen during onboarding generate empty placeholders instead of a programme (UX26-004). A hybrid user must discover the separate programme wizard.
- Climbing is not part of the weekly picture on Home or Calendar (PA26-008).
- The race feasibility verdict is not visible where a hybrid user plans the week (Home) (UX26-003).
- Recovery interactions between the heavy lower-body session and the next day's run could not be observed in an emulator day. The previous audit's domain findings (PA26-025, hybrid recovery) remain the evidence.

## Assessment

Race Day Dreams is one of very few free, offline apps that plan running and strength in one calendar and record climbing alongside both, which is a genuine differentiator. The data model is sound. The onboarding hand-off between running and strength, and the inclusion of climbing in the weekly views, are the missing pieces.
