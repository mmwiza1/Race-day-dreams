# Catalogue suitability inventory (0.26 Part 9A)

**Source.** The 375-row 0.25 catalogue audit export
`docs/strength-coaching-0.25/catalogue-coaching-audit.csv`, which lists ID, category,
measurement, roles, generation and analytics flags, and conventions.

**Machine-readable result.**
[catalogue-preparation-suitability.csv](catalogue-preparation-suitability.csv), with one row
per exercise and a proposed `proposed_preparation_use`.

**Classification logic** (a one-off script; the rules are applied in this order):

1. A curated *raise* list goes to `GENERAL_RAISE`.
2. A curated *rehearsal* list goes to `MOVEMENT_REHEARSAL`.
3. Role `DYNAMIC_MOBILITY` goes to `DYNAMIC_MOBILITY`.
4. A curated low-load *activation* list goes to `ACTIVATION`.
5. Role `STATIC_STRETCH` goes to `POST_SESSION_STRETCH`.
6. `LOAD_REPS` + counts in strength analytics + not `POWER` goes to `WARM_UP_SET_ELIGIBLE`.
   These are exercises that can receive numeric ramp sets when evidence exists.
7. Everything else goes to `NOT_FOR_PREPARATION`.

## Counts

| Proposed use | Count | Notes |
|---|---:|---|
| GENERAL_RAISE | 2 | `air-bike`, `high-knees` |
| MOVEMENT_REHEARSAL | 6 | Bodyweight pattern rehearsal |
| DYNAMIC_MOBILITY | 28 | 30 exercises have the role; `bodyweight-good-morning` and `inchworm` are counted as rehearsal |
| ACTIVATION | 16 | Only 1 has the `ACTIVATION` role today (`short-foot-exercise`); 15 are strength-role exercises used at low dose |
| POST_SESSION_STRETCH | 26 | Static stretches; before sessions only as optional holds under 60 s |
| WARM_UP_SET_ELIGIBLE | 162 | 111 with a TOTAL load convention, 51 with EACH_IMPLEMENT |
| NOT_FOR_PREPARATION | 135 | Bodyweight strength, core, power, timed, carries, Q-Rope (setting-based), conditioning |
| **Total** | **375** | |

> Ramp sets for **setting-based** exercises (machine settings, bands, Q-Rope) and for bodyweight,
> timed and power exercises are qualitative. They are guidance, not numeric suggestions. This
> applies even though those exercises may be the first movement of a session.

## Lists

- **GENERAL_RAISE:** `air-bike`, `high-knees`
- **MOVEMENT_REHEARSAL:**
  - `bodyweight-forward-lunge`
  - `bodyweight-good-morning`
  - `bodyweight-lateral-lunge`
  - `bodyweight-squat`
  - `bodyweight-walking-lunge`
  - `inchworm`
- **ACTIVATION** (low dose, one easy set):
  - `band-pull-apart`
  - `banded-clamshell`
  - `banded-glute-bridge`
  - `bird-dog`
  - `bodyweight-tibialis-raise`
  - `clamshell`
  - `dead-bug`
  - `glute-bridge`
  - `lateral-band-walk`
  - `prone-y-raise`
  - `scapular-pull-up`
  - `scapular-push-up`
  - `short-foot-exercise`
  - `single-leg-calf-raise-bodyweight`
  - `single-leg-glute-bridge`
  - `supported-hip-airplane`
- **DYNAMIC_MOBILITY:**
  - `adductor-rockback`
  - `ankle-circles`
  - `ankle-inversion-eversion`
  - `arm-circles`
  - `bodyweight-cossack-squat`
  - `cat-cow`
  - `chin-tuck`
  - `deep-squat-rotation`
  - `forward-leg-swing`
  - `half-kneeling-ankle-rock`
  - `hamstring-sweep`
  - `lateral-leg-swing`
  - `lying-windshield-wipers`
  - `neck-rotation`
  - `neck-side-bend`
  - `ninety-ninety-hip-switch`
  - `open-book-rotation`
  - `quadruped-thoracic-rotation`
  - `shoulder-cars`
  - `shoulder-pass-through`
  - `standing-hip-cars`
  - `standing-pelvic-circle`
  - `toe-yoga`
  - `walking-knee-hug`
  - `walking-quad-stretch`
  - `wall-slide`
  - `worlds-greatest-stretch`
  - `wrist-circles`
