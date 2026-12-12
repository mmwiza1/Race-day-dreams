# Reference-library validation (0.24, artwork)

Date: 9 December 2026. Branch `feature/0.24-strength-mobility`, draft PR #66, starting from Codex's
kit commit `a1f133db`. Development only: no application code, catalogue entry, production image or
provenance record was changed, and no CI was run.

Candidates: [`artwork-poc/library/`](artwork-poc/library/). Script:
[`scripts/exercise_art_assets/kit_validation.py`](../../scripts/exercise_art_assets/kit_validation.py)
(review sheets: `library_comparison.py`). Comparison sheets:
[equal scale](artwork-poc/library/library-comparison-equal-scale.webp) and
[app size](artwork-poc/library/library-comparison-app-size.webp) (328 × 219 card, 22 dp corners).

## 1. Phase 1 — library assessment

| Question | Finding |
| --- | --- |
| Discoverable and self-contained | **Yes.** AGENTS.md → kit README → WORKFLOW → `assets.json`. The manifest's tags and reuse fields found every asset I needed without opening the master sheets first. The workflow, standard, export rules and checklist were enough to work without further owner input. |
| Consistent athlete identity | **Yes, and the main gain.** Both master sheets show one athlete who matches the Bulgarian split squat benchmark (ponytail, sky-blue racerback, navy leggings, white/blue trainers). My earlier asset-based work had to mix catalogue images with different outfits and faces; that problem is gone. |
| Assets suit their documented reuse | **Mostly.** Pose crops work as `crop-source` when the whole frame is reused. The equipment cutouts are clean alpha. Limits: crops are small (figures 200–390 px tall against about 650–700 px in production), so they need 2.1–2.5× upscaling; at 100% faces and hands are visibly softer than the benchmark, at app size the difference is not noticeable. |
| Addresses my earlier compositing limits | **Partly.** Where the kit holds the exact frames (tall-kneeling start and finish, supinated and pronated curl) no compositing is needed at all, which removes seams, lighting mismatches and joint problems. Where a pose is missing (bird dog) the kit does not help, as its own dry run predicts. |
| Enough guidance to work unaided | **Yes**, including the important rule to leave a guide pending rather than force a limb cut-out. |

## 2. Phase 2 — candidates

| Exercise | Assets used | Method |
| --- | --- | --- |
| Pistol squat | none: kept `artwork-poc/third/guide_pistol_squat.webp` unchanged as the comparison, as instructed. The kit's `single-leg-squat` has the free heel near the floor (dry run), so it would not improve it. | not regenerated |
| Zottman curl | `poses/dumbbell-curl-supinated.png`, `poses/dumbbell-curl-pronated.png` | whole-frame direct use, upscaled 2.15×, house background, shadows, rotation and lowering arrows |
| Tall-kneeling press | `poses/tall-kneeling-press-start.png`, `poses/tall-kneeling-press-finish.png` | whole-frame direct use, upscaled 2.45×, same treatment |
| Bird dog | `poses/quadruped.png`, `poses/standing-forward-reach.png` (far arm), `poses/high-plank.png` (extended leg) | one bounded limb-composite attempt, deliberately against the workflow's advice to test it |

## 3. Phase 3 — evaluation

Scores use the owner's weighted criteria from the remediation brief (target 90, no criterion
below 80% of its weight). They are my internal review only, not owner approval.

| Criterion (weight) | Zottman | Tall-kneeling press | Bird dog |
| --- | --- | --- | --- |
| Anatomy and proportions (25) | 23 | 22 | 12 |
| Rendering, shading, depth (20) | 17 | 17 | 14 |
| Consistency with existing art (20) | 19 | 19 | 15 |
| Mechanics and equipment (20) | **13** | 17 | **9** |
| Face, hair, clothing (10) | 9 | 9 | 8 |
| Composition (5) | 4 | 4 | 3 |
| **Total** | **85 — fails** | **88 — fails narrowly** | **61 — rejected** |
| Previous asset-based POC | 85 | 82 | — |

**Checklist results (WORKFLOW.md):**

