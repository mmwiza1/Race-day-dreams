# 0.25 implementation plan (revised in Part 8A, status after 8F.4)

Target: **0.25.0-test1 / versionCode 38**. One branch (`feature/0.25-strength-coaching`) and one draft PR for the whole programme.

How work is tested and committed:
- Local tests only, with `[skip ci]` commits, per the AGENTS.md CI batching policy.
- Full CI, device checks and the signed upgrade check are consolidated in 8H.
- Every coaching-behaviour change regenerates `coaching-simulation-baseline.txt`, and the part's report explains the diff.

## Recommended amendments to the roadmap (owner decisions)

| Ref | Recommendation | Evidence |
|---|---|---|
| R-1 | Fix **F25-01** (Gym Now rope machine rejected) as the first commit of 8B: a one-rule fix plus a contract test. It is a shipped 0.24 defect that the release notes advertise | `BASE` G6 |
| R-2 | **Fold 8F.1 (shared analytics engine) into 8C.** Making PBs and volume correct means replacing the two record engines with one shared facade, which is the 8F.1 deliverable. Doing it twice would duplicate work | F25-04, F25-05 |
| R-3 | **Order: 8B → 8C (+8F.1) → 8D → 8E → 8F.2 → 8F.3 → 8F.4 → 8G → 8H.** 8E depends on the 8B stimulus fields, the 8C implement count and the 8D eligibility table | Handover contract §3 |
| R-4 | Keep 8G mostly as planned, adding the F25-19 test fix | F25-19 |

The parts below follow R-3.

## 8B — Muscle classification, training stimulus and recovery signal (Claude)

**Status: complete** (`016c530c`, `291c8633`). See `PART_8B_8D_IMPLEMENTATION.md` §1.

- **Scope:**
  1. F25-01 fix (R-1).
  2. Add a per-exercise **training-stimulus** layer next to the anatomical targets:
     - `primaryStimulus` regions: the subset of the anatomical primary regions that receive meaningful training;
     - `supporting` regions;
     - `recoveryDemand` class (NONE/LOW/MODERATE/HIGH), derived by default from pattern × load profile with explicit overrides.

     The legacy `BodyArea` groups become a **derived projection** of `primaryStimulus` through a fixed `MuscleRegion → BodyArea` table, so new exercises never need two hand-maintained classifications.
  3. Disposition each of the **48 non-mobility primary disagreements** (F25-17) as corrected or retained with a reason, starting with deadlift and squat variants. The 154 granularity-only rows are recorded as legitimate.
  4. One shared definition each for "demanding run" and "lower-body demand" (F25-08, F25-18).
  5. An effort-independent **recent exposure observation** (F25-07): working sets in the last 48 h and 7 days on HIGH-demand lower-body patterns. It is worded as exposure, never fatigue or readiness. Logged effort stays the stronger evidence, and existing logged-effort outputs are unchanged.
- **Architecture:** sharedDomain only.
  - New stimulus metadata goes next to `MuscleTargetCatalog`.
  - `ExerciseMetadataCatalog.primaryAreas()` is derived from it.
  - `TrainingRecovery` and `StrengthAnalytics.context` read the shared definitions.
  - No database change: everything is catalogue metadata.
- **Components:**
  - `ExerciseMetadataCatalog`
  - `MuscleTargets`
  - `TrainingRecovery`
  - `StrengthAnalytics`
  - `GymProgrammeGenerator.demanding`
  - `LegacyClassificationDifferencesTest`
- **Complexity:** L (mainly the per-exercise review).
- **Acceptance criteria:**
  - every catalogue exercise has stimulus data;
  - the derived legacy groups equal the stored groups, except for dispositioned corrections;
  - a volume-change report (before/after weekly region sets for the baseline histories) is in the 8B report;
  - S2b and S5b produce an exposure observation;
  - S2a and S5 are unchanged;
  - custom exercises without metadata stay "unclassified".
- **Regression tests:**
  - catalogue stimulus completeness;
  - derived-projection equality;
  - recovery fixtures;
  - baseline regeneration;
  - backup round trip unchanged (no stored-data change).
- **Risks:**
  - corrections move dashboard muscle figures and substitution ranking. Mitigation: the diff report, and only dispositioned corrections are applied.
  - Overstating recovery. Mitigation: exposure wording, with a test on the text.
- **Deferred:** physiological fatigue models and readiness scores (excluded).

## 8C — PB and volume correctness, single analytics engine (Claude; includes 8F.1)

**Status: complete** (`f8f38ee1`). See `PART_8B_8D_IMPLEMENTATION.md` §2 and `ANALYTICS_CONVENTIONS.md`.

