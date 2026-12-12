# 0.24 Part 7C — Mobility, flexibility and activation

Authorised 10 December as part of the continuous 7C–7E workstream. Local tests only
(AGENTS.md CI batching policy); full CI is consolidated in 7F.

## 1. What shipped

| Area | Change |
|---|---|
| Purpose roles | `ExerciseMetadata.Role` gained `DYNAMIC_MOBILITY`, `STATIC_STRETCH`, `ACTIVATION`, `BALANCE`. Roles describe purpose only; they never decide analytics eligibility. |
| Neck | `BodyArea.NECK` and `MuscleRegion.NECK` (the neck region already existed in the drawing; it now maps to a broad area). Dashboard display group: Shoulders. No neck exercise ships yet (all need artwork, §3). |
| Mobility entries | 9 entries in `MobilityCatalogue024.kt`, guides in `GuidesMobility024.kt` (table below). Catalogue 302 → **311**. |
| Stretch highlighting | Stretch targets use the existing `stretched` layer of the shared muscle map (no new renderer). Legend label "Stretch / mobility"; the names text and screen-reader description say "Stretched or mobilised, not strength work". |
| Library | New "Mobility" quick category. Mobility-only entries are not listed under muscle categories (they are still under All and in search). |
| Analytics policy | Approved per-ID policy (PART_7B_1 §11): `ExerciseCatalog.countsTowardsStrengthAnalytics(id)` is false only for IDs in `MobilityCatalogue024.analyticsExcluded()` (8 IDs). Guarded in `StrengthRecords.progression` (PBs, e1RM), `StrengthVolume`, `DashboardAnalytics` (volume and secondary exposure), `TrainingRecovery` and `StrengthTargetProgression`. Sets are still saved, shown in history and count as completed work. No pre-0.24 ID is in the set and eligibility is never stored on snapshots. |
| Generation | All 9 IDs excluded from Gym Now and the programme generator (`excludedFromAutomaticGeneration`), consistent with the #65 gate. |
| Regression fix | The running-routine "lunge" illustration pointed at `walking-lunge`, which since I-3 shows the barbell guide. It now points at `bodyweight-walking-lunge` (the original unloaded image). |

| ID | Measurement | Counting | Role | Analytics | Image |
|---|---|---|---|---|---|
| half-kneeling-hip-flexor-stretch | duration | each side | static stretch | excluded | routine `guide_hip_flexor` |
| seated-figure-four-stretch | duration | each side | static stretch | excluded | routine `guide_seated_glute` |
| standing-quad-stretch | duration | each side | static stretch | excluded | routine `guide_quad_stretch` |
| straight-knee-calf-stretch | duration | each side | static stretch | excluded | routine `guide_calf_stretch` |
| ankle-circles | reps | each side | dynamic mobility | excluded | routine `guide_ankle_circles` |
| half-kneeling-ankle-rock (aliases Ankle Rocks, Knee-to-Wall Ankle Mobility) | reps | each side | dynamic mobility | excluded | routine `guide_ankle_rocks` |
| forward-leg-swing | reps | each side | dynamic mobility | excluded | routine `guide_leg_swings` |
| bodyweight-cossack-squat | reps | each side | dynamic mobility + squat | excluded | restored pre-0.24 bodyweight image |
| bodyweight-tibialis-raise (aliases Toe Raises, Wall Tibialis Raise, Standing Toe Raise) | reps | standard | calf/lower leg strength | **counts** (D-13/C-6: genuine strength work) | restored pre-0.24 wall tibialis image |

The two restored images are byte-identical to `524a3357` (the earlier bodyweight Cossack and wall
tibialis guides replaced by corrected loaded images in I-3); provenance records them. Routine
images were checked against each guide; the guides describe the pictured positions.

The existing activation entries (band pull-apart, scapular push-up and pull-up, static squat hold,
loaded tibialis raise) keep their roles and full analytics behaviour: adding a role would change
substitution scoring (role overlap).

## 2. Owner clarifications applied

- **C-5:** hip circles mean standing pelvic circles; staged as `standing-pelvic-circle`, separate
  from `standing-hip-cars`.
- **C-6:** toe raises are the bodyweight tibialis raise (alias).
- **C-7:** kneeling thoracic extension staged as one held entry.
- **C-8:** wall slides and wall angels differ in contact point; only wall slides are staged.
- **D-8:** Deep Squat Hold is staged as a distinct entry (`deep-squat-hold`).

## 3. Artwork dependency (not complete)

49 approved mobility candidates need new artwork, which this environment cannot produce at the
benchmark standard. They are staged in
[7c-staged-mobility.json](7c-staged-mobility.json) with ID, name, aliases, equipment,
measurement, counting, role, analytics and generation status, and a full artwork specification
(start, finish, viewing angle, accuracy checks, format). Guides and muscle targets are written at
integration, against the accepted image, as the permanent standard requires. Nothing ships without
an accepted image; no placeholder art.

## 4. Tests

- New `MobilityCatalogue024ContractTest`: entries, guides, maps and art; per-ID exclusion that
  never touches earlier IDs or custom IDs; stretched-not-trained maps and wording; counting
  conventions; a back-squat session with and without mobility blocks gives identical volume and
  progression; generators exclude mobility; routine links resolve; routine lunge is bodyweight.
- Pinned catalogue counts 302 → 311; `StrengthVolumeTestSuite` (Java) expects 0 working sets for
  excluded IDs; NECK broad-area tests updated; legacy CSV regenerated (210 rows).
- Results: sharedDomain jvmTest 753/0; `test-domain.sh` pass; `ExerciseGuidanceAudit` 311/311 and
  14/14; `verify-guidance-assets.py` 302 packaged assets; formatting; `:sharedUi:testDebugUnitTest`
  and `:app:compileDebugKotlin` pass. iOS not compiled here (7F).
