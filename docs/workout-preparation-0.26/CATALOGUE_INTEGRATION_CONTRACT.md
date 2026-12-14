# D-5: targeted preparation catalogue candidates and integration contract

**Method:**
- Searched the 375-exercise catalogue (IDs, names and aliases) and the running routine movements.
- Searched the equipment enum.
- Nothing was added in 9B–9D. The engine works with the existing catalogue and falls back
  gracefully.

## Candidate assessment

| Candidate | Existing equivalent | Distinct entry justified? | Purpose / intensity | Experience | Equipment | Logging | Anatomy (primary) | Recovery | Programme eligibility | Preparation eligibility | Guide | Illustration |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| A-march | Routine movement `march` ("Controlled marching"); no catalogue entry | **Yes** — the A-march is a specific posture and rhythm drill | Low-intensity coordination | All | None | Duration (s) or distance (m) per bout; STANDARD count | Hip flexors, calves | Negligible | No | ACTIVATION (running) | Required | Required |
| A-skip | None | **Yes** | Low–moderate coordination with a small hop | Intermediate+ (not beginners or returning runners) | None | Distance per bout | Hip flexors, calves | Low | No | ACTIVATION, `advanced` | Required | Required |
| B-skip | None | **Yes**, as an Extended-only option | Moderate coordination (leg extension and paw-back) | Experienced | None | Distance per bout | Hamstrings, hip flexors | Low | No | ACTIVATION, `advanced` | Required | Required |
| High knees | **`high-knees`** exists (DURATION) | No | Moderate | Preparation treats it as advanced | None | Existing | Existing | Existing | Existing | Already raise / `advanced` | Exists | Exists |
| Butt kicks | None | **Yes** | Low-intensity dynamic hamstring and quad drill | All | None | Duration per bout | Hamstrings, quads | Negligible | No | DYNAMIC_MOBILITY (running) | Required | Required |
| Carioca | None | **Yes** | Low–moderate lateral coordination | Intermediate+ (`travelling`) | None, needs space (not treadmill) | Distance each direction (EACH_DIRECTION) | Adductors, hip abductors | Low | No | ACTIVATION, `travelling` | Required | Required |
| Ankling | None | Optional (low priority) | Low-intensity foot and ankle stiffness drill | All | None | Distance per bout | Calves, lower leg | Negligible | No | ACTIVATION (running) | Required | Required |
| Straight-leg bounds | None | **Not as preparation.** A plyometric | Demanding plyometric | Experienced only | None | Distance or contacts | Hamstrings, glutes, calves | Moderate (counts as lower-body demand) | Possibly as a power exercise, not in 0.26 | **Not eligible** for preparation | Required if added | Required if added |
| Treadmill walking | No catalogue entry; running preparation already says "Easy treadmill walk or jog" | Only if strength raise needs it; **not** a resistance exercise | Raise | All | Treadmill (no equipment enum value yet) | Minutes; never a working set; no volume | None (cardio) | None | No | GENERAL_RAISE | Short | Optional |
| Rowing machine | No catalogue entry or `ROWER` equipment; nearest are `air-bike` and ski-erg equipment | **Yes**, as a raise option | Raise | All | Needs a new `ROWER` machine equipment value | Minutes or metres; excluded from strength analytics like other conditioning | None (cardio) | None | No | GENERAL_RAISE | Required | Required |

## Integration contract (for a separate Codex task, if authorised)

Applies to any accepted candidate. Follows `docs/strength-coaching-0.25/PART_8E_HANDOVER_CONTRACT.md`.

1. **Catalogue identity:**
   - Stable kebab-case ID: `a-march`, `a-skip`, `b-skip`, `butt-kicks`, `carioca`, `ankling`, `rowing-machine`, `treadmill-walk`.
   - Aliases: "A march", "A skip", "heel flicks", "grapevine", "rower" and similar.
   - No existing ID changes.
2. **Metadata:**
   - Role: ACTIVATION or DYNAMIC_MOBILITY for drills; conditioning or raise for machines.
   - Suitability: BEGINNER_FRIENDLY for A-march, butt kicks and ankling; INTERMEDIATE for A-skip and carioca; TECHNICAL for B-skip.
   - Equipment: none, or a new `ROWER` / `TREADMILL` machine value. Specialist flags stay false.
3. **Measurement:**
   - Drills: DURATION or DISTANCE.
   - Machines: DURATION or DISTANCE with no load.
   - `ExerciseConventions.count` must be EACH_DIRECTION for carioca.
4. **Analytics:**
   - `countsTowardsStrengthAnalytics = false` (mobility/conditioning rule).
   - No PB, volume or exposure.
   - Training classification: NONE or LOW demand. Straight-leg bounds would be the exception, if ever added as a power exercise.
5. **Programme eligibility:** excluded from automatic strength generation (issue #65 gate).
6. **Preparation suitability:**
   - Add the IDs to the curated `travelling` and `advanced` lists in `PreparationSuitability` where marked above.
   - Running preparation may then link `catalogueId`s. The `march` movement would map to `a-march` only if the guide matches the existing movement description.
7. **Guide and artwork:**
   - A full exercise guide: setup, cues, mistakes, logging.
   - Artwork produced with the existing athlete reference library and the visual standards.
   - Mobility artwork rules apply.
8. **Tests:**
   - Catalogue completeness tests (guide, artwork, anatomy).
   - `PreparationEngine026Test.suitabilityInventoryUsesOnlyLiveCatalogueEntries`, with updated counts.
   - Beginner plans must not contain `advanced` items.

**Recommendation:** add A-march, A-skip, butt kicks, carioca and a rowing machine. These cover the
real gaps: running coordination drills and the most common gym raise machine. B-skip and ankling
are optional. Straight-leg bounds are not suitable as preparation. Treadmill walking needs no
catalogue entry while running preparation already describes it. This needs owner approval and is
not started.

## Review of PR #70 after Part 9E (read-only, `cdbffaeb`)

The contract is compatible. Integration must:
- keep B-skip guide-only until a positive experience source exists;
- add `Equipment.ROWER`, separate from `ROW_MACHINE`, chosen explicitly;
- add distance "per direction" labels for Carioca;
- link the routine march only if the choreography matches;
- expect 382 built-ins and extend the suitability inventory test.

Details are in `PART_9F_IMPLEMENTATION.md` §9. The owner's artwork approval is still outstanding.

## Integrated checkpoint

The authorised seven entries, including Ankling and B-skip, were integrated. Treadmill walking retains the existing preparation guidance. B-skip has a selectable guide and a manual measurement profile without automatic selection. See the [implementation, review evidence and release handover](CATALOGUE_INTEGRATION_IMPLEMENTATION.md).
