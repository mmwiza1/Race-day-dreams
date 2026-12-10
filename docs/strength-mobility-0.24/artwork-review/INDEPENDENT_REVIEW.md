# Independent visual QA of the 7B.2 artwork

> **Final status (10 December):** after Codex's nine corrections, **56 of 56 required guides pass** and the recommendation is **GO** for integration. See [§8](#8-final-reassessment-10-december). Sections 1–7 record the first review.

Date: 10 December 2026. Reviewer: Claude (independent of the author pass). Reviewed head: `1dda01a0`
on `feature/0.24-strength-mobility`, draft PR #66. Review only: no artwork was generated, edited or
integrated, and no application code, runtime resource, CI or version changed.

**Method.** Every preferred candidate in [BACKLOG.md](BACKLOG.md) (56 unique guides) was inspected at
full size and at the 328 × 219 card size, then scored on the existing weighted criteria (anatomy 25,
rendering 20, consistency 20, mechanics 20, identity 10, composition 5; gate 90 with every category at
least 80% of its weight). Each was checked against its spec in
[ILLUSTRATION_SPECS_7B2.md](../ILLUSTRATION_SPECS_7B2.md) or batch 1 in
[PART_7B_1_IMPLEMENTATION.md](../PART_7B_1_IMPLEMENTATION.md#13-first-illustration-batch-specifications-for-7b2).
Backgrounds were also contrast-stretched (5×) to find compositing panel edges; only edges that are
visible without stretching are counted as defects. Author scores are shown for comparison only.

**Evidence:** [flagged candidates at card size](INDEPENDENT_REVIEW_flagged-card-size.webp), plus the
existing per-batch comparison sheets.

## 1. Summary

| Result | Count |
| --- | ---: |
| Accepted (≥ 90, all categories ≥ 80%) | **47** |
| Layout correction only (movement correct; figures too small) | **2** |
| Rejected (production blocker or visible defect) | **7** |
| Total required guides | 56 |

The two timed rope variants share the seated and standing rope-pull art, which are accepted.

## 2. Scores

| # | Exercise ID | Anat 25 | Rend 20 | Cons 20 | Mech 20 | Ident 10 | Comp 5 | **Total** | Author | Verdict | Notes |
|---:|---|---:|---:|---:|---:|---:|---:|---:|---:|---|---|
| 1 | [barbell-thruster](batch-09/candidates/barbell-thruster.webp) | 23 | 19 | 18 | 12 | 9 | 4 | **85** | 92 | Reject | Bottom frame is not a front rack: the bar sits at chin height in the hands with elbows pointing down (an overhead-press start). Spec requires elbows high with the bar on the shoulders. |
| 2 | [cossack-squat](batch-03/candidates/cossack-squat.webp) | 23 | 19 | 19 | 18 | 9 | 4 | **92** | 93 | Accept | Barbell on the upper back, deep shift with straight leg and toes up. Front rather than three-quarter view; acceptable. |
| 3 | [half-kneeling-single-arm-press](batch-01/candidates/half-kneeling-single-arm-press.webp) | 24 | 19 | 19 | 18 | 9 | 5 | **94** | 94 | Accept | Pad, 90/90 legs; pressing arm on the kneeling-leg side. |
| 4 | [kettlebell-tandem-around-the-body-pass](batch-17/candidates/kettlebell-tandem-around-the-body-pass.webp) | 22 | 18 | 16 | 14 | 9 | 2 | **81** | 91 | Reject | Rear-view frames are cropped above the feet, so the tandem stance is only visible in a small side inset; horizontal panel join visible at card size; spec asked for a top view of the path. |
| 5 | [kettlebell-thruster](batch-09/candidates/kettlebell-thruster.webp) | 23 | 19 | 19 | 17 | 9 | 4 | **91** | 92 | Accept | Bells racked at the chest and locked out overhead. Rack could sit more on the forearms; minor. |
| 6 | [pistol-squat](../artwork-poc/third/guide_pistol_squat.webp) | 22 | 18 | 13 | 17 | 8 | 4 | **82** | — | Reject | Preserved earlier asset-based image shows a different athlete (darker hair, navy trainers, different face) from the six new pistol variants and the rest of the set. Movement is acceptable; consistency is the blocker. |
| 7 | [tall-kneeling-overhead-press](batch-01/candidates/tall-kneeling-overhead-press.webp) | 24 | 19 | 19 | 18 | 9 | 5 | **94** | 94 | Accept | Both knees on the pad, hips extended, lockout clear. Resolves the earlier gap. |
| 8 | [tibialis-raise](batch-03/candidates/tibialis-raise.webp) | 23 | 19 | 19 | 18 | 9 | 5 | **93** | 93 | Accept | Seated, tib bar over the feet, toes up with heels down; knees still. Loaded meaning preserved. |
| 9 | [walking-lunge](batch-03/candidates/walking-lunge.webp) | 23 | 19 | 19 | 17 | 9 | 5 | **92** | 93 | Accept | Barbell on the upper back, forward travel cue. Slight forward torso lean; acceptable. |
| 10 | [zottman-curl](batch-03/candidates/zottman-curl-grip-insets.webp) | 23 | 19 | 19 | 18 | 9 | 4 | **92** | 92 | Accept | Start palms forward, top palms up, top palms down; grip insets make the rotation unmistakable at card size. Resolves the earlier gap. |
| 11 | [anchored-band-flutter-kick](batch-10/candidates/anchored-band-flutter-kick.webp) | 23 | 19 | 18 | 17 | 9 | 2 | **88** | 91 | Correct layout | Movement correct, but figures fill about a third of the width in a staggered layout and read small at card size. Re-lay out the same frames larger. |
| 12 | [anchored-band-straight-leg-hold](batch-10/candidates/anchored-band-straight-leg-hold.webp) | 23 | 19 | 16 | 17 | 9 | 2 | **86** | 91 | Reject | Visible horizontal join between the two panels at card size, and small staggered figures. Re-compose on one continuous background. |
| 13 | [banded-clamshell](batch-04/candidates/banded-clamshell.webp) | 23 | 19 | 19 | 18 | 9 | 4 | **92** | 92 | Accept | Band above the knees, feet together. |
| 14 | [cable-rear-delt-fly](batch-15/candidates/cable-rear-delt-fly.webp) | 23 | 19 | 19 | 17 | 9 | 5 | **92** | 92 | Accept | Crossed cables, arms open to a T. Correct. |
| 15 | [clamshell](batch-02/candidates/clamshell.webp) | 23 | 19 | 19 | 18 | 9 | 4 | **92** | 92 | Accept | Matches the banded version without the band. |
| 16 | [high-plank](batch-01/candidates/high-plank.webp) | 24 | 19 | 19 | 18 | 9 | 5 | **94** | 94 | Accept | Straight line, hands under shoulders. |
| 17 | [incline-machine-chest-press](batch-17/candidates/incline-machine-chest-press.webp) | 23 | 19 | 18 | 17 | 9 | 4 | **90** | 94 | Accept | Handles at the upper chest, press up and away. Weight plate sits close to the head in the finish; generic machine geometry is plausible. |
| 18 | [plate-squat-to-press](batch-02/candidates/plate-squat-to-press.webp) | 24 | 19 | 19 | 17 | 9 | 4 | **92** | 91 | Accept | Plate at the chest in the squat, locked overhead. |
| 19 | [reverse-clamshell](batch-04/candidates/reverse-clamshell.webp) | 23 | 19 | 19 | 18 | 9 | 4 | **92** | 92 | Accept | Knees together, top foot raised. |
| 20 | [single-leg-plank](batch-04/candidates/single-leg-plank.webp) | 23 | 19 | 18 | 17 | 9 | 2 | **88** | 91 | Correct layout | Correct forearm plank and lifted foot, but small staggered figures with a faint panel offset. Re-lay out larger. |
| 21 | [single-leg-wall-sit](batch-04/candidates/single-leg-wall-sit.webp) | 23 | 19 | 18 | 17 | 9 | 5 | **91** | 91 | Accept | Thighs level, one foot off the floor. |
| 22 | [seated-incline-rope-pull](batch-14/candidates/seated-incline-rope-pull.webp) | 23 | 19 | 19 | 17 | 9 | 5 | **92** | 92 | Accept | Closed rope loop on an inclined machine, seated. |
| 23 | [seated-rope-pull](batch-11/candidates/seated-rope-pull.webp) | 23 | 19 | 19 | 18 | 9 | 4 | **92** | 92 | Accept | Closed vertical loop, hand-over-hand. |
| 24 | [side-on-rope-pull](batch-11/candidates/side-on-rope-pull.webp) | 23 | 19 | 19 | 17 | 9 | 4 | **91** | 91 | Accept | Side stance, trunk rotation in the finish. |
| 25 | [standing-horizontal-rope-pull](batch-14/candidates/standing-horizontal-rope-pull.webp) | 23 | 19 | 19 | 16 | 9 | 4 | **90** | 91 | Accept | Correct set-up; the two frames differ only slightly, so the pulling action reads weakly. Acceptable. |
| 26 | [standing-incline-rope-pull](batch-14/candidates/standing-incline-rope-pull.webp) | 23 | 19 | 19 | 18 | 9 | 5 | **93** | 93 | Accept | Closed inclined loop, clear pull. |
| 27 | [standing-rope-pull](batch-11/candidates/standing-rope-pull.webp) | 23 | 19 | 19 | 18 | 9 | 4 | **92** | 92 | Accept | Closed vertical loop, clear pull. |
| 28 | [barbell-reverse-lunge](batch-05/candidates/barbell-reverse-lunge.webp) | 23 | 19 | 19 | 18 | 9 | 5 | **93** | 92 | Accept | Bar on the upper back, step back cue. |
| 29 | [bodyweight-curtsy-lunge](batch-05/candidates/bodyweight-curtsy-lunge.webp) | 23 | 19 | 19 | 16 | 9 | 5 | **91** | 92 | Accept | Rear foot steps back and across; crossing is readable but not emphatic. |
| 30 | [bodyweight-deficit-reverse-lunge](batch-06/candidates/bodyweight-deficit-reverse-lunge.webp) | 24 | 19 | 19 | 18 | 9 | 5 | **94** | 94 | Accept | Front foot on the step, rear foot to the floor. |
| 31 | [bodyweight-forward-lunge](batch-01/candidates/bodyweight-forward-lunge.webp) | 24 | 18 | 18 | 18 | 9 | 5 | **92** | 91 | Accept | Background brush texture is a little stronger than the benchmark; minor. |
| 32 | [bodyweight-lateral-lunge](batch-05/candidates/bodyweight-lateral-lunge.webp) | 24 | 19 | 19 | 18 | 9 | 5 | **94** | 94 | Accept | Front view, clear lateral shift. |
| 33 | [bodyweight-split-squat](batch-02/candidates/bodyweight-split-squat.webp) | 24 | 19 | 19 | 18 | 9 | 5 | **94** | 94 | Accept | Static split stance, rear knee low. |
| 34 | [clock-lunge](batch-12/candidates/clock-lunge.webp) | 21 | 18 | 15 | 17 | 9 | 3 | **83** | 90 | Reject | The top-view footprint diagrams show leg shafts cut off flat at mid-thigh; they read as truncated limbs and depart from the house style. Use shoes or footprints only. |
| 35 | [dumbbell-forward-lunge](batch-05/candidates/dumbbell-forward-lunge.webp) | 23 | 19 | 19 | 18 | 9 | 5 | **93** | 92 | Accept | Neutral hanging grips, forward step. |
| 36 | [dumbbell-walking-lunge](batch-18/candidates/dumbbell-walking-lunge.webp) | 23 | 19 | 15 | 18 | 9 | 2 | **86** | 93 | Reject | Movement now correct (step-through shown), but a lighter rectangular panel is visible behind the middle frame and a cut-off arrow fragment sits at the right edge. Re-compose on one background and trim the stray arrow. |
| 37 | [jumping-lunge](batch-16/candidates/jumping-lunge.webp) | 23 | 18 | 17 | 12 | 9 | 4 | **83** | 90 | Reject | Landing frame repeats the start pose (same leading leg and same arm swing), so the spec's "land with the other foot forward" is not shown; faint panel edge behind the landing frame. |
| 38 | [lateral-squat-walk](batch-07/candidates/lateral-squat-walk.webp) | 24 | 19 | 19 | 18 | 9 | 5 | **94** | 94 | Accept | Upright squat-position side step, unbanded, as the owner defined. |
| 39 | [lunge-with-rotation](batch-12/candidates/lunge-with-rotation.webp) | 23 | 19 | 19 | 16 | 9 | 5 | **91** | 92 | Accept | Trunk turn is visible but subtle at card size. |
| 40 | [medicine-ball-rotational-lunge](batch-12/candidates/medicine-ball-rotational-lunge.webp) | 23 | 19 | 19 | 17 | 9 | 5 | **92** | 91 | Accept | Clear rotation with the ball. |
| 41 | [overhead-barbell-lunge](batch-06/candidates/overhead-barbell-lunge.webp) | 23 | 19 | 19 | 17 | 9 | 4 | **91** | 90 | Accept | Bar locked overhead through the lunge. |
| 42 | [overhead-dumbbell-lunge](batch-06/candidates/overhead-dumbbell-lunge.webp) | 23 | 19 | 19 | 18 | 9 | 5 | **93** | 92 | Accept | Dumbbells locked overhead. |
| 43 | [overhead-plate-lunge](batch-06/candidates/overhead-plate-lunge.webp) | 23 | 19 | 19 | 18 | 9 | 4 | **92** | 92 | Accept | Plate locked overhead. |
| 44 | [slider-lateral-lunge](batch-06/candidates/slider-lateral-lunge.webp) | 24 | 19 | 19 | 18 | 9 | 5 | **94** | 94 | Accept | Slider under the moving foot. |
| 45 | [slider-reverse-lunge](batch-06/candidates/slider-reverse-lunge.webp) | 24 | 19 | 19 | 18 | 9 | 5 | **94** | 94 | Accept | Slider under the rear foot. |
| 46 | [stationary-split-squat](batch-07/candidates/stationary-split-squat.webp) | 24 | 19 | 19 | 18 | 9 | 5 | **94** | 94 | Accept | Fixed split stance with dumbbells. |
| 47 | [box-pistol-squat](batch-13/candidates/box-pistol-squat.webp) | 24 | 19 | 19 | 17 | 9 | 5 | **93** | 93 | Accept | Lowers to touch the box; free leg straight. |
| 48 | [counterbalance-pistol-squat](batch-13/candidates/counterbalance-pistol-squat.webp) | 24 | 19 | 19 | 17 | 9 | 5 | **93** | 94 | Accept | Plate pushed forward at depth. Depth is just below parallel rather than full; acceptable. |
| 49 | [eccentric-pistol-squat](batch-13/candidates/eccentric-pistol-squat.webp) | 24 | 19 | 19 | 18 | 9 | 5 | **94** | 94 | Accept | Slow-lowering cue, no rising frame. |
| 50 | [elevated-pistol-squat](batch-15/candidates/elevated-pistol-squat.webp) | 23 | 19 | 19 | 17 | 9 | 5 | **92** | 92 | Accept | Free foot below the box top at the bottom. |
| 51 | [shrimp-squat](batch-08/candidates/shrimp-squat.webp) | 24 | 19 | 19 | 18 | 9 | 5 | **94** | 94 | Accept | Rear foot held, rear knee to the pad. |
| 52 | [skater-squat](batch-13/candidates/skater-squat-revised.webp) | 24 | 19 | 19 | 18 | 9 | 5 | **94** | 94 | Accept | Rear foot free, arms forward. |
| 53 | [weighted-pistol-squat](batch-13/candidates/weighted-pistol-squat.webp) | 24 | 19 | 19 | 17 | 9 | 5 | **93** | 94 | Accept | Goblet bell at the sternum. Depth just below parallel rather than a full pistol; acceptable. |
| 54 | [wall-supported-alternating-dumbbell-curl](batch-09/candidates/wall-supported-alternating-dumbbell-curl.webp) | 23 | 19 | 18 | 18 | 9 | 5 | **92** | 93 | Accept | Back on the wall, one arm curled. Wall shading differs slightly between frames. |
| 55 | [wall-supported-dumbbell-curl](batch-09/candidates/wall-supported-dumbbell-curl.webp) | 23 | 19 | 18 | 18 | 9 | 5 | **92** | 93 | Accept | Wall/floor line steps slightly between frames; minor. |
| 56 | [wall-supported-hammer-curl](batch-09/candidates/wall-supported-hammer-curl.webp) | 23 | 19 | 18 | 18 | 9 | 5 | **92** | 93 | Accept | Neutral grip clear. Wall/floor line steps between frames; minor. |

## 3. Rejected and corrections, in priority order

**Production blockers (movement or identity wrong):**

1. **barbell-thruster** — the bottom frame holds the bar at chin height with the elbows pointing down,
   which is an overhead-press start, not a front rack. The spec requires elbows high with the bar on the
   shoulders. Needs a new bottom frame.
2. **jumping-lunge** — the landing frame repeats the start (same leading leg, same arm swing), so it
   does not show "land with the other foot forward". Needs a landing frame with the opposite lead.
3. **pistol-squat** (preserved earlier image) — a different athlete (darker hair, navy trainers,
   different face) from the six new pistol variants and the rest of the set. The new
   `eccentric-pistol-squat` frames show the same unsupported pistol on the house athlete; using them
   without the slow-down cue is one option for the owner to decide.
4. **kettlebell-tandem-around-the-body-pass** — the rear-view frames are cut off above the feet, so the
   tandem stance (the defining feature) appears only in a small side inset; a horizontal panel join is
   visible at card size. The arms-low, behind-the-hips handover itself is correct.

**Visible compositing defects (movement correct; fix by re-composing existing frames):**

5. **dumbbell-walking-lunge** — lighter rectangular panel behind the middle frame and a cut-off arrow
   fragment at the right edge.
6. **anchored-band-straight-leg-hold** — horizontal join between the two panels, visible at card size;
   figures small.
7. **clock-lunge** — the top-view diagrams show leg shafts cut off flat at mid-thigh, which read as
   truncated limbs. Footprints or shoes alone would meet the spec.

**Layout only (acceptable movement, below gate on composition):**

8. **anchored-band-flutter-kick** and 9. **single-leg-plank** — figures occupy about a third of the
   width in a staggered layout and read small at card size compared with the glute bridge guide.
   Enlarge the same frames on one background.

**Minor cosmetic notes on accepted images (not blockers):** subtle trunk turn in lunge-with-rotation;
curtsy crossing readable but not emphatic; near-identical frames in standing-horizontal-rope-pull;
weight plate close to the head in the incline-press finish; wall/floor line steps between frames in the
three wall curls; stronger background texture in bodyweight-forward-lunge; pistol variants reach just
below parallel rather than full depth; arrow styles vary slightly (motion lines on pistols, straight
floor arrows on lunges).

## 4. Priority exercises

| Exercise | Verdict |
| --- | --- |
| Zottman curl | **Accepted (91).** Start palms forward, top palms up, top palms down; the grip insets make the rotation unmistakable at card size. The earlier gap is resolved. |
| Tall-kneeling press | **Accepted (94).** Both knees on a pad, hips extended, lockout clear. |
| Loaded walking lunge | **Accepted (92).** Barbell on the upper back, forward-travel cue. |
| Barbell cossack squat | **Accepted (92).** Barbell on the upper back, deep shift, straight leg with toes up; stored barbell meaning preserved. |
| Loaded tibialis raise | **Accepted (93).** Tib bar over the feet, toes up with heels down, knees still; loaded meaning preserved. |
| Bird dog (supplementary, outside the 56) | **Not recommended to replace the runtime guide (85: 23/18/16/18/9/1).** Opposite arm and leg are correct and the athlete matches, but the two frames sit in bordered panels at different camera distances in a narrow band, which departs from the house layout. Keep as reference; the current production bird dog stays. |

## 5. Visual consistency

Strong. One athlete identity (face, ponytail, sky-blue racerback, navy leggings, white/blue trainers),
the benchmark's painted rendering and lighting, and the house background run through 55 of the 56
guides; at card size they sit well beside the Bulgarian split squat. The exceptions are the preserved
pistol squat (different athlete) and compositing joins in four multi-panel images. Equipment (hex
dumbbells, plates, bars, closed-loop rope machines, cable stack, pads) is consistent and credible.

## 6. Reference library

| Check | Finding |
| --- | --- |
| Catalogued and discoverable | Yes. 135 manifest entries, every listed file exists, linked from AGENTS.md and the kit README; source studies carry movement, view, grip, equipment, subject extent, provenance, review status and limitations. Two PNGs are on disk but not in the manifest: `source-art/batch-01/zottman-curl-first-draft.png` and `source-art/batch-01/bird-dog-pair.png`. |
| Coverage and reuse | A real improvement: the 98 native studies (about 1000–1300 px subjects) cover the gaps found in the earlier validation (curl grips, kneeling on a pad, quadruped reach, single-leg depth, rope machines, floor work) at full resolution. |
| Native-resolution limits | Documented: the README states enlarging crops cannot restore detail, and each source study records its subject extent. |
| Usable without conversation history | Yes: README → WORKFLOW → manifest → batch READMEs and BACKLOG give the full trail. |
| Excluded from packaging | Yes. Only `docs/` and `CONTINUE_CODEX.md` changed since `b86c0bbe`; no build file references `docs/`; nothing was added to `app/` or iOS resources. |
| Duplication and size | No byte-identical duplicates across the library, review folder and app resources. But the additions are large: the kit is now about 149 MB and the review folder about 37 MB. **About 45 MB of library PNGs are below-gate masters** kept as history. |

**Recommendation (no new generation needed):** before the 7F merge, decide whether main should carry the
below-gate masters. Keeping only accepted masters, with the below-gate attempts recorded in the batch
READMEs and their small WebP previews, would cut about 45 MB from main. Catalogue or delete the two
unlisted PNGs.

## 7. Readiness for integration

**Not ready as a full set; ready in part.** The 47 accepted guides can be integrated once the owner
approves them visually. The nine flagged guides need the corrections above first. Five of them (walking
lunge, straight-leg hold, clock lunge, flutter kick, single-leg plank) need only re-composition of
existing frames. Four need a new or reselected frame (barbell thruster, jumping lunge, pistol squat,
kettlebell tandem pass). Integration of any guide still requires the owner's visual approval, the
guidance audit and provenance records, per the workflow.

## 8. Final reassessment (10 December)

Reviewed head `a1f7f007`. Only the nine corrected guides were re-scored. Each was compared with its
earlier candidate, its spec and the benchmark at full size and at 328 × 219, and its background was
contrast-stretched for panel edges. Author scores were not adopted.

**Preserved acceptances.** The other 47 preferred candidates are byte-for-byte identical to the
files accepted in §2 (Git blob hashes compared against `35688aef`; 47 of 47 match), so they were not
re-assessed. The production bird dog (`app/src/main/res/drawable-nodpi/guide_bird_dog.webp`) is
unchanged from main `524a3357`. The supplementary `source-art/batch-01/bird-dog-pair.png` is now
catalogued as `reference-only` (visual reference and image conditioning).

| Exercise | Corrected candidate | Anat | Rend | Cons | Mech | Ident | Comp | **Total** | Author | Earlier reason resolved? | New issues |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | --- | --- |
| barbell-thruster | [batch-19](batch-19/candidates/barbell-thruster.webp) | 23 | 19 | 19 | 18 | 9 | 5 | **93** | 93 | **Yes.** Bar rests on the front shoulders with elbows forward and up at depth; bar locked overhead over the mid-foot. | None. |
| jumping-lunge | [batch-19](batch-19/candidates/jumping-lunge.webp) | 23 | 19 | 19 | 18 | 9 | 5 | **93** | 94 | **Yes.** Landing swaps the lead leg and the arm swing; continuous background. | None. |
| pistol-squat | [batch-19](batch-19/candidates/pistol-squat.webp) | 24 | 19 | 19 | 17 | 9 | 5 | **93** | 94 | **Yes.** House athlete, matching the six pistol variants; no support, heel down, free leg clear. | Minor: depth just below parallel rather than fully deep (as in the accepted variants); same poses as the eccentric guide, distinguished by the arrow. |
| kettlebell-tandem-around-the-body-pass | [batch-19](batch-19/candidates/kettlebell-tandem-around-the-body-pass.webp) | 23 | 19 | 18 | 18 | 9 | 4 | **91** | 93 | **Yes.** Both feet visible in a heel-to-toe stance in every frame; no panel join; arms stay low through the behind-the-hips handover. | Minor: the small orbit diagram is flat vector, and the front half of the pass is implied rather than drawn. |
| dumbbell-walking-lunge | [batch-19](batch-19/candidates/dumbbell-walking-lunge.webp) | 23 | 19 | 19 | 18 | 9 | 5 | **93** | 93 | **Yes.** One continuous background; the stray arrow fragment is gone. | None. |
| anchored-band-straight-leg-hold | [batch-19](batch-19/candidates/anchored-band-straight-leg-hold.webp) | 23 | 19 | 19 | 18 | 9 | 5 | **93** | 93 | **Yes.** No panel join; near full-width figures, clear at card size. | None. |
| clock-lunge | [batch-19](batch-19/candidates/clock-lunge.webp) | 23 | 19 | 17 | 18 | 9 | 4 | **90** | 92 | **Yes.** Truncated leg shafts replaced by a numbered footprint map (planted foot, forward, side, back), which the spec allows. | Minor: footprints are flat icons rather than painted, and a small shadow oval sits under the planted footprint. Passes at the gate. |
| anchored-band-flutter-kick | [batch-19](batch-19/candidates/anchored-band-flutter-kick.webp) | 23 | 19 | 19 | 18 | 9 | 5 | **93** | 93 | **Yes.** Large stacked frames with the alternating lead leg; band and anchor clear. | None. |
| single-leg-plank | [batch-19](batch-19/candidates/single-leg-plank.webp) | 23 | 19 | 19 | 17 | 9 | 5 | **92** | 93 | **Yes.** Near full-width frames, readable at card size. | Minor: the lifted foot is higher than the spec's "a few centimetres"; hips stay level. |

No new production blockers were introduced; no panel edges are visible even under 5× contrast stretch.

**Final totals: 56 of 56 required guides pass independent review** (47 unchanged, 9 corrected). The
two timed rope variants share the accepted rope-pull art. The supplementary bird dog remains reference
only, and the production bird dog stays.

### Storage cleanup

Every one of the 20 proposed PNGs was checked for manifest status, dependencies from kept entries,
documentation links and visual uniqueness (contact sheet). All 20 are below-gate or uncatalogued
drafts. No kept manifest entry, preferred candidate or correction depends on them, and the
review folder keeps their WebP previews and scores.

- **Removed (19 files, 31,589,313 bytes = 31.59 MB)** with an ordinary commit. History is not rewritten,
  so the files stay retrievable at `a1f7f007`. Their 18 manifest entries were removed (the Zottman first
  draft had none), and links in [PROPOSED_SOURCE_CLEANUP.md](PROPOSED_SOURCE_CLEANUP.md) now point to
  that history.
- **Kept (1): `batch-15/incline-machine-chest-press.png`.** It is the library's only seated
  weight-stack press machine (the accepted incline press is plate-loaded), which is useful for a future
  selectorised machine exercise. Its manifest entry now says to use it for seating and stack
  reference only, never as linkage evidence.

After cleanup the library holds 128 manifest entries; every entry resolves, no file is
uncatalogued, no kept entry refers to a removed file, and all relative Markdown links in the
review, kit, AGENTS.md and CONTINUE_CODEX.md resolve. The kit is about 128 MB on disk (was about 149 MB
plus the batch-19 additions). It remains development-only: nothing under `app/`, iOS or shared
code changed.

### Recommendation

**GO for application integration of all 56 guides**, subject to the owner's visual approval, the
guidance-completeness audit and provenance records required by the workflow. The minor notes above
are cosmetic and need no further artwork work.