- **Scope:**
  - **F25-02:** PB key includes the load basis. Null-basis (pre-0.24) sets keep an "as recorded" history.
  - **F25-03:** no load records from setting-only sets.
  - **F25-04:** retire `StrengthAnalytics.progression`. `StrengthRecords` behind a shared `StrengthAnalyticsEngine` facade feeds Today, the Android Strength screen, the exercise detail timeline, Records and the dashboards.
  - **F25-05:** comparable external load is computed only when the basis and **implement count (F25-25)** are known, and is shown separately from "as entered".
  - **F25-06:** drop-set policy (recommended: counts for sets and volume, not records).
  - Assisted movements: no catalogue entry is assisted today. Add a contract rule that any future assisted entry records assistance as a setting, never a load, and never as progress when it rises.
- **Architecture:** facade in sharedDomain `strength/analytics/`.
  - A single pass over sessions produces records, weekly volume, exposure and per-exercise series. It is memoised by the session list identity, like the existing `SharedCoachSnapshotReader` memo, to keep the 0.21 performance.
  - It responds to edits, deletes and imports because it is recomputed from stored sets.
- **Components:**
  - `StrengthRecords`
  - `StrengthVolume`
  - `DashboardAnalytics`
  - `StrengthTodaySummary`
  - `SharedCoachSnapshotReader`
  - `StrengthProgression`
  - `StrengthScreens.kt`
  - `SharedExerciseDetail`
  - `ExerciseConventions` (implement count)
- **Complexity:** L.
- **Acceptance criteria:**
  - one engine;
  - a fixture test shows identical PB counts on Today, Records and the dashboard;
  - the baseline Part 4 shows separate basis histories, no 0 kg setting record, and no stretch record;
  - historical records keep their values (a golden test over a pre-0.24 backup fixture);
  - `DashboardHistoryPerformanceTest` is within the existing bounds.
- **Regression tests:**
  - records;
  - volume;
  - backup import/export round trip;
  - the performance test;
  - historical PB timeline.
- **Risks:**
  - users see some PBs split by basis. Mitigation: explanatory label.
  - Performance. Mitigation: a single-pass memo and the existing test.
- **Deferred:** bodyweight-relative strength (8F.4, data-dependent).

## 8D — Programme generation and Gym Now (Claude)

**Status: complete** (`75941d51`, `00e290b9`). See `PART_8B_8D_IMPLEMENTATION.md` §3–§4. Limitations L-1 to L-9 carried forward.

- **Scope:**
  - Replace the hard-coded candidate lists with **metadata-driven role slots** (squat, hinge, horizontal/vertical push, horizontal/vertical pull, unilateral, core, plus accessory slots to fill the time budget) chosen by goal, experience suitability, equipment, exclusions, favourites and recent use (F25-09, F25-10, F25-11).
  - Issue #65 **eligibility table**: the 0.24 additions opted in per goal and level, with reasons. The rest stay excluded.
  - Return-to-training reduction (F25-13).
  - Upper-emphasis content next to demanding runs, and concise weekly trade-off notes (F25-14).
  - Race-week reduction (F25-15).
  - Gym Now focused ranking (F25-16).
  - Effort-optional progression path and advisor consolidation (F25-23).
  - 20-minute decision (F25-12).
- **Architecture:**
  - Same `GymProgrammeGenerator` entry points and output types, so stored programmes, the editor and adapters are untouched.
  - The scheduling search is unchanged except for the new penalties.
  - Existing programmes are never regenerated silently.
- **Complexity:** L.
- **Acceptance criteria:**
  - baseline profiles show both pull planes where equipment allows;
  - beginners get beginner-friendly variants, or an explicit note;
  - time-budget use is 70–100 %;
  - P7 has a reduced first week;
  - P4 has adapted content and at most one note per weekly pattern;
  - P5 race week is reduced;
  - G5 has balanced patterns;
  - deterministic output for the same inputs.
- **Regression tests:**
  - generator suites in `domain/src/test` and sharedDomain;
  - Gym Now UI tests;
  - baseline regeneration;
  - programme storage round trip.
- **Risks:**
  - large output change. Mitigation: per-profile diff review in the 8D report.
  - Over-fitting heuristics. Mitigation: rules documented in TRAINING_ENGINE.md.
