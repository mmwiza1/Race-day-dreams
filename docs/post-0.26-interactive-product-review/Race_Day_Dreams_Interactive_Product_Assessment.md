---
title: "Race Day Dreams — Interactive Product Assessment and Competitive Market Review"
subtitle: "Published build 0.26.0-test1 / 39 · Android emulator review · December 2026"
---


# 1. Executive summary
**Race Day Dreams 0.26.0-test1 / 39: interactive product assessment and competitive market review**

### What was done

- The **published 0.26 APK** was installed on an Android API 28 emulator (1080 × 2280, 440 dpi, software rendering, no KVM) and used through its UI for every accessible feature. All nine user journeys (R1–R3, S1–S3, B1–B3) were run by hand. See EMULATOR_ENVIRONMENT.md.
- **Coverage:** 100 production features inventoried. 65 were executed interactively, 3 of them with injected synthetic GPS. 13 were partially verified, 12 rely on prior CI evidence and 10 are unverified.
- **Evidence:** 32 screens scored and 362 screenshots captured.
- **Guides:** 52 exercise guides reviewed in the app. All 382 were checked automatically for structure and illustrations.
- **Competitors:** 13 assessed by desk research only. None was installed or used.
- **Not covered:**
  - iOS was not executed, because no simulator is available.
  - No screen reader was driven. Accessibility was inspected through the accessibility tree, large text, dark mode and compact width.
  - GPS was synthetic. Physical Galaxy S24 and iPhone acceptance remains outstanding.
  - All data was entered on a single emulator day. This is not months of real use.

### Headline assessment

Race Day Dreams is a **good, trustworthy multi-sport app** (weighted product score **73.8 / 100**). Its strengths are:

- data integrity under interruption;
- correct analytics;
- high-quality exercise guides;
- an honest coaching voice;
- a free, offline, account-free privacy position that no benchmarked competitor matches.

Its weaknesses are concentrated in a small number of **fixable gaps in existing features**. It does not need broad new capability.

1. **UX26-001 (High).** Strength preparation, the 0.26 headline feature, did not appear in any of the five live strength workouts started. The engine works in tests, but the screen never receives a plan.
2. **No way to remove bad running data.**
   - A live recording cannot be discarded (UX26-030).
   - A saved run cannot be deleted or corrected (UX26-002).
   - One accidental tap produced a permanent 0.0 km run that changed weekly counts.
3. **Correcting a strength set mid-workout is impossible** (UX26-032).
4. **Gym Now credibility gaps.**
   - "No compatible alternative" for common dumbbell exercises (PA26-028; 2 of 2 attempts).
   - Requested duration shown as the estimate (PA26-001).
   - Q-Rope/rower selections ignored (PA26-003).
5. **Climbing is hard to find** (PA26-009) and absent from Calendar and load (PA26-008).

### Findings

- **New interactive findings: 34 UX26.**
  - 1 High, 7 Medium, 26 Low.
  - By type: 5 confirmed functional defects, 21 usability friction, 6 visual inconsistencies, 2 discoverability.
  - No Critical findings and no new security issues.
- **Previous findings:** 7 PA26 reproduced and 1 partially reproduced. Time-dependent coaching findings could not be reproduced on a fixed emulator date and remain open from PR #72.

### Scores

| | Previous (synthetic) | Interactive |
|---|---|---|
| Product (18 common areas, weighted) | 75.3 | 73.5 |
| Product (all 20 areas) | — | 73.8 |
| Journeys, mean of 9 | 71.3 | 74.1 |

The build is identical in both columns. The differences reflect method, not product change.

### Ten highest-value recommendations

See PRIORITISED_RECOMMENDATIONS.md.

1. Fix strength preparation rendering and add an end-to-end test (1.1).
2. Discard for live recordings (1.7).
3. Run delete and guarded edit (1.2).
4. Equipment-aware alternatives and honest duration estimates (1.3).
5. Edit or remove saved sets during a live workout (2.10).
6. Show the race feasibility verdict before plan creation (2.1).
7. Climbing entry on Home or onboarding, and climbing in Calendar (5.2, 4.3).
8. Consistent working-set counts (1.4).
9. "Not feeling 100%?" offers a short fatigue adjustment (3.4).
10. Persist the onboarding draft; add a treadmill/manual log to Run now (2.11, 2.12).

**Do not implement:** social feeds, subscriptions, advertising or cloud accounts merely because competitors have them. Do not soften the honest readiness verdict.

### Where to look

- Full report: `Race_Day_Dreams_Interactive_Product_Assessment.pdf` / `.docx` / `.md` (this directory).
- Registers: FINDINGS_REGISTER.md, FEATURE_SCORECARDS.md, SCREEN_SCORECARDS.md, STRENGTHS_REGISTER.md.
- Journeys: user-journeys/.
- Outstanding owner and device acceptance: OUTSTANDING_OWNER_ACCEPTANCE.md.


# 2. Product overview

Race Day Dreams is a free, offline, account-free Android and iOS application for running, strength training and bouldering. It combines race-goal running programmes with GPS recording, a strength logger and generator (Gym Now and programmes) backed by a 382-exercise illustrated catalogue, a bouldering session logger, and a shared Progress view. Release 0.26 added intelligent workout preparation (Quick, Standard, Extended, Skip) for running and strength.

![e1-home-01-after-onboarding](report-assets/e1-home-01-after-onboarding.jpg){width=1.45in} ![e4-r1-18-home](report-assets/e4-r1-18-home.jpg){width=1.45in} ![e4-s1-01-strength-fresh](report-assets/e4-s1-01-strength-fresh.jpg){width=1.45in} ![e4-b1-12-bouldering-empty](report-assets/e4-b1-12-bouldering-empty.jpg){width=1.45in}

*Figure 1. Home, a new runner's Today, Strength and Bouldering. Screens: e1-home-01-after-onboarding, e4-r1-18-home, e4-s1-01-strength-fresh, e4-b1-12-bouldering-empty.*


# 3. Audit methodology
### What was tested

- **Build under test:** the published `Race-Day-Dreams-0.26.0-test1.apk` (versionCode 39, release-signed, SHA-256 `49c4213d…077b`). It was not rebuilt or modified. The production source at `3ac6a252` is identical to the source tested by the previous audit: `git diff 3ac6a252 -- app sharedDomain sharedUi` is empty.
- **Device:** Android 9 (API 28) x86_64 emulator, 1080 × 2280 px, 440 dpi, with software CPU and GPU emulation (no KVM). See EMULATOR_ENVIRONMENT.md.
- **Interaction:** every observation in this review comes from real taps, typing, swipes, system key events, permission dialogs, location injection, process kills and a device cold boot. These were driven through `adb` and the UI Automator accessibility tree. The tooling is `scripts/audit/ui.py` plus small shell loops. It is development-only and not packaged.

### Evidence levels used in every register