- **Zottman curl.** Identity, outfit, lighting and background pass, and the grip change (palms up →
  palms down) now reads clearly at app size, which the previous attempts did not achieve. It fails on
  mechanics: both kit frames are **mid-curl (forearms horizontal), not the top of the curl**, so the
  rotation is shown at about 90° instead of "at the top, never at the bottom", and the spec's start
  frame (dumbbells at the sides, palms forward) is missing. Not production-ready. Gap is in the library.
- **Tall-kneeling press.** Clean: no seams, identical athlete in both frames, dumbbells and grips
  correct, hips extended, no backward lean, toes tucked. Shortfalls: **no kneeling pad** (the spec says
  "on a pad"; the kit has no pad or mat asset), the far knee is hidden behind the near one in this
  three-quarter view, and faces are softer than the benchmark at 100%. Visually the closest to the
  benchmark of anything produced so far; I do not claim it meets 90. Gaps: library (pad, resolution).
- **Bird dog.** Rejected. The extended leg is too long and not anchored at the hip, there is a halo
  seam at the buttock, the foot is oriented as in a plank (toes down, sole forward), the far support
  knee is barely legible and the pelvis is not level. The far arm is acceptable. This confirms the
  kit's own dry run: a one-arm, one-knee balance pose cannot be made from cut-outs. Gap: both the
  library (no pose) and my tools (no way to create a new pose credibly).

**Did the library improve results?** Yes, materially, where the frames exist: no compositing, a
single consistent identity matching the benchmark, and a clearer Zottman grip change. **Did it
reduce experimentation?** Yes: each of the two direct-use candidates took one pass with no masking
iterations, compared with many in the previous attempt. The bird dog was a single bounded attempt
and was not iterated.

**Library limitations versus my limitations.**

| Library | My environment and tools |
| --- | --- |
| Native crops are small; 2–2.5× upscaling softens faces and hands at 100% | No image-generation model here (no GPU, model hosts blocked, no paid API approved) |
| Curl pair is mid-range only; no top-of-curl pair, no "dumbbells at sides, palms forward" | Cannot create a new joint angle or balance pose from cut-outs without visible distortion |
| No kneeling pad or floor-mat cutout | Can reliably assemble, upscale, frame, arrow and export same-camera frames |
| No quadruped contralateral reach (bird dog), no neutral-grip kneeling proof | |

**Repeatability.** The process is repeatable for **assembly**: when the kit holds every frame of an
exercise at one camera, I can produce a consistent candidate in one pass. It is **not** a creation
method: each new pose must first exist in the library, which needs new source art (owner-supplied
or generated). Throughput is therefore bounded by library coverage, not by my effort.

**Production readiness.** None of the three new candidates is production-ready as it stands. The
tall-kneeling press is one pad asset away from re-review; the Zottman needs two new curl frames; the
bird dog needs a new pose.

## 4. Phase 4 — maintaining the library

The library can grow usefully, provided it grows from approved art and only where reuse is likely.

1. **Source.** Add assets only from accepted production art or an owner-approved master sheet; never
   from rejected candidates.
2. **Gate.** Add a pose only if it fills a gap named by a spec or a dry run and is likely to serve
   at least two exercises. Check `assets.json` tags first to avoid near-duplicates.
3. **Resolution.** Prefer master sheets with fewer, larger figures (about 650 px or taller per
   figure) so crops can be used at 1:1 in 1200 × 800 guides.
4. **Record.** One manifest entry per crop with parent sheet, box, tags and reuse; keep masters
   lossless in the kit, never in runtime resources.
5. **Prune.** When an accepted production guide supersedes a crop, mark it in the manifest instead of
   adding a second copy. Review kit size each release (it is development-only but still in git).

**Smallest targeted improvements** that would unblock these three, in priority order:

1. A **kneeling pad / exercise-mat** transparent cutout (unblocks the tall-kneeling press and the
   kneeling and floor variants generally).
2. A **Zottman sequence frame set** at one camera: hanging dumbbells palms forward, top of the curl
   palms up, top of the curl palms down (also serves hammer, reverse and wall curls).
3. A **quadruped contralateral reach** frame (bird dog and its variants).
4. Higher-resolution re-exports of the most reused poses.

Items 2–4 need new source art, which in this environment means owner-supplied or generated
masters; item 1 may be extractable from existing accepted art (for example the bird dog mat) if the
owner approves that as a library addition.
