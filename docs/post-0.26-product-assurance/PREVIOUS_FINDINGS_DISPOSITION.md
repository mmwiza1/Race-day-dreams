# Previous findings disposition (checkpoint A1)

This covers every finding left open, deferred, accepted or awaiting acceptance in the 0.22–0.26 registers:
- `docs/hardening-0.22/FINDINGS_REGISTER.md`
- `docs/ios-native-0.23/FINDINGS_REGISTER.md`
- `docs/strength-mobility-0.24/FINDINGS_REGISTER.md`
- `docs/strength-coaching-0.25/FINDINGS_REGISTER.md`
- `docs/workout-preparation-0.26/FINDINGS_REGISTER.md`

Items those registers record as closed with evidence are **not reopened** unless this audit found new contrary evidence. None was found.

Status values: Resolved · Regressed · Partially resolved · Deferred (unchanged) · Intentionally unchanged · Awaiting physical-device acceptance.

## Explicitly requested items

| ID | Exact recorded description | Status now | Evidence (this audit) |
|---|---|---|---|
| **F26-17** | Originally "No strength cool-down (Deferred enhancement)". Re-used in 9E onwards for "Emulator and device screenshots, TalkBack and VoiceOver". At 9G: "Partly complete. Automated Android instrumentation (API 28/35/36, light/dark/200 % text gym flows) and iOS simulator UI tests passed. Canonical emulator screenshots were regenerated. Outstanding (owner): physical TalkBack and VoiceOver, owner visual approval." | **Awaiting physical-device acceptance.** Automated part unchanged. The reused ID is a documentation defect: one ID covers two unrelated items. The cool-down meaning stays deferred | Source of 0.26 register lines 36 and 115; logged as an audit documentation finding |
| **F26-20** | "Preparation generation must run off the UI thread in 9E (desktop: ~2 ms repeated, up to 25 ms on first use); mobile timing in 9F/9G." At 9G: "Resolved in code; physical timing outstanding (owner)" | **Resolved in code; awaiting physical-device acceptance.** Re-measured on desktop in A3 | `Dispatchers.Default` launch in the shared preparation section (Source) |
| **F26-27** | "Arms-only Quick is empty ("Quick · 0 min"); Standard is a 1-minute raise" (new at 9G; Accepted, Low, cosmetic) | **Intentionally unchanged (accepted).** Re-checked through the domain in A2 | A2 strength audit |
| **F26-28** | "Long sessions with very limited equipment are shorter than requested (e.g. 75-minute Q-Rope ≈ 15 min). Not caused by preparation" (pre-existing 0.25 limitation, Low) | **Deferred (unchanged).** Measured in A2 across 20/30/45/60/75 minutes | A2 strength duration audit |

## Running, GPS and platform (0.22–0.23)

| ID | Summary | Status now | Evidence |
|---|---|---|---|
| H22-07 | iOS interrupted-recording recovery cannot save a time-only run when fewer than two fixes exist | **Deferred, still present** (iOS only). Android offers "Save as time-only run" | `AppleRecordingScreen.kt`: Save gated on `recovery.pointCount >= 2`; `app/.../RecordingScreen.kt`: `allowTimeOnly`. Carried as a parity finding |
| H22-09 | Structurally valid but implausible provider summaries (extreme distance over short duration) can pass validation | **Deferred (unchanged).** Probed in A3 | `ActivityRecord` validation (Source) |
| H22-06 | Lifecycle ownership on iPhone | **Awaiting physical-device acceptance** | 0.23 register |
| N23-13 | Apple CI uses the runner's default Xcode | **Deferred (unchanged)**; reviewed in A4 | CI workflow (Source) |
| N23-17 | Scroll-to-top only on `CoachPage` roots | **Intentionally unchanged** | 0.23 register |
| N23-18 | iPad verified at build level only | **Awaiting device acceptance** | — |
| N23-19 | iOS memory comparison with 0.22 | **Deferred (unchanged)** | — |
| N23-29 | Canonical screenshots are not time-invariant | **Intentionally unchanged**; affects screenshot diffs, reviewed in A4 | — |
| N23-30 | `apple-shared` CI reliability on hosted runners | **Open technical debt.** 0.26 cycles passed first time; not regressed | PART_9G_VALIDATION |

