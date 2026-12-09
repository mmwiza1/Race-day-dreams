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

---

# Second proof of concept: artwork quality remediation (9 December 2026)

The owner rejected the first proof of concept ("cartoon-like, inexpensive and overly simplified")
and asked for a bounded second iteration using only tools already available here: no paid
services, API costs or external credentials. The benchmark is
`app/src/main/res/drawable-nodpi/guide_bulgarian_split_squat.webp`.

## 6. Benchmark compared with the first proof of concept (documented before any changes)

| Aspect | Benchmark | First proof of concept |
|---|---|---|
| Rendering | Painted illustration: soft gradients, warm highlights, thin dark contour lines, visible muscle definition (deltoids, triceps, quads, calves) | Flat fills, one shade per part, thick uniform outlines |
| Anatomy | Natural proportions; shoulders, elbows and knees have real contours; muscles taper into joints | Capsule limbs joined at visible pivots, mannequin look |
| Face and hair | Semi-realistic adult face with expression; brown ponytail with strand detail and highlights | Dot eyes, line mouth, solid hair shape |
| Clothing | Seams on the leggings, fabric tension at the knee and hip, racer-back tank with binding | Solid colour blocks |
| Trainers | White trainers with blue swoosh, laces, sole | Simple white wedges |
| Equipment | Shaded bench with feet and end caps | Flat grey shapes |
| Composition | Pale blue gradient background, soft floor shadows, curved blue gradient arrow, two phases at equal scale | Same layout, but flat |

## 7. Techniques investigated

| Technique | Result |
|---|---|
| Advanced SVG (gradients, masks, filters) | Rejected after the first proof of concept: shading on 2D shapes cannot produce credible anatomy or 3D form |
| Python raster painting (Pillow, procedural texture) | Rejected: no way to get correct anatomy and foreshortening without a 3D body |
| **Software 3D rendering** | **Chosen.** Blender is available as the `bpy` 5.3.1 Python wheel from PyPI (download.blender.org is blocked, PyPI is allowed). Cycles CPU path tracing with denoising, Freestyle contour lines |
| Reusable anatomical body | **MakeHuman base mesh, rig and targets, CC0** (licence file verified; pinned commit `a8bc2d54`, SHA-256 checked by `scripts/exercise_art3d/fetch_assets.sh`). Licence compatible with MIT distribution |
| SMPL / SMPL-X style bodies | Rejected: non-commercial licences |
| Local diffusion image model | Not possible: no GPU (4 CPUs, 15 GB RAM) and huggingface.co is blocked by the network policy |
| Hybrid vector and raster | Used for composition only: Pillow draws the background, floor shadows and arrows in the house style |

Nothing is added to the app at runtime: the pipeline is a build-time script and outputs WebP files.

## 8. The reusable pipeline (`scripts/exercise_art3d/`)

| File | Role |
|---|---|
| `fetch_assets.sh` | Fetches the pinned CC0 MakeHuman assets and verifies their checksums and licence |
| `mhbody.py` | Loads and shapes the body, the skeleton, pose solver (aim, twist, curl), skinning, finger grip |
| `scene3d.py` | Athlete build: skin, tank and legging fields, eyes, groomed hair strands, brows and lashes, parametric trainers, dumbbells, lighting, camera, render settings |
| `poses3d.py` | Reusable pose helpers (`leg`, `arm` with forearm twist, `spine`) and named poses |
| `scenes3d.py` | One short entry per exercise: phases, camera, alt text |
| `render3d.py` | Renders the figures and writes contact and hand positions for the compositor |
| `compose.py` | House background, floor shadows, curved arrows, rotation arrow; WebP q84 output with bytes and SHA-256 |
| `comparison_sheet.py` | Review sheets at equal scale and at app display size |

A new exercise needs only a pose and scene entry; the athlete, equipment, lighting and layout are
shared. Render time on this container: about 2–4 minutes per image at final quality (2× scale,
96 samples).

## 9. Results and honest scoring

Files are in `artwork-poc/second/`:

| Image | Bytes | SHA-256 |
|---|---|---|
| `guide_pistol_squat.webp` | 19,326 | `2e3a352f4f6546e151556aefbc2bf0e77c90b80aa822bd227435c5c7660d9793` |
| `guide_zottman_curl.webp` | 26,840 | `db09478102e258a5d0776c142d5a26a79a90056001dbf763868f79e3f2d93a1b` |
| `guide_tall_kneeling_overhead_press.webp` | 21,570 | `9db7dc62d8c9b941fba46b83f375207b56391f0744d761712895070364fb0e93` |

