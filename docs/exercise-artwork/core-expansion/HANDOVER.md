# Core exercise and equipment preparation

[Candidate register](candidate-register.json) · [Audit dispositions](audit.tsv) · [Owner clarification](OWNER_QUESTIONS.md) · [Weighted Push-Up and SkiErg](ENHANCEMENTS.md) · [Artwork review and contact sheets](REVIEW.md)

## Owner review

The preparation package is ready for visual review in draft PR #87. It contains 49 proposed catalogue additions with written guides and anatomical mappings. The expansion adds 44 WebP guides, bringing the PR total to 51 new images, including three equipment configurations. The dynamic plank and slam reuse production art. The review index records individual assessments, file sizes and full-resolution and card-size comparisons. All ratings are provisional pending owner approval.

Owner definitions resolved in [batch I](OWNER_QUESTIONS.md). Read the raise bottom to top. The middle press frame shows continuous overlap. Local validation covered IDs, manifest associations, artwork dimensions, file types and duplicate image hashes. Application builds and CI were outside this development-only checkpoint.

## Baseline and deduplication

Main `c5d11637f540b52052123b40279abbf38f729169` and draft PR #87 starting at `e94e578cd73ea32a0719fe8c8b106df70a1a8246`. Catalogue IDs, guides, aliases, equipment and existing art were checked at that base. A recheck against main at `07faa84690be882d176245a09efa91dcdd110329` found no intervening catalogue, guide, equipment, measurement, anatomy or artwork changes that affect the dispositions. The register covers 53 owner candidates, the five 0.28 proposals, and two earlier enhancement items and four gym follow-ups. The 0.28 proposal names come from [policy decision 9](../../strength-intelligence-0.28/POLICY_DECISIONS.md), where the bodyweight catalogue was deferred. Bench or chair dip already has `bench-dip`. Pike push-up, secure fixed-support row, counter triceps extension and isometric towel curl are proposed. The towel-row alternative remains outside the proposal until a safe standardised support is established. The result is 49 proposed distinct entries including Group A, zero unresolved definitions and five existing configuration or measurement enhancements. Entries already adequately covered retain all IDs and semantics. Existing equipment and guide changes are proposals.

Group A's source assets and review are in the [previous batch](../variant-review/README.md). Continue to preserve them. All new artwork in this folder is development-only and any author review is provisional pending owner review.

## Coverage

| Purpose | Current anchors | Prepared breadth and preferred regressions |
| --- | --- | --- |
| Anti-extension | Dead Bug, heel taps, forearm plank, kneeling ab wheel | Short lever ball rollout and walkout, then long-lever plank, body saw or hollow rocks. Reserve standing wheel and balls with moving supports for demonstrated control. |
| Anti-rotation | Band or cable Pallof, bird dog, plank shoulder taps | Half-kneeling Pallof improves base variety. Overhead reach, plank drag and hovering bear taps increase shoulder and rotational control demands. |
| Anti-lateral flexion | Side plank and suitcase carry | Keep short assisted holds for beginners. Top-leg raises and star holds add hip abduction. Side bends are measured lateral flexion, distinct from resisting it. |
| Trunk flexion | Floor Crunch, Reverse Crunch, Cable Crunch | Toe reach and chest-held plate crunch add angle or load while preserving distinct histories, as appropriate. Side V-up combines lateral curl and hip flexion. |
| Trunk rotation | Russian Twist, mobility windshield wipers | Add short-range airborne-knee wipers, controlled cable diagonal patterns and side-plank reach. No automatic ballistic rotation. |
| Hip flexion with control | Hanging Knee Raise, Hanging Leg Raise, Toes-to-Bar | Seated knee tucks and tuck-to-full L-sit. Distinguish horizontal scissors from vertical flutter. Hanging rotation and full L-sit remain grip or shoulder-limited. |
| Posterior trunk endurance | Bird Dog and 45-degree Back Extension | Floor chest lift and prone diagonal raises require little equipment. Horizontal Sorensen hold requires purpose-built secured support. Reverse Hyperextension is hip-dominant and stays separate. |
| Integrated stability | Bear Plank, Bear Crawl, unilateral presses | Add lateral crawl and ball knee tucks. Do not assign a loaded work metric to bodyweight travel or unstable support. |

