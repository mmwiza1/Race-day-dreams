# Seven approved movement illustrations · Claude review

[Wiki copy and maps](../PROPOSALS.md) · [Missing requests](../../../assurance/MISSING_EXERCISES.md) · [516-guide priority register](../education.tsv) · [Asset manifest](additions.json) · [Five native masters](source/)

Prepared against main 557bef23fcc1d0d4f4ff06fd424dc9b1360a64e7. Six proposed identities and one additional configuration. Owner approval covers preparation. Independent review and integration remain outstanding.

![Mobile proofs in table order, two columns, final row left only](mobile.png)

## Author review

Reviewed decoded 1200 × 800 exports and 328 × 219 cards against the Bulgarian split squat benchmark and reference sheets. Each linked image is the full export. Scores in order are anatomy /25, rendering /20, consistency /20, mechanics /20, athlete /10 and composition /5. Pass requires 90 overall and 80% in each. These are visual estimates. Mobile proofs simulate sizing outside the app.

| Full guide and proposed accessible description | Phase captions in reading order | Scores | Bytes | Independent check |
|---|---|---|---:|---|
| [1 · One bell held at chest with a purple loop below both knees](assets/guide_banded_kettlebell_goblet_squat.webp) | Hold the horns close → Squat with knees tracking toes | 24/19/19/19/9/5 = 95 | 36,754 | Raised loop from first draft. Both shins visible at card size. Depth is illustrative. |
| [3 · Bar on upper back as rear knee lowers in a fixed stance](assets/guide_barbell_split_squat.webp) | Establish the split → Lower on two tracks | 23/19/18/18/10/5 = 93 | 46,688 | Both plates and rear toes visible. Small apparent stride variation. Cue stationary feet. Rack setup outside frame. |
| [6 · Two bells rise together into a shoulder rack](assets/guide_double_kettlebell_clean.webp) | Grip both → Drive hips → Receive softly | 24/18/19/18/9/5 = 93 | 47,140 | Two handles readable. Explain insertion in words between extension and rack. |
| [7 · Two bells swing from low between the legs to chest height](assets/guide_double_kettlebell_swing.webp) | Hinge → Drive → Let both float | 24/18/19/19/9/5 = 94 | 50,004 | Both loads visible even where handles overlap. Long arms distinguish float from clean. |
| [5 · One hand raises the free sleeve through a shoulder catch and angled press](assets/guide_landmine_clean_press.webp) | Grip low → Clean to shoulder → Press along arc → Return to shoulder | 23/19/18/18/9/4 = 91 | 37,876 | Read across each row. Pivot visible four times. Smallest hand detail on mobile, inspect grip full size. |
| [4 · Plate edge taps the floor then rises continuously overhead](assets/guide_plate_squat_thrust.webp) | Tap between feet → Drive past chest → Finish tall | 24/19/19/19/9/5 = 95 | 49,756 | Both hands clear of rim contact. Middle frame is in motion. Preserve overhead margin. |
| [2 · One palm on a high box while the other arm rows a dumbbell](assets/guide_three_point_supported_dumbbell_row.webp) | Brace and reach down → Draw elbow back | 23/19/19/19/9/5 = 94 | 52,604 | Raised box for standing chest-height setup. Slight stagger chosen for visibility. Both shoes grounded. Confirm stability in setup text. |

