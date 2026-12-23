# 0.26 findings register (workout preparation)

Scope: workout preparation only. This is not an application-wide audit.

**Classifications:**
- Confirmed defect
- Existing limitation
- Missing feature
- Architectural decision
- Validation dependency
- Deferred enhancement

**Severity:**
- High: wrong data, or preparation would corrupt analytics or mileage.
- Medium: users get poor or missing guidance.
- Low: polish.

| ID | Class | Sev | Evidence | Affected | Proposed resolution | Part | Regression requirement |
|---|---|---|---|---|---|---|---|
| F26-01 | Missing feature | Medium | `ProgrammeTime` reserves 180/300 s for a general warm-up, but no screen offers general warm-up content | Strength (planned, Gym Now) | Shared engine RAISE/MOBILISE/ACTIVATE blocks that fit within the reservation | 9B/9D | Simulation U2, S7–S9 |
| F26-02 | Existing limitation | Medium | `GymWarmup.suggest` requires ≥ 2 recent sets **with RPE 4–8**, so users who don't record effort never get numeric ramps | Strength | Accept same-configuration working-load evidence without RPE; use RPE only to reduce confidence; keep the qualitative fallback | 9D | S2, S13; existing `GymWarmupContractTest` kept or extended |
| F26-03 | Existing limitation | Medium | `MassText.warmup` floors to a single plate step (2.5 kg / 5 lb); the card shows no per-implement/total label; there is no dumbbell, kettlebell or stack step | Strength | Equipment-aware rounding plus a load-basis label from the existing `loadBasis` | 9D | S10, U5 |
| F26-04 | Existing limitation | Low | Ramps only for `PRIMARY_STRENGTH` | Strength | First loaded compound of each pattern; accessories excluded | 9D | S3, S14 |
| F26-05 | Existing limitation | Medium | The `warm-quality`/`warm-race-*` routines start with "jog" while quality workouts already begin with a WARM_UP jog segment. This invites a duplicated jog. Mileage is not affected, because routines are never recorded | Running | Engine drops jog when the workout has a WARM_UP segment and says so | 9C | U9, R5, R12 |
| F26-06 | Existing limitation | Medium | `RunningRoutines.warmup()` chooses by category and race distance only | Running | Context-aware engine (experience, time, treadmill, recent strength) | 9C | R1–R12 |
| F26-07 | Existing limitation | Low | No hill category or template exists | Running | Map hills to quality preparation if a category is ever added; no category added in 0.26 | Deferred | — |
| F26-08 | Existing limitation | Low | Treadmill/indoor is only known after recording (activity source) | Running | Optional "Indoor / treadmill" choice in the preparation sheet (not persisted to the plan) | 9C/9E | R7 |
| F26-09 | Architectural decision | Medium | A race warm-up jog recorded as its own activity is a real, unlinked run counted in weekly distance (`plannedWorkoutId` links are explicit only) | Running analytics | Keep counting it: it is real running. Do not link it to the race. Explain this in race preparation text. **Owner decision D-3** | 9C | R8; dedupe tests unchanged |
| F26-10 | Existing limitation | Low | The rest timer suggests the slot's working rest after a warm-up set | Strength | Short transition suggestion after warm-up sets | 9E | A12 |
| F26-11 | Architectural decision | High (compatibility) | Backup restore rejects unknown routine IDs (`RunningRoutines.get`). New IDs would make 0.26 backups fail on 0.25 | Backup | No new routine IDs; plans not persisted; any new stored field optional and ignorable | 9B/9F | A10, A11 |
| F26-12 | Existing limitation | Low | Routine movements are a separate hard-coded list without the catalogue's guides or artwork | Running | Optional `catalogueId` link per movement; IDs unchanged | 9C | Catalogue link test (U7) |
| F26-13 | Missing feature | Medium | No preparation level (Quick/Standard/Extended/Skip) and no "hide preparation" preference | Both | One preference plus level chips | 9E | UI tests |
| F26-14 | Architectural decision | Medium | Preparation items other than ramps must not become logged sets | Analytics | Checklist plus optional "preparation done" marker; ramps keep the `warmUp` flag | 9B/9F | U8, A3, A7, A8 |
| F26-15 | Validation dependency | Medium | Run Now's custom segment editor is Android (`RunNowScreen`); iOS behaviour of Run Now preparation was not verified in 9A | iOS parity | Shared preparation sheet; verify the iOS host in 9F/9G CI | 9E/9F | Apple CI + checklist |
| F26-16 | Missing feature (catalogue gap) | Low | No running drills (A/B-skips, butt kicks, carioca); only 1 `ACTIVATION`-role exercise | Catalogue | Derived suitability table; optional Codex drill task only on owner approval (**D-5**) | Deferred / optional | — |
| F26-17 | Deferred enhancement | Low | No strength cool-down | Strength | Defer — weak evidence (Van Hooren & Peake 2018) | Deferred | — |
| F26-18 | Validation dependency | — | Apple compile/tests for new shared UI | iOS | Linux `compileIosMainKotlinMetadata` per checkpoint; full Apple CI in 9G | 9G | Apple CI green |

