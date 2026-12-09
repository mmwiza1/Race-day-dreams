# Artwork production proof of concept (0.24 Part 7B.2)

**Purpose:** decide whether the remaining 7B.2 illustrations (53 images) can be produced
autonomously instead of being supplied by the owner. Benchmark: the approved
`app/src/main/res/drawable-nodpi/guide_bulgarian_split_squat.webp`.

**Status:** proof of concept for owner review. Nothing is integrated into the app; the catalogue,
guides and provenance file are unchanged.

## 1. What this environment can do

| Capability | Available? | Notes |
|---|---|---|
| Image-generation tool or integration | **No** | No image-generation tool, connector or MCP server in this session; no image API key; no local diffusion model or GPU. |
| How the existing art was made | — | `docs/exercise-artwork/README.md`: original images generated with OpenAI image generation from written movement specs, then reviewed. That is why they have a painted, semi-realistic look. |
| Programmatic SVG / vector | **Yes** | Python writes SVG; the preinstalled Chromium (Playwright) rasterises it at 2× and Pillow downsamples to 1200×800 and saves WebP. |
| Python raster libraries | Pillow 12, NumPy | No cairo, cairosvg, skia or Inkscape; Chromium covers SVG rendering. |
| Reusable figure / equipment templates | Built here | `scripts/exercise_art/`: a posable side-view and front-view athlete (forward kinematics, seamless limb outlines, gradients), trainers, hands with an explicit thumb direction, hex dumbbells (end-on and side-on), kneeling pad, floor shadow, instructional arrows, and the benchmark palette sampled from its pixels. |

No runtime dependency, paid service, account or API cost was introduced. The scripts are
development-only and not part of any build.

## 2. The three proof-of-concept images

Files: [artwork-poc/](artwork-poc/) (1200×800 WebP, quality 84) and a side-by-side sheet
[comparison-with-benchmark.webp](artwork-poc/comparison-with-benchmark.webp) (benchmark top left).
Regenerate with `python3 scripts/exercise_art/render.py OUT_DIR`.

| Image | Bytes | SHA-256 |
|---|---|---|
| `guide_pistol_squat.webp` | 25,264 | `7820d5eb40961f07119ed7bd6ec0ef73325beabd714c1671f3dbb2861dc3c44a` |
| `guide_zottman_curl.webp` | 35,082 | `298a0b429fb59af98f5c8b6f90eac3fb80912ecb32f70c7809e6ed2266fd4d2f` |
| `guide_tall_kneeling_overhead_press.webp` | 20,152 | `941b22c8b7ba2192d7f6a5f85eb4d00c2d23096c5b8343a51f16d7d83f9371cb` |

### 2.1 My review against the batch 1 specifications

| Check | Pistol squat (#2) | Zottman curl (#5) | Tall-kneeling press (#6) |
|---|---|---|---|
| Start position | Pass: tall on one leg, free leg slightly forward off the floor, arms forward | Pass: dumbbells at the sides, palms forward, thumbs out | Pass: tall kneeling on a pad, hips over knees, dumbbells at the shoulders |
| Finish / intermediate | Pass: full depth, standing heel down, knee over the toes, free leg straight in front off the floor, trunk inclined, arms forward | Pass: top palms up (backs of hands visible, thumbs out) → turned palms down at the top (palms visible, thumbs in), with a slow-lowering cue | Pass: arms locked overhead, hips still extended, no backward lean |
| Equipment | Pass: **no support, strap or box** | Pass: two hex dumbbells | Pass: two dumbbells, kneeling pad |
| Key fault excluded | Pass: unassisted | Pass: rotation shown only at the top | Pass: not sitting back on the heels |
| Accessible description true of image | Pass | Pass | Pass (toes tucked, which the spec allows) |

Defects found and fixed during review (rejected drafts are not kept): visible joint seams that made
the figure look jointed; the free leg touching the floor in the standing pistol frame; a waistband
that read as shorts; a seam where the thighs met the pelvis; flat, sole-up shoes in the kneeling
pose (changed to toes tucked); a thumb cue too small to read.

### 2.2 Honest comparison with the benchmark

Technically accurate, consistent with the house palette and layout, and original. **But the style
does not match the benchmark closely enough to mix with the 247 existing images:**

- the benchmark is painted and semi-realistic (muscle definition, realistic face and hair, detailed
  trainers and equipment); the programmatic figure is a clean flat-vector character with simplified
  face, limbs and shoes;
- in a catalogue list or guide sheet the new entries would visibly look like a different set.

More engineering would improve details (hands, shoes, muscle shading), but would not bridge the
gap to painted realism. I do not consider this pipeline, on its own, to meet the existing
standard for shipped art.

## 3. Options

| Option | Consistency with existing art | Autonomy | Cost / approval needed |
|---|---|---|---|
| **A. Image generation API, same family as the original art, with my specs, review and packaging** (recommended) | High: same production method as the 247 existing images | Full: I write prompts from the specs, generate, review each image against its checks, reject and regenerate, optimise to WebP, record provenance and integrate | **Owner approval** for an image API key (stored as an environment network secret, never in the repo), the API host on the network allowlist, and per-image API charges |
| B. Hybrid: the programmatic renders as exact pose references for image generation | Highest mechanical accuracy plus matching style | Full | Same as A; only if the API accepts reference images |
| C. Programmatic vector art for new entries only | Low: two visible styles | Full | None |
| D. Re-render the whole catalogue (about 300 images) in the vector style | High internally, but loses the current realism | Full, large | None; an owner style decision |

The vector pipeline remains useful in every option as the automated mechanics check and pose
reference.

## 4. Proposed autonomous production process (for option A or B)

1. **Brief:** generate the prompt from the staged definition and spec (positions, equipment,
   view, direction, checks) plus a fixed house-style block describing the benchmark (same woman:
   brown ponytail, light blue tank top, navy leggings, white trainers with blue accents; pale blue
   background; grey equipment; curved blue arrow; no text or logos).
2. **Generate** two or three candidates per image at 1200×800 (or crop from a larger canvas).
3. **Review** each candidate myself against every accuracy check in the spec, the benchmark style,
   anatomy (hands, feet, joint angles) and the accessible description. Reject and regenerate with
   a corrected prompt; record rejections and reasons.
4. **Optimise** to WebP (quality about 84), check the size budget (about 50 KB average).
5. **Provenance:** bytes, SHA-256, creation method, review note and licence in
   `docs/exercise-artwork/asset-provenance.json`; `verify-guidance-assets.py` must pass.
6. **Integrate** the accepted batch (implementation record §2.1), run the focused local tests and
   `ExerciseGuidanceAudit`, push with `[skip ci]`, and show the owner a contact sheet per batch.
7. **Escalate** only for a genuine ambiguity in the movement or a repeated generation failure.

## 5. Decision needed

Choose an option. For A or B: approve the API provider, a spending limit, and the network
credential. No API call has been made.