- **Deferred:** optional warm-ups (issue #65 → 0.26), deload policy (F25-26 decision).

## 8E — Q-Rope and catalogue expansion (Codex)

**Status:** 8E.3 integrated in draft PR #67 under the owner-approved equipment and logging
decisions. The staged artwork awaits owner visual acceptance. F25-29 and F25-30 have local
implementation and regression evidence. PR #68 remains a separate draft with the source
references and preparation history. [Implementation](PART_8E_IMPLEMENTATION.md) ·
[Owner artwork review](8e-artwork-review/README.md)

Follows `PART_8E_HANDOVER_CONTRACT.md` exactly. Claude reviews the 8E output against the contract before 8F.2.

## 8F.2 — Strength dashboard (Claude)

**Status: implemented in draft** (`2d9a49c5`, `15ef1669` and the 8F review commit). See [PART_8F_IMPLEMENTATION.md](PART_8F_IMPLEMENTATION.md). Device and CI validation in 8H.

- **Scope:** action-oriented summary, reusing the existing anatomical `MuscleMap` component:
  - what was trained in the last 7 days, as a region exposure map;
  - suggested next focus, from under-exposed regions and the programme;
  - recent workload (working sets vs the previous period);
  - the recent-exposure observation (labelled separately from coverage);
  - new PBs;
  - upcoming sessions.
- **Acceptance criteria:**
  - coverage and exposure are visually and textually separate;
  - empty and unavailable states differ from zero;
  - accessible summaries for the map and the charts;
  - light, dark and 200 % text captures.
- **Complexity:** M.

## 8F.3 — Progress strength analytics (Claude)

**Status: implemented in draft** (`2d9a49c5`, `15ef1669` and the 8F review commit). See [PART_8F_IMPLEMENTATION.md](PART_8F_IMPLEMENTATION.md). Device and CI validation in 8H.

- **Scope:**
  - Strength view P1 metrics:
    - comparable volume (where known);
    - volume by exercise;
    - direct and indirect working sets per region;
    - PB history;
    - e1RM, max weight and rep progression;
    - frequency and consistency;
    - coverage.
  - P2 metrics where derivable: duration, push/pull, upper/lower, unilateral share, exercise frequency, setting progression (labels).
  - P3 only with coverage indicators.
  - Discipline views (Overview, Running, Strength, Bouldering) as a segmented control within Progress, with no navigation redesign.
- **Complexity:** L.

## 8F.4 — Per-exercise analytics (Claude)

**Status: implemented in draft** (`2d9a49c5`, `15ef1669` and the 8F review commit). See [PART_8F_IMPLEMENTATION.md](PART_8F_IMPLEMENTATION.md). Device and CI validation in 8H.

- **Scope:**
  - One shared screen, adaptive to the measurement profile and conventions: load × reps, bodyweight reps, duration, distance, rope pulls or time with settings, and assisted.
  - Reachable from the library, the dashboard, Progress, PB records and workout history, by extending the existing exercise detail rather than adding a duplicate screen.
- **Complexity:** M.

## 8G — Coaching hardening and iOS parity (Claude) — complete for owner review

- **Delivered** (record: [PART_8G_IMPLEMENTATION.md](PART_8G_IMPLEMENTATION.md)):
  - F25-31 PB badges;
  - F25-33 background snapshot;
  - F25-13 missed-session advice;
  - F25-23 one progression rule;
  - F25-27 and F25-28;
  - short-session coverage;
  - adaptive lighter-week trigger;
  - Gym Now arms;
  - F25-19 test synchronisation;
  - F25-20 iOS historical PBs;
  - F25-21 iOS draft persistence;
  - F25-35 iOS compile fix.
- **Outstanding for 8H:** everything in [RELEASE_ACCEPTANCE_0.25.md](RELEASE_ACCEPTANCE_0.25.md). That covers the F25-19 execution, Apple CI (F25-32) and device and owner acceptance (F25-22, artwork, analytics visuals).

## 8H — Final validation and publication (Claude)

**Status: complete.** 0.25.0-test1 / 38 was published from main `76c8db99` (run 49199505938). Evidence: [PART_8H_VALIDATION.md](PART_8H_VALIDATION.md). Physical-device checks and owner visual approval are still outstanding (see [RELEASE_ACCEPTANCE_0.25.md](RELEASE_ACCEPTANCE_0.25.md)).

The 0.24 7F checklist, carried forward:
- version 0.25.0-test1 / 38;
- one full CI run (Android API 28/35/36, optimised, Apple shared, iOS UI, device build, screenshots);
- the signed upgrade check from the published 0.24 APK, with data preservation;
- every item in [RELEASE_ACCEPTANCE_0.25.md](RELEASE_ACCEPTANCE_0.25.md);
- size comparison with 0.24;
- merge only after explicit owner approval (given in the Part 8H prompt).

## Complexity and order summary

8B L → 8C L → 8D L → 8E M (Codex) → 8F.2 M → 8F.3 L → 8F.4 M → 8G M → 8H M.
