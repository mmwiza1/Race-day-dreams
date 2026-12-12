# Race Day Dreams exercise artwork kit

Start with the [asset manifest](assets.json) and the [creation workflow](WORKFLOW.md). Search by movement, view, grip or equipment. Paths in the manifest are relative to this folder. The kit is development-only. Finished guides require their own movement and visual review before integration.

| Collection | What to retrieve |
| --- | --- |
| Original sheets | [Accepted athlete sheet](athlete-reference-sheet.png) for identity and turnaround. [Companion movement sheet](athlete-movement-reference-sheet.png) for reach, grip, floor and unilateral poses. Both are unscaled original PNGs. |
| [Athlete views](athlete-views/) | Front, right profile, rear and front three-quarter standing views. |
| [Poses](poses/) | Standing reaches, single-leg stances, squat, seated and kneeling positions, floor poses, three curl grips and both tall-kneeling press positions. |
| [Body components](body-components/) | Open palm and closed dumbbell grip studies. The enlarged hands have their own scale. |
| [Equipment](equipment/) | Flat bench, hex dumbbell and kettlebell. Opaque studies retain the floor shadow. Alpha copies can be placed directly when perspective and scale match. |
| Accepted production artwork | Manifest entries link to the original WebP files. The [Bulgarian split squat](../../../app/src/main/res/drawable-nodpi/guide_bulgarian_split_squat.webp) is the primary style benchmark. |

Manifest reuse tags describe how to use each file. Use **visual-reference** to inspect an asset, **image-conditioning** to supply it to a generator, and **direct-compositing** for the isolated alpha equipment. **Crop-source** identifies the master sheets, and **production-comparison** identifies artwork to compare with the finished guide. Athlete, pose and hand crops preserve native source pixels and their blue backgrounds. Pose scales vary. Enlarging a crop cannot restore detail. The individual poses require movement review before instructional reuse.

[Generated native source batches](source-art/) add matched full-body and floor studies with measured subject extents in the manifest. A native source candidate can support image conditioning and whole-frame extraction. Its review status stays pending until owner approval. Find the weighted reviews and current backlog in the [artwork review](../../strength-mobility-0.24/artwork-review/README.md).

[Three dry runs](WORKFLOW.md#dry-run) show how to retrieve references and identify gaps without generating a guide.
