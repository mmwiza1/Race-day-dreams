# 0.24 Part 7B.1 — Catalogue corrections, aliases and logging conventions

Checkpoint: **7B.1 (MEDIUM)**. Branch `feature/0.24-strength-mobility`, draft PR #66.
Started from the accepted 7A head `e3da6735`. Production code head: **`43905a0f`**. Tested head:
**`5653c491`**, which changes only an Android test file (see §12).
CI results, screenshot references and the final handover head are recorded in
[§12](#12-verification-results) and in `CONTINUE_CODEX.md`. Full CI for 0.24 is consolidated into 7F
(owner-amended strategy).

No version change (still 0.23.0-test1 / 36). Nothing merged, nothing published.

## 1. What changed

| Area | Change |
|---|---|
| Aliases | 31 aliases added to 14 existing entries; one duplicate alias removed (§3). |
| Search ranking | An exact alias match now ranks between "name contains" and "alias contains". This fixes a real tie: before, "Reverse Fly" returned `band-pull-apart` first. |
| Thruster | Display name `Thruster` → `Dumbbell Thruster`; ID `thruster` unchanged; `Thruster` and `DB Thruster` kept as aliases (D-5). |
| Equipment | Appended `SUSPENSION_TRAINER`, `ENDLESS_ROPE_MACHINE` and `INCLINE_CHEST_PRESS_MACHINE`. They are appended, so existing ordinals and stored names never move. |
| Alternatives | Weighted vest for weighted plank and weighted wall sit. Kettlebells for split squat and reverse/lateral lunge. Suspension trainer for the supported single-leg squat (§4). |
| Conventions | New `ExerciseConventions` (`Count`, `Load`) metadata. No calculation reads it (§5). |
| Legacy duplicates | Five verified duplicates hidden from new selection, generators and substitutions. Nothing is deleted (§6). |
| Snapshot continuity | `ExerciseCatalog.recognises()` and `sameDefinition()` replace exact snapshot equality at 9 call sites (§7). |
| Guides | New cues only (vest, kettlebell, suspension, seated rear-delt fly). Setup and movement text is unchanged, so art descriptions stay accurate. One related-exercise label updated to "Dumbbell Thruster". |

No new exercise IDs were added. **The catalogue holds 246 IDs before and after.** New selection offers
**241**; a hidden ID reappears for a user who has it as a favourite, a recent or a programmed exercise.

## 2. Files

- `sharedDomain/.../strength/`: `ExerciseCatalog.kt`, `ExerciseMetadata.kt`, `ExerciseMetadataCatalog.kt`,
  `ExerciseSearch.kt`, `ExerciseConventions.kt` (new), `FocusedCatalogueAdditions.kt`, guide files
  (Additional, Catalogue, Expanded, Functional, LowerBody, UpperBody), generators
  (`GymProgrammeGenerator`, `GymNowWorkouts`, `StrengthProgrammeGenerator`,
  `ExerciseSubstitutionEngine`), and comparison sites (`StrengthVolume`, `StrengthProgrammeDraft`,
  `GymWarmup`, `presentation/DashboardAnalytics`, `recovery/TrainingRecovery`).
- `sharedStorage/.../SqliteStrengthProgramming.kt`; Android `SqliteStrengthProgrammingRepository.java`.
- `sharedUi/.../SharedExerciseBrowseScreen.kt`, `SharedGymWorkoutBuilderScreen.kt`,
  `SharedGymWorkoutScreen.kt`, `application/SharedGymProgrammeOperations.kt`.
- Android `DashboardScreens.kt`, `HistoricalStrengthWorkoutForm.kt`.
- Tests: `sharedDomain/src/commonTest/.../CatalogueCorrectionsContractTest.kt` (10 tests),
  `sharedStorage/src/commonTest/.../CatalogueContinuityRepositoryContract.kt` (3 tests, run by the JVM
  `JdbcCatalogueContinuityTest` and Apple `AppleCatalogueContinuityTest`),
  `CoachingScreenshotTest.capturesCatalogueCorrectionsInAllDisplayModes`, and
  `scripts/verify-dream-screenshots.py` / `test-dream-screenshots.py` (6 required captures).

## 3. Aliases

All 18 alias requirements from the 7A matrix are accounted for:

| 7A row | Requested | Outcome |
|---|---|---|
| 4 | Seated dumbbell rear delt fly | `rear-delt-fly`: Seated Rear Delt Fly, Seated Reverse Fly; seated cue added |
| 5 | Bent-over rear delt fly | `rear-delt-fly`: Bent-Over Rear Delt Fly, Reverse Fly, Rear Delt Raise |
| 7 | Band rear delt fly | `band-pull-apart`: Band Reverse Fly, Band Rear Delt Fly |
| 8 | Reverse pec deck | `reverse-pec-deck`: Rear Delt Machine Fly, Reverse Fly Machine |
| 46 | Banded upright lateral crab walk | `lateral-band-walk`: Banded Crab Walk, Banded Lateral Squat Walk. "Monster Side Step" not added: it is often used for the forward-diagonal monster walk, so it would mislead. |
| 80 | Goblet loading | Goblet Reverse Lunge, Goblet Lateral Lunge |
| 84 | Assisted pistol squat | `supported-single-leg-squat`: Assisted Pistol Squat |
| 2, 3, 44, 51, 59, 69, 74, 92 | Zottman (seated, alternating), single-leg rope pull, KB forward / walking / overhead lunge, sliding lateral lunge, KB pistol | Their target entries are new 7B.2 IDs; the aliases ship with those entries |
| 82 | Suitcase loading | Deferred to 7B.2. "Suitcase Lunge" is ambiguous (single dumbbell at one side vs a pair); it will be named only with the new single-weight entry and its guide. |
| 120 | Deep squat hold | Deferred to 7C. **D-8 is not met:** a deep squat hold is a relaxed end-range mobility position (heels down, deepest comfortable depth). `static-squat-hold` is a muscular isometric at a chosen depth, often thighs parallel. These are different techniques, so 7C adds a distinct mobility entry instead of an alias. |
| 126 | Ankle rocks | Deferred to 7C with the mobility catalogue |

Further aliases from the CORRECTION rows and the brief:
- Kettlebell Bulgarian Split Squat;
- Dumbbell, Kettlebell and Goblet Reverse Lunge;
- Dumbbell, Kettlebell and Goblet Lateral Lunge, plus Side Lunge;
- Dumbbell Curtsy Lunge;
- Barbell Forward Lunge;
- Incline DB Press;
- Weighted Vest Plank and Plate-Loaded Plank;
- Plate Wall Sit and Weighted Vest Wall Sit;
- Suspension-Assisted Pistol Squat and TRX Pistol Squat;
- Thruster and DB Thruster.

**Redundant alias removed:** `bodyweight-squat` listed "Air Squat" twice.

**Collision checks** (`CatalogueCorrectionsContractTest`):
- No alias equals another entry's name.
- No alias belongs to two entries.
- Every requested alias returns its intended entry first.

## 4. Equipment and measurement metadata

| ID | Before | After |
|---|---|---|
| `weighted-plank` | plate | plate **or** weighted vest (split from `weighted-side-plank`, which is unchanged) |
| `weighted-wall-sit` | wall + plate | wall + plate **or** wall + weighted vest **or** wall + dumbbells |
| `split-squat` | barbell or dumbbells + bench | + kettlebells + bench |
| `reverse-lunge` | dumbbells | dumbbells **or** kettlebells (split from `dumbbell-lunge`, which is unchanged) |
| `lateral-lunge` | dumbbells | dumbbells **or** kettlebells (split from `curtsy-lunge`, which is unchanged) |
| `supported-single-leg-squat` | squat rack | squat rack **or** suspension trainer |

- **No measurement profile, mode or e1RM flag was changed on any existing ID.** Every profile change
  the 7A matrix proposed is coupled to new art, so it moves to 7B.2 (§9). This keeps existing sets
  valid; `StrengthSession` requires the profile and the recorded fields to agree.
- `ENDLESS_ROPE_MACHINE` and `INCLINE_CHEST_PRESS_MACHINE` are not yet used by any entry; the 7B.2
  entries will use them.
- **Known 7B.2 risk.** Gym Now's "machines" label covers every MACHINES-group item, so selecting
  "machines" will later imply an endless rope machine. 7B.2 must decide whether rope machines need an
  explicit opt-in.

## 5. Logging conventions (metadata only)

`ExerciseConventions.count(id)` returns:
- `EACH_DIRECTION` for `lateral-band-walk`;
- `EACH_SIDE` for an explicit list of alternating or one-sided core entries, and for every UNILATERAL
  entry;
- `STANDARD` for all other catalogue entries;
- `null` for an ID that is not in the catalogue.

`ExerciseConventions.load(id)` returns:
- `NONE` when the measurement takes no load;
- `EACH_IMPLEMENT` when any equipment setup uses dumbbells or kettlebells;
- otherwise `TOTAL`.

**`Mode.BODYWEIGHT` (F24-06).** In practice it means "no external kilograms recorded", not "no
equipment". Band and conditioning-machine entries use it too. `load()` therefore follows the
measurement profile, not the mode, and 7D's D-2 setting field is the place for band or machine
resistance.

**Historical meaning.** No pre-0.24 screen ever showed a count or load convention, apart from
`farmers-carry` and `suitcase-carry`, whose labels said "per hand". So a historical value was entered
under whatever the user assumed. The conventions are therefore:
- not read by PBs, e1RM, volume, recovery, generators or summaries;
- not applied to stored sets;
- described in their KDoc as describing the intended entry convention for future screens only.

Pre-0.24 sets stay "as recorded". No migration rule exists, because the original convention cannot be
known reliably. 7D shows the convention while sets are being entered. It must also mark which sets
were entered under a displayed convention: a per-set or per-session marker, carried in the same codec
change as D-2 and D-11. Old sets are never relabelled.

## 6. Legacy duplicates (D-4)

| Hidden ID | Shown instead | Same guide and art | Note |
|---|---|---|---|
| `lunge` | `barbell-lunge` | yes | `lunge` estimates e1RM; `barbell-lunge` does not |
| `forward-lunge` | `barbell-lunge` | yes | |
| `dumbbell-lunge` | `reverse-lunge` | yes | |
| `row` | `barbell-row` | yes | `row` estimates e1RM; `barbell-row` does not |
| `calf-raise` | `standing-calf-raise` | yes | `calf-raise` estimates e1RM; `standing-calf-raise` does not |

**Mechanism.**
- `ExerciseCatalog.selectable(list, inUse)` filters these IDs out unless the ID is in use.
- `ExerciseSearch` itself is unchanged, because history search uses it and must still find old entries.
- `ExerciseCatalog.definition()`, `exercises()` and the stored logging definitions
  (`SqliteCoachingRepository.exercises()`) still include all five.

**Paths checked:**

| Path | Rule |
|---|---|
| Library browse | in use = favourites, recents and programmed IDs |
| Workout picker | in use = favourites and recents |
| Builder slot editor | in use also includes the slot's current exercise |
| Programme alternatives | no in-use set |
| Android dashboard exercise matches | in use = recents and favourites |
| `StrengthProgrammeGenerator`, `ExerciseSubstitutionEngine` | candidate list uses `selectable()` |
| `GymNowWorkouts` focus lists | skip legacy IDs |
| `GymProgrammeGenerator` | calf slot now picks `standing-calf-raise` |

**Not changed:**
- Drafts and active programmes still resolve legacy slots.
- `row` can still be substituted to `barbell-row`.

**Known side effects (accepted):**
- A hidden ID keeps its own PB and e1RM history and is not merged with its twin. Merging would change
  PB identity, which the brief forbids.
- The per-exercise volume list shows a session's legacy entry under its recorded name.

## 7. Snapshot continuity

Sessions, programme slots and drafts store a full `StrengthExercise` snapshot. That type is a data
class and its equality includes `name`, so the Thruster rename would have broken nine places that
compared a stored snapshot with the current catalogue:

| Site | Effect without the fix |
|---|---|
| `StrengthVolume`, `DashboardAnalytics`, `TrainingRecovery` | Old Thruster sets classified as unknown and left out of workload |
| `StrengthProgrammeDraft`, `SqliteStrengthProgramming`, Android `SqliteStrengthProgrammingRepository` | Programmes or drafts containing old Thruster slots rejected on save or revision |
| `GymWarmup` (2), `SharedGymWorkoutScreen` last-time, Android `HistoricalStrengthWorkoutForm` previous lookup | "Last time" and warm-up reuse lost for Thruster |

**Fix.**
- `ExerciseCatalog.priorDefinitions` records the exact pre-0.24 Thruster snapshot.
- `recognises()` accepts the current definition or a recorded prior one.
- `sameDefinition()` treats two snapshots as the same exercise when the ID matches, both are
  recognised, and region, mode, e1RM flag and measurement are equal.
- A user's own saved logging name (`strength_exercises`) still overrides the catalogue name, as before.

## 8. Evidence: history, PBs, volume, programmes, backups

`CatalogueCorrectionsContractTest` (shared domain, JVM):

| Check | Evidence |
|---|---|
| No ID deleted | The published 246-ID fixture still resolves, and every entry keeps metadata, a guide and art |
| Pair of dumbbells not doubled or halved | `incline-dumbbell-press` 20 kg heaviest load stays 20 |
| Unilateral reps not doubled or halved | `split-squat` 16 kg × 8 stays; `side-plank` 45 s stays |
| Volume unchanged | Load-reps volume stays 160 and 128 for the fixtures |
| PB identities | `row` 80 kg and `barbell-row` 70 kg stay separate records; `row` keeps its e1RM |
| Thruster rename | An old-snapshot session is classified, with 0 unclassified volume |
| Generators and substitutions | Never choose a legacy ID across all `GymProgrammeGenerator` day and minute combinations, every Gym Now focus, `StrengthProgrammeGenerator` and every substitution reason |
| Search | Hidden IDs are still found by history search |

`CatalogueContinuityRepositoryContract` (SQLite, JVM and Apple):
- **Session round trip.** A session holding `lunge`, `row`, `calf-raise`, the old Thruster snapshot, a
  dumbbell pair and a unilateral entry:
  - saves and reads back identically;
  - backs up and restores identically, with the name "Thruster" and every load and rep unchanged.
- **Logging definitions.** Hidden legacy IDs remain in the stored logging definitions, and a saved user
  name for Thruster is kept.
- **Programmes.** A programme whose slots use the old Thruster snapshot, `row` and `lunge`:
  - activates, revises to revision 2 and keeps its slots exactly;
  - its programming archive restores byte-for-byte equal.

**Editing an old workout.** The Android historical editor and the shared workout screen build blocks
from the stored snapshot (`editing.exercises().exercise()`), never from the current catalogue, so no
new convention is applied. Conventions are not used anywhere in editing.

## 9. Corrections deferred because they need new art (7B.2)

Each guide and image currently agree with each other. Changing only the metadata would make them
contradict, so each correction waits for its art:

| ID | Problem | 7B.2 action |
|---|---|---|
| `walking-lunge` | Metadata says barbell; guide and art show bodyweight | New barbell walking-lunge art and guide, plus alias Barbell Walking Lunge; or re-scope to bodyweight. Decide with art. |
| `pistol-squat` | Guide and art show an assisted pistol | Unsupported pistol art and guide; the assisted form is `supported-single-leg-squat` |
| `cossack-squat` | Metadata says barbell + WEIGHTED; guide and art show unloaded | Loaded art and guide; the bodyweight Cossack goes to 7C |
| `tibialis-raise` | Loaded entry, wall art | See D-13 below |
| `lateral-band-walk` (row 48) | Band placement (above knee or at ankles) | Guide cue only; ships with the 7B.2 guide batch to avoid a second CI run in 7B.1 |

**D-13 (tibialis raise).** A loaded tibialis raise (a plate or tib bar on the feet, or a machine) is a
legitimate, widely used progression, and a WEIGHTED set accepts 0 kg. So:
- `tibialis-raise` keeps WEIGHTED / LOAD_REPS and its history unchanged, and gets loaded art in 7B.2;
- a distinct bodyweight `wall-tibialis-raise` (alias Toe Raises; C-6 consolidated) is added in 7C,
  reusing the existing wall art, which matches that movement exactly.

## 10. Owner decisions: investigation notes for later checkpoints

**D-3, endless rope pull.** `StrengthSession` requires a set's fields to match its profile exactly, so
one ID cannot hold pulls and a duration. The smallest design using existing profiles:
- every rope-pull variant gets a `REPS_ONLY` entry ("total hand-over-hand pulls");
- the two principal setups (standing and seated) also get a `DURATION` entry for timed efforts;
- machine resistance waits for the D-2 setting in 7D.

This adds 2 entries rather than doubling every variant. To confirm in 7B.2.

**D-6, elevated vs deficit pistol.** Both stand on a raised surface so the free leg can drop below
foot level, and both move the same way. The difference is the stated aim: elevated to make the
movement reachable, deficit to extend depth. Recommendation: one entry, `elevated-pistol-squat`, with
alias "Deficit Pistol Squat" and a guide covering both depth goals. Confirm against the 7B.2 art; if
the art shows a different stance, keep two entries.

**D-7, counterbalance pistol.** Recommendation: `REPS_ONLY`, with the counterweight recorded in the
optional D-2 setting field in 7D (for example "counterweight 5 kg"). By D-2's rule that field is never
read as kilograms, never counted as progressive load and never counted toward a PB. Until 7D it is
reps only.

**D-9.** 7B.2 adds both `tall-kneeling-overhead-press` and `half-kneeling-overhead-press`.

**D-10.** The neck body area is appended to `ExerciseMetadata.BodyArea` in 7C, with the neck
mobility entries.

**Clarifications:**

| Item | Status |
|---|---|
| C-1 Kneeling adductor slide | Not reliably established. The likely form is half-kneeling, inner leg on a slider, sliding out to the side. **Deferred** until the owner confirms it with a description or video. |
| C-2 Upward rope pull | Endless rope machines are mounted for downward, seated or inclined pulls; whether an upward low-anchor pull exists depends on the machine. The reference page could not be verified. **Deferred; not invented.** |
| C-3 Seated vs standing incline rope pull | Setup differs (seated isolates the upper body; standing uses legs and trunk). **Separate entries in 7B.2.** |
| C-4 Plate squat to press | Normal LOAD_REPS entry in 7B.2. The weight reduction belongs to set logging and the 7D drop-set marker. The historical timing is not invented. |
| C-5 Hip circles | Standing pelvic circles; Hip CARs separate. 7C. |
| C-6 Toe raises | Consolidated with the bodyweight tibialis raise (above). 7C. |
| C-7 Kneeling thoracic extension | Reps (dynamic) and hold (static) use different profiles. 7C adds the reps entry, and a hold entry only if the owner wants one. |
| C-8 Wall slides vs wall angels | Different mechanics: angels have the back to the wall with goalpost arms; slides face the wall with forearms on it. Separate entries in 7C. |

## 11. Proposed 7C mobility analytics eligibility policy

**Problem.** A blanket rule ("exclude every exercise with a MOBILITY, ACTIVATION or BALANCE role from
strength analytics") would silently remove history from existing entries that already carry an
activation-style role but are real strength work:
- scapular pull-up and scapular push-up;
- band pull-apart;
- tibialis raise;
- lateral band walk.

**Policy.**
1. Analytics eligibility is decided per exercise ID, never inferred from role alone.
2. One explicit set, `ExerciseCatalog.analyticsExcluded`, lists only the new 7C stretch,
   mobility-flow and preparation IDs. Membership is reviewed entry by entry in 7C, and a contract test
   pins it.
3. For excluded IDs, PBs, e1RM, strength volume, muscle workload, recovery load and programme
   generation all ignore the sets. The sets are still saved, shown in history and counted as completed
   work, for example in the session count.
4. All 246 existing IDs keep their current behaviour. A test asserts that no pre-0.24 ID is in the set.
5. Eligibility is never recorded on the stored snapshot, so a future change does not rewrite history
   meaning.
6. Warm-up suitability (issue #65) is separate metadata and is not tied to this set.

This needs no new type or schema: one set and one check at each analytics entry point. It is not
implemented in 7B.1.

## 12. Verification results

**Local, at `43905a0f`:**

| Check | Result |
|---|---|
| `:sharedDomain:jvmTest` | passed, including 10 new contract tests |
| `:sharedStorage:jvmTest` | passed, including 3 new continuity tests |
| `:sharedHealth:jvmTest`, `:domain:domainTest`, `:domain:check`, `:domain:prepareOfflineTests` | passed. Suite counts include CoachingTestSuite 29,763 and CatalogueExpansionTestSuite 240. |
| `ExerciseGuidanceAudit` | 246/246 canonical guides, 14/14 routines, none missing |
| `verify-guidance-assets.py` | 247 original packaged assets verified (12,000,072 bytes); no art added |
| `:sharedUi:compileCommonMainKotlinMetadata` | passed |
| `format-code.py --check` | clean |
| `test-dream-screenshots.py` | 30 tests passed |

The Android app, its instrumentation tests and iOS cannot be built in this container (no Android SDK,
no KVM, no Xcode). CI covers them.

**CI.** This was run under the original 7B.1 brief, before the owner amended the strategy.
- Android run 48272143415 at `43905a0f` failed while compiling the instrumentation tests. The new
  capture test called `getOrNull`, an extension function the file does not import. `5653c491` uses
  the member `getOrElseNullable`, as the file already does elsewhere. Production source is identical.
- The matrix restarted at `5653c491`, in Android run 48273865739 and shared run 48273865730. Before
  the amendment arrived:

| Job | Result |
|---|---|
| Android API 28 (build, lint, 920 instrumentation tests) | **passed** |
| Android API 36 (build, lint, 920 instrumentation tests) | **passed** |
| Formatting | passed |
| Guidance completeness | passed |
| Apple device build | passed |
| Android API 35 (instrumentation, captures, upgrade check) | cancelled at 10:33 UTC under the amended strategy, still running |
| Apple shared | cancelled at 10:33 UTC under the amended strategy, still running |

**Owner-amended strategy (9 December).** Full CI is consolidated into 7F; see the
[implementation plan](IMPLEMENTATION_PLAN.md#testing-and-ci-strategy-owner-amended-9-december).
The two in-flight jobs were cancelled and PR #66 returned to draft. 7B.1 is therefore **not fully
CI-verified**:
- The API 35 run of the new capture test, the canonical screenshots and the Apple shared tests
  (including `AppleCatalogueContinuityTest`) are first verified in 7F.
- API 28 and 36 have already compiled and run the full instrumentation suite, including
  `capturesCatalogueCorrectionsInAllDisplayModes`. **It passed on both.**

**Screenshots.** Six captures are registered as required in `scripts/verify-dream-screenshots.py`:
- `exercise-alias-search`, `-dark` and `-large-font`: "Reverse Fly" puts Rear Delt Fly first;
- `exercise-thruster-renamed`, `-dark` and `-large-font`.

The same test asserts that "Forward Lunge" shows `barbell-lunge`, not the hidden `forward-lunge`. The
captures go into `docs/screenshots/` in the 7F canonical run. The 7B.1 brief's screenshot evidence
is deferred to 7F by the amended strategy.

**APK size.** No art, resources or dependencies were added; the code change is small. No APK size was measured in 7B.1; release size is measured in 7F.

## 13. First illustration batch: specifications for 7B.2

House style for all images:
- original artwork; filled athlete figure on the existing blue panel; neutral grey equipment; no text,
  logos or brand marks;
- side view unless stated;
- 1200×800 WebP, with start and finish panels left to right;
- a single held pose uses the compact panel (about 506×340);
- the same athlete proportions as existing art;
- one SHA-256 provenance entry per asset in `docs/exercise-artwork/asset-provenance.json`.

Before integration I check each image for start and finish positions, equipment, the side shown,
resistance direction, joint angles, and that the accessible description matches.

| # | ID | Panels | Start | Finish | Equipment and checks |
|---|---|---|---|---|---|
| 1 | `walking-lunge` (loaded) | 2 | Standing tall, barbell across the upper back, feet hip-width | Long forward step: front shin near vertical, back knee just above the floor, torso upright | Barbell on the upper back, not the neck. Show forward travel (rear foot stepping through) with a faint motion cue. |
| 2 | `pistol-squat` (unsupported) | 2 | Standing on one leg, other leg slightly forward, arms forward | Full depth on the standing leg, heel down, free leg straight in front off the floor, arms forward for balance | **No support, strap or box.** Standing knee tracks over the toes. |
| 3 | `cossack-squat` (loaded) | 2 | Wide stance, kettlebell or dumbbell held at the chest (goblet) | Weight shifted deep over one bent leg, heel down; the other leg straight with toes up | Front three-quarter view so both legs are visible. |
| 4 | `tibialis-raise` (loaded) | compact pair | Seated on a bench edge, a plate or tib bar over the feet, heels on the floor | Toes pulled up toward the shins, heels still grounded | Load sits on the top of the feet. The knees do not move. |
| 5 | `zottman-curl` (new) | 3 | Standing, dumbbells at the sides, palms forward | (a) Top of the curl, palms up; (b) top rotated to palms down, then a slow lowering | The rotation happens at the top, never at the bottom. |
| 6 | `tall-kneeling-overhead-press` (new) | 2 | Kneeling on both knees on a pad, hips extended, dumbbells at the shoulders | Arms locked overhead, ribs down, hips still extended | Knees hip-width, toes tucked or flat, no backward lean. |
| 7 | `half-kneeling-overhead-press` (new) | 2 | One knee down, front foot flat, 90/90 legs, one dumbbell at the shoulder on the kneeling-leg side | Pressing arm locked overhead, trunk upright | The kneeling leg is on the same side as the pressing arm. Label side-agnostic. |
| 8 | `kettlebell-thruster` (new) | 2 | Front squat at depth, two kettlebells racked at the chest | Standing, kettlebells locked overhead | Kettlebells rest on the forearms in the rack. |
| 9 | `barbell-thruster` (new) | 2 | Front squat at depth, barbell in the front rack | Standing, barbell locked overhead | Elbows high in the squat; the bar finishes over the mid-foot. |
| 10 | `kettlebell-tightrope-rotation` (new) | 3, top view plus side inset | Tandem stance (one foot directly in front of the other), kettlebell in front of the hips | Kettlebell passed hand to hand behind the hips and back to the front, arms low throughout | **Not a halo**: the kettlebell never rises above the waist. The top view shows the path around the hips. |

Each spec includes the accessible description, which is the guide's `setup + movement` text written in
7B.2. Further specs are written with each 7B.2 or 7C batch.

## 14. Exclusions respected

- No new IDs.
- No mobility catalogue.
- No new art.
- No historical-logging redesign.
- No iOS parity work.
- No drop sets.
- No resistance storage.
- No generator redesign.
- No warm-ups.
- No unrelated accessibility work.
- No dependency, deployment-target, CI-infrastructure or permission changes.
- iOS shell, Android icons, discipline colours and Dream Routes are untouched.
