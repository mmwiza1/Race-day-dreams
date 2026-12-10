# Proposed full-resolution artwork cleanup

This is a review proposal. All listed PNGs remain in the branch. The independent review identified approximately 45 MB of below-gate masters. The manifest at 35688aef classifies 27 such files totalling 44,974,001 bytes (44.97 MB). I reviewed their painted poses, equipment and current source dependencies.

The proposal would remove 20 PNGs from the final checked-out tree, including the uncatalogued Zottman first draft, for **33,439,391 bytes (33.44 MB, 31.89 MiB)**. It preserves the WebP previews, weighted scores, historical reviews, and source files referenced by the nine corrections. Ordinary deletions would retain the files in existing Git history and save space in the checked-out tree only.

## Proposed removals

| Master under source-art | Bytes | Rationale |
| --- | ---: | --- |
| [batch-01/zottman-curl-first-draft.png](../../exercise-artwork/reference-library/source-art/batch-01/zottman-curl-first-draft.png) | 1,523,525 | Nearly identical curl grips in the two top frames. The accepted Zottman source and grip-inset evidence supersede the pose and provide more reliable hand references. |
| [batch-02/tibialis-raise.png](../../exercise-artwork/reference-library/source-art/batch-02/tibialis-raise.png) | 1,524,014 | Superseded ankle raise. The larger plate crowds the floor; the corrected native source gives the same posture cleanly. |
| [batch-07/clock-lunge.png](../../exercise-artwork/reference-library/source-art/batch-07/clock-lunge.png) | 1,524,254 | Ambiguous cropped limb diagram. Corrected footprint marks and an existing side frame cover the movement. |
| [batch-07/lunge-with-rotation.png](../../exercise-artwork/reference-library/source-art/batch-07/lunge-with-rotation.png) | 1,894,758 | Extra labels, branding and unclear torso rotation. The corrected sequence covers the pose without these issues. |
| [batch-08/box-pistol-squat.png](../../exercise-artwork/reference-library/source-art/batch-08/box-pistol-squat.png) | 1,598,479 | Mismatched support leg and apparent seated finish. The same setup is available in the accepted revision. |
| [batch-08/eccentric-pistol-squat.png](../../exercise-artwork/reference-library/source-art/batch-08/eccentric-pistol-squat.png) | 1,571,211 | Stance switches. The same positions are available with consistent support in the accepted eccentric study. |
| [batch-08/elevated-pistol-squat.png](../../exercise-artwork/reference-library/source-art/batch-08/elevated-pistol-squat.png) | 1,632,262 | Stance switches and the stance foot is centred on the platform. Superseded by the corrected native box pose. |
| [batch-08/skater-squat.png](../../exercise-artwork/reference-library/source-art/batch-08/skater-squat.png) | 1,510,927 | Support side switches. Replaced with a coherent matched reference. |
| [batch-08/weighted-pistol-squat.png](../../exercise-artwork/reference-library/source-art/batch-08/weighted-pistol-squat.png) | 1,613,679 | Mismatched support side. Corrected native art retains the comparable goblet hold. |
| [batch-10/cable-rear-delt-fly.png](../../exercise-artwork/reference-library/source-art/batch-10/cable-rear-delt-fly.png) | 1,784,786 | Disconnected cable and orphan segment. Corrected native art supplies the same tower with complete routing. |
| [batch-10/incline-machine-chest-press.png](../../exercise-artwork/reference-library/source-art/batch-10/incline-machine-chest-press.png) | 2,000,556 | Disconnected handle linkage. Clearer generic fixed-axle alternative already retained. |
| [batch-11/seated-incline-rope-pull.png](../../exercise-artwork/reference-library/source-art/batch-11/seated-incline-rope-pull.png) | 1,785,544 | Incomplete rope loop. Matched closed-loop source is available at the same angle. |
| [batch-11/standing-horizontal-rope-pull.png](../../exercise-artwork/reference-library/source-art/batch-11/standing-horizontal-rope-pull.png) | 1,615,157 | Working path stops at the hand. Matched closed-loop source is available at the same angle. |
| [batch-11/standing-incline-rope-pull.png](../../exercise-artwork/reference-library/source-art/batch-11/standing-incline-rope-pull.png) | 1,822,868 | Extra rope strand and interrupted loop. Matched closed-loop source is available at the same angle. |
| [batch-12/dumbbell-walking-lunge.png](../../exercise-artwork/reference-library/source-art/batch-12/dumbbell-walking-lunge.png) | 1,657,247 | Third foot in the step-through. The intact original stance and corrected full-resolution sources are separately retained. |
| [batch-12/jumping-lunge.png](../../exercise-artwork/reference-library/source-art/batch-12/jumping-lunge.png) | 1,650,047 | Near-duplicate jump sequence with failed leg switch. The earlier airborne source and correction cover the usable phases. |
| [batch-13/elevated-pistol-squat-revised.png](../../exercise-artwork/reference-library/source-art/batch-13/elevated-pistol-squat-revised.png) | 1,685,397 | Free heel fails to clear platform top. Corrected master preserves the same setup and stance. |
| [batch-13/elevated-pistol-squat.png](../../exercise-artwork/reference-library/source-art/batch-13/elevated-pistol-squat.png) | 1,656,198 | Wrong exercise. Existing accepted Bulgarian split squat already covers rear-foot elevation. |
| [batch-13/skater-squat.png](../../exercise-artwork/reference-library/source-art/batch-13/skater-squat.png) | 1,538,404 | Another inconsistent support-side sequence. Accepted revision gives the same setup. |
| [batch-15/incline-machine-chest-press.png](../../exercise-artwork/reference-library/source-art/batch-15/incline-machine-chest-press.png) | 1,850,078 | Morphing linkage. The accepted fixed-axle plate-loaded sequence is clearer. |