Comparison sheets: `comparison-equal-scale.webp` and `comparison-app-size.webp` (328×219 dp
cards, as in the app).

**Improvements over the first proof of concept:** a real 3D anatomical body with natural joint
contours and no segment seams; correct foreshortening; path-traced shading, soft shadows and
depth; strand-groomed hair with a ponytail; real eyes; trainers with soles, laces and accent
stripes; shaded dumbbells; the house background, floor shadows and arrows.

**Scores** (target at least 90, and every criterion at least 80% of its weight):

| Criterion (weight) | Pistol squat | Zottman curl | Tall-kneeling press |
|---|---|---|---|
| Anatomical realism (25) | 19 | 18 | 19 |
| Rendering, shading and depth (20) | 15 | 15 | 15 |
| Consistency with existing art (20) | **11** | **11** | **11** |
| Mechanics and equipment (20) | 16 | **10** | 16 |
| Face, hair and clothing (10) | **6** | **6** | **5** |
| Composition (5) | **3** | 4 | 4 |
| **Total** | **70** | **64** | **70** |

Criteria in bold are below the 80% floor. **None of the three images passes.**

Per-image problems:
- **Pistol squat:** balance, depth, heel contact and the free leg are credible. The far hand and
  the free foot touch the right edge of the frame.
- **Zottman curl:** fails on mechanics. Both curl phases stop at about 90° of elbow flexion
  instead of the top of the curl, and at app size the palms-up and palms-down phases look almost
  identical. The rotation is not unmistakable, which the brief requires.
- **Tall-kneeling press:** tall kneeling, stacked hips and both dumbbells read correctly. The far
  knee is mostly hidden behind the near leg, and the face looks sleepy with heavy brows.

## 10. Conclusion and limitations

The second proof of concept is a clear step up from the first, and the movement accuracy is
mostly good, but it **does not reach the benchmark**. Side by side, it reads as clean 3D
computer graphics, not as the painted illustration style of the existing 247 images. Per the
brief, I am stopping rather than making superficial adjustments.

Specific limitations of the tools available here:
1. **Style mismatch.** The existing art is painted by an image-generation model. A path tracer
   produces a rendered-3D look; Freestyle outlines and colour tweaks don't make it painterly.
   This is the main reason consistency scores 11/20, and it cannot be fixed by more tuning.
2. **Face.** The MakeHuman head is generic and anatomically plain. Reaching the benchmark's
   expressive, attractive face would need hand sculpting, which isn't practical to do in code.
3. **Muscle definition and fabric.** The base mesh has no sculpted muscle detail at this
   resolution, and there is no cloth simulation, so leggings have no seams or folds.
4. **No local generative model.** No GPU, and the model host is blocked.
5. **Time.** Each final image takes several minutes on 4 CPUs; about 100 images is feasible,
   but repeated iteration on quality is slow.

The Zottman and kneeling-press mechanics problems are fixable within this pipeline; the style gap
is not.

### Options for the owner

| Option | Consistency | Cost | Notes |
|---|---|---|---|
| **A. Image-generation API** (as in §3) | Matches the existing art | API charges; owner declined for now | The renderer can supply exact pose references (option B) |
| **E. Accept a new 3D house style and re-render the whole catalogue** (about 300 images) | Consistent within itself, but a different look from today | None | Several days of render time; every existing image changes |
| **F. Owner-supplied artwork** from the specs | Matches if made with the same tool | Owner's time | Previous process |
| **G. Keep the 3D renders as pose references only** | n/a | None | Useful alongside A or F to fix mechanics |

No production artwork has been integrated, and the existing catalogue and images are unchanged.

---

# Third proof of concept: asset-based artwork from the existing catalogue (9 December 2026)

The owner asked whether the existing 247 original illustrations can be the foundation instead of
a new athlete. Same three exercises; no paid services; the source artwork is read only (the
`app/` tree is unchanged).

## 11. What the catalogue offers as source material

- **Licence:** every existing image is an original project image recorded as an MIT project
  contribution in `docs/exercise-artwork/asset-provenance.json`, so derived images are allowed.
  Derived images must list their source assets in provenance.