No confirmed **defects** (wrong results) were found in existing preparation code. The warm-up
exclusion from analytics was verified on every consumer listed in
`PART_9A_INVESTIGATION.md §2.1`.

## Status after Parts 9B–9D

| ID | Status | Evidence / remaining |
|---|---|---|
| F26-01 | **Resolved in domain**; UI in 9E | `StrengthPreparation` general block within the `ProgrammeTime` reservation (U2 test) |
| F26-02 | **Resolved** (D-7) | `GymWarmup` no longer needs an effort rating; `WarmUpSetPlanner` uses planned, then comparable, load without one |
| F26-03 | **Resolved in domain**; display in 9E | Labels, equipment steps and assumed increments in `WarmUpSets`. `MassText.warmup` is still used by the 0.25 card until 9E switches it |
| F26-04 | **Resolved** | First demanding exercise of each pattern; brief rehearsal for related patterns; accessories excluded |
| F26-05 | **Resolved in domain** | No jog when a WARM_UP segment exists (U9) |
| F26-06 | **Resolved in domain**; context wiring in 9E | `RunningPreparationContext` |
| F26-07 | Unchanged (deferred) | `hills = true` input only |
| F26-08 | Domain ready; choice UI in 9E | `indoor` input |
| F26-09 | **Implemented** (D-3) | `BEFORE_RACE_SEPARATE`; mileage test |
| F26-10 | Domain ready; timer in 9E | `RestGuidance` per step |
| F26-11 | **Holds** | No new routine IDs (asserted); settings keys only |
| F26-12 | **Partially resolved** | Movement → `catalogueId` links (9 of 14 movements) |
| F26-13 | Domain ready; settings and chips in 9E | `PreparationPreference`, `resolve` |
| F26-14 | **Implemented** | Checklist progress (D-4) never creates sets; warm-up flag reused |
| F26-15–18 | Unchanged | 9E–9G |
| F26-16 | Assessed | `CATALOGUE_INTEGRATION_CONTRACT.md` — awaiting owner decision |
| F26-19 (new) | Architectural decision, Low | Two numeric warm-up policies exist until 9E: the legacy `GymWarmup.suggest` (0.25 card, now RPE-free) and `WarmUpSetPlanner`. 9E should switch the card to the planner and retire `GymWarmup`'s numeric path; its contract tests move with it |
| F26-20 (new) | Validation dependency | Preparation generation must run off the UI thread in 9E (desktop: ~2 ms repeated, up to 25 ms on first use); mobile timing in 9F/9G |
| F26-21 (new) | Existing limitation, Low | Warm-up sets add no recovery demand. Kept intentionally (no evidence-based coefficient); see PART_9D §Recovery |

## Preserved 0.25 acceptance items (from `docs/strength-coaching-0.25/RELEASE_ACCEPTANCE_0.25.md`)

| Item | Status | Dependency on 0.26 preparation |
|---|---|---|
| F25-19 Gym Now visibility assertion: 20 consecutive passes | 11/11 so far | Yes — 9E changes the Gym Now screen, so its instrumentation runs count towards the 20 |
| F25-20/21 iOS historical PB entry and draft — physical iPhone check | Outstanding | None |
| F25-22 Physical TalkBack / VoiceOver / large text | Outstanding (owner) | The new preparation sheet must be added to the same checklist |
| F25-24 Owner review of analytics screens | Outstanding (owner) | None |
| F25-29/30 Overhead March configurations, Q-Rope on S24 | Outstanding (owner) | Q-Rope preparation must stay qualitative (U3) |
| F25-33 Responsiveness with large history on S24 | Outstanding (owner) | Preparation engine must run off the UI thread |
| 68 new 8E illustrations | Awaiting owner | None |
| S24 on-device 0.24 → 0.25 upgrade | Owner check | 9G repeats the CI signed-upgrade gate 38 → 39 |

> **Numbering (0.31, PA26-014).** F26-17 is only "no strength cool-down". The device screenshots,
> TalkBack and VoiceOver check first recorded below under the same number is now F26-30.

## Status after Parts 9E–9F