## Below-gate masters to keep

| Master under source-art | Bytes | Reuse value |
| --- | ---: | --- |
| [batch-05/dumbbell-walking-lunge.png](../../exercise-artwork/reference-library/source-art/batch-05/dumbbell-walking-lunge.png) | 1,695,868 | The clean standing frame is used in the corrected guide. |
| [batch-07/jumping-lunge.png](../../exercise-artwork/reference-library/source-art/batch-07/jumping-lunge.png) | 1,631,767 | A coherent airborne frame and the take-off remain useful to reproduce the previous or corrected guide. |
| [batch-07/medicine-ball-rotational-lunge.png](../../exercise-artwork/reference-library/source-art/batch-07/medicine-ball-rotational-lunge.png) | 1,635,781 | Rear-foot-elevated split stance holding a ball is a distinct pose. Reference only for that setup. |
| [batch-08/counterbalance-pistol-squat.png](../../exercise-artwork/reference-library/source-art/batch-08/counterbalance-pistol-squat.png) | 1,702,377 | The deep free-leg frame with plate held out front is a useful independent load-bearing reference. |
| [batch-10/kettlebell-tandem-around-the-body-pass.png](../../exercise-artwork/reference-library/source-art/batch-10/kettlebell-tandem-around-the-body-pass.png) | 1,667,903 | Elevated front-side view shows the low carry and stance on consistent shoe and torso orientation. The hand exchange remains unverified in this source. |
| [batch-15/kettlebell-tandem-around-the-body-pass.png](../../exercise-artwork/reference-library/source-art/batch-15/kettlebell-tandem-around-the-body-pass.png) | 1,662,610 | Source of the earlier full-body stance inset and an alternate behind-hip handover study. The centre shoe orientation is unreliable. |
| [batch-16/incline-machine-chest-press.png](../../exercise-artwork/reference-library/source-art/batch-16/incline-machine-chest-press.png) | 1,763,207 | Conditioning source of the accepted plate-loaded incline press. Retain the provenance dependency. |
| [batch-17/dumbbell-walking-lunge-lowered-frame.png](../../exercise-artwork/reference-library/source-art/batch-17/dumbbell-walking-lunge-lowered-frame.png) | 1,298,622 | Coherent near-leading loaded stance, complementary to the retained far-leading lunge. Reference only. |

The [bird dog pair](../../exercise-artwork/reference-library/source-art/batch-01/bird-dog-pair.png) is catalogued for visual reference and generation conditioning. Its neutral quadruped and contralateral reach are useful at native resolution. Review camera scale and posture separately before extracting either phase. The current app guide remains the production reference.

If approved, remove the proposed PNGs and their live manifest entries with a normal commit. Retain below-gate scores and compact review sheets. Update direct native-source links to the archival commit when needed, and verify that every preserved current source still resolves.