[Prior review](../../../catalogue-progress-0.31.1/artwork-review.tsv) rows 124 and 125 scored 95 each. Both SHA-256 values match. [Original sheet](https://github.com/mmwiza1/Race-day-dreams/blob/f3fd492b905fb97d91f048b2af236961ff317b5d/docs/exercise-artwork/functional-conditioning/source/bells-169f.png) used upper-right and lower-left 768 × 512 crops respectively. Retain the accepted exports without another resample. Five new ImageGen masters are 1536 × 1024, downsampled to WebP quality 84.

Row 169 scored 77. The previous three adjacent poses cropped one pivot, hid another behind a foot and changed bar length. Four separate side views leave space for the complete implement. Approximate disc-centre to hinge-centre distances in export pixels are 375, 382, 377 and 382. The framing shifts slightly between views. Treat the pivot as bolted throughout and keep the stance fixed. The new figure shows a low suspended pickup. Set the sleeve on a suitable low support if required to attain that position.

## Identity and history checks for Claude

In the strength package compare ExerciseMetadataCatalog, ExerciseConventions.count, ExerciseConfigurations.Configuration and StrengthSetFacts in StrengthSetFacts.kt. Configuration selects implement count, instructions, image and load basis. Count defaults come from the exercise ID and metadata. An explicit set count takes precedence. Existing overhead march and clean and jerk illustrate implement selection.

* **Double clean gets double-kettlebell-clean.** The one-bell clean is UNILATERAL and EACH_SIDE. The paired catch requires simultaneous turnover, wider clearance, two matching bells and bilateral rack proficiency. Use POWER, HINGE, TECHNICAL, STANDARD and EACH_IMPLEMENT ×2. Keep single clean progress separate. A selector alone leaves the unilateral default and can double reps again. Do not append a jerk.
* **Double swing uses kettlebell-swing / double-kettlebell.** Both versions use STANDARD, hip drive and a chest-height float. Two independent grips, wider clearance and new spacing cues need a distinct guide and progression within that selector. Keep existing one-bell artwork for single-kettlebell ×1. Use EACH_IMPLEMENT ×2 for the pair. Require paired experience and equipment before offering it. No global double-swing alias that silently selects one bell. This refines 15A while preserving its record separation.
* **Release gate.** effectiveLoadBasis currently falls back to AS_RECORDED for an unmatched configuration on a configured exercise. Before enabling swing options, preserve historical null swing load semantics and verify old volume and PB results against baseline. Keep unknown labels intact and separate. Never backfill or silently remap sets. If preservation cannot be demonstrated, defer enabling the selector. Keep existing singleImplement membership for one-bell fallback. Require explicit choices on new sets.
* **Accounting fixtures.** Five simultaneous reps at 12 kg per bell should yield five reps and 24 kg per rep, 120 kg lifted. Five one-bell swings at 12 kg yield 60 kg. Five single cleans each side at 12 kg yield ten individual lifts and 120 kg. Equal volume confers no PB equivalence. Compare only within matching exercise, configuration and conventions. Verify edits, restore, drop sets and progression separately.

ExerciseCatalog.legacyDuplicates retains five historical keys. Both lunge and forward-lunge resolve to barbell-lunge for new selection, dumbbell-lunge to reverse-lunge, row to barbell-row and calf-raise to standing-calf-raise. Preserve each original ID so sessions, records, restored backups, programmes and drafts still resolve. Keep historyIds grouping and the in-use selection exception. Never rewrite old records or expose the hidden keys as extra new movements. The supported row and fixed split squat are separate from these redirects.

## Integration sequence

1. Independently score the linked files and check instructions, map sides, aliases and equipment against current main. Keep unclear requests in the register. Use the existing educational audit for editorial order.
2. In the integration branch only, copy approved WebPs once to the paths in additions.json. Append those objects to docs/exercise-artwork/asset-provenance.json. Apply the [earlier two replacements](../README.md) separately by path. Exclude all proofs, masters and notes from packaging.
3. Bind guide numbers to the matching numbered specifications via ExerciseCatalog, metadata, ExerciseInstructionCatalog, MuscleTargets and TechniqueIllustrations. Use the linked descriptions and captions. Put guide 7 on the paired configuration only. Share each resource across workout and Wiki. Ensure single-implement accounting for guides 1 and 2 and total bar or plate accounting for 3–5. Keep technical lifts manual. Preserve existing programmes.
4. Verify guide lookup, equipment filtering, historical fixtures above, map descriptions and actual mobile rendering in both surfaces. Run python3 scripts/verify-guidance-assets.py after integration. No application tests or CI run here.

Current package impact zero. Estimated extra payload for these seven is 320,822 bytes (313.3 KiB) before packaging overhead. Including both earlier corrections gives +347,894 bytes. Repository verifier passed on baseline (541 files, 24,129,916 bytes) and isolated simulation (548 files, 24,477,810 bytes). APK delta remains unmeasured.
