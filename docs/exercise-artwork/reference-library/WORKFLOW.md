# Exercise artwork standard and workflow

## Visual standard

Use the [Bulgarian split squat](../../../app/src/main/res/drawable-nodpi/guide_bulgarian_split_squat.webp) as the primary likeness and finishing reference. The [dumbbell curl](../../../app/src/main/res/drawable-nodpi/guide_dumbbell_curl.webp) shows grip and load readability over two frames. The [SkiErg](../../../app/src/main/res/drawable-nodpi/guide_ski_erg.webp) and [lateral band walk](../../../app/src/main/res/drawable-nodpi/guide_lateral_band_walk.webp) establish compact framing. The [bear plank](../../../app/src/main/res/drawable-nodpi/guide_bear_plank.webp) and [glute bridge](../../../app/src/main/res/drawable-nodpi/guide_glute_bridge.webp) show floor contact. Keep the Bulgarian split squat's likeness when other accepted artwork varies by series.

- **Athlete.** Adult woman with athletic, realistic proportions, warm skin and a brown high ponytail. Match head size, torso, pelvis and limb proportions within a sequence. Follow the benchmark's fitted sky-blue racerback vest, high-waisted ankle-length navy leggings and white trainers with blue trim. Use the source colours under neutral lighting, including the existing fabric seams and highlights.
- **Rendering.** Semi-realistic painted editorial style with restrained outlines, softly modelled anatomy, hair and cloth, and diffuse upper-left light in the benchmark. Use a pale ice-blue panel, subtle grounding shadows, and matte neutral-grey or charcoal equipment. Keep physical details legible at app size.
- **Camera and framing.** Prefer a side view when it makes joint angles or movement depth clear. Use a front or three-quarter view for symmetry, grip or equipment setup when specified. Keep camera, athlete scale and floor plane stable across frames. Leave room for the complete head, extremities, equipment and supports. Keep contact points readable. Avoid wide-angle distortion and changing crops between poses.
- **Sequence.** Use the prescribed start, any essential intermediate position, and finish from left to right. One clear frame can suit a static hold or setup. Use a small blue arrow where it clarifies movement, as in the benchmark. Keep explanations in the guide and omit logos and watermarks.
- **Output.** Preserve a lossless source. Use 1200 × 800 WebP for sequences. Compact single frames can follow the established 506 × 350 SkiErg and 508 × 508 lateral band walk examples. Choose compression by visual result, with quality 84 as an existing starting point and about 40–60 KB per sequence as the catalogue planning range. Verify readability, resource dimensions and packaging checks. [Current illustration specs](../../strength-mobility-0.24/ILLUSTRATION_SPECS_7B2.md)

## Create and hand off a guide

1. Locate the stable exercise ID, technique guide and current illustration spec. Record starting posture, equipment, supports, grip, key joint angles, movement direction and the minimum frames needed. Resolve ambiguous names or mechanics before creating artwork.
2. Search [assets.json](assets.json) by movement, then narrow by view, grip, equipment and limb position. Open the master image to check exact crops and the benchmark for style. Select a nearby accepted production sequence or hold for side-by-side review.
3. **With a generator.** Supply the benchmark and selected references as images if supported. Describe each frame's body position, load, contacting surfaces and camera. Ask for the same person, outfit, lighting and floor plane across frames. Retain the best source and record how it was made.
4. **With manipulation tools.** Prefer coherent source frames and the isolated equipment. Match camera, outfit, light and scale before compositing. Keep correct joints and occlusions. Use masking only if edges stay clean. Avoid changing mechanics by rotating a cut-out limb or attaching a grip from a different view. If the tools or assets cannot meet the specification, identify the missing angle, transition or equipment and leave the guide pending.
5. Apply the checklist at original and app display size. Compare against the benchmark and mechanically relevant production art. Record the source references, creation method and any movement or visual gaps. Submit the candidate for the current artwork acceptance checkpoint.
6. After approval, export the WebP. Follow existing guide resource filenames and Android and shared/iOS resource mapping. Keep meaningful alt text and frame captions aligned with the guide. Record dimensions, byte size, SHA-256, origin and licence in the [production provenance file](../asset-provenance.json). Run the artwork audit and asset checks listed in the [catalogue README](../README.md). Keep this kit and lossless masters out of runtime resources.

## Acceptance checklist

- [ ] Athlete identity, proportions, outfit, shoes and hair are consistent across frames.
- [ ] Limbs, fingers and joints are anatomically credible. Contact, range, grip, balance and load path match the exercise.
- [ ] Equipment and attachment points match the movement, and scale and perspective agree with the athlete.
- [ ] Camera, framing, background, palette, rendering and shadows match the benchmark. Actions and supports remain readable at app size.
- [ ] Check for cropped extremities, ghost limbs, seams, halos, muddled grips and background contamination at 100%.
- [ ] Format, dimensions, compression, truthful alt text and provenance follow existing production rules.

## Dry run

These hypothetical cases test asset retrieval and identify which frames still need artwork.

| Hypothetical guide | Retrieve and use | Gap |
| --- | --- | --- |
| Paused single-leg squat | Search **single leg**, **balance** and **pistol squat**. Use [standing three-quarter](athlete-views/standing-three-quarter.png) for identity, [knee raise](poses/single-leg-knee-raise.png) for balance and [single-leg squat](poses/single-leg-squat.png) for the lowered silhouette. Match both frames to one side-oriented camera. | The knee raise does not show a straight free leg at the start. The squat's free heel is close to the floor. A mechanically correct matched pair needs generation or another suitable source. |
| Tall-kneeling neutral-grip dumbbell press | Search **tall kneeling**, **overhead press** and **neutral grip**. Retrieve the [start](poses/tall-kneeling-press-start.png) and [finish](poses/tall-kneeling-press-finish.png) plus the [thumbs-up grip study](poses/dumbbell-curl-neutral.png). Use the approved [dumbbell curl](../../../app/src/main/res/drawable-nodpi/guide_dumbbell_curl.webp) to check load readability. | The kneeling pair does not prove a neutral grip throughout. Match load height and knee placement, then check wrist orientation and elbow path at full size. |
| Quadruped opposite-arm-and-leg reach | Search **quadruped**, **forward reach** and **floor**. Retrieve the [hands-and-knees base](poses/quadruped.png), [forward reach](poses/standing-forward-reach.png) and the [bear plank](../../../app/src/main/res/drawable-nodpi/guide_bear_plank.webp) for contact and framing. | The kit lacks a one-arm, one-knee balance pose. A dedicated frame must show the opposite arm and leg extended, level pelvis and correct supports. A limb cut-out cannot establish that position. |

Further gaps include close-up left and right grip pairs, alternate rear and side views in loaded positions, and specialist machines and attachments. Review mechanics and obtain acceptance per finished guide.