- **Style:** all images share the painted look, lighting and pale-blue background. They are
  **not** one consistent model: outfits vary (blue tank or navy sports bra, white or navy
  trainers), as do the athlete's face, hair colour and build, and some images use framed panels.
  Parts can only be mixed within a matching outfit family. The closest family to the benchmark
  (blue tank, navy leggings, white trainers) includes `dumbbell_curl`, `bodyweight_squat`,
  `dumbbell_shoulder_press`, `hammer_curl` and `cable_crunch` (trainers only).
- **Backgrounds** are smooth gradients, so figures can be cut out reliably.

## 12. Techniques built and tried (`scripts/exercise_art_assets/`)

| Technique | Result |
|---|---|
| Background model (polynomial fit) + GrabCut figure masks (`artlib.figure_mask`) | **Works well.** Clean cut-outs from every source tried |
| Colour-class part labels (skin, tank, leggings, shoe, hair, metal) | Too coarse alone; useful inside hand-placed part polygons |
| Object removal on the gradient background (rack upright, bench backrest) | **Works** where the object is behind the figure. Where it touches a dark part of the figure (rack behind black outsole, backrest behind dark hair) it needs hand-drawn masks and leaves small traces |
| **Rigid limb rotation** (re-posing an arm about the shoulder) | **Failed.** Two attempts on the pistol arms: visible seams at the shoulder, an arm that looks thin and detached, and a hand facing the wrong way. Discarded |
| **Hybrid of compatible halves** (upper body from one image, lower body from another, joined under the tank hem) | **Works well** when both halves are in the same view and outfit. The tank hem hides the join |
| Part transplant (overhand forearm + fist from `front_raise` onto the curl figure) | **Works, with visible joints on close inspection.** A 90° elbow cannot be borrowed when no source shows it |
| Re-using a clean region from another phase of the same image (curl top-position legs replacing the start-position legs behind the hanging forearms) | **Works very well** (template-matched, alignment score 0.997) |
| Inpainting (OpenCV Telea) | Only for tiny areas; larger areas smear (leggings into background) |
| Hybrid with the 3D renderer | Not worthwhile for pixels: its CG look doesn't blend with the painted parts. Useful only as a pose and mechanics reference |

Tools: OpenCV, SciPy, NumPy and Pillow from PyPI in a development-only venv. Nothing is added to
the app.

## 13. The three images (`artwork-poc/third/`)

| Image | Built from | Bytes | SHA-256 |
|---|---|---|---|
| `guide_pistol_squat.webp` | `pistol_squat` lower bodies (rack removed) + `bodyweight_squat` upper bodies, arms forward | 30,042 | `4ee3c2386b61b32ea5ccd834ee6b92e1e8c45a64f27c833614d242295e3d02a6` |
| `guide_zottman_curl.webp` | `dumbbell_curl` phases 1 and 2 unchanged; phase 3 = phase-1 upper body + phase-2 legs + overhand forearms from `front_raise` | 34,834 | `93a04569be87f5eb33ece878f8e548b40d8cb382863efb2590f75badfae5ba6a` |
| `guide_tall_kneeling_overhead_press.webp` | `dumbbell_shoulder_press` upper bodies (bench removed) + `dumbbell_curl` thighs + `cable_crunch` knees, tucked shins and trainers, drawn mat | 29,106 | `a76567d6b4f83d075323b73a10ff645243ac601d006c4e85fd9464c77756c128` |

Comparison sheets: `third/comparison-equal-scale.webp` and `third/comparison-app-size.webp`
(benchmark, 3D renderer, asset-based).

**Scores** (same weighted criteria; target at least 90 with every criterion at least 80%):

| Criterion (weight) | Pistol squat | Zottman curl | Tall-kneeling press |
|---|---|---|---|
| Anatomical realism (25) | 22 | **19** | **18** |
| Rendering, shading and depth (20) | 19 | 18 | 17 |
| Consistency with existing art (20) | 18 | 18 | 17 |
| Mechanics and equipment (20) | 18 | 16 | 17 |
| Face, hair and clothing (10) | 9 | 10 | 9 |
| Composition (5) | 4 | 4 | 4 |
| **Total** | **90** | **85** | **82** |

Bold scores are below the 80% floor. For comparison, the 3D renderer scored 70, 64 and 70.

