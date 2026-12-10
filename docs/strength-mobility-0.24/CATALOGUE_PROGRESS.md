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

## Legacy classification differences

`legacy-classification-differences.csv` lists every exercise whose anatomical map differs from the
coaching muscle groups (160 of 248). A jvmTest keeps it in sync. Coaching groups were not changed.

## Validation

- `:sharedDomain:jvmTest`: 733 tests, 0 failures (after I-2).
- Hard contradictions across all 248 built-in targets: none.