Beginners and home users have accessible floor, wall, band and short-lever options. For running, favour low-demand trunk control near demanding runs and defer long-lever hip-flexor work if form is limited. For bouldering, account for the grip and shoulder overlap of hanging work, L-sits and unstable planks rather than simply counting core sets. Intermediate gym users have cable and ball progressions if equipment and space are explicit. Advanced gym movements remain optional and manual until competence is demonstrated. Bands use recorded settings without inferred mass. A low-impact **seated suitcase hold** is a possible future gap for users who cannot perform loaded walking or a forearm side plank. Define its seat and loading geometry before proposing an ID. Existing standing holds and carries should remain first-line options where appropriate.

## Integration boundary

- Audit aliases for uniqueness and keep historical IDs, measurement profiles and set basis. Append new identities only after owner visual approval. Each guide has setup, ordered steps, breathing, error cues, safety and progression. Use actual `ExerciseConventions.Count`, load basis and the shared configuration field. Configuration-specific logging for loaded versus unloaded crunch requires a verified measurement design before integration.
- Maps use the 23 existing fine-region IDs with bilateral display for alternating full sets. Repetitions or time can still be per side. The current map side filter applies to the whole view, so it cannot represent region-specific diagonal highlights. The guide and artwork should name the working diagonal instead of altering geometry.
- Store these as provisional roles. Core maps are intended involvement rather than measured activation, strength stimulus or recovery. Keep PB comparisons, weighted volume, 1RM and generation conservative per register. Add explicit catalogue eligibility decisions and test beginner, experience, equipment and clearance limits. Keep high-grip/shoulder work out of automatic plans pending competence design.
- Before integrating, test old backups and new configuration round trips, aliases, search/filtering, preserved exercise identities, unit and side counting, analytics exclusions, platform guide associations, actual rendered card and detail view, and package contents. These docs and source PNGs must stay out of packaging. Android and iOS use the same production drawable source, so the sum of new guide WebP bytes is a first-order byte estimate for both distributions. ZIP entries and resource tables can shift the actual deltas.
- Open review only in PR #87. Keep the 0.30 branch, release configuration and production resources untouched.

## Batch J · 23 December 2026

Compared main `057b7f1777c81f8b2af30b2afe33634110eee72d` (catalogue, conventions, guide and classification files), PR #87 through `db5fefb8af02f5ec62e7d5c1283b052093ae42f9` and PR #91 register `f3fd492b905fb97d91f048b2af236961ff317b5d`. See rows 61–64 and [review](REVIEW.md#gym-follow-up).

- Reserve `single-arm-kettlebell-gorilla-row` for a square wide stance, a single bell between the feet and no hand support. Keep staggered dumbbell, bench bird dog and supported rows separate.
- Reserve `v-up` for simultaneous bilateral long-leg flexion from supine. Side V-Up uses lateral flexion. Alternating reaches, static V holds and bent-knee tuck-ups must stay out of the alias list.
- Keep both existing IDs in [enhancements](ENHANCEMENTS.md#gym-follow-up). The bridge artwork suffix identifies a configuration only. The #91 rotational slam uses a different force direction.
- All new choices are manual Gym Now candidates after integration. Keep out of automatic strength plans until equipment, skill and recovery checks pass. For EACH_SIDE sets record the matched count per side and one implement mass once. Never double the entered mass. Do not infer symmetry from partial sets. Exercise maps show involvement, not strength volume.
- Claude should independently review the three pairs of poses, test configuration-specific guide selection, search aliases, set editing, historical records and backup round trips before integration. No programme or production changes here.
