# Exercise Wiki 0.43 · illustration handover

**Next checkpoint:** [Educational audit and Claude handover](EDUCATION.md) · [516 guides](education.tsv) · [Seven proposals](PROPOSALS.md). The artwork threshold has been reached on the broader historical scope. Await owner approval. No new-exercise art prepared.

Development-only candidates against 0.42.0-test1 / 60, main 66eb5050610879eea705354742500fc54f3091a3. No production files changed.

![Left is the original and right is the correction. Upper row removes the second overhead weight. Lower row shows a forearm plank turning into a dip.](comparison.webp)

| Guide | Original | Candidate | Difference |
| --- | ---: | ---: | ---: |
| C1-30 · [before](../../../app/src/main/res/drawable-nodpi/guide_overhead_dumbbell_lunge.webp) · [after](assets/guide_overhead_dumbbell_lunge.webp) | 36,706 | 31,628 | −5,078 |
| Plank hip dip · [before](../../../app/src/main/res/drawable-nodpi/guide_plank_hip_dip.webp) · [after](assets/guide_plank_hip_dip.webp) | 13,768 | 45,918 | +32,150 |
| Total bytes | 50,474 | 77,546 | +27,072 |

No package change in this draft. Expect about 26.4 KiB extra per package using both shared replacements before archive overhead. No APK or IPA measured.

## Findings in priority order

1. **Confirmed equipment conflict.** [Campaign 001 C1-30](../../assurance/campaign-001/FINDINGS.md#c1-30-overhead-dumbbell-lunge-shows-two-dumbbells), CatalogueAdditions024 and GuidesNew024B prescribe a single weight. The two horizontal hex ends now belong to one handle in one closed hand per pose. The empty hand rests on the hip. From hip width step backwards, lower the rear knee with heel up and drive through the front foot to return. Stack wrist, elbow and shoulder, brace without rib flare. Count per leg and change arms between sets. Hand orientation, hip hand placement and choice of stepping leg are illustrative. The kettlebell alternative remains valid. Quadriceps and gluteus maximus primary, anterior deltoid, triceps, obliques and gluteus medius supporting. No map change.
2. **Confirmed instructional omission.** FocusedCatalogueAdditions asks for rotation in its single caption. GuidesCore specifies lowering one hip through controlled rotation. The old 506 × 335 frame only teaches setup. The replacement shows a small turn from centre, feet pivoting together with both forearms supported and shoulders steady. Return through centre and alternate. No need to touch the floor. Obliques primary, rectus abdominis and anterior deltoid supporting.
3. **Five potential reading issues.** See [instructional recommendations](PANELS.md). Check whether readers identify opposite leads and the direction of the turn before commissioning redraws. These are not confirmed movement errors. No unresolved prescription question prevents either correction.
4. **30 retained after visual inspection.** [Register](review.tsv) has exact filenames and checksums for all 541 guides. Fresh sample of 37 includes all eight Campaign flags, four earlier movement replacements, later variants, assisted support, band, mobility, loaded and specialist equipment. Other 504 entries carry forward [Campaign evidence](../../assurance/campaign-001/data/illustration-review.csv) with integrity checks only. 539 unchanged if integrated. Assisted pull-up and dip search aliases do not supply standalone assisted art. [Missing movements and questions](../../assurance/MISSING_EXERCISES.md) are reconciled in the linked register.

## Provisional visual QA

| Candidate | Anatomy /25 | Rendering /20 | Consistency /20 | Mechanics /20 | Identity /10 | Composition /5 | Total |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Lunge | 23 | 19 | 19 | 19 | 10 | 5 | 95 |
| Hip dip | 23 | 19 | 19 | 18 | 9 | 4 | 92 |

Author review only. Both exceed 90 overall and meet 80% per criterion. Used the [kit](../reference-library/README.md), both athlete sheets, Bulgarian split squat and 7B2 side-view specification. OpenAI ImageGen edited the original lunge and used the benchmark for the dip. [Lunge master](source/lunge.png) and [dip master](source/dip.png) are native 1536 × 1024 PNG. Inspected masters, decoded 1200 × 800 WebP quality 84 and 328 × 219 comparison tiles. Grip, elbow alignment, foot contact, arrow direction, silhouette and scale checked. Side view limits stance width judgement. Rear oblique view shows waistband and sole rotation but partly obscures the far elbow. Use captions for the unpictured return. Mobile file previews only, no app-render claims.

## Claude integration after independent review

1. Check the current resource hashes against review.tsv. If the guide changed, reconcile before overwriting. Check both resource names for new shared consumers. Only the two intended references were found in the baseline strength module.
2. Replace the matching files in app/src/main/res/drawable-nodpi/ with the approved files in assets/. Keep names and IDs. Use the same lookup for workout and Wiki on both platforms. Do not add a second drawable, map or Wiki copy.
3. Replace exactly the corresponding objects by file path in docs/exercise-artwork/asset-provenance.json using [replacements.json](replacements.json). Preserve all other entries and record actual approval details. Keep this folder outside packaging.
4. Keep the existing lunge captions. For the dip, pair “Brace on both forearms with feet together” with “Turn one hip down, return through centre and alternate”. Suggested description — “From a level forearm plank, the athlete rolls both feet together as one hip lowers and the shoulders stay square.” Check caption count, description and both app surfaces during integration. No changes to prescriptions or counting.
5. Run `python3 scripts/verify-guidance-assets.py`, GuideArtworkResourcesTest and applicable guide checks. Confirm card, full size, accessibility and shared resource packaging. Baseline verifier passed at 541 files / 24,129,916 bytes. Same verifier passed in an isolated simulated replacement tree at 541 / 24,156,988. No build, release or CI run requested.