- **Pistol squat (meets the internal target; owner approval still needed):** original painted
  anatomy, face and blue tank. The movement is unsupported: arms forward, raised leg clear of
  the floor, heel down at the bottom. Weaknesses: navy trainers (the benchmark has white); the
  torso is slightly narrow over the hips in the start position; a small step at the back of the
  hem in the bottom position.
- **Zottman curl (fails on anatomy):** phases 1 and 2 are original art. Phase 3 shows the right
  mechanics (upper arms at the sides, forearms forward, overhand grip), and the knuckles-up versus
  palms-up difference reads at app size. But the transplanted forearms meet the upper arms at a
  borrowed, straight-arm elbow, and on close inspection the joint and a slight skin-tone change
  show.
- **Tall-kneeling press (fails on anatomy):** both dumbbells, both knees, tucked toes and the
  benchmark trainers are visible. But the knees come from a side-view image and look blocky under
  three-quarter thighs. The mat is drawn, not painted, and faint backrest traces remain behind the
  left dumbbell and the ponytail.

## 14. Feasibility and scalability

**Where the approach works:** an existing image already shows the pose and only an object, a
support or the equipment changes; or two existing images in the same view and outfit can be
joined at the waist. Quality then stays close to the original art.

**Where it fails:** a joint angle that no source shows (the Zottman elbow, a bent clamshell knee,
torso rotation), parts from different camera views (the kneeling knees), equipment that exists
nowhere in the catalogue, and dark objects overlapping dark parts of the figure.

**Cost:** each image needs hand-placed polygons and several review iterations: roughly one to
two hours of my work per image, and it does not automate. The scripts are reusable helpers, not
a pipeline that produces images by itself.

Provisional classification of the 54 staged entries (by family, not yet verified image by image):

| Class | Count | Entries |
|---|---|---|
| Built in this proof of concept | 3 | Zottman curl, tall-kneeling press, unsupported pistol (a replacement image) |
| **A. Small edit of an existing image** (equipment, support or background change) | about 17 | wall-supported curls ×3, bodyweight forward/lateral/curtsy/deficit-reverse lunges, dumbbell walking and forward lunges, barbell reverse lunge, stationary and bodyweight split squats, high plank, box pistol, lateral squat walk, slider reverse and lateral lunges |
| **B. Hybrid of compatible halves** (expect low 80s unless good matching sources exist) | about 18 | overhead dumbbell/plate/barbell lunges, half-kneeling single-arm press, elevated/counterbalance/weighted/eccentric pistols, plate squat to press, kettlebell and barbell thrusters, incline machine chest press, cable rear delt fly, jumping lunge, clock lunge, single-leg plank, single-leg wall sit, band flutter kick and straight-leg hold |
| **C. Not feasible from the catalogue** | about 16 | nine endless-rope-machine entries (no rope machine in any image), clamshell ×3 (bent-knee side-lying pose not in the catalogue), kettlebell tandem around-the-body pass, shrimp squat, skater squat, lunge with rotation, medicine-ball rotational lunge |

The four existing-image corrections (walking lunge, pistol, cossack, tibialis) are class A or
already built.

## 15. Conclusion and recommendation

The asset-based approach gives **clearly better results than the 3D renderer**: it keeps the
original painted anatomy, faces, clothing and lighting, and at app size it is hard to tell from
the existing art when the edit is small. But it is **not a general production method**: it
reaches the 90 target only when the pose already exists (pistol). It falls short whenever a new
joint angle or view has to be invented (Zottman, kneeling press). It also cannot produce the
roughly 16 class-C images at all.

Recommended route, for the owner to decide:
1. Use the asset-based method for class A images (about 17 plus the 4 corrections). I review
   each against the spec and the benchmark, and present them in batches.
2. Try class B images one at a time, and submit only those that reach the 90 target.
3. For class C images, and any B image that misses the target, a different source is still
   needed: owner-supplied art from the specs, or a later approval for image generation. The 3D
   renderer can supply exact pose references for either.
4. Record every derived image in `asset-provenance.json` with its source assets.

## 16. Reference-library validation (9 December)

After Codex added the exercise artwork kit (`a1f133db`), the Zottman curl and tall-kneeling press
were rebuilt from kit frames and one bird dog was attempted; the pistol from §11–§15 was kept as
the comparison. Results, scores and the library maintenance proposal are in
[LIBRARY_VALIDATION.md](LIBRARY_VALIDATION.md). In short: 85, 88 and 61; none production-ready;
the kit removes compositing and identity problems where frames exist, but cannot supply missing poses.
