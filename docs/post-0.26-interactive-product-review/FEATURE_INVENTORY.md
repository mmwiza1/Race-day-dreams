# Feature and screen inventory — interactive review

Starts from the previous audit's 89 features (F-001…F-114) and adds 11 features found only by navigating the published app (F-120…F-130). Every feature has an interactive status; *Prior evidence* means the previous audit's CI or domain evidence still stands but nothing new was executed here. The machine-readable source is `evidence/feature-inventory.tsv`; `feature-assessment.xlsx` combines it with the scores.

| Interactive status | Features |
|---|---|
| Executed interactive | 62 |
| Executed interactive (synthetic GPS) | 3 |
| Partially verified | 13 |
| Prior evidence | 12 |
| Unverified | 10 |
| **Total** | **100** |

| ID | Feature | Discipline | What was done | Interactive status | Result | Screenshots | Findings |
|---|---|---|---|---|---|---|---|
| F-001 | Bottom navigation (Home, Plan, Calendar, Progress, Strength) | Shell | All five tabs used throughout E1–E4 | Executed interactive | Pass | e1-home, e2-* | — |
| F-002 | Back navigation and back stack | Shell | System Back on library, guide, live workout, recorder | Executed interactive | Pass with friction | e2-str-16 | UX26-014 |
| F-003 | First-run welcome and starting path | Shell | Fresh profiles created through UI (HYB, journeys) | Executed interactive | Pass; no climbing path | e1-onb-*, e1-hyb-01 | PA26-009 |
| F-004 | Discipline colours and themes (light/dark) | Shell | Light throughout; dark sweep E3 | Executed interactive | See E3 | e3-dark-* | — |
| F-005 | Reminder notification routing | Shell | Not triggered (needs scheduled evening time) | Prior evidence | CI-executed (previous) | — | — |
| F-010 | Home (Today) | Home | Used with HYB, R1, S1, B1 profiles | Executed interactive | Pass with gaps | e1-hyb-10..14 | UX26-004, UX26-005 |
| F-011 | Race goal creation and editing | Planning | Goal created in onboarding; goal edit in R3 journey | Executed interactive | Pass; single goal | e1-hyb-04/05 | PA26-007 |
| F-012 | Running plan generation | Planning | Plans generated for HYB and journeys | Executed interactive | Pass | e2-plan-* | PA26-025/026 (not UI-reproducible) |
| F-013 | Plan screen | Planning | Header, verdict, week navigation | Executed interactive | Pass with friction | e2-plan-01..06 | UX26-003, UX26-004 |
| F-014 | Planned workout detail with preparation | Running | Easy run detail and preparation sheet | Executed interactive | Pass | e2-run-01..03 | UX26-016 |
| F-015 | Weekly review and adaptive coaching | Planning | Requires a completed week; not reachable in session time | Prior evidence | Domain-executed (previous) | — | PA26-029 |
| F-016 | Session-level adjustment proposals | Planning | Not triggered (needs hard/missed run history) | Unverified | — | — | — |
| F-017 | Availability and unavailable days | Planning | Days chosen in onboarding | Partially verified | Pass | e1-hyb-08 | — |
| F-018 | Calendar | Planning | List view after run, workout, climb | Executed interactive | Pass with gaps | e2-cal-01/02 | PA26-008, UX26-013 |
| F-019 | Feasibility and readiness wording | Planning | Half-marathon no-history verdict | Executed interactive | Pass (Plan only) | e2-plan-01/02 | UX26-003 |
| F-020 | Run Now | Running | Entry, quick targets | Executed interactive | Pass | e2-run-* | — |
| F-021 | GPS run recording | Running | Synthetic geo-fix route, 0.6 km | Executed interactive (synthetic GPS) | Pass | e2-run-11..17 | UX26-008, UX26-010 |
| F-022 | Pause, resume, background | Running | Pause with movement; HOME 40 s | Executed interactive (synthetic GPS) | Pass | e2-run-13..17 | — |
| F-023 | Recording recovery after process death | Running | kill -9 during recording, recover | Executed interactive | Pass; not surfaced on Home | e2-run-18..22 | UX26-005 |
| F-024 | Structured workout cues | Running | Warm-up step countdown observed; audio not audible | Partially verified | Pass with wording issue | e2-run-11 | UX26-010 |
| F-025 | Treadmill and manual run logging | Running | Treadmill log offered after denial; logged in R1 journey | Executed interactive | Pass with friction | e2-run-09 | — |
| F-026 | Activity detail | Running | Recovered run detail, 20 scrolls | Executed interactive | Pass, dense | e2-run-22..31 | UX26-006, UX26-007 |
| F-027 | Activity editing and deletion | Running | Searched for edit/delete on recorded run | Executed interactive | Fail: absent | e2-run-31 | UX26-002 |
| F-028 | Run comparison, Run Score, feedback | Running | RPE/notes section seen; comparison needs 2 runs | Partially verified | Pass | e2-run-29..31 | — |
| F-029 | Long-run durability card | Running | Shown as "insufficient data" for 0.6 km | Executed interactive | Pass, noisy | e2-run-27 | UX26-006 |
| F-030 | Link unplanned run to plan workout | Running | Not exercised | Prior evidence | Inspected (previous) | — | — |
| F-031 | Race day page | Running | Race countdown only; race day not reachable without date change | Partially verified | — | e1-hyb-12 | — |
| F-032 | Baseline and assessment | Running | Baseline step in onboarding | Executed interactive | Pass, wording | e1-hyb-02 | UX26-019 |
| F-033 | Running preparation | Running | Quick/Standard/Extended/Skip sheet, guide link | Executed interactive | Pass | e2-run-02..05 | UX26-016, UX26-017 |
| F-034 | Routine library | Running | Post-strength mobility player | Executed interactive | Pass | e2-str-27 | UX26-023 |
| F-035 | Shoe tracking | Running | Shoe assignment seen on run detail | Partially verified | — | e2-run-31 | — |
| F-036 | Running history | Running | Calendar list and Progress | Executed interactive | Pass | e2-cal-02 | UX26-007 |
| F-037 | Running PBs and best efforts | Running | 0.6 km run cannot set PBs; see journeys | Partially verified | — | — | — |
| F-038 | Training trends (running) | Running | Progress Running tab | Executed interactive | Pass | e2-prog-02 | — |
| F-039 | Dream Routes | Running | Tokyo progress card | Executed interactive | Pass | e2-run-26 | — |
| F-040 | Live route map | Running | Route drawn with pause gap | Executed interactive (synthetic GPS) | Pass | e2-run-23 | — |
| F-041 | BLE heart-rate sensor | Running | No BLE on emulator | Unverified | Needs device | — | — |
| F-050 | Strength Today dashboard | Strength | Dashboard with history | Executed interactive | Pass with gaps | e2-str-* | UX26-005, UX26-012 |
| F-051 | Gym Now | Strength | Designer: bodyweight, Q-Rope, dumbbell arms | Executed interactive | Defects reproduced | e2-gym-01..20 | PA26-001, PA26-003, PA26-028 |
| F-052 | Programme generation | Strength | Programme created through UI | Executed interactive | Pass with friction | e2-str-01..08 | UX26-021 |
| F-053 | Programme builder (authored) | Strength | Not exercised | Prior evidence | CI-executed (previous) | — | — |
| F-054 | Scheduled gym sessions | Strength | Plan "Strength routine" days | Executed interactive | Placeholder | e2-plan-05/06 | UX26-004 |
| F-055 | Live workout logging | Strength | 3 sessions, timed actions | Executed interactive | Pass | e2-gym-08..16, e2-str-09..26 | UX26-011, UX26-015 |
| F-056 | Historical workout logging | Strength | Plan placeholder opened the form; S3 journey | Executed interactive | Pass with friction | e2-plan-06 | — |
| F-057 | Workout drafts and restoration | Strength | Back-out and power-off recovery | Executed interactive | Pass | e2-str-16/17/23 | UX26-023 |
| F-058 | Exercise library | Strength | Search, aliases, misspelling | Executed interactive | Pass with friction | e2-lib-* | UX26-018, UX26-026 |
| F-059 | Exercise guide | Strength | 52 guides reviewed on device | Executed interactive | Pass | guides/ | UX26-017 |
| F-060 | Exercise replacement | Strength | Alternatives for Prone Y Raise and Hammer Curl | Executed interactive | Defect reproduced | e2-gym-07, e2-gym-20 | PA26-028 |
| F-061 | Equipment selection and configurations | Strength | 20 chips; Q-Rope, rower | Executed interactive | Defect reproduced | e2-gym-02..06 | PA26-003, UX26-024 |
| F-062 | Set types | Strength | Drop set; unilateral in journeys | Executed interactive | Pass | e2-str-18/19 | UX26-012 |
| F-063 | Strength preparation | Strength | Never rendered in 3/3 workouts | Executed interactive | Fail | e2-gym-08, e2-str-09 | UX26-001 |
| F-064 | Rest timer | Strength | Suggested 2 min 30 s seen | Partially verified | — | e2-str-20 | — |
| F-065 | Workout completion and cancellation | Strength | Finish early dialog, summary | Executed interactive | Pass | e2-gym-15/16, e2-str-25/26 | UX26-014 |
| F-066 | Strength history | Strength | Dashboard history card | Executed interactive | Count mismatch | e2-str-26 | UX26-012 |
| F-067 | PB records and manual PB entry | Strength | S3 journey | Executed interactive | Partially verified | — | — |
| F-068 | Strength analytics | Strength | Progress Strength tab | Executed interactive | Pass | e2-prog-* | — |
| F-069 | Exercise-specific analytics | Strength | Guide History/Progress tabs | Executed interactive | Pass | — | — |
| F-070 | Progression recommendations | Strength | Needs multi-week history | Prior evidence | Domain-executed (previous) | — | PA26-027 |
| F-071 | Training recovery and balance | Strength | Not exercised | Prior evidence | Domain-executed (previous) | — | — |
| F-072 | Custom exercises | Strength | Not exercised | Prior evidence | CI-executed (previous) | — | — |
| F-073 | Mobility routines and shortcut | Strength | Shortcut after workout | Executed interactive | Pass | e2-str-27 | UX26-023 |
| F-074 | Gym association | Strength | Not exercised | Prior evidence | Domain-executed (previous) | — | — |
| F-080 | Bouldering home | Bouldering | Reached via More detail | Executed interactive | Pass, hidden | e2-boulder-01 | PA26-009 |
| F-081 | Live session logging | Bouldering | 3 problems logged | Executed interactive | Pass | e2-boulder-02..04 | UX26-025 |
| F-082 | Review and save | Bouldering | Saved session | Executed interactive | Pass | e2-boulder-07/08 | — |
| F-083 | Session edit and delete | Bouldering | B-journeys | Executed interactive | Pass | — | — |
| F-084 | Bouldering history | Bouldering | B-journeys | Executed interactive | Pass; feature gaps | — | — |
| F-085 | Grade systems | Bouldering | V-scale/Font toggle | Executed interactive | Pass | e2-boulder-03 | — |
| F-086 | Bouldering backup and restore | Bouldering | JSON backup round trip | Executed interactive | Pass | e3-settings-07..10 | UX26-022 |
| F-090 | Progress dashboard | Progress | Overview, Running, Strength, Bouldering | Executed interactive | Pass | e2-prog-* | — |
| F-091 | Achievements and milestones | Progress | Viewed | Partially verified | — | — | — |
| F-092 | Body measurements | Progress | Not exercised | Prior evidence | CI-executed (previous) | — | — |
| F-093 | Race results and prediction | Progress | No race completed | Unverified | — | — | — |
| F-094 | Weekly summaries | Progress | This-week tiles | Executed interactive | Pass | e2-prog-01 | — |
| F-100 | Settings | Settings | All groups | Executed interactive | Pass | e3-settings-* | — |
| F-101 | Backup export and restore | Settings | Export to Downloads, restore | Executed interactive | Pass with gaps | e3-settings-05..10 | PA26-016, UX26-022 |
| F-102 | Storage management | Settings | Viewed | Partially verified | — | e3-settings-* | — |
| F-103 | Health Connect import | Integrations | Health Connect not on API 28 image | Unverified | Needs device | — | — |
| F-104 | Health Connect write | Integrations | As above | Unverified | Needs device | — | — |
| F-105 | Apple Health import | Integrations | No iOS simulator | Unverified | No Apple environment | — | — |
| F-106 | Health intelligence | Integrations | Depends on Health Connect | Unverified | — | — | — |
| F-107 | Duplicate activity reconciliation | Integrations | Needs imports | Prior evidence | Domain-executed (previous) | — | — |
| F-108 | Evening reminders | Settings | Setting seen; notification not fired | Partially verified | — | e3-settings-* | — |
| F-109 | In-app updates | Settings | Section viewed; no newer release | Partially verified | — | e3-settings-* | — |
| F-110 | Diagnostic export | Settings | Not exercised | Prior evidence | Inspected (previous) | — | — |
| F-111 | GPX import and export | Integrations | Not exercised | Prior evidence | Inspected (previous) | — | — |
| F-112 | Boot receiver | System | Emulator cold boot occurred; reminders not scheduled | Unverified | — | — | — |
| F-113 | iOS recording accessory | iOS | No Apple environment | Unverified | — | — | — |
| F-114 | Health permission rationale | System | Not shown on API 28 | Unverified | — | — | — |
| F-120 | Live Coach entry and battery-optimisation prompt (new) | Running | Shown before first recording | Executed interactive | Pass | e2-run-06/07 | — |
| F-121 | Location permission denial path (new) | Running | Deny, then allow | Executed interactive | Pass with friction | e2-run-08..10 | UX26-008, UX26-009 |
| F-122 | Gym Now designer: time, equipment, focus, goal, experience (new) | Strength | Three designs | Executed interactive | Defects reproduced | e2-gym-02..06 | PA26-001, PA26-003 |
| F-123 | Equipment busy? and Swap exercise (new) | Strength | Offered in live workout | Partially verified | — | e2-gym-08 | — |
| F-124 | Unfinished workout card in Gym Now (new) | Strength | Back-out and power-off | Executed interactive | Pass | e2-str-17/23 | UX26-005 |
| F-125 | Unsaved bouldering session resume (new) | Bouldering | Process kill | Executed interactive | Pass, hidden | e2-boulder-05/06 | UX26-005 |
| F-126 | Interrupted run recovery screen (new) | Running | kill -9 | Executed interactive | Pass | e2-run-18..21 | UX26-005 |
| F-127 | Log and adjust Home card (Not feeling 100%, Add weight) (new) | Home | Viewed | Partially verified | — | e1-hyb-14 | — |
| F-128 | Plan "Why and your options" readiness sheet (new) | Planning | Opened | Executed interactive | Pass | e2-plan-02 | — |
| F-129 | Exercise guide tabs: Overview, How to do it, History, Progress (new) | Strength | 52 guides | Executed interactive | Pass with friction | guides/ | UX26-017 |
| F-130 | Library starting points, For you / Favourites / Recent (new) | Strength | Viewed | Executed interactive | Pass | e2-lib-01 | — |