- **POST_SESSION_STRETCH:**
  - `bent-knee-calf-stretch`
  - `butterfly-stretch`
  - `childs-pose`
  - `couch-stretch`
  - `cross-body-shoulder-stretch`
  - `deep-squat-hold`
  - `doorway-chest-stretch`
  - `downward-facing-dog`
  - `frog-stretch`
  - `half-kneeling-hip-flexor-stretch`
  - `kneeling-thoracic-extension`
  - `levator-scapulae-stretch`
  - `overhead-lat-stretch`
  - `pigeon-stretch`
  - `plantar-fascia-stretch`
  - `seated-figure-four-stretch`
  - `seated-hamstring-stretch`
  - `sleeper-stretch`
  - `standing-hamstring-stretch`
  - `standing-quad-stretch`
  - `straight-knee-calf-stretch`
  - `supine-figure-four-stretch`
  - `supine-spinal-twist`
  - `upper-trapezius-stretch`
  - `wrist-extensor-stretch`
  - `wrist-flexor-stretch`

## Region coverage (pre-session)

| Region | Mobility | Activation | Adequate? |
|---|---|---|---|
| Hips / glutes / adductors | 9 | 7 | Yes |
| Ankles / calves / feet | 4 | 3 | Yes |
| Thoracic spine / trunk | 4 | 2 | Yes |
| Shoulders / scapulae | 4 | 4 | Yes |
| Knee / quads / hamstrings | 4 | (rehearsal) | Yes |
| Wrists | 1 | 0 | Adequate for pressing and planks |
| Neck | 3 | 0 | Adequate |

## Gaps (documented only; no catalogue additions in 9A)

| Gap | Impact | Proposal |
|---|---|---|
| G1. No running drills (A-skip, B-skip, butt kicks, carioca) | Extended quality/race preparation relies on high knees and leg swings | Optional 0.26 Codex catalogue task *only if* the owner approves; otherwise keep the existing routine movements |
| G2. No explicit rower/treadmill-walk "raise" entries | Strength raise falls back to bodyweight when no air bike | Use generic text guidance ("3 min easy cardio on any available machine") rather than new entries |
| G3. Only 1 exercise carries the `ACTIVATION` role | Suitability needs a curated list | Use the derived table in code; do not re-role catalogue entries (that would change generator and analytics inputs) |
| G4. Jumping jacks / pogo hops absent | Minor | Defer |

All proposed preparation IDs already have complete guides, artwork and anatomical maps, which
were enforced by the I-4 strict completeness tests. Part 9B must re-assert this in a test.

## Implementation note (9B)

The table is implemented as `PreparationSuitability` and verified by test:
- 78 entries: 2 raise, 6 rehearsal, 16 activation, 28 dynamic mobility, 26 post-session stretch;
- every ID is live and none is a hidden legacy duplicate.

**Metadata observations used by the engine:**
- `lateral-leg-swing` and `bodyweight-tibialis-raise` need a wall;
- `supported-hip-airplane` needs a squat rack;
- `scapular-pull-up` needs a pull-up bar and is INTERMEDIATE;
- `shoulder-pass-through` needs a band or dowel;
- `neck-rotation` needs a chair or bench.

Items are offered only when the equipment is available. `high-knees` is BEGINNER_FRIENDLY in the
catalogue but is treated as advanced for preparation.

The D-5 candidate assessment is in `CATALOGUE_INTEGRATION_CONTRACT.md`.


## After the targeted 0.26 integration

The refreshed CSV contains 382 identities. The suitability engine has 85 entries: 3 general raises, 6 movement rehearsals, 21 activations, 29 dynamic mobility entries and 26 post-session stretches. The seven new IDs are individually classified in the [integration notes](CATALOGUE_INTEGRATION_IMPLEMENTATION.md). B-skip's technical classification is visible in the inventory and automatic candidate lists filter it out. The published 0.25 counts above remain the investigation baseline.
