# Catalogue instruction, anatomy and artwork progress (Stages I-2 to I-4)

Live tracker for the 0.24 instruction and muscle-map workstream. Resume from the first row that is
not complete. Source of truth for guides: `sharedDomain/.../strength/Guides*.kt`, registered in
`ExerciseGuideLibrary.kt`.

## Stage I-2: existing catalogue (248 exercises)

| # | Family | File | Exercises | Guides + targets | Status |
|---|---|---|---|---|---|
| 1 | Squats | `GuidesSquat.kt` | 24 | 24 | Complete |
| 2 | Lunges and split squats | `GuidesLunge.kt` | 22 | 22 | Complete |
| 3 | Hinges, bridges, hamstring and hip work | `GuidesHinge.kt` | 41 | 41 | Complete |
| 4 | Pushes and shoulder work | `GuidesPush.kt` | 45 | 45 | Complete |
| 5 | Pulls | `GuidesPull.kt` | 22 | 22 | Complete |
| 6 | Arms | `GuidesArm.kt` | 17 | 17 | Complete |
| 7 | Core and isometric holds | `GuidesCore.kt` | 32 | 32 | Complete |
| 8 | Carries, kettlebell and conditioning | `GuidesCarryConditioning.kt` | 23 | 23 | Complete |
| 9 | Power | `GuidesPower.kt` | 12 | 12 | Complete |
| 10 | Calves and lower leg | `GuidesLowerLeg.kt` | 10 | 10 | Complete |
| | **Total** | | **248** | **248** | **Complete** |

Mobility and stretching: the existing catalogue has no stretch-only entries (they arrive in 7C), so
no I-2 guide uses the `stretched` layer yet.

## Stage I-3: new exercises and approved artwork (complete)

| Item | Count | Where |
|---|---|---|
| New catalogue identities | 54 | `CatalogueAdditions024.kt` (appended after the 248 earlier IDs) |
| New structured guides + anatomical targets | 54 | `GuidesNew024A.kt` (27), `GuidesNew024B.kt` (27) |
| Approved illustrations integrated | 56 files | `app/src/main/res/drawable-nodpi/` |
| ... new exercises with their own image | 52 | timed seated/standing rope pulls reuse the counted pull images |
| ... corrected existing images | 4 | walking lunge (barbell), pistol squat (unsupported), Cossack squat (barbell), tibialis raise (loaded, seated) |
| Earlier bodyweight walking-lunge art | kept | renamed `guide_bodyweight_walking_lunge.webp`, byte-identical |

Relationship 54 to 56: 54 new entries use 52 new images (two timed rope pulls share), plus 4
corrected images for existing entries = 56 unique files. No exercise was created to match a count.

Decisions applied in I-3:

- The 54 new IDs are selectable, searchable, loggable and offered as substitutions, but are
  excluded from Gym Now generation and the strength programme generator
  (`CatalogueAdditions024.excludedFromAutomaticGeneration`) until issue #65 establishes
  suitability. Existing generator output is therefore unchanged.
- Rope pulls require the specialist endless rope machine; "full gym" never implies it.
- Counterbalance pistol is reps-only; its counterweight is never load (7D setting field).
- "Thruster" search now lists Barbell, Dumbbell and Kettlebell thrusters together (equal rank,
  alphabetical); the earlier `thruster` identity remains among them.
- The production bird dog image is byte-identical to main (asserted by a jvmTest). The
  supplementary bird dog stays reference-only under `docs/`.

## Legacy classification differences

`legacy-classification-differences.csv` lists every exercise whose anatomical map differs from the
coaching muscle groups (202 of 302 after I-3). A jvmTest keeps it in sync. Coaching groups were
not changed. Counts by difference type (an exercise can have several): drawn without a coaching
group 173; coaching secondary not drawn 62; anatomical primary not coaching primary 38; coaching
primary not anatomical primary 19.

## Part 7C: mobility (9 shipped, 49 staged)

| Family | Shipped | Guides + maps | Art | Staged awaiting art |
|---|---|---|---|---|
| Mobility, stretching, activation | 9 (`MobilityCatalogue024.kt`) | 9 | 9 (7 routine images, 2 restored pre-0.24) | 49 (`7c-staged-mobility.json`) |

Catalogue total: **311**. `ExerciseGuidanceAudit` 311/311; jvmTest 753/0; legacy CSV 210 rows.

## Validation

- `:sharedDomain:jvmTest`: 742 tests, 0 failures (after I-3).
- Hard contradictions across all 302 built-in targets: none.
- `ExerciseGuidanceAudit`: 302/302 canonical visual guides, 14/14 routines.
- `verify-guidance-assets.py`: 300 packaged assets with provenance, 14,375,172 bytes.
- `:sharedUi:testDebugUnitTest` and `:app:compileDebugKotlin`: pass.
- iOS: not compiled here (no Xcode); scheduled for 7F.