## Strength and catalogue (0.24–0.25)

| ID | Summary | Status now | Evidence |
|---|---|---|---|
| F24-14 | Hidden legacy IDs `lunge`, `row`, `calf-raise` estimate e1RM; their visible twins do not | **Deferred, still present** | Audit probe (A1): `lunge` e1RM=true → `barbell-lunge` false; `row` true → `barbell-row` false; `calf-raise` true → `standing-calf-raise` false |
| F24-25 | "Thruster" search lists three thrusters at equal rank | **Intentionally unchanged (accepted)** | `ExerciseSearch.rank` |
| F24-23 | 202 of 302 coaching groups differ from anatomical maps | **Resolved in 0.25** (8B stimulus classification) per the 0.25 register. Re-sampled in A2 | — |
| F24-32 | Mixed-equipment PBs compared raw kilograms | **Resolved in 0.25** through configuration-specific histories (8C/8E.3). Re-tested in A3 | — |
| F24-34 / F25-20 | iOS lacked historical PB entry and PB history | **Resolved** (`IosRoute.StrengthRecords`, `StrengthHistoricalPbs`). `docs/PLATFORM_PARITY.md` still lists them as Android-only: a **documentation** finding | `IosScreens.kt` lines 474–487 |
| F24-35 | iOS past-workout form kept its draft in memory only | **Resolved** | `IosScreens.kt`: `session.gym.historicalLogDraft(...)` persisted and cleared on save |
| E-1 | Hold timer inside a timed set | **Deferred (optional)** | — |
| E-3 | Set-level left/right tag | **Deferred** | — |
| A24-R1 / A24-R2 | iOS Dynamic Type at accessibility sizes; end-to-end screen-reader workflow | **Awaiting physical-device acceptance** | — |
| F25-19 | Gym Now visibility assertion | **Resolved** (20/20) | PART_9G_VALIDATION §4 |
| F25-22 | Physical TalkBack, VoiceOver, Dynamic Type, iPhone acceptance never done | **Awaiting physical-device acceptance** | — |
| F25-26 | Six-week blocks repeat identical sessions | **Intentionally unchanged** (adaptive lighter weeks) | — |
| F25-27 | Bodyweight-only programmes have no pull or loaded hinge and run short | **Intentionally unchanged (accepted limitation)**; re-measured in A2 | — |
| F25-29 / F25-30 / F25-33 / F25-21 / F25-24 | Configuration picker, artwork review, analytics timing, owner checks | **Awaiting owner acceptance** (implemented and CI-verified) | RELEASE_ACCEPTANCE_0.25/0.26 |
| F25-34 | Progress exercise tab row scrolls at 412 dp | **Intentionally unchanged** | — |

## Workout preparation (0.26)

| ID | Status now |
|---|---|
| F26-07 (no hill category) | Deferred (unchanged) |
| F26-12 | Closed as intentional limitation (10 of 14 linked; jog, walk, stride, calf generic). Not reopened |
| F26-16 | Resolved by the seven 9G additions |
| F26-21 (warm-ups add no recovery demand) | Intentionally unchanged (analytical convention) |
| F26-23 (no Today preparation line) | Intentionally unchanged |
| F26-25 (Quick = Standard for beginners) | Intentionally unchanged (confirmed) |
| All others | Resolved with 9E–9G evidence; not reopened |

## Owner acceptance carried forward

The physical-device and owner-visual items are collected in OUTSTANDING_OWNER_ACCEPTANCE.md (A6):
- 0.25: S24 upgrade, 68 8E illustrations, 37 analytics screenshots, TalkBack, VoiceOver, Dynamic Type;
- 0.26: seven illustrations, 9E screens, authentic restore of a backup actually produced by 0.25, phone timing.

No previously resolved finding was found **regressed** at A1.
