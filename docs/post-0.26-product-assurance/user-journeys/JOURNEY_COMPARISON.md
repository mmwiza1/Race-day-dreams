# User journey comparison and failure scenarios

Audit checkpoint A5. Baseline: 0.26.0-test1 / 39 (`3ac6a252`). All profiles are synthetic and all dates are deterministic. No owner data was used.

## Execution limits

No step was executed by tapping through the production UI in this environment. There is no emulator, simulator or device here.

- **UI evidence:** the CI screenshot renders at source `16c4ed25`. They were inspected visually and are marked UI-CI.
- **Behaviour:** production domain code and production SQLite persistence, driven by the five audit tests below.

GPS, Health Connect, notifications, background execution, TalkBack and VoiceOver are **not executable** here.

| Test | Journeys |
|---|---|
| `Audit026RunningJourneysTest` | R1–R3, plus the R3 control |
| `Audit026StrengthJourneysTest` | S1–S3, plus the S1 replacement diagnostics |
| `Audit026JourneyPersistenceTest` | B1–B3, plus S3 persistence |

All tests pass. They record behaviour and do not assert policy.

## Journey scorecard

The rubric is in [AUDIT_SCOPE_AND_METHODOLOGY.md](../AUDIT_SCOPE_AND_METHODOLOGY.md). Each dimension is scored 0–10. The overall score is a judgement weighted towards correctness and coaching, not a plain sum.

| Journey | Task completion | Discoverability | Ease of use | Functional correctness | Coaching suitability | Analytical usefulness | Reliability | Error recovery | **Overall** | Confidence |
|---|---|---|---|---|---|---|---|---|---|---|
| R1 beginner 5K | 9 | 9 | 8 | 9 | 7 | 7 | 8* | 7 | **80** | Medium |
| R2 hybrid, 3 halves | 7 | 8 | 7 | 8 | 4 | 7 | 8* | 6 | **62** | High (domain) |
| R3 marathon | 8 | 8 | 8 | 8 | 6 | 8 | 8* | 7 | **72** | High (domain) |
| S1 home beginner | 8 | 8 | 6 | 8 | 4 | 8 | 9 | 5 | **66** | High (domain) |
| S2 intermediate gym | 9 | 8 | 8 | 9 | 8 | 9 | 9 | 8 | **84** | High (domain) |
| S3 advanced lifter | 9 | 8 | 7 | 9 | 6 | 9 | 9 | 9 | **78** | High |
| B1 first-time boulderer | 8 | 5 | 8 | 9 | n/a | 7 | 9 | 9 | **70** | High (data) |
| B2 recreational + strength | 8 | 6 | 8 | 9 | 3 (no cross-discipline) | 7 | 9 | 8 | **68** | High (data) |
| B3 performance climber | 7 | 6 | 7 | 7 | n/a | 5 | 9 | 8 | **62** | High |

\* Running reliability excludes physical GPS, which could not be executed. It is scored on the retained `GpsReliability` suite (46,316 checks passed) and source review only.

## What differs between journeys

- **Best served:** S2 (the intermediate commercial-gym lifter) and R1 (the beginner first 5K).
  - Both match the app's strongest paths: generated programmes with numeric preparation, and conservative beginner running.
- **Most exposed by coaching defects:**
  - R2: post-race regeneration (PA26-025, High).
  - R3: mid-block regeneration (PA26-026).
  - S1: light-load progression and empty home replacements (PA26-027, PA26-028).
  - These hit ordinary users, not edge cases.
- **Bouldering (B1–B3):** the data layer is solid, but integration and depth are thin.
  - Discoverability (PA26-009).
  - No recovery or Calendar integration (PA26-008).
  - No project identity, so a project send is counted as a flash (PA26-010).
- **Analytics agree everywhere they were compared:**
  - Dashboard and engine agree in every strength journey.
  - Backups restored equal data in every journey.
  - Records recalculate correctly after edits and deletes.

## Cross-journey failure scenarios

| Scenario | Journey | Method | Recovery |
|---|---|---|---|
| App killed during a workout (strength draft) | S3 | Existing `StrengthDrafts` contracts (not re-executed) | Automatic (draft restored) |
| App killed during a climbing session | B1 | Persistence | **Automatic.** The draft survives a new store; finishing clears it atomically. |
| App backgrounded or killed during a GPS run | R1–R3 | Not executable; source plus `GpsReliability` suite | Automatic in design; physical check outstanding |
| Repeated Save | B1 | Persistence | **Automatic.** An identical save does nothing. |
| Duplicate imports | R2 | Domain | **Automatic.** Counted once. |
| Missing equipment (replace exercise) | S1 / S2 | Domain | **Unsuccessful** for home (S1, 0 alternatives); **automatic** for full gym (S2, 6 options) |
| Missed workout | R1, R2, R3, S1, B2 | Domain | Automatic. Not made up, no penalty. |
| Training break of 7–9 days | R1, R2 | Domain | **Unclear.** No return option; the plan keeps progressing (PA26-030). |
| Changed goals or availability | R2, R3 | Domain | **Unsuccessful.** After a race: unsafe first week (PA26-025). Mid-block: race-specific phase lost (PA26-026). |
| Historical edit | S3, B1, B2 | Persistence + Domain | Automatic. Records and analytics recalculate. |
| Historical deletion | S3, B3 | Persistence + Domain | Automatic. PBs restored. |
| Invalid user input | B1 | Domain | Automatic. Clear refusal messages. |
| Backup and restore | S3, B1, B2, B3 | Persistence | Automatic and lossless; integrity ok, 0 FK violations |
| Restore while an unsaved climbing draft exists | B1 | Persistence | **Safe refusal.** The draft is kept and nothing is written. |
| Corrupted or older backups | All | Persistence (A3 fuzz, 600 cases) | Automatic refusal with no change to data |
| Time zone, date rollover and week rollover | S (A3 fixture) | Domain | Automatic. A session at 00:30 local falls in the correct local week. |
| Offline operation | All | Source | Fully local app; no network needed except updates and maps |
| Permission denial (location, Health Connect) | R | Source plus existing permission-rationale screens (UI-CI `permission-rationale*`) | User-assisted; physical check outstanding |

## New findings from A5

| ID | Title | Severity |
|---|---|---|
| PA26-025 | Plan regenerated after a race schedules a tempo the next day and a ~20 km long run inside the recovery window, contradicting the app's own post-race guidance | **High** |
| PA26-026 | Mid-block regeneration collapses the marathon race-specific phase (4 weeks → 3 days) and removes race-pace sessions | Medium |
| PA26-027 | Progression advisor can never suggest an increase at loads ≤ 9.5 kg; increment rounding is not equipment-aware; misleading "missing effort" reason | Medium |
| PA26-028 | Gym Now replacement list is empty for home equipment because measurement-changing alternatives are filtered out, unlike the programme swap path | Medium |
| PA26-029 | Weekly review headline "Something may need adjusting" sits above "No adjustment required" | Low |
| PA26-030 | Breaks shorter than 14 days get no return option, and the next week keeps progressing | Low (policy) |

Confirmed with new evidence: PA26-002 (S3: 52 of 80 sessions short, cause wrongly given as equipment), PA26-004, PA26-007, PA26-008, PA26-009 and PA26-010.
