# Final targeted catalogue integration (0.26)

Staged on [draft PR #69](https://github.com/mmwiza1/Race-day-dreams/pull/69), starting at `dc28f4323c64ed2b2415b5efbc513ee13566ff09`. The inputs are from [draft PR #70](https://github.com/mmwiza1/Race-day-dreams/pull/70) at `cdbffaeb80e4ef987155e1ee3554735f3d35c500`. The primary branch holds production integration. The preparations branch retains its original source, research, manifests and review evidence. [Source integration manifest](https://github.com/mmwiza1/Race-day-dreams/blob/cdbffaeb80e4ef987155e1ee3554735f3d35c500/docs/workout-preparation-0.26/exercise-candidates/catalogue-integration-manifest.json)

## Scope and recording rules

The catalogue has **382 built-ins**, including all 375 previous entries at their existing positions. The seven additions have structured guides, reviewed artwork, searchable aliases, and muscle targets on the shared 23-region map. No map geometry, routine names, High Knees, treadmill guidance, straight-leg bounds decision or database schema changed.

| New stable ID | Preparation suitability | Manual measurement |
| --- | --- | --- |
| `a-march` | Beginner-friendly stationary activation. Existing controlled march and strength fallback link to its guide. | Seconds |
| `a-skip` | Intermediate travelling activation, an optional Extended quality-session drill when familiar and space permits. | Metres per bout |
| `b-skip` | Technical travelling activation, available in the library and manual logging. Automatic selection is disabled. | Metres per bout |
| `butt-kicks` | Beginner-friendly stationary dynamic mobility. Use easy effort and a comfortable heel lift. The guide is available without adding a default preparation slot. | Seconds |
| `carioca` | Intermediate travelling activation. Remains a deliberate choice on a clear lateral lane. | Metres **per direction** |
| `ankling` | Beginner-friendly travelling activation, an optional Extended easy-run drill when familiar and space permits. | Metres per bout |
| `rowing-machine` | Beginner-friendly general aerobic raise, requiring explicit rower availability. | Seconds |

Default running suggestions preserve beginner and returning-runner reductions, indoors/treadmill restrictions, taper limits, race plans and recent demanding leg-work guidance. A-skip or Ankling replaces an existing 45-second Extended walking-lunge slot in its eligible context. The prompt to march in place if space is limited uses the same slot. B-skip appears as technical activation in the suitability inventory for review but is filtered out of automatic preparation candidates. An established runner classification does not establish familiarity with that drill.

Carioca stores the entered distance for one direction. For example, 8 m out and 8 m back is recorded as **8 m per direction**. Workout builders, live set entry, historical edit and recorded-set displays use the direction qualifier. Carioca keeps metres in Android historical logging even with imperial distance preferences so the entry, saved value and displayed unit stay aligned. No displayed value infers a total.

All seven are excluded from automatic resistance-strength selection and substitutions, strength working-set counts, strength PBs, comparable weighted volume, direct/indirect strength exposure and strength progression. The displayed muscle maps still show movement involvement. Existing manual historical PB entry cannot create a record for these exercises. Actual recorded workouts retain their time/distance and are shown in history. Interacting with the preparation checklist writes progress only. It creates no actual sets, running activity or mileage.

## F26-12 movement links

Before integration, the nine linked routine movement IDs were `ankle`, `circles`, `swing`, `lunge`, `bridge`, `hip`, `glute`, `calf-stretch` and `quad`. Controlled `march` matches the A-march guide's grounded, alternating knee lifts and natural reciprocal arm action, so the existing routine ID now links to `a-march`. This brings the total to **10 of 14**. The four remaining omissions are intentional.

- `jog` and `walk` remain generic aerobic instructions. Neither has a genuinely equivalent new entry. Retaining them protects existing treadmill guidance and recording semantics.
- `stride` is a short acceleration. A-skip, B-skip and Ankling are different movements.
- `calf` is a supported bilateral bodyweight calf raise. The weighted and single-leg catalogue exercises represent different setups.

A-skip and Ankling use their own catalogue links on the preparation items. They do not change the fixed 14-movement routine library. Structured warm-up segments retain ownership of their running time and distance. No extra jog is prescribed when the segment exists.

## Equipment and persistence

`Equipment.ROWER` is appended to the enum. It is offered as “Rowing machine” in the shared equipment list and remains distinct from `ROW_MACHINE` and horizontal-pull equipment. “Machines” or “Full gym” alone provides no explicit evidence of access. Gym Now carries explicit selection from the preview into the active generated session using the optional `rower` field in the existing preparation-progress settings record. Existing keys default to false. A manually selected rower slot or the matching programme's saved selection also establishes availability. The existing Air Bike and stationary fallback remain available without a confirmed rower. The choice changes the aerobic raise, preserving its allocated seconds.

The existing Gym Now open workout, builder, and historical logging can select and record indoor rowing as timed conditioning. No rowing metrics beyond actual duration were added. It never occupies an automatically generated resistance-training slot. Both platforms read the shared catalogue, guide registry and resource names.

Schema remains **20**. Older preparation settings and progress decode using their existing defaults. The old 0.25 authored programme decoder reads equipment using strict `enumValueOf` and the old Gym Programme validates its supported string labels. A full backup containing `ROWER` or the new equipment label in these programme structures is therefore **not supported for restore into 0.25**. The older parser's behaviour follows from inspecting published main at `76c8db99`. The 0.25 strength-evidence decoder reads IDs from frozen exercise definitions, so a new ID alone does not force that particular decoder to reject a workout. Its analytics exclusion list lacks these seven IDs, so safe downgrade of the records' PB and working-set semantics cannot be assumed. The actual older application was not run against a new backup. Unknown equipment in the current strict structured decoder is an explicit validation failure. No records are silently discarded to allow a downgrade.

## Visual review

The seven WebPs were copied byte-for-byte, all **1200 × 800** and totalling **355,668 bytes**. The native masters and contact sheets remain on PR #70 and outside packaged resources. Only the seven optimised assets were transferred. All seven passed author review in PR #70. Owner visual decisions for both the artwork and preparation screens remain outstanding.

- [Unscaled artwork comparison](https://github.com/mmwiza1/Race-day-dreams/blob/cdbffaeb80e4ef987155e1ee3554735f3d35c500/docs/workout-preparation-0.26/exercise-candidates/review/full-size.webp)
- [Exercise-card-size artwork comparison](https://github.com/mmwiza1/Race-day-dreams/blob/cdbffaeb80e4ef987155e1ee3554735f3d35c500/docs/workout-preparation-0.26/exercise-candidates/review/card-size.webp)
- [Integrated Android exercise cards, guides, maps, logging and preparation states](catalogue-android-review/README.md)
- [All 18 existing preparation desktop captures and their provenance](PART_9F_IMPLEMENTATION.md#7-screenshots-desktop-jvm-renders-not-emulator-captures)

### Targeted Android review harness

The existing instrumentation classes now contain the three targeted behaviours below. The normal tests assert production controls and the exercised data boundaries. Set instrumentation argument `part2Evidence=light` to save the focused Compose-root PNGs, including the explicitly toggled dark/200% guide state. Collect the files from the debug app's `files` directory. These component captures should be labelled with the emulator API and viewport.

- `SharedExerciseBrowseScreenTest#preparationCatalogueCardsOpenTheirOwnGuideAndAnatomicalMap` captures the seven library cards and guides, representative Carioca and rowing maps, and the large-text dark rowing guide.
- `SharedExerciseBrowseScreenTest#preparationShowsTheRunningDrillAndExplicitRowerOption` captures Extended running preparation and the rower raise.
- `GymNowScreenTest#manualRowingAndCariocaSaveOnlyTheEnteredMeasurements` covers explicit rowing selection, manual saving, and the Carioca per-direction field.

## Validation and resume

- Shared domain JVM passed **892 tests**, up from 888. Four new tests cover catalogue and guide identity, explicit rower availability, timed manual evidence and analytics exclusion, Carioca units, and safe running preparation.
- Shared storage JVM passed **712 tests**, up from 710. Fixtures cover 0.25-shaped restoration without preparation keys, 0.26 preference/progress round-trip with explicit rowing, rowing and Carioca workout evidence round-trip, and safe rejection of unknown structured equipment.
- Shared UI passed **64 debug and 64 release unit-test executions**, counted from the final XML. No existing shared UI unit tests were removed. The three new Android scenarios are instrumented tests.
- The retained Java suites passed, including **29,763 coaching checks**. The domain run includes the preparation scenarios and coaching reference comparison.
- Shared Kotlin metadata compiled on Linux. Gradle skipped the iOS-specific tasks because the Apple targets were disabled on this host. An Apple build and simulator validation remain open.
- Android `:app:assembleDebug` and `:app:assembleDebugAndroidTest` succeeded. The 70,348,290-byte local debug APK contains all seven exact WebPs, with no development reference library or review assets. This is a debug packaging observation. The signed release APK size remains a 9G check.
- The repository catalogue audit found 382/382 exercise illustrations and 14/14 routine illustrations. The pinned Kotlin formatter check passed for the 47 changed files within its scope.
- SQLite schema parity passed at all 20 migration boundaries. All 78 schema checks passed.
- The checkout was reused on `/tmp` because the workspace overlay has no available blocks. The separate 23 MB of previously preserved, regenerable build caches is still intact at `/tmp/rdd-026-preserved-build-cache`. No source files or original artwork were removed. The existing pinned Guava dependency was populated in the temporary Gradle cache from Maven Central, without repository dependency changes.
- All three focused API 28 instrumentation tests passed (221 seconds). The software emulator booted with Gradle stopped, and a non-streaming install avoided the initial ADB stall. The first test run identified two fixture problems. The catalogue test now enters Explore all exercises and the logging test uses model-backed input values to avoid an emulator keyboard focus stall. The logging test still asserts visible labels, uses the actual save actions and verifies persisted evidence. The rowing and Carioca fixture stored 120 seconds without distance and 8 metres per direction, respectively. [Android captures](catalogue-android-review/README.md)

Implementation checkpoint `ad6e0c60d97c1e9c5f72c1112f378b92dfdf1917`. Take the final draft head into Part 9G once authorised. Verify complete estimated workout durations against the workout including preparation, working sets or running segments, rest and transitions. Keep the final CI matrix, physical-device acceptance, signed upgrade from published 0.25.0-test1 / 38 and publication for Part 9G. [Release acceptance](RELEASE_ACCEPTANCE_0.26.md)
