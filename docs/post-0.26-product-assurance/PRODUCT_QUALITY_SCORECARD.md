# Product quality scorecard (post-0.26)

Scores use the rubric defined **before** scoring in [AUDIT_SCOPE_AND_METHODOLOGY.md §6](AUDIT_SCOPE_AND_METHODOLOGY.md#6-scoring-rubric-defined-before-scoring). Bands: 90–100 robust · 75–89 works well · 60–74 main path works, several Medium or one High · 40–59 material defects · 0–39 broken. An area evidenced mainly by inspection is capped at 74 with Low confidence. Scores communicate the evidence; they do not replace it.

**Coverage** = share of the area's inventoried features with Executed (domain/persistence) or UI-CI evidence. **Confidence** reflects how close that evidence is to real use (no emulator, simulator or device was available in this audit).

| Area | Score | Coverage | Confidence | Main deductions (findings) |
|---|---|---|---|---|
| Running functionality | **76** | 15 / 22 (F-020–F-041) | Medium | iOS time-only recovery (PA26-005, M); single race goal (PA26-007, gap); physical GPS, background and lock-screen recording unverified; H22-09 unverified (PA26-017) |
| Running coaching | **64** | Executed (plan matrix + R1–R3) | High | Unsafe post-race regeneration (PA26-025, **High**); race-specific phase collapse (PA26-026, M); long-run share, quality policy, short-break return (011, 012, 030, L) |
| Strength functionality | **78** | 25 / 25 (F-050–F-074) | High | Preview length (001, M); inert Q-Rope/rower chips (003, M); empty home replacement (028, M); iOS past-log gaps (019, M) |
| Strength coaching | **66** | Executed (S1–S3, duration matrices) | High | Short sessions with misleading note (002, M); no light-load increases (027, M); small bodyweight pools (004, L); e1RM twins (006, L) |
| Bouldering functionality | **66** | 7 / 7 (F-080–F-086) | High (data) / Medium (UI) | Discoverability (009, M); no Calendar/Home/recovery link (008, gap); no project identity, project send counted as flash (010, L) |
| Hybrid training | **62** | Partial | Medium | Climbing absent from recovery (008); post-race regeneration (025); no multi-race model (007). Running↔strength interference channel works as designed |
| Analytics | **86** | Executed (hand-calculated fixture, journeys) | High | All dashboard paths agreed with the engine; deductions for 006, 010, 017 |
| Data integrity | **88** | Executed (fuzz 600 cases, journeys, round trips) | High | No data change on any refused restore; no checksum and silently dropped renamed optional key (015, L) |
| UI consistency | **80** | 33 CI screenshots | Medium | Weekly review contradiction (029, L); duplicate prefill actions (020, L); backup placement (016, L). No redesign warranted |
| Usability | **72** | Screenshots + journeys | Medium | 009, 028, 003, 001, 016 |
| Accessibility | **70** | Automated shared-UI semantics + screenshots only | Low | No defect found, but TalkBack/VoiceOver and 200 % text on device not executed (F26-17 outstanding) |
| Performance | **82** | Desktop JVM, stress fixtures up to 1,560 workouts / 612 climbing sessions | Medium | No regression vs 0.25/0.26 evidence; device and emulator timings not available (F26-20 outstanding) |
| Security and privacy | **80** | Configuration + source review | Medium | No confirmed vulnerability; dependency CVE scan not executed; backups unencrypted and unsigned by design (015) |
| Android compatibility | **82** | 0.26 CI on API 28/35/36 (reused, not re-run) | Medium | Backup placement (016); legacy parallel implementations (018) |
| iOS compatibility | **64** | Shared compilation + 0.26 Apple CI (reused) | Low | 005, 019, 023 parity gaps; no simulator in this audit |
| Maintainability | **70** | Source review | Medium | Parallel Android/shared implementations (018, M); hard-coded release version (021) |
| Test coverage | **80** | Suites executed (893 / 712 / 26 / 64; 48 Java suites) | High | Date-dependent preparation test (024); no automated test for 025/026/027 policies |
| Release infrastructure | **78** | 0.26 run evidence | Medium | CI 429s and zero-job red runs (022); version literals (021) |

## Journey scorecard

From [user-journeys/JOURNEY_COMPARISON.md](user-journeys/JOURNEY_COMPARISON.md) (eight criteria, 0–10 each, combined to 0–100; `*` = physical GPS reliability not executable).

| Journey | Score | Confidence | Main reason |
|---|---|---|---|
| R1 beginner 5K | **80** | Medium | Conservative and clear; 9-day break not recognised (030); plan simply ends after the race |
| R2 hybrid, three halves | **62** | High (domain) | Strong first build; post-race regeneration unsafe twice (025) |
| R3 marathon | **72** | High (domain) | Good control plan; mid-block changes remove race-pace work (026) |
| S1 home beginner | **66** | High (domain) | No load increases at light loads (027); empty replacement list (028) |
| S2 intermediate gym | **84** | High (domain) | Good progression and analytics; Q-Rope upper session thin (004) |
| S3 advanced lifter | **78** | High | Analytics trustworthy at scale; 52 / 80 sessions short with wrong explanation (002) |
| B1 first-time boulderer | **70** | High (data) | Reliable logging and drafts; hard to find (009) |
| B2 recreational + strength | **68** | High (data) | Logging solid; no cross-discipline recovery (008) |
| B3 performance climber | **62** | High | Fast at 612 sessions; projects fragmented, sends miscounted as flashes (010) |
