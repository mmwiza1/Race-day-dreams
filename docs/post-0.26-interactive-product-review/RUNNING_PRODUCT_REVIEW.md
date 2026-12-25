# Running — interactive product review

Published 0.26.0-test1 APK, Android API 28 emulator. Screenshots are in `screens/` (names below). GPS uses synthetic `geo fix` injection only and is **not** evidence of real-world GPS accuracy.

## What was executed

| Area | Status | Evidence |
|---|---|---|
| Onboarding (race goal, approach, week, review) | Executed | e1-hyb-01…09 |
| Today / Home running card, 7-day strip, countdown | Executed | e1-hyb-10…14 |
| Plan: header, readiness verdict, week navigation, week 10 detail | Executed | e2-plan-01…05 |
| Planned run detail, "Before you run", optional preparation, cool-down | Executed | e2-run-01…05 |
| Live Coach start, battery-optimisation explanation | Executed | e2-run-06 |
| Location permission deny → retry → allow | Executed | e2-run-08…10 |
| GPS recording: distance/pace, pause/resume, background + notification | Executed (synthetic) | e2-run-11…17 |
| Process kill during recording → recovery | Executed | e2-run-18…21 |
| Run detail, route map with pause gap, Dream Route, RPE, shoe, notes | Executed | e2-run-22…31 |
| Calendar list of runs | Executed | e2-cal-02 |
| Progress running tab | Executed | e2-prog-02 |
| Activity delete / edit distance or time | **Not available in UI** (UX26-002) | e2-run-30/31 |
| Treadmill / manual run log | Partially verified (entry reachable from the permission-denied state) | e2-run-09 |
| Poor accuracy, delayed batches, drift, screen lock | Unverified (emulator cannot inject) | — |
| Health Connect import, duplicate resolution | Unverified (no provider on image); prior CI evidence | — |
| Race day, post-race guidance, multi-race | Not reached (race is 124 days away); PA26-007 single goal confirmed in UI | — |

## What works well

- **Honest coaching copy.** The Plan's readiness verdict says plainly that a no-history runner cannot be prepared for a half marathon in 18 weeks. It explains why and lists concrete options: add recent running, choose a later race, build to 10K first, add a day, or run/walk with professional advice (e2-plan-01/02). Few consumer apps are this candid.
- **Recording accuracy on clean input.** 29 fixes at 6 m produced 0.17 km and 5:34/km against an expected 0.174 km and 5:33/km. Pause excluded about 160 m of injected movement, and the route drew the pause as a gap (e2-run-12…14, 23).
- **Data safety.** After `kill -9` mid-run, the recorded portion (216 observations, 4:28 elapsed) was offered for recovery, and the recovered run was correct (0.6 km). Background recording continued with an ongoing notification and a Pause action.
- **Transparent preparation accounting.** "No extra jog is added, so no running is counted twice". The disclaimer avoids injury-prevention claims (e2-run-03).
- **Delight.** Dream Route Tokyo progress works offline with landmarks (e2-run-26).

## What does not work well

- **No way to delete or correct a run** (UX26-002, Medium). A test or accidental recording stays in weekly totals permanently.
- **Feasibility is only revealed after commitment** (UX26-003, Medium). Home shows an ordinary race countdown.
- **Run detail is very long** (UX26-006, Medium): about 20 screen-heights for a 0.6 km run, including a "Long-run durability" card that does not apply.
- **Headline pace is elapsed pace** (UX26-007, Low): 7:28/km against about 6:06/km moving pace.
- **Recording state messages:** a stale "Precise location is needed" message (UX26-008, root cause confirmed), the denial message below the fold (UX26-009), and "282 sec remaining" (UX26-010).
- **Recovery is not surfaced on Home** after a crash (UX26-005).
- **Beginner preparation modes all show 1 min** (UX26-016; intentional F26-25, but confusing).

## Coaching observations (interactive)

- Week 1 for a no-history half-marathon runner: easy 15 min ×2 plus a "Long run" of 15 min. Week 10: easy 23 min ×2 plus a long run of 27 min with 5-minute warm-up and 6-minute cool-down segments. This is conservative and run/walk-based, consistent with the readiness verdict. Calling a 15-minute session a "Long run" in week 1 reads oddly (included in the R1 journey score, not a separate finding).
- PA26-025/026 (post-race recovery, marathon phase collapse) need race completion or regeneration near race day. They could not be reached in the audit window; their domain evidence from PR #72 stands.

## Assessment

A careful, honest, privacy-first running coach with reliable recording on clean input and strong crash recovery. Its weaknesses are in everyday history management (no delete or edit), information density on the run detail, and surfacing the critical feasibility verdict early.
