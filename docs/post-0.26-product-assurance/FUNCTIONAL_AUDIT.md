# Functional audit summary

This page connects the area audits. Each area document holds the detailed method, evidence and results; this page records the overall outcome and where to look.

| Area | Document | Method | Outcome | Findings |
|---|---|---|---|---|
| Running functionality and coaching | [RUNNING_AUDIT.md](RUNNING_AUDIT.md) | Plan matrix across distances, levels and frequencies; GPS reliability suite (46,316 checks) with synthetic scenarios; R1–R3 journeys | Recording, analytics and duplicate handling sound in executed scenarios; regeneration after a race and mid-block are the main defects; physical GPS unverified | 005, 007, 011, 012, 017, 025, 026, 030 |
| Strength functionality and coaching | [STRENGTH_AUDIT.md](STRENGTH_AUDIT.md) | Gym Now sweep (365 cases), programme matrix (1,500 sessions), preparation, progression, S1–S3 journeys | Logging, PBs, preparation and analytics consistent; session length shortfall and light-load progression are the main defects | 001, 002, 003, 004, 006, 019, 020, 027, 028 |
| Bouldering | [BOULDERING_AUDIT.md](BOULDERING_AUDIT.md) | Persistence and analytics through `SqliteClimbing` and `ClimbingAnalytics`; B1–B3 journeys | Logging, drafts, edits, deletion, validation and backup all executed correctly; gaps are discoverability, integration and projects | 008, 009, 010 |
| Hybrid training | [HYBRID_TRAINING_AUDIT.md](HYBRID_TRAINING_AUDIT.md) | Interference channel, R2 and B2 journeys | Running and strength interact as designed; climbing is isolated | 008, 025 |
| Analytics and data integrity | [ANALYTICS_AND_DATA_INTEGRITY.md](ANALYTICS_AND_DATA_INTEGRITY.md) | Hand-calculated fixture; backup fuzz (600 cases); journey round trips | All screen paths agree with the engine; no data changed by any refused restore | 015, 017 |
| Performance | [PERFORMANCE_AUDIT.md](PERFORMANCE_AUDIT.md) | Desktop JVM at five fixture sizes | No regression; device timings outstanding | – |
| Security and privacy | [SECURITY_AND_PRIVACY_AUDIT.md](SECURITY_AND_PRIVACY_AUDIT.md) | Manifest, configuration and source review | No confirmed vulnerability; CVE scan not executed | 015 |
| UI/UX and accessibility | [UI_UX_AND_ACCESSIBILITY_AUDIT.md](UI_UX_AND_ACCESSIBILITY_AUDIT.md) | 33 CI screenshots, shared UI semantics tests | Consistent design; small wording and placement issues; no redesign warranted | 009, 016, 020, 029 |
| Platform parity | [PLATFORM_PARITY_MATRIX.md](PLATFORM_PARITY_MATRIX.md) | 47-row matrix from source | Main paths shared; specific iOS gaps | 005, 013, 019, 023 |
| Architecture and CI | [ARCHITECTURE_AND_CI_AUDIT.md](ARCHITECTURE_AND_CI_AUDIT.md) | Source and run history | Sound shared core; parallel legacy Android paths; CI download fragility | 014, 018, 021, 022, 024 |
| User journeys | [user-journeys/JOURNEY_COMPARISON.md](user-journeys/JOURNEY_COMPARISON.md) | Nine journeys with execution codes per step | Scores 62–84 | 025–030 plus confirmations |

Feature coverage over 89 inventoried features ([FEATURE_INVENTORY.md](FEATURE_INVENTORY.md)): **44 Executed, 26 CI-executed, 17 Inspected, 2 Unverified**. Inspected and Unverified features are not counted as passing.

Previous findings: [PREVIOUS_FINDINGS_DISPOSITION.md](PREVIOUS_FINDINGS_DISPOSITION.md). No previously resolved finding was found regressed.