| ID | Status | Evidence / remaining |
|---|---|---|
| F26-01 | **Resolved** | Strength section on Gym Now and live workouts, Android and iOS (PART_9E §3) |
| F26-03 | **Resolved** | Warm-up card shows the planner's total, per-dumbbell, per-side or setting labels (screenshots 09, 10) |
| F26-06 | **Resolved** | `RunningPreparationSignals` gives runner status, recent leg training and indoor default from recorded data |
| F26-08 | **Resolved** | "Indoor or treadmill run" switch (screenshot 16) |
| F26-10 | **Resolved** | Rest after a saved warm-up set follows the planner (`WarmUpRest.afterLastSet`) |
| F26-12 | Partially resolved (unchanged) | 9 of 14 movements are linked; the rest need PR #70 entries |
| F26-13 | **Resolved** | Settings preference (both platforms) and per-workout level chips |
| F26-15 | **Resolved** | Progress cleanup is bounded: one record per discipline, live keys only |
| F26-30 | Outstanding (9G and owner) | Emulator and device screenshots, TalkBack and VoiceOver |
| F26-18 | Outstanding (9G) | Full CI, signed upgrade 38 → 39 |
| F26-19 | **Resolved** | `GymWarmup` deleted; one engine (`WarmUpSetPlanner`) |
| F26-20 | **Resolved in code**; phone timing is an owner check | Generation on `Dispatchers.Default`; desktop about 2 ms repeated |
| F26-21 | Kept (by design) | Warm-ups add no recovery demand |
| F26-22 (new) | **Resolved** | Optional 5-minute mobility shortcut after a finished workout (D-6) |
| F26-23 (new) | Design decision, Low | No separate Today line; preparation lives on the planned-run page one tap away. Historical logging shows none |
| F26-24 (new) | **Resolved**, Medium (9F visual review) | Quick could equal Standard on 45-minute barbell sessions and showed a wrong "Short session" note. Quick is now capped at 60% of the reservation; tested Quick < Standard for every focus and length |
| F26-25 (new) | Accepted behaviour, Low | Beginner and returning runners are one level lighter, so Quick and Standard can be identical for them (screenshot 13) |
| F26-26 (new) | Integration requirement | PR #70: B-skip must stay out of automatic preparation (no positive experience source); `Equipment.ROWER` is missing; Carioca needs a distance "per direction" label (PART_9F §9) |

## Status after targeted catalogue integration

| Finding | Status | Evidence |
| --- | --- | --- |
| F26-12 | Resolved where an exact new routine equivalent exists | Controlled `march` now links to A-march. Ten of fourteen are linked. The [four remaining intentional omissions](CATALOGUE_INTEGRATION_IMPLEMENTATION.md#f26-12-movement-links) have no equivalent in the approved additions. |
| Catalogue owner review | Pending | Review the seven integrated exercise guides and Part 9E preparation states. Author review and source verification are recorded in the [integration notes](CATALOGUE_INTEGRATION_IMPLEMENTATION.md). |

## Status at Part 9G (final validation; see [PART_9G_VALIDATION.md](PART_9G_VALIDATION.md))

| Finding | Status | Evidence |
| --- | --- | --- |
| F26-12 | **Closed — intentional limitation** | 10 of 14 routine movements are linked to a catalogue exercise. `jog`, `walk`, `stride` and `calf` stay generic routine guidance: there is no exact catalogue equivalent, and forcing an inexact link would mislead. All 14 keep their routine guide and artwork |
| F26-30 | **Partly complete** | Automated Android instrumentation (API 28/35/36, light/dark/200 % text gym flows) and iOS simulator UI tests passed. Canonical emulator screenshots were regenerated. **Outstanding (owner):** physical TalkBack and VoiceOver, and owner visual approval of the 9E screens and the seven illustrations |
| F26-18 | **Closed** | Full Android and Apple CI passed on `16c4ed25` (cycle 3) and again on main `3ac6a252` (run 49448212942). The authentic signed upgrade 38 → 39 passed before publication, and the downloaded artifacts were verified independently (PART_9G §6) |
| F26-20 | Resolved in code; **physical timing outstanding (owner)** | Generation is off the UI thread. Desktop and emulator only; no Galaxy S24 or iPhone measurement is claimed |
| F26-25 | **Confirmed intentional** | Beginner and returning runners are one level lighter, so their Quick and Standard plans may be identical. No artificial distinction added |
| F26-26 | **Resolved** | ROWER equipment, Carioca metres per direction, B-skip manual-only and 382 catalogue entries are verified (PART_9G §2) |
| F26-27 (new) | Accepted, Low (cosmetic) | Arms-only Quick is empty ("Quick · 0 min"); Standard is a 1-minute raise |
| F26-28 (new) | Pre-existing 0.25 limitation, Low | Long sessions with very limited equipment are shorter than requested (e.g. 75-minute Q-Rope ≈ 15 min). Not caused by preparation |
| F26-29 (new) | **Resolved (test-only)** | Three instrumentation flows still targeted retired 9E UI, and one assumed the first planned run is always upcoming. Fixed in `4a2b016b` and `16c4ed25` without weakening assertions |
| F25-19 (0.25) | **Closed** | 20/20 passes since the 8G fix (PART_9G §4) |
| Authentic 0.25-generated backup restore | **Outstanding (owner)** | Fixture-based 0.25-shaped restores pass. A backup actually produced by the published 0.25 app needs a device with KVM and the SAF picker; it is on the Galaxy S24 checklist |