| Level | Meaning |
|---|---|
| **Executed (interactive)** | Performed in the published app through the UI on the emulator; screenshot captured. |
| **Executed (artifact)** | Checked automatically against the published APK file itself (e.g. artwork bytes). |
| **Partially verified** | Part of the flow was executed; the rest needed data, time or hardware that was not available. |
| **Prior evidence** | Not re-executed here; the previous audit (PR #72) or 0.26 release CI covers it on identical source. |
| **Unverified** | Neither executed nor covered. Scored N/A. |

Source code was read only to explain what the UI showed (root cause) or to explain why a path does not exist. Source reading never replaced executing a feature, and no feature is reported as passing from source inspection alone.

### Profiles and data

- **HYB (hybrid):** created entirely through the UI. Half marathon "Spring Half" on 18 Apr 2027, 3 runs a week (Tue/Thu/Sat), gym Mon/Wed. Then, through the UI: a GPS run, a bouldering session (3 problems), two generated Gym Now sessions, a strength programme (Get stronger, 2 days a week, barbell) and the programme workout "Full body 1".
- **Fresh profiles** for the journeys were made with `pm clear` followed by the UI onboarding (see user-journeys/).
- **Seeded history:** where a journey needs months of history, this is stated in that journey. No months-long usage is claimed. A simulated history is never described as real use.
- No genuine owner data or health data was used. No Health Connect provider exists on the image.

### Location (GPS) testing

A synthetic route was injected with `adb emu geo fix` (one fix every 2 s, about 6 m per fix). This shows how the app handles a stream of good fixes, pause/resume, backgrounding and process death. **It is not evidence of real-world GPS accuracy.** The emulator cannot inject poor horizontal accuracy, batched or delayed delivery, or stationary drift. Those cases are therefore *Unverified* here, and physical Galaxy S24 GPS validation remains outstanding.

### Timing

Software emulation is many times slower than a phone. **No responsiveness, frame-rate or duration observation from this emulator is reported as a performance finding.** Logging efficiency is measured in **actions** (taps, text entries, confirmations) and **screen transitions**, not seconds. Emulator speed is not human task time.

### Accessibility

TalkBack is not present on this AOSP system image, and Play services are not available to install it. Accessibility was therefore assessed through:
- the accessibility node tree (content descriptions and labels, as TalkBack would announce them);
- font scale 1.3 and 2.0 (`settings put system font_scale`);
- display-size and narrow-width runs (`wm density` / `wm size`);
- light and dark themes (`cmd uimode night`).

These checks are **not** a screen-reader test. TalkBack and VoiceOver on physical devices remain owner acceptance items.

### Exercise guides

- **Automated, all 382:** the previous audit's catalogue sweep (identical source) plus a new check of the published APK: all 377 `guide_*.webp` files are present byte-for-byte.
- **Interactive:** a risk-based sample of 52 exercises, each opened through library search, with the "How to do it" tab, illustration, muscle map and steps captured. The sample covers technically demanding, recently added, unilateral, equipment-variant and unusual-logging exercises, and the 0.26 preparation additions. Only those 52 were inspected on screen; the other 330 were **not** visually inspected in this review.

### Scoring

The rubrics and weights are those set in the brief; they are reproduced in FEATURE_SCORECARDS.md and PRODUCT_QUALITY_SCORECARD.md. Every score cites observations. Where a dimension could not be observed it is N/A with a reason, and the coverage figure next to the score shows how much was observed. Unverified dimensions are never removed in order to raise a score.

A score that differs from the previous audit's score is **not** a product improvement or regression. The production code is identical; differences reflect the new evidence (interactive vs. source/domain), and each material difference is explained in PREVIOUS_AUDIT_COMPARISON.md.

### Competitors

Competitor findings are **desk research** from public product pages, help centres and app-store listings, dated 15 Dec 2026 (COMPETITOR_RESEARCH_SOURCES.md). No competitor app was installed or used: the emulator has no Play Store, and no subscriptions were bought. Competitor standings are therefore qualitative, and no precise competitor scores are assigned.


# 4. Emulator environment
### Environment

| Item | Value |
|---|---|
| Host | Linux cloud container, 4 vCPU, 15 GB RAM, **no KVM / no hardware virtualisation** (`/dev/kvm` absent, CPU has no vmx/svm flags) |
| Emulator | Android Emulator 37.3.10.0, headless (`-no-window`) |
| CPU acceleration | **None** — QEMU TCG software emulation (`-accel off`, `ANDROID_I_WANT_MY_TCG=yes`) |
| Rendering | SwiftShader software GPU (`-gpu swiftshader_indirect`) |
| System image | Android 9 (API 28) x86_64 "default" — the only image installed; API 28 is the app's minimum SDK |
| Device profile | 1080 × 2280 px, 440 dpi (≈ 393 × 829 dp; a typical modern 6.2″ phone width) |
| Emulated RAM | 3 GB; data partition 6 GB, wiped at boot (`-wipe-data`) |
| Animations | Disabled (window, transition, animator scales 0) to reduce load |
| Build under test | **Published** `Race-Day-Dreams-0.26.0-test1.apk`, downloaded from the `development` release; SHA-256 `49c4213d47b1dbb0a3316e8061f388ee54c0c2914911cdb6b6ec17957938077b` (matches the published checksum); versionName 0.26.0-test1, versionCode 39, minSdk 28, targetSdk 35; release-signed |
| Driving method | `adb shell input` taps/text/keys plus `uiautomator dump` to locate controls by visible text or accessibility description (`scripts/audit/ui.py`, development-only, not packaged) |

### Limitations that affect the audit

- **Speed.** Without hardware acceleration the emulator runs many times slower than a phone. The first launch triggered a *System UI isn't responding* dialog from Android itself, and screens take seconds to settle after a tap. These are artefacts of software emulation: **no timing, frame-rate or responsiveness observation from this emulator is evidence about real-device performance.** Logcat "Skipped frames" and "Davey" lines are expected here and are not reported as findings.
- **One API level.** Only API 28 was available. API 35/36 system images were not installed; downloading one (~1.5 GB) and booting it under TCG was judged impractical within the disk allowance. Behaviour specific to Android 13+ (notification permission prompt, Health Connect as a system module, predictive back, 14+ foreground-service types) is therefore **not** covered interactively.
- **No Google Play services, no Health Connect provider.** The app correctly reports that Health Connect needs installing; imports from Health Connect/Samsung Health cannot be exercised.
- **No compact-width or physical-device run.** Large text and narrow width are tested by changing font scale and display size on the same emulator (E3).
- **iOS.** No macOS host or simulator is available. Interactive iOS functionality is **unverified** in this audit; prior Apple CI evidence from 0.26 is preserved but not re-run.

### Acceptance gate

| # | Requirement | Result | Evidence |
|---|---|---|---|
| 1 | Boot the emulator | Pass (after freeing disk and switching to `-accel off`; earlier attempts failed on disk space and an obsolete flag) | `sys.boot_completed=1` |
| 2 | Install Race Day Dreams | Pass — published APK, `adb install` Success (110 s) | `dumpsys package`: 0.26.0-test1 / 39 |
| 3 | Launch the app | Pass — `CoachActivity` resumed | e0-02-starting-path |
| 4 | Capture a screenshot | Pass | all `screens/` |
| 5 | Interact with a visible control | Pass — tapped "Train for a race", checkboxes, "Continue" | e0-03-after-tap, e0-05b |
| 6 | Navigate between screens | Pass — onboarding steps 1–4, then Home, Plan, Calendar, Progress, Strength tabs | `e1-r1-tab-*.webp` |
| 7 | Enter information into a form | Pass — goal, approach, runs per week, running days, review, "Create my programme" | e0-04-form-entry, e1-onb-05-step4 |
| 8 | Read application logs | Pass — `adb logcat --pid` | evidence/e0-logcat-sample.txt |
| 9 | Reset an isolated profile | Pass — `pm clear org.racedaydreams`, relaunch shows the first-run starting path | e0-06-after-reset |

The gate is passed. The audit continues with real interaction on this emulator, labelled as such.

### Data seeding

Long histories are seeded through the app's **own supported restore path**: a complete backup ZIP is produced by the production backup encoder (`SqliteApplicationBackup`) from a synthetic database in a development-only JVM fixture, pushed to the emulator's Downloads folder, and restored through *Settings → Restore* in the UI. Everything else is entered through the UI. Each journey states which data came from which route.


# 5. Audit coverage and limitations

| Audit status | Features |
|---|---|
| Executed interactive | 62 |
| Partially verified | 13 |
| Prior evidence | 12 |
| Unverified | 10 |
| Executed interactive (synthetic GPS) | 3 |
| **Total** | **100** |

Limitations: iOS was not executed (no simulator); no screen reader was driven (TalkBack is absent from the image); GPS was injected synthetically; the emulator uses software rendering, so timings are not device evidence; every journey's data was entered on one emulator day; competitors were assessed by desk research only.


# 6. Application feature inventory
Starts from the previous audit's 89 features (F-001…F-114) and adds 11 features found only by navigating the published app (F-120…F-130). Every feature has an interactive status; *Prior evidence* means the previous audit's CI or domain evidence still stands but nothing new was executed here. The machine-readable source is `evidence/feature-inventory.tsv`; `feature-assessment.xlsx` combines it with the scores.

| Interactive status | Features |
|---|---|
| Executed interactive | 62 |
| Executed interactive (synthetic GPS) | 3 |
| Partially verified | 13 |
| Prior evidence | 12 |
| Unverified | 10 |
| **Total** | **100** |

| ID | Feature | Discipline | Interactive status | Result |
|---|---|---|---|---|
| F-001 | Bottom navigation (Home, Plan, Calendar, Progress, Strength) | Shell | Executed interactive | Pass |
| F-002 | Back navigation and back stack | Shell | Executed interactive | Pass with friction |
| F-003 | First-run welcome and starting path | Shell | Executed interactive | Pass; no climbing path |
| F-004 | Discipline colours and themes (light/dark) | Shell | Executed interactive | See E3 |
| F-005 | Reminder notification routing | Shell | Prior evidence | CI-executed (previous) |
| F-010 | Home (Today) | Home | Executed interactive | Pass with gaps |
| F-011 | Race goal creation and editing | Planning | Executed interactive | Pass; single goal |
| F-012 | Running plan generation | Planning | Executed interactive | Pass |
| F-013 | Plan screen | Planning | Executed interactive | Pass with friction |
| F-014 | Planned workout detail with preparation | Running | Executed interactive | Pass |
| F-015 | Weekly review and adaptive coaching | Planning | Prior evidence | Domain-executed (previous) |
| F-016 | Session-level adjustment proposals | Planning | Unverified | — |
| F-017 | Availability and unavailable days | Planning | Partially verified | Pass |
| F-018 | Calendar | Planning | Executed interactive | Pass with gaps |
| F-019 | Feasibility and readiness wording | Planning | Executed interactive | Pass (Plan only) |
| F-020 | Run Now | Running | Executed interactive | Pass |
| F-021 | GPS run recording | Running | Executed interactive (synthetic GPS) | Pass |
| F-022 | Pause, resume, background | Running | Executed interactive (synthetic GPS) | Pass |
| F-023 | Recording recovery after process death | Running | Executed interactive | Pass; not surfaced on Home |
| F-024 | Structured workout cues | Running | Partially verified | Pass with wording issue |
| F-025 | Treadmill and manual run logging | Running | Executed interactive | Pass with friction |
| F-026 | Activity detail | Running | Executed interactive | Pass, dense |
| F-027 | Activity editing and deletion | Running | Executed interactive | Fail: absent |
| F-028 | Run comparison, Run Score, feedback | Running | Partially verified | Pass |
| F-029 | Long-run durability card | Running | Executed interactive | Pass, noisy |
| F-030 | Link unplanned run to plan workout | Running | Prior evidence | Inspected (previous) |
| F-031 | Race day page | Running | Partially verified | — |
| F-032 | Baseline and assessment | Running | Executed interactive | Pass, wording |
| F-033 | Running preparation | Running | Executed interactive | Pass |
| F-034 | Routine library | Running | Executed interactive | Pass |
| F-035 | Shoe tracking | Running | Partially verified | — |
| F-036 | Running history | Running | Executed interactive | Pass |
| F-037 | Running PBs and best efforts | Running | Partially verified | — |
| F-038 | Training trends (running) | Running | Executed interactive | Pass |
| F-039 | Dream Routes | Running | Executed interactive | Pass |
| F-040 | Live route map | Running | Executed interactive (synthetic GPS) | Pass |
| F-041 | BLE heart-rate sensor | Running | Unverified | Needs device |
| F-050 | Strength Today dashboard | Strength | Executed interactive | Pass with gaps |
| F-051 | Gym Now | Strength | Executed interactive | Defects reproduced |
| F-052 | Programme generation | Strength | Executed interactive | Pass with friction |
| F-053 | Programme builder (authored) | Strength | Prior evidence | CI-executed (previous) |
| F-054 | Scheduled gym sessions | Strength | Executed interactive | Placeholder |
| F-055 | Live workout logging | Strength | Executed interactive | Pass |
| F-056 | Historical workout logging | Strength | Executed interactive | Pass with friction |
| F-057 | Workout drafts and restoration | Strength | Executed interactive | Pass |
| F-058 | Exercise library | Strength | Executed interactive | Pass with friction |
| F-059 | Exercise guide | Strength | Executed interactive | Pass |
| F-060 | Exercise replacement | Strength | Executed interactive | Defect reproduced |
| F-061 | Equipment selection and configurations | Strength | Executed interactive | Defect reproduced |
| F-062 | Set types | Strength | Executed interactive | Pass |
| F-063 | Strength preparation | Strength | Executed interactive | Fail |
| F-064 | Rest timer | Strength | Partially verified | — |
| F-065 | Workout completion and cancellation | Strength | Executed interactive | Pass |
| F-066 | Strength history | Strength | Executed interactive | Count mismatch |
| F-067 | PB records and manual PB entry | Strength | Executed interactive | Partially verified |
| F-068 | Strength analytics | Strength | Executed interactive | Pass |
| F-069 | Exercise-specific analytics | Strength | Executed interactive | Pass |
| F-070 | Progression recommendations | Strength | Prior evidence | Domain-executed (previous) |
| F-071 | Training recovery and balance | Strength | Prior evidence | Domain-executed (previous) |
| F-072 | Custom exercises | Strength | Prior evidence | CI-executed (previous) |
| F-073 | Mobility routines and shortcut | Strength | Executed interactive | Pass |
| F-074 | Gym association | Strength | Prior evidence | Domain-executed (previous) |
| F-080 | Bouldering home | Bouldering | Executed interactive | Pass, hidden |
| F-081 | Live session logging | Bouldering | Executed interactive | Pass |
| F-082 | Review and save | Bouldering | Executed interactive | Pass |
| F-083 | Session edit and delete | Bouldering | Executed interactive | Pass |
| F-084 | Bouldering history | Bouldering | Executed interactive | Pass; feature gaps |
| F-085 | Grade systems | Bouldering | Executed interactive | Pass |
| F-086 | Bouldering backup and restore | Bouldering | Executed interactive | Pass |
| F-090 | Progress dashboard | Progress | Executed interactive | Pass |
| F-091 | Achievements and milestones | Progress | Partially verified | — |
| F-092 | Body measurements | Progress | Prior evidence | CI-executed (previous) |
| F-093 | Race results and prediction | Progress | Unverified | — |
| F-094 | Weekly summaries | Progress | Executed interactive | Pass |
| F-100 | Settings | Settings | Executed interactive | Pass |
| F-101 | Backup export and restore | Settings | Executed interactive | Pass with gaps |
| F-102 | Storage management | Settings | Partially verified | — |
| F-103 | Health Connect import | Integrations | Unverified | Needs device |
| F-104 | Health Connect write | Integrations | Unverified | Needs device |
| F-105 | Apple Health import | Integrations | Unverified | No Apple environment |
| F-106 | Health intelligence | Integrations | Unverified | — |
| F-107 | Duplicate activity reconciliation | Integrations | Prior evidence | Domain-executed (previous) |
| F-108 | Evening reminders | Settings | Partially verified | — |
| F-109 | In-app updates | Settings | Partially verified | — |
| F-110 | Diagnostic export | Settings | Prior evidence | Inspected (previous) |
| F-111 | GPX import and export | Integrations | Prior evidence | Inspected (previous) |
| F-112 | Boot receiver | System | Unverified | — |
| F-113 | iOS recording accessory | iOS | Unverified | — |
| F-114 | Health permission rationale | System | Unverified | — |
| F-120 | Live Coach entry and battery-optimisation prompt (new) | Running | Executed interactive | Pass |
| F-121 | Location permission denial path (new) | Running | Executed interactive | Pass with friction |
| F-122 | Gym Now designer: time, equipment, focus, goal, experience (new) | Strength | Executed interactive | Defects reproduced |
| F-123 | Equipment busy? and Swap exercise (new) | Strength | Partially verified | — |
| F-124 | Unfinished workout card in Gym Now (new) | Strength | Executed interactive | Pass |
| F-125 | Unsaved bouldering session resume (new) | Bouldering | Executed interactive | Pass, hidden |
| F-126 | Interrupted run recovery screen (new) | Running | Executed interactive | Pass |
| F-127 | Log and adjust Home card (Not feeling 100%, Add weight) (new) | Home | Partially verified | — |
| F-128 | Plan "Why and your options" readiness sheet (new) | Planning | Executed interactive | Pass |
| F-129 | Exercise guide tabs: Overview, How to do it, History, Progress (new) | Strength | Executed interactive | Pass with friction |
| F-130 | Library starting points, For you / Favourites / Recent (new) | Strength | Executed interactive | Pass |


# 7. Running assessment
Published 0.26.0-test1 APK, Android API 28 emulator. Screenshots are in `screens/` (names below). GPS uses synthetic `geo fix` injection only and is **not** evidence of real-world GPS accuracy.

### What was executed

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

### What works well

- **Honest coaching copy.** The Plan's readiness verdict says plainly that a no-history runner cannot be prepared for a half marathon in 18 weeks. It explains why and lists concrete options: add recent running, choose a later race, build to 10K first, add a day, or run/walk with professional advice (e2-plan-01/02). Few consumer apps are this candid.
- **Recording accuracy on clean input.** 29 fixes at 6 m produced 0.17 km and 5:34/km against an expected 0.174 km and 5:33/km. Pause excluded about 160 m of injected movement, and the route drew the pause as a gap (e2-run-12…14, 23).
- **Data safety.** After `kill -9` mid-run, the recorded portion (216 observations, 4:28 elapsed) was offered for recovery, and the recovered run was correct (0.6 km). Background recording continued with an ongoing notification and a Pause action.
- **Transparent preparation accounting.** "No extra jog is added, so no running is counted twice". The disclaimer avoids injury-prevention claims (e2-run-03).
- **Delight.** Dream Route Tokyo progress works offline with landmarks (e2-run-26).

### What does not work well

- **No way to delete or correct a run** (UX26-002, Medium). A test or accidental recording stays in weekly totals permanently.
- **Feasibility is only revealed after commitment** (UX26-003, Medium). Home shows an ordinary race countdown.
- **Run detail is very long** (UX26-006, Medium): about 20 screen-heights for a 0.6 km run, including a "Long-run durability" card that does not apply.
- **Headline pace is elapsed pace** (UX26-007, Low): 7:28/km against about 6:06/km moving pace.
- **Recording state messages:** a stale "Precise location is needed" message (UX26-008, root cause confirmed), the denial message below the fold (UX26-009), and "282 sec remaining" (UX26-010).
- **Recovery is not surfaced on Home** after a crash (UX26-005).
- **Beginner preparation modes all show 1 min** (UX26-016; intentional F26-25, but confusing).

### Coaching observations (interactive)

- Week 1 for a no-history half-marathon runner: easy 15 min ×2 plus a "Long run" of 15 min. Week 10: easy 23 min ×2 plus a long run of 27 min with 5-minute warm-up and 6-minute cool-down segments. This is conservative and run/walk-based, consistent with the readiness verdict. Calling a 15-minute session a "Long run" in week 1 reads oddly (included in the R1 journey score, not a separate finding).
- PA26-025/026 (post-race recovery, marathon phase collapse) need race completion or regeneration near race day. They could not be reached in the audit window; their domain evidence from PR #72 stands.

### Assessment

A careful, honest, privacy-first running coach with reliable recording on clean input and strong crash recovery. Its weaknesses are in everyday history management (no delete or edit), information density on the run detail, and surfacing the critical feasibility verdict early.

![e2-run-12-rec-moving](report-assets/e2-run-12-rec-moving.jpg){width=1.45in} ![e4-r1-33-treadmill-saved](report-assets/e4-r1-33-treadmill-saved.jpg){width=1.45in} ![e4-r2-04-finish-dialog](report-assets/e4-r2-04-finish-dialog.jpg){width=1.45in} ![e4-r3-16-marathon-plan](report-assets/e4-r3-16-marathon-plan.jpg){width=1.45in}

*Figure 2. Recording, treadmill result, recorder finish dialog (no discard) and the honest marathon verdict. Screens: e2-run-12-rec-moving, e4-r1-33-treadmill-saved, e4-r2-04-finish-dialog, e4-r3-16-marathon-plan.*


# 8. Strength assessment
Published 0.26.0-test1 APK, Android API 28 emulator, HYB profile created through the UI.

### What was executed

| Area | Status | Evidence |
|---|---|---|
| Strength dashboard, history cards, More detail | Executed | e1-hyb-15, e2-str-21, e2-str-28 |
| Gym Now hub (open, planned, design, quick, build, favourites, repeat) | Executed (designer, planned) | e2-gym-01, e2-str-22 |
| Design a workout for me: time, 20 equipment chips, focus, goal | Executed | e2-gym-02…06, e2-gym-19 |
| Alternatives / swap | Executed | e2-gym-07, e2-gym-20 |
| Programme wizard → 12 sessions → accept | Executed | e2-prog-create-01…09 |
| Live workout: kg/reps entry, Repeat, drop set, invalid input, back-out and resume | Executed | e2-str-09…20 |
| Recovery after device power-off | Executed (cold boot) | e2-str-21…23 |
| Finish early → summary → mobility shortcut | Executed | e2-str-25…27, e2-gym-15/16 |
| Strength preparation (0.26) | **Executed: does not render** (UX26-001) | e2-gym-21/24/26, e2-str-07/08/20 |
| Exercise library search and filters | Executed | e2-lib-01, e2-lib-search-* |
| Exercise guides (52 interactive) | Executed | screens/guides/, evidence/guide-review.md |
| Historical edit, manual PB, exercise analytics, Q-Rope/rower logging | See journeys S2/S3 | user-journeys/ |

### Logging efficiency (actions, not seconds)

| Task | Actions | Screen transitions | Mandatory fields | Notes |
|---|---|---|---|---|
| First set of an exercise (kg + reps) | 5 (tap kg, type, tap reps, type, ✓) | 0 | 2 | For bodyweight, 3 (reps only) |
| Repeat the previous set | 2 (Repeat, ✓) | 0 | 0 | Pre-filled; one tap fewer would match Strong/Hevy "tick to repeat" |
| Drop set | +1 (toggle) on the next set | 0 | 0 | Clearly labelled on the row and the summary |
| Correct an entered weight before saving | Clear field + retype | 0 | — | Invalid input rejected silently (UX26-011) |
| Move to next exercise | 1 (chip) | 0 | — | No auto-advance after target sets (UX26-015) |
| Finish early | 2 (Finish, Finish early and save) | 1 | 0 | Safe partial save, prescription retained |
| Resume after leaving | 1 (Continue workout) | 1 | 0 | Data preserved |
| Recover after power loss | 3 (Strength → Gym now → Review) | 2 | 0 | Not surfaced on Home/Strength (UX26-005) |
| Whole 3-set + 1 drop-set exercise | ≈ 13 actions | 0 | — | Comparable to established loggers |

Entered information was preserved in every interruption tested: back navigation, process death, and a device cold boot.

### What works well

- **Robust logging.** No data was lost through back navigation, a process kill or a full power-off. The recovered workout clearly excluded the interruption time.
- **Clear semantics.** Warm-up sets are explicitly excluded from working sets, PBs, volume and progression. Drop sets are labelled. Finishing early keeps the original prescription.
- **Programme wizard.** Sensible defaults and a readable preview (Back Squat, Bench, DB Row, Hip Thrust, 3×4–6 at RPE 6–8, 2.5-minute rest). Versioned programmes with dates.
- **Catalogue and guides.** Search handles aliases ("RDL"), the new equipment (Q-Rope ×14, rower) and preparation drills. The guides combine phase illustrations, a two-view muscle map, equipment, start position, numbered steps and cues (see the guide review).

### What does not work well

- **UX26-001 (High):** the 0.26 strength preparation, including progressive warm-up sets, never appears, although the preview promises it.
- **Equipment-aware generation gaps reproduced:** Q-Rope-only produces bodyweight work and "no pulling exercise fits" (PA26-003). Dumbbell arms finds no alternative to Hammer Curl (PA26-028). Preview time equals the requested time (PA26-001).
- **Analytics consistency:** the working-set count differs between the summary (4) and history (3) for one session (UX26-012).
- **Navigation friction:** Done returns to the generated preview (UX26-014); the exercise library is buried (UX26-026); the guide's Overview tab has no illustration (UX26-017).

### Assessment

The core logging loop is solid, safe and competitive with dedicated loggers on data integrity. Its 5-action first set and 2-action repeat are close to Strong/Hevy. The product's differentiators, equipment-aware generation and intelligent preparation, are where the interactive defects concentrate.

![e4-s1-07-suggested](report-assets/e4-s1-07-suggested.jpg){width=1.45in} ![e4-s1-09-replace](report-assets/e4-s1-09-replace.jpg){width=1.45in} ![e4-s1-15-optional-warmup](report-assets/e4-s1-15-optional-warmup.jpg){width=1.45in} ![e4-s1-17-saved](report-assets/e4-s1-17-saved.jpg){width=1.45in}

*Figure 3. Generated session, empty alternatives (PA26-028), no preparation (UX26-001) and the saved summary. Screens: e4-s1-07-suggested, e4-s1-09-replace, e4-s1-15-optional-warmup, e4-s1-17-saved.*


# 9. Bouldering assessment
Published 0.26.0-test1 APK, Android API 28 emulator.

### What was executed

| Area | Status | Evidence |
|---|---|---|
| Discovering bouldering (onboarding, Home, Strength) | Executed | e1-hyb-01, e1-hyb-14, e1-hyb-17, e2-boulder-01 |
| Live session: timer, Add problem, grade grid V/Font, attempts, Flash/Sent/Not sent | Executed | e2-boulder-02…04 |
| Process kill mid-session → resume | Executed | e2-boulder-05/06 |
| Finish and review: date, climbing time, location, problem list, save | Executed | e2-boulder-07/08 |
| Strength dashboard bouldering card ("1 session · 2 sends · hardest V3 · 4 weeks") | Executed | e2-str-28 |
| Progress → Bouldering tab | Executed | e2-prog-01 |
| Calendar | Executed: **session absent** (PA26-008) | e2-cal-01/02 |
| Editing / deleting a saved session, project tracking, multi-week grade progression | See journeys B1–B3 | user-journeys/ |

### What works well

- **Fast logging at the wall.** Adding a problem takes 3 taps (Add, grade, Save), plus one tap per extra attempt. The V-scale/Font toggle and a VB–V17 grid cover gym and outdoor use. Totals (attempts, sends, flashes) were correct: 9 / 2 / 0 for V2 ×1 sent, V3 ×3 sent and V4 ×5 not sent.
- **Draft safety.** A forced process kill kept all 3 problems. The Bouldering screen offered "Unsaved session · Resume session".
- **Integration into Strength and Progress.** The dashboard card and the Progress tab show sessions, sends and hardest grade over a period.

### What does not work well

- **Discoverability (PA26-009, reproduced).** The starting path has no climbing option. Home has no climbing entry. Bouldering sits 3 scrolls and 1 tap deep in Strength → More detail.
- **Calendar and recovery integration (PA26-008, reproduced and narrowed).** Sessions are missing from Calendar and from Home's "next 7 days". Progress does include them.
- **Resurfacing after interruption** is limited to the Bouldering screen (UX26-005).
- **Semantics:** a one-attempt climb defaults to "Sent" rather than "Flash" (UX26-025).
- **Feature gaps for experienced climbers** (not defects): no named projects or problem identity across sessions (PA26-010), no route/wall or angle, no board-specific grades, no attempt timeline per project, no hangboard protocols. Crimpd, KAYA and Vertical-Life cover these (see COMPETITIVE_MARKET_REVIEW.md).

### Assessment

Logging is simple, correct and robust, and it is valuable for beginners and recreational climbers who want a basic record alongside running and gym work. For experienced, project-focused climbers it is a basic tracker, not a climbing training tool. The integration gaps (Calendar, Home, onboarding) make it feel like a side feature even though the data model already supports more.

![e4-b1-14-add-problem](report-assets/e4-b1-14-add-problem.jpg){width=1.45in} ![e4-b1-16-v0-notsent](report-assets/e4-b1-16-v0-notsent.jpg){width=1.45in} ![e4-b1-19-saved](report-assets/e4-b1-19-saved.jpg){width=1.45in} ![e4-b3-09-climbing-stats](report-assets/e4-b3-09-climbing-stats.jpg){width=1.45in}

*Figure 4. Add problem, flash definition, saved session and statistics. Screens: e4-b1-14-add-problem, e4-b1-16-v0-notsent, e4-b1-19-saved, e4-b3-09-climbing-stats.*


# 10. Hybrid training assessment
HYB profile (half marathon plus gym Mon/Wed) created through the UI. Then, also through the UI: a run, a climbing session, two generated gym sessions, a strength programme and a programme workout. Published APK, API 28 emulator.

### Observed cross-discipline behaviour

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

### What works well

- Running, strength and climbing data coexist without cross-contamination. The strength session did not complete or alter the planned run, and the climbing session did not change strength volume. PBs stayed within their discipline.
- One Progress overview with all three disciplines and consistent period selection.
- A clear policy for spontaneous training: it is kept separate, and the plan is not silently rewritten.

### What does not work well

- The hybrid promise starts poorly: gym days chosen during onboarding generate empty placeholders instead of a programme (UX26-004). A hybrid user must discover the separate programme wizard.
- Climbing is not part of the weekly picture on Home or Calendar (PA26-008).
- The race feasibility verdict is not visible where a hybrid user plans the week (Home) (UX26-003).
- Recovery interactions between the heavy lower-body session and the next day's run could not be observed in an emulator day. The previous audit's domain findings (PA26-025, hybrid recovery) remain the evidence.

### Assessment

Race Day Dreams is one of very few free, offline apps that plan running and strength in one calendar and record climbing alongside both, which is a genuine differentiator. The data model is sound. The onboarding hand-off between running and strength, and the inclusion of climbing in the weekly views, are the missing pieces.


# 11. Supporting functionality assessment

Settings, preparation preferences, backup and restore, the exercise library and guides, and the update section were all used in the published build. Backup and restore preserved runs, workouts, climbs and routes, but the complete backup is reached from 'Record a run' rather than Settings (PA26-016) and a restore leaves no lasting confirmation (UX26-022). The exercise library is good once found (aliases, equipment filters) but is buried under Strength → More detail (UX26-026). Details: FEATURE_SCORECARDS (Settings, Shell and Planning rows).

![e3-settings-03-prep-pref](report-assets/e3-settings-03-prep-pref.jpg){width=1.45in} ![e3-settings-07-export](report-assets/e3-settings-07-export.jpg){width=1.45in}

*Figure 5. Preparation preference and backup in Settings. Screens: e3-settings-03-prep-pref, e3-settings-07-export.*


# 12. Visual design assessment
Build: published 0.26.0-test1 / 39 on emulator-5554 (API 28, 1080 × 2280, 440 dpi). Configurations are switched with system settings only; the app is not modified.

| Configuration | How | Screens captured |
|---|---|---|
| Light, 100% text (default) | — | all E1–E4 captures |
| Dark | `cmd uimode night yes` | `e3-dark-{home,plan,calendar,progress,strength}` (+ `-2` scrolled) |
| Large text 130% (largest standard Android setting) | `font_scale 1.3` | `e3-font130-*` |
| Very large text 200% | `font_scale 2.0` | `e3-font200-*` |
| Compact phone, 360 dp wide, 130% text | `wm size 720x1520`, `wm density 320` | `e3-compact-*` |
| Accessibility tree (screen-reader proxy) | `uiautomator dump` | `evidence/a11y/*.xml` |

### Results

**Dark theme: good.** Every tab keeps its discipline colours and contrast. Cards, chips and the bottom bar adapt, and no white panels or unreadable text remain. One exception: the race-readiness card keeps a saturated red container in dark mode, which reads as an error for what is planning advice (same root as UX26-023).

**200% text: very good.** Content reflows without clipping. The Progress "this week" tiles switch to a stacked layout, headers wrap cleanly and buttons grow. The bottom-navigation labels do not scale beyond a cap (standard Material behaviour). The Progress tab row scrolls horizontally ("Streng…" is cut at the edge, which is acceptable for a scrollable tab row).

**130% text and compact width: defects.** The three-column tiles do not stack at this size, so words break mid-word: "2 worko/uts", "1 sessio/n", "Gym programm/e". The dark capture at default text size already shows "2 workout/s" once the value is plural (**UX26-028**, Medium).

**Accessibility tree (TalkBack proxy).**

| Screen | Clickable nodes | Without a label | Under 48 dp |
|---|---|---|---|
| Home | 13 | 0 | 0 |
| Plan | 13 | 0 | 0 |
| Calendar | 7 | 0 | 0 |
| Progress | 7 | 0 | 0 |
| Strength | 7 | 0 | 0 |
| Gym Now hub | 6 | 0 | 1 ("Quick workout", ≈37 dp — **UX26-029**) |
| Gym Now designer | 24 | 0 | 0 (three chips reported small were cut by the scroll edge, not undersized) |
| Settings | 7 | 0 | 0 |

Earlier dumps showed meaningful descriptions for composite items: the 7-day strip announces "Monday 21 December, rest day, nothing scheduled", and the active timer has the content description "Active workout time …". The Monday description is wrong for a gym day (UX26-004).

**Limits.** TalkBack is not installed on the emulator image and cannot be added without Google Play services, so no screen reader was actually driven. Focus order, live-region announcements and gesture navigation remain **unverified** and are listed in OUTSTANDING_OWNER_ACCEPTANCE.md. Colour contrast was judged visually, not measured with a contrast tool.


# 13. Accessibility assessment

Accessibility was assessed through the accessibility tree (labels, roles, touch targets), font scale 2.0, dark mode and a compact width. Most controls are labelled and layouts hold at large text, but tiles break words mid-word (UX26-028), the Quick workout target is under 48 dp (UX26-029) and saved-set check marks are unlabelled (UX26-032). **No screen reader was driven**; physical TalkBack and VoiceOver acceptance remains outstanding (section 28).


# 14. Nine interactive user journeys
Weights: Task completion 20%, Discoverability 10%, Ease of use 15%, Functional correctness 20%, Coaching suitability 10%, Analytical usefulness 10%, Reliability 10%, Error recovery 5%. Where a dimension is N/A its weight is spread proportionally across the others.

Score changes reflect a different audit method (interactive UI versus synthetic domain simulation), **not** a change in production behaviour: the same 0.26.0-test1 build was assessed both times.

| Journey | Previous (synthetic) | Interactive | Change |
|---|---|---|---|
| R1 — Beginner runner (first 5K) | 80 | 79 | -1 |
| R2 — Hybrid runner (running + strength) | 62 | 65 | +3 |
| R3 — Marathon runner (goal change) | 72 | 73 | +1 |
| S1 — Home beginner (dumbbells) | 66 | 74 | +8 |
| S2 — Intermediate gym user (programme workout) | 84 | 76 | -8 |
| S3 — Advanced lifter (history correction and analytics) | 78 | 78 | +0 |
| B1 — Beginner boulderer (first session) | 70 | 76 | +6 |
| B2 — Recreational boulderer (past sessions with strength) | 68 | 75 | +7 |
| B3 — Experienced performance climber (projects, corrections) | 62 | 71 | +9 |
| **Mean** | **71.3** | **74.1** | **+2.8** |

### Cross-journey themes

- **Error recovery is the weakest dimension** in running (UX26-030, UX26-002) and live strength logging (UX26-032); bouldering, which has Correct and Delete, scores best on it.
- **Strength preparation never rendered** in any of the five strength workouts started (UX26-001).
- **Discoverability** limits bouldering (PA26-009) and secondary running entry points (treadmill log, permission message).
- **Correctness of recorded data and analytics was good** in every journey: pace, volume, e1RM, grade statistics and edits all propagated correctly.

![User journey scores](report-assets/chart-journeys.png){width=6.5in}


## R1 — Beginner runner (first 5K)
Interactive journey on the published 0.26.0-test1 APK, Android API 28 emulator.

**Profile.** New user, no running history, wants a first 5K; two short runs a week; no gym.

**Starting state.** Fresh install state (app data cleared with `pm clear` before the journey).

**Data origin.** Every record in this journey was entered through the application UI on the emulator on a single calendar day (emulator date Tuesday 15 December 2026), except where a step changes a session date through the app's own date control. The profiles are synthetic. This journey is **not** months of real use: multi-week behaviour (progression, missed weeks, long-term trends) is assessed from the plan the app generated and from the first technical audit's simulations (PR #72), and is labelled as such.

#### Steps executed

| # | Step | What happened | Screenshots (screens/) |
|---|---|---|---|
| 1 | First launch | 'Make today yours' offers four paths; chose Train for a race | e4-r1-01-first-launch, e4-r1-02-goal |
| 2 | Baseline | Health Connect unavailable on the emulator, so 'Fill gaps or correct this baseline' was used: 4 km/week, 2 runs/week, longest 2 km. A mistyped value produced 'Check the number of runs per week' (good validation) | e4-r1-03 to e4-r1-09 |
| 3 | Leave and return | System Back on the baseline step closed the app; relaunch restarted onboarding and the entries were lost; baseline number fields open a text keyboard (UX26-034) | e4-r1-10-relaunch, e4-r1-11-a |
| 4 | Re-enter baseline | Saved; values show as 'manual', confidence Low | e4-r1-12-filled, e4-r1-13-saved |
| 5 | Programme wizard | 5K preselected; runs per week defaulted to 3 although the baseline said 2; Tue/Thu/Sat; no gym days; review and create | e4-r1-14 to e4-r1-17b |
| 6 | Home | 'Today's run: Easy run 15 min · Light'; '3 runs planned' | e4-r1-18-home |
| 7 | Workout details | Run/walk 5 + 5 + 5 min, 'Before you run' preparation available | e4-r1-19 to e4-r1-21 |
| 8 | Start → GPS permission | Location permission denied; the explanation appears below the fold (UX26-009) | e4-r1-22 to e4-r1-27 |
| 9 | Treadmill fallback | 'Log an indoor treadmill run' is on the Live Coach screen below 'Recording and privacy' (not in Run now). Form states 'Saving will complete the selected planned workout'. Distance keypad numeric; 'Done' on the distance keypad closes the keyboard rather than moving to Duration | e4-r1-28 to e4-r1-32 |
| 10 | Save | Run detail: 1.8 km, 0:15:30, 8:37 /km (correct), 'Source: Manual entry' | e4-r1-33-treadmill-saved |
| 11 | Home / Progress | Home shows 'DONE TODAY · Easy run'; Progress 4 weeks: 1.8 km, 1 run | e4-r1-34-home-after, e4-r1-35-progress |

**Interaction cost.** Onboarding to first programme: about 30 taps plus 3 numeric entries once the baseline is filled. Treadmill run from Home: 7 taps and 2 entries. Tap counts are from the emulator run; emulator automation speed is not human task time.

#### Findings encountered

- UX26-034 (onboarding progress lost; text keyboard)
- UX26-009 (permission message below fold)
- UX26-003 (feasibility verdict only after creation)
- UX26-019 (performance wording to a new user)
- PA26-016 (backup discoverability, unchanged)

#### What worked well

- Honest run/walk structure for a beginner and an honest readiness message
- Input validation on the baseline
- Treadmill logging completes the planned session and computes pace correctly
- Home and Progress update immediately

#### Scores

| Dimension | Weight | Score |
|---|---|---|
| Task completion | 20% | 88 |
| Discoverability | 10% | 66 |
| Ease of use | 15% | 74 |
| Functional correctness | 20% | 86 |
| Coaching suitability | 10% | 80 |
| Analytical usefulness | 10% | 80 |
| Reliability | 10% | 78 |
| Error recovery | 5% | 62 |
| **Weighted total** | | **79** |

Previous (synthetic, PR #72): **80**. Slightly lower than the synthetic score (80): the interactive run surfaced the lost onboarding progress, the 3-runs default contradicting the baseline, and the treadmill option sitting below the fold. Production behaviour did not change between audits.


## R2 — Hybrid runner (running + strength)
Interactive journey on the published 0.26.0-test1 APK, Android API 28 emulator.

**Profile.** Intermediate runner with a half-marathon goal and two gym days.

**Starting state.** Hybrid profile built through onboarding and programme creation in E2 (same emulator).

**Data origin.** Every record in this journey was entered through the application UI on the emulator on a single calendar day (emulator date Tuesday 15 December 2026), except where a step changes a session date through the app's own date control. The profiles are synthetic. This journey is **not** months of real use: multi-week behaviour (progression, missed weeks, long-term trends) is assessed from the plan the app generated and from the first technical audit's simulations (PR #72), and is labelled as such.

#### Steps executed

| # | Step | What happened | Screenshots (screens/) |
|---|---|---|---|
| 1 | Home | 'Log and adjust' card with Run now and 'Not feeling 100%?' | e4-r2-01-home-log |
| 2 | Run now | Choices are Free run / planned options; no treadmill or manual option here | e4-r2-02-runnow |
| 3 | Accidental Free run | One tap starts GPS recording | e4-r2-03-freerun |
| 4 | Finish | Dialog offers only 'Save recorded run' or 'Keep recording'; no discard (UX26-030) | e4-r2-04-finish-dialog, e4-r2-05-controls |
| 5 | Saved 0.0 km run | Permanent 0.0 km, 2:39 run; Progress 'Running this week: 2 runs'; Home 'Last run 0.0 km'; cannot be deleted (UX26-002) | e4-r2-06 to e4-r2-08 |
| 6 | Not feeling 100%? | Opens last week's coaching review ('Week of 7 December', 0.0 km, 0 of 0) with only Keep original plan / Report a training break (UX26-031) | e4-r2-09-not-feeling, e4-r2-10-review-bottom |

**Interaction cost.** Accidental run to permanent record: 3 taps. No path back. Tap counts are from the emulator run; emulator automation speed is not human task time.

#### Findings encountered

- UX26-030 (no discard)
- UX26-002 (no delete or correction)
- UX26-031 (fatigue entry misrouted)
- UX26-004 (onboarding gym-day placeholders)
- PA26-008 (bouldering absent from Calendar)

#### What worked well

- Running and strength programmes coexist without overwriting each other
- Hybrid load guidance appears on Home

#### Scores

| Dimension | Weight | Score |
|---|---|---|
| Task completion | 20% | 72 |
| Discoverability | 10% | 64 |
| Ease of use | 15% | 66 |
| Functional correctness | 20% | 62 |
| Coaching suitability | 10% | 62 |
| Analytical usefulness | 10% | 66 |
| Reliability | 10% | 72 |
| Error recovery | 5% | 36 |
| **Weighted total** | | **65** |

Previous (synthetic, PR #72): **62**. Close to the previous synthetic score (62). Interaction confirmed that error recovery is the weakest dimension for hybrid users: an accidental recording becomes permanent training data.


## R3 — Marathon runner (goal change)
Interactive journey on the published 0.26.0-test1 APK, Android API 28 emulator.

**Profile.** Runner on the hybrid profile who changes goal from a half marathon to a marathon.

**Starting state.** Hybrid profile from R2.

**Data origin.** Every record in this journey was entered through the application UI on the emulator on a single calendar day (emulator date Tuesday 15 December 2026), except where a step changes a session date through the app's own date control. The profiles are synthetic. This journey is **not** months of real use: multi-week behaviour (progression, missed weeks, long-term trends) is assessed from the plan the app generated and from the first technical audit's simulations (PR #72), and is labelled as such.

#### Steps executed

| # | Step | What happened | Screenshots (screens/) |
|---|---|---|---|
| 1 | Plan | Long run card '15 min · Warm-up 5 min · Cool-down 6 min'; the detail shows warm-up 5 + run/walk 5 + cool-down 5 (6 vs 5 min mismatch) | e4-r3-01 to e4-r3-06 |
| 2 | Phases | Programme details include 'Peak 1–3 April' (a three-day peak) | e4-r3-07-programme-details, e4-r3-08-details-open |
| 3 | Edit goal | Plan → Programme details → 'Edit goal and routine' (also 'Rebuild remaining programme…') | e4-r3-09-edit-goal-entry, e4-r3-10-edit-goal |
| 4 | Name mismatch | Choosing Marathon while the race is named 'Spring Half' triggers a clear warning, repeated on review | e4-r3-11-name-mismatch |
| 5 | Review and create | No feasibility verdict before 'Create my programme' (UX26-003) | e4-r3-12 to e4-r3-14 |
| 6 | After creation | Plan: 'Your plan can't prepare you to run a Marathon by race day … run/walk of up to 36 minutes' | e4-r3-15-after-create, e4-r3-16-marathon-plan |
| 7 | Strength preserved | Strength programme untouched (next Full body 1 on 23 December) | e4-r3-17-strength-after |

**Interaction cost.** Goal change: 4 wizard steps, about 12 taps. Tap counts are from the emulator run; emulator automation speed is not human task time.

#### Findings encountered

- UX26-003 (verdict after creation)
- PA26-026 (race-specific phase loss, source evidence)
- PA26-007 (single race goal)
- Long run 15 min labelled 'Long run' and 6/5 min cool-down mismatch recorded under UX26-016's area as an observation

#### What worked well

- Goal-name mismatch warning
- Honest infeasibility message
- Goal change preserves the strength programme

#### Scores

| Dimension | Weight | Score |
|---|---|---|
| Task completion | 20% | 80 |
| Discoverability | 10% | 70 |
| Ease of use | 15% | 70 |
| Functional correctness | 20% | 72 |
| Coaching suitability | 10% | 64 |
| Analytical usefulness | 10% | 74 |
| Reliability | 10% | 80 |
| Error recovery | 5% | 70 |
| **Weighted total** | | **73** |

Previous (synthetic, PR #72): **72**. Essentially unchanged from 72. Interaction confirmed the honest verdict but also that it appears only after the plan is rebuilt.


## S1 — Home beginner (dumbbells)
Interactive journey on the published 0.26.0-test1 APK, Android API 28 emulator.

**Profile.** Beginner with bodyweight and a pair of dumbbells, 30 minutes, general fitness.

**Starting state.** Fresh profile from R1 (no strength programme).

**Data origin.** Every record in this journey was entered through the application UI on the emulator on a single calendar day (emulator date Tuesday 15 December 2026), except where a step changes a session date through the app's own date control. The profiles are synthetic. This journey is **not** months of real use: multi-week behaviour (progression, missed weeks, long-term trends) is assessed from the plan the app generated and from the first technical audit's simulations (PR #72), and is labelled as such.

#### Steps executed

| # | Step | What happened | Screenshots (screens/) |
|---|---|---|---|
| 1 | Strength | Clear empty state: Gym now, Log workout, Gym programme, 'Create programme' | e4-s1-01-strength-fresh |
| 2 | Gym Now | 'Train your way' hub; Design a workout for me | e4-s1-02-gymnow |
| 3 | Design | 30 min preselected; equipment chips (Bodyweight + Dumbbells); Full body; General fitness; Beginner; 'Review suggested workout' (three screens of options) | e4-s1-03 to e4-s1-06 |
| 4 | Suggestion | Goblet Squat, Dumbbell Floor Press (no bench, correct), Standing Single-Arm Staggered-Stance Dumbbell Row, Plank; 2 × 6–10; 'about 30 min' | e4-s1-07, e4-s1-08 |
| 5 | Replace | Row: 'No compatible alternative fits the chosen equipment and target' although other dumbbell rows exist (PA26-028 reproduced) | e4-s1-09-replace |
| 6 | Start | Live workout; target shows 'RPE 5–8/10' to a beginner; no Preparation section (UX26-001, fifth occurrence) | e4-s1-10-started, e4-s1-11-warmup, e4-s1-15-optional-warmup |
| 7 | Log set | 10 × 8 in 4 inputs; saved row reads '10 each' for a one-dumbbell exercise (UX26-033); analytics use 10 kg (volume 80 kg) | e4-s1-12, e4-s1-13 |
| 8 | Finish early | Clear 'Finish this workout early?' dialog; summary 'Best 10 kg each × 8 reps', optional mobility routine | e4-s1-16-finish, e4-s1-17-saved |
| 9 | Done | Returns to the finished workout's preview; three Back taps to Strength (UX26-014) | e4-b1-01 to e4-b1-04 |

**Interaction cost.** Strength → first saved set: 13 taps and 2 entries (including 7 option taps on the design screen). Tap counts are from the emulator run; emulator automation speed is not human task time.

#### Findings encountered

- UX26-001 (no strength preparation)
- PA26-028 (no alternatives)
- UX26-033 ('each' on single-implement exercises)
- UX26-014 (Done returns to preview)
- PA26-001/002 (duration wording)

#### What worked well

- Equipment-aware selection (floor press when no bench)
- Balanced squat/push/pull/core session
- Clear early-finish dialog and saved summary
- Correct single-implement volume

#### Scores

| Dimension | Weight | Score |
|---|---|---|
| Task completion | 20% | 84 |
| Discoverability | 10% | 74 |
| Ease of use | 15% | 72 |
| Functional correctness | 20% | 68 |
| Coaching suitability | 10% | 62 |
| Analytical usefulness | 10% | 80 |
| Reliability | 10% | 76 |
| Error recovery | 5% | 68 |
| **Weighted total** | | **74** |

Previous (synthetic, PR #72): **66**. Higher than 66 because interaction showed a coherent, equipment-correct first session; deductions remain for missing preparation and alternatives.


## S2 — Intermediate gym user (programme workout)
Interactive journey on the published 0.26.0-test1 APK, Android API 28 emulator.

**Profile.** Intermediate lifter with a gym programme (barbell, rack, bench).

**Starting state.** Hybrid profile with a strength programme created in E2.

**Data origin.** Every record in this journey was entered through the application UI on the emulator on a single calendar day (emulator date Tuesday 15 December 2026), except where a step changes a session date through the app's own date control. The profiles are synthetic. This journey is **not** months of real use: multi-week behaviour (progression, missed weeks, long-term trends) is assessed from the plan the app generated and from the first technical audit's simulations (PR #72), and is labelled as such.

#### Steps executed

| # | Step | What happened | Screenshots (screens/) |
|---|---|---|---|
| 1 | Planned workout | Gym Now → Start planned workout → Full body 2 (started early, with a confirmation dialog) | e4-s2-01 to e4-s2-05 |
| 2 | Live workout | No Preparation section (UX26-001) | e4-s2-06, e4-s2-07 |
| 3 | Set 1 | 5 inputs: kg field, digits, reps, digit, check | e4-s2-08, e4-s2-09 |
| 4 | Sets 2–3 | 2 taps each with the 'Repeat · 60 × 5' chip | e4-s2-10 to e4-s2-13 |
| 5 | After target | No auto-advance; a 4th empty row appears (UX26-015); rest timer is manual | e4-s2-13-set3-done |
| 6 | Correct a set | Tapping a saved set does nothing (UX26-032) | e4-s2-14-edit-set |
| 7 | Finish | 'Finish this workout early?' then 'Workout saved': 1 exercise, 3 sets, 0:07:01, 'Best 60 kg total × 5 reps' | e4-s2-15 to e4-s2-17 |

**Interaction cost.** Three sets of one exercise: 9 taps/entries. A five-exercise session at this rate is about 45 inputs plus exercise changes. Tap counts are from the emulator run; emulator automation speed is not human task time.

#### Findings encountered

- UX26-001
- UX26-032 (no live correction)
- UX26-015 (no auto-advance)
- UX26-012 (set count mismatch)

#### What worked well

- Repeat chip makes repeated sets fast
- Clear early-finish and summary
- 'You can edit this workout later from your history'

#### Scores

| Dimension | Weight | Score |
|---|---|---|
| Task completion | 20% | 86 |
| Discoverability | 10% | 76 |
| Ease of use | 15% | 74 |
| Functional correctness | 20% | 72 |
| Coaching suitability | 10% | 66 |
| Analytical usefulness | 10% | 82 |
| Reliability | 10% | 82 |
| Error recovery | 5% | 60 |
| **Weighted total** | | **76** |

Previous (synthetic, PR #72): **84**. Lower than 84: the synthetic journey could not see that saved sets are uncorrectable mid-workout or that preparation never renders.


## S3 — Advanced lifter (history correction and analytics)
Interactive journey on the published 0.26.0-test1 APK, Android API 28 emulator.

**Profile.** Experienced lifter correcting a logged set and checking exercise analytics.

**Starting state.** Hybrid profile with the S2 workout.

**Data origin.** Every record in this journey was entered through the application UI on the emulator on a single calendar day (emulator date Tuesday 15 December 2026), except where a step changes a session date through the app's own date control. The profiles are synthetic. This journey is **not** months of real use: multi-week behaviour (progression, missed weeks, long-term trends) is assessed from the plan the app generated and from the first technical audit's simulations (PR #72), and is labelled as such.

#### Steps executed

| # | Step | What happened | Screenshots (screens/) |
|---|---|---|---|
| 1 | Recent workouts | Strength → Recent workouts → session detail → 'Edit strength workout' | e4-s3-01 to e4-s3-06 |
| 2 | Set menu | ⋮ offers only 'Remove set N'; tapping a value makes it editable | e4-s3-07, e4-s3-08 |
| 3 | Edit | Set 2: 60 → 62.5; 'Save exercise' then 'Finish workout' (two-level save) | e4-s3-09 to e4-s3-13 |
| 4 | Propagation | Exercise analytics: best set 62.5 × 5, e1RM ~72.9 kg 'Estimate, not a lift', volume 912 kg; record log 6 entries | e4-s3-14 to e4-s3-17 |
| 5 | Dashboard | 4-week tiles: Workouts 3, Working sets 9 'Plus 1 drop stage', Volume 2,010 kg, New PBs 0 | e4-s3-02-strength-4wk |
| 6 | Inconsistency | Strength card reads 'Full body 2 · 21 December · Upper body' | e4-s3-18-where |

**Interaction cost.** Correct one historical set: 8 taps and 1 entry. Tap counts are from the emulator run; emulator automation speed is not human task time.

#### Findings encountered

- UX26-032 (correction only after finishing)
- UX26-012
- Manual PB entry not exercised (partially verified)

#### What worked well

- Edits propagate to e1RM, volume, record log and dashboard
- Honest e1RM labelling
- Drop stages counted separately

#### Scores

| Dimension | Weight | Score |
|---|---|---|
| Task completion | 20% | 82 |
| Discoverability | 10% | 70 |
| Ease of use | 15% | 68 |
| Functional correctness | 20% | 86 |
| Coaching suitability | 10% | 66 |
| Analytical usefulness | 10% | 86 |
| Reliability | 10% | 82 |
| Error recovery | 5% | 78 |
| **Weighted total** | | **78** |

Previous (synthetic, PR #72): **78**. Close to 78; interaction confirmed analytics correctness after edits.


## B1 — Beginner boulderer (first session)
Interactive journey on the published 0.26.0-test1 APK, Android API 28 emulator.

**Profile.** First-time climber, one session a week, unfamiliar with grades.

**Starting state.** Fresh profile from R1/S1.

**Data origin.** Every record in this journey was entered through the application UI on the emulator on a single calendar day (emulator date Tuesday 15 December 2026), except where a step changes a session date through the app's own date control. The profiles are synthetic. This journey is **not** months of real use: multi-week behaviour (progression, missed weeks, long-term trends) is assessed from the plan the app generated and from the first technical audit's simulations (PR #72), and is labelled as such.

#### Steps executed

| # | Step | What happened | Screenshots (screens/) |
|---|---|---|---|
| 1 | Find bouldering | No entry on Home, Plan or the Strength header; found under Strength → More detail → Train → Bouldering after about five screen heights (PA26-009) | e4-b1-05 to e4-b1-11 |
| 2 | Empty state | 'Log grades, attempts and sends'; no explanation of grades or 'send' for a beginner | e4-b1-12-bouldering-empty |
| 3 | Live session | Clear counters and 'Add problem' | e4-b1-13-live |
| 4 | Add problem | Ungraded default, V-scale and Fontainebleau; Attempts stepper; Flash/Sent/Not sent; Flash disabled above 1 attempt with 'A flash is a send on the first attempt' | e4-b1-14, e4-b1-16-v0-notsent |
| 5 | Problems | VB 1 attempt Sent → Flashes 0 (UX26-025); V0 3 attempts Not sent | e4-b1-15-after-vb |
| 6 | Finish and review | Editable date/time, location, notes; 'Save session' | e4-b1-17, e4-b1-18 |
| 7 | Saved | Attempts 4, Sends 1, Flashes 0; 'Correct session' | e4-b1-19-saved |

**Interaction cost.** From Strength to first saved problem: 6 scrolls/taps to find, then 4 taps per problem. Tap counts are from the emulator run; emulator automation speed is not human task time.

#### Findings encountered

- PA26-009 (discoverability)
- UX26-025 (flash default)
- PA26-008 (Calendar omits bouldering)
- Feature gap: no colour-circuit grades

#### What worked well

- Fast, clear live logging
- Ungraded default suits beginners
- In-context flash definition
- Correct session and delete available

#### Scores

| Dimension | Weight | Score |
|---|---|---|
| Task completion | 20% | 86 |
| Discoverability | 10% | 46 |
| Ease of use | 15% | 80 |
| Functional correctness | 20% | 80 |
| Coaching suitability | 10% | N/A — no climbing coaching exists to assess |
| Analytical usefulness | 10% | 70 |
| Reliability | 10% | 82 |
| Error recovery | 5% | 76 |
| **Weighted total** | | **76** |

Previous (synthetic, PR #72): **70**. Similar to 70: logging is easy, but discovery is the dominant weakness for a first-time climber.


## B2 — Recreational boulderer (past sessions with strength)
Interactive journey on the published 0.26.0-test1 APK, Android API 28 emulator.

**Profile.** Climbs two or three times a week, plus two strength sessions.

**Starting state.** Hybrid profile (strength programme present).

**Data origin.** Every record in this journey was entered through the application UI on the emulator on a single calendar day (emulator date Tuesday 15 December 2026), except where a step changes a session date through the app's own date control. The profiles are synthetic. This journey is **not** months of real use: multi-week behaviour (progression, missed weeks, long-term trends) is assessed from the plan the app generated and from the first technical audit's simulations (PR #72), and is labelled as such.

#### Steps executed

| # | Step | What happened | Screenshots (screens/) |
|---|---|---|---|
| 1 | Bouldering home | Recent sessions and 'Your climbing' periods | e4-b2-01-bouldering-home |
| 2 | Log a past session | Defaults to today, 1 h 0 min; V5 (6 attempts, Not sent) and V4 (2 attempts, Sent) | e4-b3-01 to e4-b3-04 |
| 3 | Date | '‹ Earlier day' ×3 to 12 December; saved | e4-b3-05 to e4-b3-07 |
| 4 | Stats | 2 sessions, 1 h 5 min, 5 problems, 17 attempts, 3 sends, highest send V4, grade distribution correct | e4-b3-09-climbing-stats |
| 5 | Cross-discipline | Calendar does not show bouldering; strength recovery guidance does not reference climbing (PA26-008) | e2 evidence; e4-r3-17-strength-after |

**Interaction cost.** Past session with two problems: about 16 taps. Tap counts are from the emulator run; emulator automation speed is not human task time.

#### Findings encountered

- PA26-008 (not in Calendar or recovery)
- Persistent 'Bouldering session saved.' banner when the session is reopened (minor)

#### What worked well

- Correct aggregation and grade distribution
- Date control without a calendar picker is quick for recent days

#### Scores

| Dimension | Weight | Score |
|---|---|---|
| Task completion | 20% | 84 |
| Discoverability | 10% | 56 |
| Ease of use | 15% | 76 |
| Functional correctness | 20% | 84 |
| Coaching suitability | 10% | 50 |
| Analytical usefulness | 10% | 72 |
| Reliability | 10% | 82 |
| Error recovery | 5% | 80 |
| **Weighted total** | | **75** |

Previous (synthetic, PR #72): **68**. Slightly above 68: logging and statistics work correctly; integration with the rest of the app remains the gap.


## B3 — Experienced performance climber (projects, corrections)
Interactive journey on the published 0.26.0-test1 APK, Android API 28 emulator.

**Profile.** Climbs three or four times a week; project-focused; corrects and deletes sessions.

**Starting state.** Hybrid profile with B2 sessions.

**Data origin.** Every record in this journey was entered through the application UI on the emulator on a single calendar day (emulator date Tuesday 15 December 2026), except where a step changes a session date through the app's own date control. The profiles are synthetic. This journey is **not** months of real use: multi-week behaviour (progression, missed weeks, long-term trends) is assessed from the plan the app generated and from the first technical audit's simulations (PR #72), and is labelled as such.

#### Steps executed

| # | Step | What happened | Screenshots (screens/) |
|---|---|---|---|
| 1 | Project | V5 logged as Not sent with 6 attempts; there is no project concept linking attempts across sessions | e4-b3-03-v5-project |
| 2 | Correct | 'Correct session' edits problems and details | e4-b3-08-correct |
| 3 | Delete | Confirmation 'removes the session and its problems from this device'; stats update; 'Session deleted.'; no undo | e4-b3-10, e4-b3-11 |

**Interaction cost.** Delete a session: 3 taps. Tap counts are from the emulator run; emulator automation speed is not human task time.

#### Findings encountered

- Feature gap: cross-session project tracking
- PA26-008
- No undo after delete (acceptable with confirmation)

#### What worked well

- Correction and deletion are both available (unlike runs)
- Grade statistics stay correct after deletion

#### Scores

| Dimension | Weight | Score |
|---|---|---|
| Task completion | 20% | 66 |
| Discoverability | 10% | 56 |
| Ease of use | 15% | 72 |
| Functional correctness | 20% | 84 |
| Coaching suitability | 10% | N/A — no climbing coaching exists to assess |
| Analytical usefulness | 10% | 56 |
| Reliability | 10% | 82 |
| Error recovery | 5% | 74 |
| **Weighted total** | | **71** |

Previous (synthetic, PR #72): **62**. Above 62 because correction and delete work well; the specialist gap (projects, board training) remains.


# 15. Feature-level scorecards
Scores apply the rubric in AUDIT_METHODOLOGY.md: 90–100 Excellent, 80–89 Very good, 70–79 Good, 60–69 Adequate, 40–59 Weak, 0–39 Poor. Weights: Correctness 25%, Ease of use 20%, Reliability 15%, Completeness 10%, Value 10%, Discoverability 10%, Visual 5%, Accessibility 5%.

**N/A** means there was no evidence for that dimension (for example, accessibility values without a screen reader are a proxy from the accessibility tree; see UI review). The overall is re-normalised over the scored dimensions and the *coverage* column shows how much of the weight was actually scored.

53 features are scored. Features with only prior or no evidence are not scored; they are listed at the end so that they are not mistaken for passing.

Competitive standing compares workflow and capability against the named benchmark from desk research (COMPETITIVE_MARKET_REVIEW.md); no competitor app was used hands-on.

| ID | Feature | Overall | Coverage | Standing |
|---|---|---|---|---|
| F-001 | Bottom navigation (Home, Plan, Calendar, Progress, Strength) | **88** Very good | 100% | Competitive |
| F-022 | Pause, resume, background | **88** Very good | 100% | Competitive |
| F-059 | Exercise guide | **88** Very good | 100% | Leading |
| F-057 | Workout drafts and restoration | **87** Very good | 100% | Leading |
| F-120 | Live Coach entry and battery-optimisation prompt (new) | **87** Very good | 100% | Competitive |
| F-124 | Unfinished workout card in Gym Now (new) | **87** Very good | 100% | Leading |
| F-014 | Planned workout detail with preparation | **86** Very good | 100% | Leading |
| F-033 | Running preparation | **86** Very good | 100% | Leading |
| F-055 | Live workout logging | **86** Very good | 100% | Competitive |
| F-062 | Set types | **86** Very good | 100% | Competitive |
| F-065 | Workout completion and cancellation | **86** Very good | 100% | Competitive |
| F-090 | Progress dashboard | **86** Very good | 100% | Competitive |
| F-021 | GPS run recording | **85** Very good | 100% | Competitive |
| F-039 | Dream Routes | **85** Very good | 100% | Leading |
| F-082 | Review and save | **85** Very good | 100% | Competitive |
| F-100 | Settings | **85** Very good | 100% | Competitive |
| F-023 | Recording recovery after process death | **84** Very good | 100% | Leading |
| F-073 | Mobility routines and shortcut | **84** Very good | 100% | Competitive |
| F-085 | Grade systems | **84** Very good | 100% | Competitive |
| F-126 | Interrupted run recovery screen (new) | **84** Very good | 100% | Leading |
| F-128 | Plan "Why and your options" readiness sheet (new) | **84** Very good | 100% | Leading |
| F-036 | Running history | **83** Very good | 100% | Competitive |
| F-038 | Training trends (running) | **83** Very good | 100% | Competitive |
| F-068 | Strength analytics | **83** Very good | 100% | Competitive |
| F-081 | Live session logging | **83** Very good | 100% | Competitive |
| F-129 | Exercise guide tabs: Overview, How to do it, History, Progress (new) | **83** Very good | 100% | Competitive |
| F-083 | Session edit and delete | **82** Very good | 100% | Competitive |
| F-069 | Exercise-specific analytics | **81** Very good | 95% | Competitive |
| F-003 | First-run welcome and starting path | **81** Very good | 100% | Adequate |
| F-019 | Feasibility and readiness wording | **81** Very good | 100% | Leading |
| F-050 | Strength Today dashboard | **81** Very good | 100% | Competitive |
| F-125 | Unsaved bouldering session resume (new) | **81** Very good | 100% | Competitive |
| F-010 | Home (Today) | **80** Very good | 100% | Competitive |
| F-013 | Plan screen | **80** Very good | 100% | Competitive |
| F-052 | Programme generation | **80** Very good | 100% | Adequate |
| F-066 | Strength history | **80** Very good | 100% | Competitive |
| F-101 | Backup export and restore | **80** Very good | 100% | Leading |
| F-025 | Treadmill and manual run logging | **79** Good | 100% | Adequate |
| F-067 | PB records and manual PB entry | **79** Good | 95% | Adequate |
| F-058 | Exercise library | **79** Good | 100% | Adequate |
| F-056 | Historical workout logging | **78** Good | 100% | Competitive |
| F-018 | Calendar | **78** Good | 100% | Adequate |
| F-026 | Activity detail | **78** Good | 100% | Adequate |
| F-121 | Location permission denial path (new) | **78** Good | 100% | Adequate |
| F-122 | Gym Now designer: time, equipment, focus, goal, experience (new) | **78** Good | 100% | Behind established competitors |
| F-084 | Bouldering history | **76** Good | 100% | Behind established competitors |
| F-061 | Equipment selection and configurations | **76** Good | 100% | Adequate |
| F-080 | Bouldering home | **76** Good | 100% | Adequate |
| F-051 | Gym Now | **75** Good | 100% | Behind established competitors |
| F-060 | Exercise replacement | **72** Good | 100% | Behind established competitors |
| F-054 | Scheduled gym sessions | **64** Adequate | 100% | Behind established competitors |
| F-027 | Activity editing and deletion | **46** Weak | 90% | Significant feature gap |
| F-063 | Strength preparation | **28** Poor | 70% | Significant feature gap |

### Notes per feature

- **F-025 Treadmill and manual run logging** — strongest: Completes the planned run; correct pace. Deduction: Treadmill entry is below the fold on Live Coach, not in Run now. Benchmark: Strava, Garmin manual entry.
- **F-056 Historical workout logging** — strongest: Edits propagate to e1RM, volume and record log. Deduction: Two-level save; no in-place correction during live workouts. Benchmark: Hevy, Strong history edit.
- **F-067 PB records and manual PB entry** — strongest: Record log with honest e1RM labelling. Deduction: Manual PB entry not exercised (partial evidence). Benchmark: Strong, Hevy records.
- **F-069 Exercise-specific analytics** — strongest: Best set, e1RM, volume and record log per exercise. Deduction: Reached via the guide; no direct link from a saved workout. Benchmark: Hevy exercise analytics.
- **F-083 Session edit and delete** — strongest: Correct and Delete with confirmation. Deduction: No undo after delete. Benchmark: Crimpd, KAYA logbook.
- **F-084 Bouldering history** — strongest: Correct grade distribution and period stats. Deduction: No project tracking; not in Calendar; hard to find. Benchmark: KAYA, Crimpd, TopLogger.
- **F-001 Bottom navigation (Home, Plan, Calendar, Progress, Strength)** — strongest: Five stable tabs; state kept across tabs. Deduction: Bouldering has no top-level entry. Benchmark: All competitors.
- **F-003 First-run welcome and starting path** — strongest: Plain-language review of every choice. Deduction: No climbing path; no feasibility warning before Create. Benchmark: Runna, Fitbod onboarding.
- **F-010 Home (Today)** — strongest: One clear next action with countdown. Deduction: Gym days missing from 7-day strip; interrupted sessions not surfaced. Benchmark: Runna Today, Garmin Coach.
- **F-013 Plan screen** — strongest: Honest race-readiness verdict with options. Deduction: Gym-day placeholders; week-by-week arrows only. Benchmark: Runna plan view.
- **F-014 Planned workout detail with preparation** — strongest: Preparation with transparent mileage accounting. Deduction: Identical mode durations for beginners. Benchmark: Runna, Garmin workout detail.
- **F-018 Calendar** — strongest: Runs and strength in one list. Deduction: Bouldering absent; partial workout shown as Completed. Benchmark: TrainingPeaks calendar.
- **F-019 Feasibility and readiness wording** — strongest: Explains why the plan cannot reach the goal and what to change. Deduction: Only visible on Plan, after creation. Benchmark: Runna readiness.
- **F-021 GPS run recording** — strongest: Correct synthetic distance and pace, honest permission copy. Deduction: Stale permission message; seconds-only countdown; physical GPS unverified. Benchmark: Strava, NRC recording.
- **F-022 Pause, resume, background** — strongest: Paused movement correctly excluded. Deduction: Screen lock not simulated. Benchmark: Strava auto-pause.
- **F-023 Recording recovery after process death** — strongest: Recovered portion kept with gaps and counts. Deduction: Not surfaced on Home. Benchmark: Strava crash recovery.
- **F-026 Activity detail** — strongest: Accurate route with pause gaps; Dream Route progress. Deduction: About 20 screens of text; elapsed pace headline. Benchmark: Strava, Garmin activity.
- **F-027 Activity editing and deletion** — strongest: Duplicate copies can be removed. Deduction: Recorded runs cannot be deleted or corrected. Benchmark: Strava, Garmin, NRC.
- **F-033 Running preparation** — strongest: Workout-specific, honest accounting, linked guides. Deduction: Beginner modes look identical. Benchmark: Runna warm-ups, NRC.
- **F-036 Running history** — strongest: Combined list with clear cards. Deduction: Elapsed pace in headline. Benchmark: Strava training log.
- **F-038 Training trends (running)** — strongest: Honest 'no earlier period' comparison. Deduction: Limited with little history. Benchmark: Garmin, Strava trends.
- **F-039 Dream Routes** — strongest: Offline virtual city routes with landmarks. Deduction: Hidden at the bottom of a long run detail. Benchmark: Unique to Race Day Dreams.
- **F-050 Strength Today dashboard** — strongest: History, volume and programme in one hub. Deduction: Working-set count inconsistency; unfinished workouts not shown. Benchmark: Hevy, Strong home.
- **F-051 Gym Now** — strongest: Fast, transparent designer with 20 equipment chips. Deduction: Durations overstated; Q-Rope ignored; narrow alternatives. Benchmark: Fitbod generator.
- **F-052 Programme generation** — strongest: Six-week block with clear sessions. Deduction: Preview below the fold. Benchmark: Fitbod, StrengthLog programmes.
- **F-054 Scheduled gym sessions** — strongest: Gym days appear in Plan. Deduction: Placeholder opens a blank log with Back Squat. Benchmark: TrainingPeaks scheduled workouts.
- **F-055 Live workout logging** — strongest: 5 actions first set, 2 per repeat, drop set +1. Deduction: Silent invalid input; no auto-advance. Benchmark: Hevy, Strong logging.
- **F-057 Workout drafts and restoration** — strongest: Survived back-out and power loss with all sets. Deduction: Not surfaced on Strength dashboard. Benchmark: Hevy, Strong.
- **F-058 Exercise library** — strongest: Aliases (RDL, rower) work. Deduction: Four steps deep; no typo tolerance; keyboard covers results. Benchmark: Hevy, Strong exercise lists.
- **F-059 Exercise guide** — strongest: Consistent illustrations, sequenced steps, muscle maps. Deduction: Art hidden behind the second tab. Benchmark: Fitbod, Hevy guides.
- **F-060 Exercise replacement** — strongest: Honest explanation of transfer. Deduction: Empty or single alternatives. Benchmark: Fitbod swap.
- **F-061 Equipment selection and configurations** — strongest: Broad equipment list incl. Q-Rope and rower. Deduction: Selected specialist equipment not used. Benchmark: Fitbod equipment profiles.
- **F-062 Set types** — strongest: Labelled drop sets. Deduction: Drop set counted as working set on one screen only. Benchmark: Hevy set types.
- **F-063 Strength preparation** — strongest: Engine exists and running side works. Deduction: Never rendered in 3/3 strength workouts. Benchmark: Runna (running) / none in strength apps.
- **F-065 Workout completion and cancellation** — strongest: Safe partial save with retained prescription. Deduction: Done returns to the preview. Benchmark: Hevy, Strong.
- **F-066 Strength history** — strongest: Volume and sets per exercise. Deduction: Working-set count disagrees with summary. Benchmark: Strong history.
- **F-068 Strength analytics** — strongest: Reporting periods and honest comparisons. Deduction: Thin with short history. Benchmark: Hevy, StrengthLog analytics.
- **F-073 Mobility routines and shortcut** — strongest: Guided step player with illustrations. Deduction: 'Runner mobility' after a gym session. Benchmark: NRC/Hevy mobility.
- **F-080 Bouldering home** — strongest: Clear summary and distribution. Deduction: Three scrolls and a tap deep. Benchmark: KAYA, Vertical-Life.
- **F-081 Live session logging** — strongest: 3-tap problem logging, grade toggle. Deduction: Default Sent at one attempt. Benchmark: KAYA logbook, Crimpd.
- **F-082 Review and save** — strongest: Clear review and confirmation. Deduction: No gym/wall linking. Benchmark: KAYA.
- **F-085 Grade systems** — strongest: V-scale and Font. Deduction: No gym-specific colour grades. Benchmark: Vertical-Life grades.
- **F-090 Progress dashboard** — strongest: All three disciplines with periods. Deduction: —. Benchmark: Garmin Connect, Strava.
- **F-100 Settings** — strongest: Grouped, explained settings. Deduction: Complete backup not here. Benchmark: All competitors.
- **F-101 Backup export and restore** — strongest: Validated replace with clear warning; offline file. Deduction: Complete backup hidden; no lasting restore confirmation. Benchmark: Strong CSV, Hevy export.
- **F-120 Live Coach entry and battery-optimisation prompt (new)** — strongest: Honest battery-optimisation explanation. Deduction: —. Benchmark: Strava permission onboarding.
- **F-121 Location permission denial path (new)** — strongest: Treadmill alternative offered. Deduction: Denial message below the fold. Benchmark: Strava, NRC.
- **F-122 Gym Now designer: time, equipment, focus, goal, experience (new)** — strongest: Transparent choices. Deduction: See F-051. Benchmark: Fitbod generator.
- **F-124 Unfinished workout card in Gym Now (new)** — strongest: One-tap continue or discard. Deduction: Error colour for a reassuring message. Benchmark: Hevy resume.
- **F-125 Unsaved bouldering session resume (new)** — strongest: Draft intact after process kill. Deduction: Only visible on the Bouldering screen. Benchmark: KAYA.
- **F-126 Interrupted run recovery screen (new)** — strongest: Clear counts and choice. Deduction: Only shown after opening Live Coach. Benchmark: Strava.
- **F-128 Plan "Why and your options" readiness sheet (new)** — strongest: Five concrete options. Deduction: Hidden behind Plan. Benchmark: Runna.
- **F-129 Exercise guide tabs: Overview, How to do it, History, Progress (new)** — strongest: History and Progress per exercise. Deduction: Overview has no art. Benchmark: Fitbod exercise detail.

### Not scored (insufficient interactive evidence)

| ID | Feature | Status | Reason |
|---|---|---|---|
| F-002 | Back navigation and back stack | Executed interactive | System Back on library, guide, live workout, recorder |
| F-004 | Discipline colours and themes (light/dark) | Executed interactive | Light throughout; dark sweep E3 |
| F-005 | Reminder notification routing | Prior evidence | Not triggered (needs scheduled evening time) |
| F-011 | Race goal creation and editing | Executed interactive | Goal created in onboarding; goal edit in R3 journey |
| F-012 | Running plan generation | Executed interactive | Plans generated for HYB and journeys |
| F-015 | Weekly review and adaptive coaching | Prior evidence | Requires a completed week; not reachable in session time |
| F-016 | Session-level adjustment proposals | Unverified | Not triggered (needs hard/missed run history) |
| F-017 | Availability and unavailable days | Partially verified | Days chosen in onboarding |
| F-020 | Run Now | Executed interactive | Entry, quick targets |
| F-024 | Structured workout cues | Partially verified | Warm-up step countdown observed; audio not audible |
| F-028 | Run comparison, Run Score, feedback | Partially verified | RPE/notes section seen; comparison needs 2 runs |
| F-029 | Long-run durability card | Executed interactive | Shown as "insufficient data" for 0.6 km |
| F-030 | Link unplanned run to plan workout | Prior evidence | Not exercised |
| F-031 | Race day page | Partially verified | Race countdown only; race day not reachable without date change |
| F-032 | Baseline and assessment | Executed interactive | Baseline step in onboarding |
| F-034 | Routine library | Executed interactive | Post-strength mobility player |
| F-035 | Shoe tracking | Partially verified | Shoe assignment seen on run detail |
| F-037 | Running PBs and best efforts | Partially verified | 0.6 km run cannot set PBs; see journeys |
| F-040 | Live route map | Executed interactive (synthetic GPS) | Route drawn with pause gap |
| F-041 | BLE heart-rate sensor | Unverified | No BLE on emulator |
| F-053 | Programme builder (authored) | Prior evidence | Not exercised |
| F-064 | Rest timer | Partially verified | Suggested 2 min 30 s seen |
| F-070 | Progression recommendations | Prior evidence | Needs multi-week history |
| F-071 | Training recovery and balance | Prior evidence | Not exercised |
| F-072 | Custom exercises | Prior evidence | Not exercised |
| F-074 | Gym association | Prior evidence | Not exercised |
| F-086 | Bouldering backup and restore | Executed interactive | JSON backup round trip |
| F-091 | Achievements and milestones | Partially verified | Viewed |
| F-092 | Body measurements | Prior evidence | Not exercised |
| F-093 | Race results and prediction | Unverified | No race completed |
| F-094 | Weekly summaries | Executed interactive | This-week tiles |
| F-102 | Storage management | Partially verified | Viewed |
| F-103 | Health Connect import | Unverified | Health Connect not on API 28 image |
| F-104 | Health Connect write | Unverified | As above |
| F-105 | Apple Health import | Unverified | No iOS simulator |
| F-106 | Health intelligence | Unverified | Depends on Health Connect |
| F-107 | Duplicate activity reconciliation | Prior evidence | Needs imports |
| F-108 | Evening reminders | Partially verified | Setting seen; notification not fired |
| F-109 | In-app updates | Partially verified | Section viewed; no newer release |
| F-110 | Diagnostic export | Prior evidence | Not exercised |
| F-111 | GPX import and export | Prior evidence | Not exercised |
| F-112 | Boot receiver | Unverified | Emulator cold boot occurred; reminders not scheduled |
| F-113 | iOS recording accessory | Unverified | No Apple environment |
| F-114 | Health permission rationale | Unverified | Not shown on API 28 |
| F-123 | Equipment busy? and Swap exercise (new) | Partially verified | Offered in live workout |
| F-127 | Log and adjust Home card (Not feeling 100%, Add weight) (new) | Partially verified | Viewed |
| F-130 | Library starting points, For you / Favourites / Recent (new) | Executed interactive | Viewed |


# 16. Screen-level scorecards
Each screen was used in the published app. Dimensions: visual design, information hierarchy, navigation, usability and accessibility (from the accessibility tree and large-text/dark/compact checks; **no screen reader was driven**). Overall is the unweighted mean. Rubric: 90–100 Excellent, 80–89 Very good, 70–79 Good, 60–69 Adequate, 40–59 Weak.

| Screen | Purpose | Visual | Hierarchy | Navigation | Usability | Accessibility* | Overall |
|---|---|---|---|---|---|---|---|
| Starting path (onboarding 1) | Choose running, strength or both | 86 | 86 | 85 | 82 | 80 | **84** |
| Onboarding baseline step | Explain the starting level | 80 | 70 | 85 | 74 | 80 | **78** |
| Onboarding review | Confirm choices | 86 | 88 | 86 | 84 | 80 | **85** |
| Home (Today) | Next action | 88 | 88 | 86 | 82 | 82 | **85** |
| Plan | Programme overview and readiness | 84 | 84 | 74 | 76 | 80 | **80** |
| Plan 'Why and your options' | Explain infeasibility | 84 | 90 | 84 | 86 | 80 | **85** |
| Planned run detail | Session, preparation, start | 86 | 86 | 84 | 84 | 80 | **84** |
| Running preparation sheet | Quick/Standard/Extended/Skip | 88 | 86 | 86 | 80 | 80 | **84** |
| Live Coach entry | Ready to record | 84 | 84 | 84 | 84 | 80 | **83** |
| Live run recorder | Record a run | 82 | 82 | 84 | 80 | 78 | **81** |
| Interrupted-run recovery | Recover a killed recording | 84 | 90 | 76 | 84 | 80 | **83** |
| Run detail | Review a run | 80 | 60 | 70 | 62 | 78 | **70** |
| Calendar list | Recorded history | 82 | 78 | 84 | 78 | 80 | **80** |
| Progress overview | Cross-discipline summary | 86 | 86 | 86 | 84 | 78 | **84** |
| Progress running | Running trends | 86 | 84 | 84 | 82 | 80 | **83** |
| Strength dashboard | Strength hub | 86 | 82 | 76 | 78 | 80 | **80** |
| Gym Now hub | Start a workout | 82 | 80 | 80 | 80 | 74 | **79** |
| Gym Now designer | Generate a workout | 84 | 82 | 82 | 82 | 80 | **82** |
| Generated workout preview | Review before starting | 82 | 80 | 80 | 72 | 80 | **79** |
| Live strength workout | Log sets | 84 | 84 | 80 | 84 | 72 | **81** |
| Finish-early dialog | Partial save | 84 | 90 | 86 | 88 | 80 | **86** |
| Workout summary | Result | 84 | 84 | 72 | 80 | 80 | **80** |
| Unfinished workout card | Resume after interruption | 76 | 88 | 84 | 86 | 80 | **83** |
| Mobility routine player | Guided steps | 88 | 86 | 84 | 84 | 80 | **84** |
| Exercise library | Find exercises | 84 | 82 | 70 | 72 | 78 | **77** |
| Exercise guide (How to do it) | Technique | 92 | 88 | 80 | 84 | 80 | **85** |
| Bouldering home | Climbing hub | 84 | 82 | 60 | 80 | 80 | **77** |
| Bouldering live session | Log problems | 86 | 86 | 84 | 86 | 80 | **84** |
| Add problem sheet | Grade and attempts | 86 | 84 | 84 | 84 | 78 | **83** |
| Bouldering review | Save a session | 84 | 86 | 84 | 86 | 80 | **84** |
| Settings | Configuration | 86 | 86 | 84 | 82 | 82 | **84** |
| Backup and restore | Portability | 80 | 80 | 72 | 74 | 80 | **77** |

\* Proxy evidence only (labels, touch targets, reflow); see evidence/visual-accessibility.md.

### Ten strongest screens

1. **Finish-early dialog** (86) — Safe, clear options.
2. **Onboarding review** (85) — Plain-language summary.
3. **Home (Today)** (85) — One clear next action, countdown, shortcuts.
4. **Plan 'Why and your options'** (85) — Five concrete options.
5. **Exercise guide (How to do it)** (85) — Consistent art, phases, muscle map, steps.
6. **Starting path (onboarding 1)** (84) — Four clear cards; privacy statement.
7. **Planned run detail** (84) — Collapsed preparation, clear Start.
8. **Running preparation sheet** (84) — Linked guides, transparent accounting.
9. **Progress overview** (84) — All three disciplines; period chips.
10. **Mobility routine player** (84) — Illustration, step count, tip.

### Ten weakest screens

1. **Run detail** (70) — About 20 screens; elapsed pace headline; no delete.
2. **Backup and restore** (77) — No lasting confirmation after restore.
3. **Bouldering home** (77) — Three scrolls and a tap deep.
4. **Exercise library** (77) — Hard to reach; keyboard covers results; no typo tolerance.
5. **Onboarding baseline step** (78) — 'Performance-focused' heading for a new runner.
6. **Generated workout preview** (79) — Duration equals request; Q-Rope ignored.
7. **Gym Now hub** (79) — 'Start planned workout' with no programme; small Quick workout target.
8. **Workout summary** (80) — Done returns to preview; set count differs from history.
9. **Strength dashboard** (80) — Library and bouldering buried in More detail; button text breaks at compact width.
10. **Calendar list** (80) — No climbing; 'Recorded runs' header above strength.

### Unnecessary complexity

- **Run detail**: about 20 screens of methodology text for a short run; most users need summary, splits, route and notes first.
- **Strength dashboard → More detail**: exercise library, bouldering, PBs and history sit in one secondary list.
- **Running preparation for beginners**: four mode chips with identical content.

### Particularly effective design

- Exercise guides (consistent illustration system, phases, muscle map with stretch colour).
- Finish-early dialog and unfinished-workout card (data safety made obvious).
- Plan readiness verdict with concrete options.
- Bouldering live session (big counters, three-tap logging).

Strong screens should not be redesigned. Recommended changes are limited to the cited findings.

### Per-screen notes

- **Starting path (onboarding 1)** — works well: Four clear cards; privacy statement. Does not: No climbing path. Improve: Add a climbing option (PA26-009). Screens: e1-hyb-01.
- **Onboarding baseline step** — works well: Labels heuristics honestly. Does not: 'Performance-focused' heading for a new runner. Improve: Reword the heading (UX26-019). Screens: e1-hyb-02.
- **Onboarding review** — works well: Plain-language summary. Does not: No feasibility warning before Create. Improve: Show the readiness verdict here (UX26-003). Screens: e1-hyb-09.
- **Home (Today)** — works well: One clear next action, countdown, shortcuts. Does not: Gym days missing from 7-day strip; interrupted sessions hidden. Improve: UX26-004/005. Screens: e1-hyb-10..14, e3-dark-home.
- **Plan** — works well: Honest verdict card with options. Does not: Week-by-week arrows only; placeholders for gym days. Improve: Week picker; real strength content (UX26-004). Screens: e2-plan-01..05.
- **Plan 'Why and your options'** — works well: Five concrete options. Does not: Only reachable from Plan. Improve: Link from Home. Screens: e2-plan-02.
- **Planned run detail** — works well: Collapsed preparation, clear Start. Does not: —. Improve: Keep as is. Screens: e2-run-01.
- **Running preparation sheet** — works well: Linked guides, transparent accounting. Does not: Identical modes look meaningless for beginners. Improve: One option with reason (UX26-016). Screens: e2-run-02/03.
- **Live Coach entry** — works well: Battery and permission explained. Does not: —. Improve: —. Screens: e2-run-06/07.
- **Live run recorder** — works well: Large metrics, clear pause state. Does not: Stale permission message; '282 sec remaining'. Improve: UX26-008/010. Screens: e2-run-11..16.
- **Interrupted-run recovery** — works well: Exact counts and a clear choice. Does not: Only visible after opening Live Coach. Improve: Surface on Home (UX26-005). Screens: e2-run-18..21.
- **Run detail** — works well: Accurate route with gaps; Dream Route. Does not: About 20 screens; elapsed pace headline; no delete. Improve: Progressive disclosure; delete/edit (UX26-002/006/007). Screens: e2-run-22..31.
- **Calendar list** — works well: Runs and strength together. Does not: No climbing; 'Recorded runs' header above strength. Improve: Include bouldering (PA26-008). Screens: e2-cal-01/02.
- **Progress overview** — works well: All three disciplines; period chips. Does not: Mid-word breaks in tiles. Improve: UX26-028. Screens: e2-prog-01, e3-compact-progress.
- **Progress running** — works well: Honest comparisons. Does not: Thin with little history. Improve: —. Screens: e2-prog-02.
- **Strength dashboard** — works well: Gym now prominent; history; next session. Does not: Library and bouldering buried in More detail; button text breaks at compact width. Improve: Top-level Exercises and Bouldering entries (UX26-026, PA26-009). Screens: e1-hyb-15, e3-compact-strength.
- **Gym Now hub** — works well: Four clear starts; unfinished workout card. Does not: 'Start planned workout' with no programme; small Quick workout target. Improve: UX26-029. Screens: e2-gym-01.
- **Gym Now designer** — works well: Transparent choices; 20 equipment chips. Does not: Chip casing and state. Improve: UX26-024. Screens: e2-gym-02/03.
- **Generated workout preview** — works well: Clear exercises and alternatives. Does not: Duration equals request; Q-Rope ignored. Improve: PA26-001/003. Screens: e2-gym-05/06/19.
- **Live strength workout** — works well: 5 actions first set, 2 per repeat, drop-set chip. Does not: No preparation; silent invalid input; generic icon. Improve: UX26-001/011/015. Screens: e2-gym-08..14, e2-str-09..20.
- **Finish-early dialog** — works well: Safe, clear options. Does not: —. Improve: Keep. Screens: e2-gym-15.
- **Workout summary** — works well: Clear totals and bests; mobility shortcut. Does not: Done returns to preview; set count differs from history. Improve: UX26-012/014. Screens: e2-gym-16, e2-str-25/26.
- **Unfinished workout card** — works well: One-tap continue or discard. Does not: Error colour for reassurance. Improve: UX26-023. Screens: e2-str-17/23.
- **Mobility routine player** — works well: Illustration, step count, tip. Does not: 'Runner mobility' title after gym. Improve: UX26-023. Screens: e2-str-27.
- **Exercise library** — works well: Aliases, chips, starting points. Does not: Hard to reach; keyboard covers results; no typo tolerance. Improve: UX26-018/026. Screens: e2-lib-01, guides/*.
- **Exercise guide (How to do it)** — works well: Consistent art, phases, muscle map, steps. Does not: Art not on Overview; 'Strength exercise' label for drills. Improve: UX26-017. Screens: guides/g01–g52.
- **Bouldering home** — works well: Summary and distribution. Does not: Three scrolls and a tap deep. Improve: PA26-009. Screens: e2-boulder-01.
- **Bouldering live session** — works well: Big counters, Add problem. Does not: —. Improve: —. Screens: e2-boulder-02.
- **Add problem sheet** — works well: Grade grid and toggles. Does not: Default Sent at 1 attempt. Improve: UX26-025. Screens: e2-boulder-03.
- **Bouldering review** — works well: Clear confirmation. Does not: —. Improve: —. Screens: e2-boulder-07/08.
- **Settings** — works well: Grouped, explained. Does not: Complete backup elsewhere. Improve: PA26-016. Screens: e3-settings-04.
- **Backup and restore** — works well: Clear replace warning. Does not: No lasting confirmation after restore. Improve: UX26-022. Screens: e3-settings-05..10.


# 17. Product-level scorecard
Rubric: 90–100 Excellent, 80–89 Very good, 70–79 Good, 60–69 Adequate, 40–59 Weak, 0–39 Poor. Scores are auditor judgement from interactive evidence on the published 0.26.0-test1 APK, the feature and screen scorecards, the nine journeys and the findings register. **The same build was audited both times; differences reflect a different method (interactive versus synthetic/source), not product improvement or regression.**

Areas that could not be re-assessed interactively (iOS, maintainability, release infrastructure) are **shown, not removed**: their previous score is carried forward and labelled, and they still count in the aggregate.

| Area | Weight | Previous (PR #72) | Interactive | Confidence | Recommendation ref. |
|---|---|---|---|---|---|
| Running functionality | 7% | 76 | 74 | Medium–High | 1.2, 1.7 |
| Running coaching | 6% | 64 | 66 | Medium | 1.5, 2.1, 3.4 |
| Strength functionality | 7% | 78 | 72 | High | 1.1, 1.3, 2.10 |
| Strength coaching | 6% | 66 | 66 | Medium | 1.3, 1.6 |
| Bouldering | 4% | 66 | 70 | High | 4.3, 5.2, 6.1 |
| Hybrid training | 5% | 62 | 62 | Medium | 2.2, 4.3 |
| Analytics | 6% | 86 | 84 | High | 1.4 |
| Data integrity | 8% | 88 | 84 | High | 1.2, 1.7 |
| Visual design | 4% | — (new area) | 82 | Medium–High | 5.1 |
| UI consistency | 4% | 80 | 78 | Medium | 5.4, 5.6 |
| Usability | 6% | 72 | 70 | Medium–High | 2.x |
| Accessibility | 5% | 70 | 66 | Low–Medium | 5.5 |
| Performance | 4% | 82 | 80 | Low | Owner acceptance |
| Security and privacy | 5% | 80 | 80 | Medium | — |
| Android | 5% | 82 | 78 | Medium | Owner acceptance |
| iOS | 3% | 64 | 64 | Carried forward | Owner acceptance |
| Maintainability | 3% | 70 | 70 | Carried forward | 7 |
| Test coverage | 4% | 80 | 74 | Medium | 7 |
| Release infrastructure | 3% | 78 | 78 | Carried forward | — |
| Competitive product value | 5% | — (new area) | 74 | Medium | 1.x, 6.x |

### Aggregate

- **Weighted aggregate (all 20 areas): 73.8** (Good).
- Like-for-like (the 18 areas scored in both audits, weight 91%): previous **75.3**, interactive **73.5**.
- The aggregate must be read with the findings: one **High** finding (UX26-001 — the 0.26 headline strength-preparation feature does not render) and seven **Medium** findings sit beneath it. A 'Good' aggregate does not mean those are acceptable.

### Significant deductions

- Strength functionality −6: UX26-001 (High) and UX26-032 were visible only through interaction.
- Data integrity −4: interruption recovery is excellent, but accidental and incorrect runs cannot be removed (UX26-030, UX26-002).
- Test coverage −6: two shipped defects (UX26-001, UX26-030) show there are no end-to-end UI paths in the suite.
- Accessibility −4: mid-word breaks and an undersized target observed at large text; confidence is low without a screen reader.

### Particularly strong

- Analytics correctness and data integrity under interruption (ST-01, ST-19).
- Exercise guides and visual design (ST-08).
- Privacy and offline operation as a competitive position (ST-13).

![Product quality by area](report-assets/chart-product.png){width=6.5in}


# 18. Previous versus current audit
| | Technical audit (PR #72) | Interactive review (this PR) |
|---|---|---|
| Build | 0.26.0-test1 / 39 source (merge `3ac6a252`) | Published 0.26.0-test1 / 39 APK (same source), installed on an emulator |
| Method | Source inspection, new domain and storage tests, synthetic journey simulations, prior CI evidence | Hand-driven UI on an Android API 28 emulator (TCG, no KVM), synthetic GPS injection, accessibility-tree inspection, desk research on competitors |
| Features | 89 inventoried; 44 tested by new audit tests, 26 by prior CI, 17 source only, 2 unverified | 100 inventoried (11 added through navigation); 65 executed interactively (3 with synthetic GPS), 13 partially verified, 12 prior evidence only, 10 unverified |
| Findings | 30 PA26: 1 High, 13 Medium, 16 Low | 34 new UX26: 1 High, 7 Medium, 26 Low; PA26 identifiers preserved |
| iOS | CI evidence | Not executed (no simulator); carried forward |

**The production build did not change between the audits.** Score differences come from what each method can see, so they are not improvements or regressions.

### What interaction found that the technical audit could not

- **UX26-001 (High):** strength preparation, the 0.26 headline feature, never renders in a live workout (5 of 5 workouts). The domain engine passes its tests; the screen never receives a plan.
- **UX26-030 / UX26-002:** a live run cannot be discarded, and a saved run cannot be deleted or corrected. An accidental Free run became permanent 0.0 km training data.
- **UX26-032:** saved sets cannot be corrected during a live workout.
- Discoverability and layout problems: entry points below the fold, Done returning to a finished workout, and onboarding progress lost on exit.

### What the technical audit found that interaction cannot easily reproduce

Multi-week coaching behaviour depends on the calendar moving forward, which the emulator's date did not:

- PA26-025: post-race recovery on regeneration.
- PA26-026: marathon phases.
- PA26-027: light-dumbbell progression.
- PA26-029: weekly review wording.

These remain valid from PR #72 evidence and are marked "not reproduced interactively", **not** "resolved".

### Previous finding reproduction

| Status | Findings |
|---|---|
| Reproduced | PA26-001, 003, 007 (UI inspection), 008, 009, 016, 028 (2 of 2 attempts) |
| Partially reproduced | PA26-002 |
| Not reproduced interactively (needs elapsed time) | PA26-025, 026, 027, 029 |
| Blocked | F26-27, F26-28 (preparation never renders, UX26-001) |
| Not applicable (no iOS simulator) | PA26-005, 019, 023 |

The full list is in FINDINGS_REGISTER.md.

### Journey scores

| Journey | Previous | Interactive | Main reason for the difference |
|---|---|---|---|
| R1 | 80 | 79 | Onboarding loss on exit; treadmill entry hidden |
| R2 | 62 | 65 | Same weaknesses confirmed; error recovery lowest |
| R3 | 72 | 73 | Honest verdict confirmed, but it appears late |
| S1 | 66 | 74 | Coherent equipment-correct session observed |
| S2 | 84 | 76 | No preparation; no live correction |
| S3 | 78 | 78 | Edits propagate correctly |
| B1 | 70 | 76 | Logging is easy; discovery is the weakness |
| B2 | 68 | 75 | Correct statistics and past logging |
| B3 | 62 | 71 | Correct and Delete work; no projects |

See user-journeys/JOURNEY_COMPARISON.md.

### Product scores

The 18 areas scored in both audits: previous weighted **75.3**, interactive **73.5**. With the two new areas (visual design, competitive value), the weighted aggregate is **73.8**. See PRODUCT_QUALITY_SCORECARD.md.


# 19. Competitive market overview
Scope: running (Runna, Strava, Garmin Connect, Nike Run Club), strength (Hevy, Strong, Fitbod, StrengthLog), climbing (KAYA, Vertical-Life, Crimpd) and general platforms (Samsung Health, TrainingPeaks). Method, sources and limitations: COMPETITOR_RESEARCH_SOURCES.md. Detailed matrix: COMPETITOR_FEATURE_MATRIX.md.

**Limitation:** competitor information is desk research only. No competitor app was installed, subscribed to or used. Prices are indicative and vary by region.

### 1. Market shape in late 2026

- **Running coaching has consolidated behind subscriptions.** Runna (owned by Strava) moved its beginner plans behind the paywall in June 2026. Strava now sources its new running plans from Runna. Garmin added Connect+ while keeping adaptive plans free for device owners.
- **Strength logging is now table stakes for running platforms.** Strava added a free Workout Log with an automatic muscle map (May 2026) and coach-led strength sessions for subscribers (October 2026). Runna lets users add strength sessions, but those sessions do not change running adaptation.
- **Dedicated gym loggers compete on free-tier limits.** Hevy's free tier allows 4 routines, 7 custom exercises and 3 months of statistics, and its warm-up calculator and overload advice are Pro-only. Strong allows 3 routines. StrengthLog is the most generous free logger and has video instructions. Fitbod's equipment-aware generation and muscle-recovery view are its paid core.
- **Climbing apps are database-centred.** KAYA and Vertical-Life build on gym topos, route databases and community ascents. Crimpd focuses on structured training and charges for its plan builder.
- **Multi-sport planning platforms** (TrainingPeaks Premium, Garmin) offer load and fatigue charts and drag-and-drop calendars, mostly on paid tiers or with a device.

### 2. Where Race Day Dreams stands

#### Distinctive strengths
1. **On-device, account-free, ad-free and free of charge.** Onboarding says so plainly ("No account needed… no ads, subscriptions or analytics"). No benchmarked competitor offers all four.
2. **One app covers running, strength and climbing**, with shared recovery and weekly-load reasoning. Runna and Strava keep strength separate from running adaptation.
3. **Free strength features that competitors charge for:** progression guidance, unlimited programmes and equipment-aware session generation. Warm-up ramps and strength preparation are designed and implemented, but they did not render in any live strength workout in this review (UX26-001), so they cannot be claimed as a working advantage until that is fixed.
4. **Exercise teaching quality:** all 382 exercises have structured written guides, illustrations and a 23-region muscle map. This matches StrengthLog and Fitbod, except that RDD has no video.
5. **Transparent coaching copy:** thresholds are explained as "transparent product heuristics, not universal training rules".

#### Material gaps
1. **One goal race** (PA26-007). Runna (B-races) and Garmin (primary race plus others) support several races.
2. **Climbing depth** (PA26-008): no projects across sessions, no route database. Experienced climbers would choose KAYA or Vertical-Life.
3. **No wearable or health-platform ecosystem** on the audit emulator. Health Connect is optional, and without it there is no heart-rate-driven analysis.
4. **No video demonstrations.** Static illustrations only.
5. **No social or sharing.** This is a deliberate product position, not a defect, and should not be "fixed" just because competitors have it.

### 3. Implications (not recommendations to copy)

- Keep privacy, no account and free use as the core positioning. Competitors are moving the opposite way.
- The most credible competitive improvements extend existing features: secondary races, bouldering projects, and accurate generated-session durations. They do not add new platforms.
- Do not add subscriptions, advertising, social networks or cloud infrastructure just because competitors use them (owner instruction; consistent with the evidence above).


# 20. Competitor feature comparison
Research date 2026-12-15. Sources and evidence classes: COMPETITOR_RESEARCH_SOURCES.md.
**No competitor was used hands-on.** Competitor cells come from official help pages, store listings and independent reviews.
Race Day Dreams (RDD) cells come from the interactive emulator audit of the published 0.26.0-test1 APK, plus earlier CI evidence where marked.

Legend: ✔ available · ◐ partial or limited · ✘ not offered · $ paid tier only · ? not established from sources.

### Running

| Capability | RDD 0.26 | Runna | Strava | Garmin Connect | NRC | Samsung Health |
|---|---|---|---|---|---|---|
| Race plans 5K → marathon | ✔ | $ | ◐ (plans come from Runna) | ✔ free (device) | ✔ free | ◐ Running Coach |
| Plan adapts to completed or missed runs | ✔ deterministic rules | $ ✔ | ? | ✔ | ◐ | ? |
| More than one race in a plan | ✘ single goal race (PA26-007) | $ ✔ B-races | ✘ | ✔ primary race + others | ✘ | ✘ |
| Phone GPS recording | ✔ | ✔ | ✔ | ◐ (watch-first) | ✔ | ✔ |
| Treadmill / manual entry | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ |
| Run preparation (warm-up) guidance | ✔ Quick/Standard/Extended/Skip | ◐ in workouts | ✘ | ◐ | ◐ audio | ? |
| Routes | ✔ Dream Routes (offline) | ✘ | $ | ✔ | ✘ | ◐ (Strava import) |
| Shoe tracking | ✔ | ? | ✔ | ✔ | ✔ | ? |
| Social / community | ✘ by design | ◐ | ✔ core | ✔ | ✔ | ◐ |
| Account required | ✘ | ✔ | ✔ | ✔ | ✔ | ✔ |

### Strength

| Capability | RDD 0.26 | Hevy | Strong | Fitbod | StrengthLog | Strava (2026) |
|---|---|---|---|---|---|---|
| Set / rep / load logging | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ |
| Exercise library with written guides | ✔ 382, all with written guides and art | ✔ | ✔ | ✔ | ✔ + video | ◐ |
| Anatomical muscle map per exercise | ✔ 23 regions | ◐ | ✘ | ✔ | ✔ | ✔ |
| Equipment-aware generated workouts | ✔ Gym Now | ✘ | ✘ | $ ✔ core | $ programs | $ coach workouts |
| Warm-up set calculator | ◐ built and free, but not shown in live workouts (UX26-001) | $ | ◐ | ✔ | ? | ✘ |
| Progression recommendations | ✔ | $ | ✘ | $ ✔ | $ | ✘ |
| Rest timer | ✔ | ✔ | ✔ | ✔ | ✔ | ✔ |
| Unlimited routines / programmes free | ✔ | ✘ (4) | ✘ (3) | ✘ | ◐ | ✘ |
| Drop sets / unilateral / configuration-specific history | ✔ | ◐ | ◐ | ? | ◐ | ? |
| Per-muscle recovery view | ◐ guidance | ✘ | ✘ | $ ✔ | ✘ | ✘ |
| Supersets | ? (not found in UI audit) | ✔ | ✔ | ✔ | ✔ | ? |
| Plate calculator | ? | ✔ | ✔ | ? | ✔ | ? |

### Climbing

| Capability | RDD 0.26 | KAYA | Vertical-Life | Crimpd |
|---|---|---|---|---|
| Session logging | ✔ live + past | ✔ | ✔ | ✔ (workouts) |
| Grades, attempts, sends, flashes | ✔ V-scale + Font | ✔ | ✔ | ◐ |
| Gym topos / route database | ✘ | ✔ | ✔ core | ✘ |
| Projects tracked across sessions | ✘ (PA26-008) | ✔ | ✔ | ✘ |
| Climbing analytics | ◐ sessions, time, grades | $ ✔ | ◐ | $ ✔ |
| Climbing training plans | ✘ | ✘ | ✘ | $ ✔ |
| Interacts with run/strength recovery | ◐ | ✘ | ✘ | ✘ |

### Multi-sport / general

| Capability | RDD 0.26 | TrainingPeaks | Samsung Health | Garmin Connect |
|---|---|---|---|---|
| Run + strength + climbing in one plan | ◐ run plan + gym days + climbing log | ◐ $ | ◐ | ◐ |
| Training-load / fatigue chart | ◐ weekly load, recovery guidance | $ PMC | ✘ | ✔ |
| Drag-and-drop calendar | ✘ | $ ✔ | ✘ | ✔ |
| Works fully offline, on-device only, no account, no ads | ✔ | ✘ | ✘ | ✘ |
| Free with no paid tier | ✔ | ✘ | ✔ | ◐ (Connect+) |

### Competitive standing by area

| Area | Standing | Basis |
|---|---|---|
| Privacy, offline use, no account or subscription | **Leading** | Every benchmarked competitor needs an account and most put core features behind a paid tier |
| Strength logging depth (conventions, drop sets, configurations, guides, muscle maps) | **Competitive** | Matches the free tiers of Hevy, Strong and StrengthLog, and offers features those apps charge for (warm-up ramps once UX26-001 is fixed, progression) |
| Generated gym sessions | **Competitive** with Fitbod's paid core | Gym Now is equipment-aware; the duration-accuracy issues (PA26-001/002) remain |
| Running race plans | **Adequate** | Comparable to free NRC/Garmin structure, but one race only and less adaptive than Runna |
| Recording and social | **Behind** (social excluded by design) | Strava/Garmin ecosystems; RDD has no wearable or community features |
| Climbing | **Significant gap** against KAYA / Vertical-Life for experienced climbers; **Adequate** for casual logging | No topos, no projects, limited analytics |
| Hybrid run + strength + climbing in one app | **Competitive / distinctive** | Few competitors combine all three; Runna's strength does not affect running adaptation |

Competitor numeric scores are deliberately **not** given: no hands-on testing happened, so precise scores would rest on marketing material.


# 21. Competitive strengths
What Race Day Dreams does well, with interactive evidence from the published 0.26.0-test1 APK. These should be **preserved** in any remediation.

| ID | Strength | Category | Evidence | Why it matters / competitive note |
|---|---|---|---|---|
| ST-01 | **No data lost through interruptions.** A GPS run survived `kill -9`. A climbing session survived a process kill. A strength workout survived back navigation, a process kill and a full device cold boot, all with exact recovery and the interruption time excluded. | Reliability / data integrity | e2-run-18…22, e2-boulder-05/06, e2-str-16/17, e2-str-21…23 | Matches or beats dedicated loggers; a core trust property. Preserve the explicit "interruption kept as a gap" semantics. |
| ST-02 | **Honest race-readiness verdict with options.** "Your plan can't prepare you to run a Half Marathon by race day…" plus five concrete choices. | Coaching | e2-plan-01/02 | Rare in consumer plans, which usually promise success. Needs earlier surfacing (UX26-003), not softening. |
| ST-03 | **Transparent accounting language.** "No extra jog is added, so no running is counted twice". "Warm-up sets do not count as working sets, PBs, volume or progression evidence". "Your original prescription is retained". | Analytics trust | e2-run-03, e2-gym-14, e2-gym-15 | Users can predict what counts; few competitors explain it. |
| ST-04 | **Accurate recording on clean input.** Distance within 2% and pace within 1 s/km on the synthetic route; pause excluded about 160 m of movement; route gap drawn honestly. | Running | e2-run-12…14, e2-run-23 | Core correctness (physical GPS still to be validated). |
| ST-05 | **Background recording with an actionable notification** (Pause from the shade). | Running | e2-run-16/17 | Expected baseline, done properly. |
| ST-06 | **Efficient strength logging loop:** 5 actions for a first loaded set, 2 for a repeat, 1 extra for a drop set, no screen changes. | Strength UX | e2-str-09…19 | Close to Strong/Hevy; well within gym usability. |
| ST-07 | **Safe partial finishing.** "Finish this workout early?" explains exactly what is saved and keeps the plan. | Strength UX | e2-gym-15, e2-str-25/26 | Avoids corrupting plans or forcing junk sets. |
| ST-08 | **High-quality exercise guides:** consistent semi-realistic athlete artwork with phase captions, a front/back muscle map with primary/secondary legend, equipment, start position, numbered steps. 377/377 artwork files packaged byte-identical. | Content | screens/guides/, e2-run-05, APK check | On par with or above Fitbod/Hevy guide content; a free app with 382 illustrated guides is unusual. |
| ST-09 | **Search with aliases and new equipment** ("RDL" → 3 RDL variants; Q-Rope ×14; rower; preparation drills). Helpful empty state. | Content | e2-lib-search-* | Good discoverability once in the library. |
| ST-10 | **Equipment breadth:** 20 equipment chips including endless rope, Q-Rope, medicine ball, weight plate and rowing machine. | Strength | e2-gym-02/03 | Broader than most generators; the generation gaps (PA26-003) are what hold it back. |
| ST-11 | **Fast, correct bouldering logging:** 3 taps per problem, V/Font grids, correct attempt/send/flash totals. | Bouldering | e2-boulder-02…04 | Good for beginners/recreational climbers. |
| ST-12 | **One Progress view across running, strength and climbing**, with consistent periods. | Hybrid / analytics | e2-prog-01 | A genuine differentiator: Strava, Hevy and KAYA each cover one discipline. |
| ST-13 | **Privacy and offline.** Everything worked with no account and no network; local JSON backup with validation before replace; restore preserved run, workout, climb and route. | Privacy / data | e3-settings-07…10, e2-prog-01, e3-restore-run-route | Leading position against account-based competitors. |
| ST-14 | **Supportive, non-judgemental tone.** "You completed less than prescribed. That is useful evidence, not a failure." | Coaching tone | e2-run-28 | Good for beginners and returning athletes. |
| ST-15 | **Delightful Dream Routes** (offline virtual city routes with landmarks). | Motivation | e2-run-26 | Distinctive and cheap to keep. |
| ST-16 | **Guided mobility player** (1 of 4, illustration, dose, tip, Back/Next) offered after a workout. | Mobility | e2-str-27 | Low-friction recovery habit. |
| ST-17 | **Programme wizard and versioned programmes** with a clear preview of exercises, sets, RPE and rest. | Strength coaching | e2-prog-create-01…09 | Transparent compared with black-box generators. |
| ST-18 | **Planned vs spontaneous separation:** "Spontaneous training stays separate from planned sessions"; "Start early" dialog for tomorrow's planned session. | Hybrid / planning | e2-gym-01, e2-str-01…06 | Prevents silent plan corruption. |
| ST-19 | **Historical edits propagate everywhere.** Correcting a set from 60 to 62.5 kg updated best set, e1RM ("Estimate, not a lift"), volume, record log and the Strength dashboard. | Analytics integrity | e4-s3-09…17 | Users can trust corrections; matches Hevy/Strong. |
| ST-20 | **Bouldering sessions can be corrected and deleted** (with a clear confirmation), and statistics recalculate. | Bouldering / data | e4-b3-08…11 | The model that running should follow (UX26-002). |
| ST-21 | **Goal-name mismatch warning** when the race type contradicts the race name ("Spring Half" set to Marathon), repeated on review. | Running UX | e4-r3-11 | Prevents a common onboarding mistake. |
| ST-22 | **Equipment-correct beginner sessions.** A dumbbell-only, no-bench request produced Goblet Squat, Floor Press, a standing row and Plank. | Strength coaching | e4-s1-07/08 | Balanced squat/push/pull/core with no unavailable equipment. |
| ST-23 | **Treadmill logging completes the planned session** with correct pace (1.8 km in 15:30 = 8:37 /km) and updates Home and Progress immediately. | Running | e4-r1-33…35 | Useful when GPS is denied or indoors. |
| ST-24 | **In-context definitions:** "A flash is a send on the first attempt"; Flash is disabled above one attempt. | Bouldering UX | e4-b1-16 | Teaches beginners without a separate help page. |
| ST-25 | **Input validation in onboarding** ("Check the number of runs per week"). | Onboarding | e4-r1-07/08 | Catches impossible baselines. |


# 22. Competitive weaknesses

1. **History hygiene.** Every benchmarked running app lets users delete or correct an activity; Race Day Dreams cannot (UX26-002, UX26-030).
2. **One goal race** where Runna and Garmin support several (PA26-007).
3. **Climbing depth**: no projects, route database or board training compared with KAYA, Vertical-Life and Crimpd.
4. **No video demonstrations**, where StrengthLog and Fitbod have them.
5. **Generator credibility**: empty alternatives and requested-not-estimated durations (PA26-001, PA26-028), against Fitbod's core strength.


# 23. Confirmed defects

| ID | Title | Severity | Priority |
|---|---|---|---|
| UX26-001 | Strength preparation never appears in live strength workouts | High | P1 |
| UX26-002 | A recorded run cannot be deleted, and its distance and time cannot be corrected | Medium | P1 |
| UX26-004 | Onboarding gym days create 'Strength routine' placeholders that have no workout behind them | Medium | P2 |
| UX26-008 | 'Precise location is needed' stays on screen during recording after permission was granted | Low | P3 |
| UX26-012 | The working-set count for one session differs between the summary and Strength history | Low | P2 |
| UX26-029 | 'Quick workout' touch target is below 48 dp | Low | P3 |
| UX26-030 | A live recording cannot be discarded; an accidental Free run is saved and counted | Medium | P1 |


# 24. Usability findings

| ID | Title | Severity | Priority |
|---|---|---|---|
| UX26-003 | Race feasibility verdict appears only after the plan is created and only on Plan | Medium | P2 |
| UX26-005 | Interrupted sessions are not resurfaced on Home after process death or power loss | Low | P2 |
| UX26-006 | Run detail is very long, text-heavy and shows sections that do not apply | Medium | P2 |
| UX26-007 | Headline pace is elapsed pace, not moving pace | Low | P3 |
| UX26-009 | Location-permission denial message is shown below the fold | Low | P3 |
| UX26-010 | Warm-up countdown shown as '282 sec remaining' | Low | P3 |
| UX26-011 | An invalid weight entry is rejected silently | Low | P2 |
| UX26-013 | An early-finished workout is labelled 'Completed' in Calendar | Low | P3 |
| UX26-014 | 'Done' on a generated workout summary returns to the same preview with 'Start this workout now' | Low | P3 |
| UX26-015 | The live workout neither advances after the target sets nor shows the exercise illustration | Low | P3 |
| UX26-016 | Quick, Standard and Extended running preparation all show '1 min' for beginners | Low | P3 |
| UX26-017 | Guide header calls a mobility drill 'STRENGTH EXERCISE'; the illustration is not on the first tab | Low | P3 |
| UX26-018 | Exercise search has no typo tolerance, and the keyboard hides the results | Low | P3 |
| UX26-019 | Onboarding shows 'Performance-focused training' to a user with no history | Low | P3 |
| UX26-020 | The 'no warm-up sets' message lists three possible causes instead of the real one | Low | P3 |
| UX26-021 | Programme preview appears below the fold, and 'Move this session to' offers the same date | Low | P3 |
| UX26-022 | Restore gives no lasting confirmation | Low | P3 |
| UX26-023 | Minor wording and colour mismatches in strength recovery and mobility | Low | P3 |
| UX26-024 | Equipment chip wording and state are inconsistent | Low | P3 |
| UX26-025 | A one-attempt climb defaults to 'Sent', not 'Flash' | Low | P3 |
| UX26-026 | The exercise library is hard to reach | Low | P3 |
| UX26-027 | Mobility guide summaries use one template sentence | Low | P3 |
| UX26-028 | Progress and Strength tiles break words in the middle | Medium | P2 |
| UX26-031 | 'Not feeling 100%?' opens last week's coaching review, with no fatigue or illness option | Low | P2 |
| UX26-032 | Saved sets cannot be corrected or removed during a live strength workout | Medium | P2 |
| UX26-033 | Single-implement exercises are labelled 'each' (e.g. Goblet Squat '10 each') | Low | P3 |
| UX26-034 | Onboarding progress is lost if the user leaves the app; numeric baseline fields show a text keyboard | Low | P3 |


# 25. Feature gaps

- Multiple goal races (PA26-007).
- Climbing projects across sessions; colour-circuit grades; climbing in Calendar and load (PA26-008).
- Supersets and a plate calculator (common logger features).
- Short-term fatigue adjustment ("not feeling 100%") distinct from a training break (UX26-031).
- Watch integration (deliberately not prioritised).


# 26. Prioritised improvement recommendations
Based on interactive findings (UX26-###), reproduced PA26 findings and competitor research. Recommendations are not assigned to release versions. Complexity is an engineering estimate (Small ≈ under 1 day, Medium ≈ 1–3 days, Large ≈ over 3 days).

### 1. Essential correctness fixes

| # | Recommendation | Findings | Complexity |
|---|---|---|---|
| 1.1 | **Make strength preparation appear.** Reproduce with logging in `SharedGymNowCoordinator.refreshPreparation`, fix the cause, stop swallowing exceptions, and add an end-to-end instrumentation test (planned and generated workout → Preparation section and Back Squat ramp). | UX26-001; unblocks F26-27/28 | Small–Medium (cause unknown) |
| 1.2 | **Run delete and core-field edit.** Delete with confirmation and undo; guarded edit of distance/time; recompute weekly totals, PBs and shoe mileage. | UX26-002 | Medium |
| 1.3 | **Equipment-aware generation:** let Q-Rope/rower selections produce matching exercises; populate alternatives from the full catalogue for dumbbell arms; show the estimated, not the requested, duration. | PA26-003, PA26-028, PA26-001/002 | Medium |
| 1.4 | **Consistent working-set definition** for drop sets across the summary, history and Progress. | UX26-012 | Small |
| 1.5 | **Post-race recovery and marathon phase on regeneration** (from PR #72). | PA26-025, PA26-026 | Medium |
| 1.6 | **Light-dumbbell progression** (from PR #72). | PA26-027 | Small |
| 1.7 | **Discard a live recording.** Add 'Discard recording' to the recorder's Finish dialog and prompt before saving a run under 100 m. | UX26-030 (with UX26-002) | Small |

### 2. High-value quality-of-life improvements (low effort)

| # | Recommendation | Findings | Complexity |
|---|---|---|---|
| 2.1 | Show the race feasibility verdict on onboarding Review and as a Home card. | UX26-003 | Small |
| 2.2 | Turn onboarding gym days into a "Create your strength programme for Mon/Wed" step, or a starter programme; never open a back-dated log form; show gym days in the Home strip. | UX26-004 | Medium |
| 2.3 | A Home banner for any unfinished run, workout or climbing session. | UX26-005 | Small |
| 2.4 | Inline validation for load and reps; one decimal separator. | UX26-011 | Small |
| 2.5 | A "Next exercise" affordance after the target sets; exercise thumbnail on the live card. | UX26-015 | Small |
| 2.6 | Clear the stale location message; show the denial message on screen; m:ss countdown. | UX26-008/009/010 | Small |
| 2.7 | Done → Gym Now hub, not the generated preview. | UX26-014 | Small |
| 2.8 | Move the complete backup into Settings; show a restore result dialog. | PA26-016, UX26-022 | Small |
| 2.10 | Edit or remove a saved set during the live workout (same ⋮ menu as the history editor); label the set check mark. | UX26-032 | Small–Medium |
| 2.11 | Persist an in-progress onboarding draft; numeric keyboards on the baseline fields. | UX26-034 | Small |
| 2.12 | Offer a treadmill/manual log in Run now, not only below the fold on Live Coach. | R1 journey (F-025) | Small |
| 2.9 | Exercise library shortcut on Strength and Gym Now; illustration on the guide Overview tab; correct category label. | UX26-026, UX26-017 | Small |

### 3. Coaching improvements

| # | Recommendation | Findings | Complexity |
|---|---|---|---|
| 3.1 | Multiple race goals (A/B races) with taper/recovery interplay. | PA26-007 | Large |
| 3.2 | One preparation option for beginners when the modes are identical, with the reason shown. | UX26-016 / F26-25 | Small |
| 3.4 | Make 'Not feeling 100%?' offer a short tired/unwell/sore adjustment (1–3 days lighter) or rename it to what it opens. | UX26-031 | Small–Medium |
| 3.5 | Default the runs-per-week step to the baseline's value (the R1 baseline said 2; the wizard preselected 3). | R1 journey | Small |
| 3.3 | Label week-1 "Long run" sessions as "Longer easy run" when they equal the easy run. | R1 journey | Small |

### 4. Analytical improvements

| # | Recommendation | Findings | Complexity |
|---|---|---|---|
| 4.1 | Moving pace as the headline when a pause exists (elapsed secondary). | UX26-007 | Small |
| 4.2 | Calendar shows partial completion. | UX26-013 | Small |
| 4.3 | Put climbing sessions in Calendar and the weekly load picture. | PA26-008 | Medium |

### 5. Visual and usability improvements

| # | Recommendation | Findings | Complexity |
|---|---|---|---|
| 5.1 | **Summary-first run detail:** hide cards that do not apply; collapse methodology text. | UX26-006 | Small–Medium |
| 5.2 | Climbing on the starting path and on Home. | PA26-009 | Small |
| 5.3 | Fuzzy search; dismiss the keyboard on search. | UX26-018 | Small |
| 5.4 | Wording and colour fixes: onboarding "Performance-focused"; neutral recovery banner; "runner mobility" title; equipment casing; Flash default at 1 attempt; specific "no warm-up" reason. | UX26-019/020/023/024/025 | Small |
| 5.6 | Drop the ' each' suffix for single-implement exercises (Goblet Squat '10 each'). | UX26-033 | Small |
| 5.5 | Large-text and dark-mode issues from E3 (see FINDINGS_REGISTER). | E3 | Small |

### 6. Competitive feature gaps (optional; decide deliberately)

| # | Gap | Competitors | Recommendation |
|---|---|---|---|
| 6.1 | Climbing projects, sessions per wall/board, project timelines | KAYA, Vertical-Life, Crimpd | Consider lightweight "projects" (PA26-010) only if climbing becomes a primary audience |
| 6.2 | Plate calculator, supersets, RPE-based autoregulation tables | Strong, Hevy, StrengthLog | Supersets are the most requested logger feature; plate calculator is Small |
| 6.3 | Structured workouts sent to watches; live segments on a watch | Garmin, Runna, TrainingPeaks | Large; only with Wear OS / watchOS investment |
| 6.4 | Social feed, clubs, segments | Strava, NRC | **Do not implement** (see below) |

### 7. Technical maintenance

- End-to-end instrumentation tests for coordinator → screen paths (the gap that let UX26-001 ship).
- Log, rather than swallow, exceptions in UI coordinators.
- Keep the interactive audit harness (`scripts/audit/ui.py`) development-only.

### 8. Optional future development

| # | Idea | Rationale | Recommendation |
|---|---|---|---|
| 8.1 | Colour-circuit grades for climbing gyms | Many beginner gyms grade by colour; B1 could only choose Ungraded | Consider with 6.1 |
| 8.2 | Beginner glossary for climbing and strength terms (send, flash, RPE) | B1/S1 met jargon without explanation; the in-dialog flash definition shows the pattern works | Small; worth doing |
| 8.3 | Short-term fatigue adjustment as a general feature across disciplines | Extends 3.4 | Decide after 3.4 |
| 8.4 | Health Connect import of treadmill runs from gym equipment | Removes manual entry for R1-type users | Only after physical validation of Health Connect |

### Low-effort, high-value

1.1, 1.4, 1.7, 2.1, 2.3, 2.4, 2.5, 2.6, 2.7, 2.11, 2.12, 4.1, 5.1 and 5.6 are each Small and address frequently encountered issues.

### Expensive with limited benefit

- Watch apps (6.3) before the phone basics (delete/edit, preparation) are complete.
- A full climbing training suite (6.1) for a currently secondary discipline.

### What should not be implemented

- **Social networks, feeds, kudos or leaderboards.** They conflict with the privacy-first, account-free proposition and only copy Strava.
- **Subscriptions, advertising or cloud accounts merely because competitors use them.** The free, offline, local-backup model is a leading competitive position (ST-13).
- **Softening the race-readiness verdict.** Surface it earlier, but keep its honesty (ST-02).
- **Removing the methodology explanations.** Collapse them; do not delete them (ST-03).


# 27. Proposed product direction

Race Day Dreams should **finish and harden what it already has before adding new surfaces**. The recommended order is: (1) make strength preparation actually render and add end-to-end UI tests; (2) give users control of their history (discard, delete, correct) in running and live strength logging; (3) make Gym Now's equipment and duration promises credible; (4) bring climbing into the main navigation, Calendar and load picture. These keep the distinctive position — free, private, offline, three disciplines in one app, honest coaching — while closing the gaps that a new user notices first. Social, subscription and cloud features are explicitly not recommended.


# 28. Outstanding physical-device acceptance
This interactive review ran on an Android API 28 **emulator** with software rendering. The checks below need a physical device, real-world conditions or the owner's judgement. **None is marked passed.** The full device checklists remain in RELEASE_ACCEPTANCE_0.26.md and the previous audit's OUTSTANDING_OWNER_ACCEPTANCE.md; everything there still stands.

### Carried forward (unchanged)

| Item | Source | Status after this review |
|---|---|---|
| Physical TalkBack (Galaxy S24) and VoiceOver (iPhone) | F26-17 | Not executed. TalkBack is absent from the emulator image; only the accessibility tree was reviewed |
| 200% text / Dynamic Type on device | F26-17 | Font scale 2.0 checked on the emulator (E3); device not executed |
| Galaxy S24 and iPhone responsiveness with a large history | F26-20 | Not executed. Emulator timing is not evidence |
| Owner visual approval of 0.25/0.26 illustrations and screens | 0.25/0.26 acceptance | Outstanding. 52 guides were inspected on screen here (see guide review) |
| Owner backup restore on real device data | 0.26 acceptance | Outstanding. A same-device restore of synthetic data passed on the emulator |
| Real outdoor GPS run with the screen locked for 30+ minutes | PA26 audit | Outstanding. Synthetic injection passed for clean fixes only |
| Kill during recording on iPhone | PA26-005 | Outstanding. Android kill/recover passed on the emulator |
| Health Connect permission grant/deny/revoke and import | F-103 | Outstanding. No provider on the emulator image |
| Reminders after reboot; in-app update; BLE HR; iOS lock-screen accessory | F-108/109/041/113 | Outstanding |

### Added by this review

| Check | Why | Related |
|---|---|---|
| **Start a planned and a generated strength workout with Preparation = Standard on the Galaxy S24 and the iPhone. Is the Preparation section shown, with suggested warm-up sets for Back Squat?** | Strength preparation never rendered on the emulator (3/3). It must be confirmed on a real device before deciding severity and urgency | UX26-001 |
| Record a short test run and try to remove it | Confirm there is no delete path on device, and how much it matters to the owner | UX26-002 |
| Onboard a new hybrid profile with gym days and open the Plan's "Strength routine" | Judge the placeholder behaviour | UX26-004 |
| Power off the phone mid-workout and mid-run; check whether Home shows anything | Resurfacing judgement | UX26-005 |
| Read a run detail for an ordinary 5 km run | Judge length and density | UX26-006 |
| Android 13+ notification-permission prompt and predictive back | Only API 28 was available | EMULATOR_ENVIRONMENT |
| Compact device (≈ 360 dp wide) at the largest font | Emulator width/density simulation only | E3 |
| Poor GPS accuracy, tunnel/underpass gaps, stationary drift at a crossing | Cannot be injected on the emulator | GPS |
| Competitor hands-on comparison (optional) | No competitor was used hands-on; standings are desk research | COMPETITIVE_MARKET_REVIEW |


# 29. Conclusions

The published 0.26 build is reliable with recorded data and correct in its analytics, and it presents an honest, well-illustrated coaching experience across three disciplines. The interactive review found one High defect that the technical audit could not see — the headline strength-preparation feature does not render — and a cluster of error-recovery gaps around running history and live set correction. None of these requires new architecture; most are Small or Medium changes to existing screens. Physical-device, screen-reader and iOS acceptance remain outstanding and are not claimed here.


# 30. Research references
Research date: 2026-12-15. Method: web search of official sites, help centres, app-store listings and independent reviews. **No competitor app was used hands-on** (no paid subscriptions, no installation in the audit emulator). Evidence classes: OD = official documentation/help centre; AS = app-store listing; IR = independent review/press; UR = user-reported (store reviews). Prices vary by region and the sources disagree; they are indicative only.

| Competitor | Why relevant | Key facts used | Class | Sources |
|---|---|---|---|---|
| Runna | Adaptive race plans; the main running-plan benchmark | 5K–marathon, return-to-running plans; B-races can be added to a plan ("Plan → Manage Plan → Add a B-Race"); strength sessions can be added but do **not** influence running adaptation; paid (US $19.99/mo or $119.99/yr list; beginner plans moved to paid in June 2026) | OD, AS, IR | [B-race help](https://support.runna.com/en/articles/10856802-how-to-add-and-manage-your-b-race), [B-race guidance](https://support.runna.com/en/articles/9031016-what-are-b-races-and-how-to-make-the-most-of-them), [Strength in Runna](https://support.runna.com/en/articles/15624879-adding-strength-training-to-your-runna-plan), [Play listing](https://play.google.com/store/apps/details?id=com.runbuddy.prod), [the5krunner: Is Runna free?](https://the5krunner.com/2026/10/14/is-runna-free/) |
| Strava | Dominant activity recorder; added strength logging in 2026 | Free recording; routes, Training Log, analysis are paid; strength Workout Log (sets/reps/weight) with automatic muscle map for all users since May 2026; coach-led strength workouts for subscribers from Oct 2026; new running plans come from Runna | IR, OD | [9to5mac May 2026](https://9to5mac.com/2026/05/21/strava-adds-dedicated-strength-training-support-for-sets-reps-weight-and-muscle-groups/), [9to5mac Oct 2026](https://9to5mac.com/2026/10/15/strava-announces-coach-designed-strength-workouts-with-live-set-and-rep-tracking/), [the5krunner](https://the5krunner.com/2026/10/15/strava-guided-strength-workouts/), [TheDroidGuy free vs paid](https://thedroidguy.com/strava-free-vs-subscription-1303540) |
| Garmin Connect | Free adaptive plans tied to watches; race calendar | Garmin Coach adaptive plans adapt to race date and fitness; race calendar with a **primary race** chosen when several are added; Connect+ paid tier (reported $6.99/mo, $69.99/yr) while existing free features remain; needs a Garmin device for full value | OD, IR | [Adaptive Training Plans manual](https://www8.garmin.com/manuals/webhelp/GUID-708A8F4D-9A78-49CF-9528-DE109BBCC472/EN-US/GUID-71798B16-A9A9-4D0F-BF64-50DD65AFC0D5.html), [Race Calendar and Primary Race](https://www8.garmin.com/manuals/webhelp/GUID-025D75CF-3445-49E1-8D81-1AA74AB4E00F/EN-US/GUID-8186A9FE-DFC1-4DC3-89B2-221883A60B6A.html), [Cycling Weekly on Connect+](https://cyclingweekly.com/news/garmin-releases-new-paid-for-version-of-connect-to-rival-strava-but-promises-free-version-is-not-going-away) |
| Nike Run Club | Free beginner-friendly guided runs and plans | Free audio guided runs; coach-built 5K–marathon plans that explain each week and run; regional availability | OD, AS | [NRC plans help](https://www.nike.com/help/a/nrc-plan), [Nike training plans](https://www.nike.com/running/training-plans), [App Store](https://apps.apple.com/gb/app/id387771637) |
| Hevy | Most popular free-tier gym logger | Free: 4 routines, 7 custom exercises, 3 months of stats; Pro unlimited, warm-up calculator and progressive-overload recommendations Pro-only; rest timer, plate calculator, supersets | OD, IR | [Hevy Pro help](https://help.hevyapp.com/hc/en-us/articles/35119778922263-Hevy-Pro-Subscription-How-to-get-Pro-and-What-Does-It-Include), [Features guide](https://help.hevyapp.com/hc/en-us/articles/33106320824727-Everything-You-Need-to-Know-About-the-Hevy-App-2025-Features-Guide), [Warm-up calculator](https://www.hevyapp.com/features/warm-up-set-calculator/), [Workout settings](https://www.hevyapp.com/features/workout-settings/) |
| Strong | Long-standing minimalist gym logger | Free: unlimited workouts, 3 custom routines; PRO unlimited routines (price varies by listing) | AS | [App Store](https://apps.apple.com/app/strong/id464254577) |
| Fitbod | Equipment-aware generated workouts with muscle recovery | Workouts built around selected equipment; swap exercises for similar muscles; per-muscle freshness/recovery view; paid (≈$12.99–15.99/mo, ≈$80–96/yr, 7-day trial) | AS, IR | [App Store](https://apps.apple.com/us/app/fitbod-gym-fitness-planner/id1041517543), [TechRadar review](https://www.techradar.com/health-fitness/fitbod-app-review), [Garage Gym Reviews](https://www.garagegymreviews.com/fitbod-review) |
| StrengthLog | Generous free logger with guidance | Free, ad-free: unlimited logging, large exercise library with written and video instructions, muscle map; Premium: programs, advanced stats, RPE/RIR; 14-day trial | AS, OD | [App Store](https://apps.apple.com/us/app/id1434229662), [strengthlog.com](https://strengthlog.com/) |
| KAYA | Leading climbing logbook (gym and outdoor) | Free logging, gym new-set notifications, beta videos; Smart Logbook with session summaries; KAYA PRO adds performance analytics and offline | OD, AS, IR | [What is KAYA](https://support.kayaclimb.com/en/articles/16100616-what-is-kaya), [Smart Logbook](https://support.kayaclimb.com/en/articles/16101866-what-is-the-smart-logbook), [GearJunkie](https://gearjunkie.com/climbing/kaya-climb-climbing-app) |
| Vertical-Life | Gym topos and logbook | Follow a home gym, free topos/rankings, log ascents, web logbook; Premium tiers; mixed UI reviews | AS, IR, UR | [App Store](https://apps.apple.com/us/app/-/id710386774), [8a.nu indoor logging](https://www.8a.nu/news/indoor-ascent-logging-now-available-on-web) |
| Crimpd | Climbing-specific training | Free workout logging and history; Crimpd+ adds plan builder, skill templates, peer insights (≈$59.99/yr US) | AS | [App Store](https://apps.apple.com/us/app/crimpd/id1252333138), [Play](https://play.google.com/store/apps/details?id=com.crimpd.ui) |
| Samsung Health | Owner's device ecosystem; general fitness | Fitness programs (running, strength, stretching); Running Coach builds a tailored plan (outdoor running only); Strava routes import from Oct 2026; iFIT content | OD, IR | [Samsung fitness programs](https://www.samsung.com/us/support/answer/ANS10001381), [Android Authority](https://androidauthority.com/samsung-health-update-sleep-running-coach-strava-3722966) |
| TrainingPeaks | Multi-sport calendar and planning benchmark | Basic (free) limits future planning; Premium adds drag-and-drop calendar, Performance Management Chart, fatigue tracking (≈$19.95/mo, $124.99/yr; 14-day trial) | OD | [Basic vs Premium](https://help.trainingpeaks.com/hc/en-us/articles/204072624-Basic-Athlete-vs-Premium-Athlete-account), [Premium](https://www.trainingpeaks.com/premium/) |
