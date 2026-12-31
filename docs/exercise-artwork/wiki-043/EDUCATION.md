# Wiki education review · handover to Claude

[Prioritised 516-row register](education.tsv) · [Seven proposals](PROPOSALS.md) · [Reconciled requests](../../assurance/MISSING_EXERCISES.md) · [Visual evidence](review.tsv) · [Panel proposals](PANELS.md)

Scope is published 0.42.0-test1 build 60. Main 557bef2 adds closeout documentation since the draft base, with no change to the strength sources or assets. Retain the five hidden IDs for older sessions. **Seven gaps under 15A identity rules, artwork on hold.** Confirm the batch and whether the two paired lifts remain separate identities before any commission. No code, drawables, programme behaviour or production metadata changed.

## What was measured

Offline source scan of every guide call in the 13 Guides families, CatalogueAdditions025, MobilityCatalogue025, PreparationCatalogue026, CatalogueCore0311 and CatalogueFunctional0311 under sharedDomain/src/commonMain/kotlin/org/racedaydreams/domain/strength. Balanced argument extraction with quoted strings, shared breathing and text constants, list references and named stretch arguments resolved. Rows identify file and line. Word counts split on whitespace across the eight ExerciseInstructions fields, including safety when present.

The ID set matched [the earlier inventory](../../post-0.35-comprehensive-product-audit/data/exercise-catalogue.tsv) exactly. Word totals matched on 515 rows. Suitcase march now names both implements (98 vs 96 words). Prior artwork keys all resolve to current WebPs. These keys and suitability labels are a baseline join, not a new runtime export of every configuration. Technical priority uses that earlier suitability field. All 516 had nonempty overview, equipment description, setup, steps, cues, mistakes and breathing. **Presence does not establish teaching quality.** No universal word minimum for the Wiki.

| Queue | Rows | Rule and next action |
| --- | ---: | --- |
| P1 | 51 | The two artwork corrections, pull-up, dip, clean and jerk, banded pause squat and suitcase march, plus technical rows with setup, errors, brace or noSafety signals. Check safety, force direction, supports and load semantics first. |
| P2 | 214 | Remaining compact, setup, cues, errors, repeat or stockSafety hits. Pair mistakes with fixes and check setup against equipment. |
| P3 | 246 | Remaining selectable guides. Review benefits, easier and harder options by family before expanding concise copy. |
| legacy | 5 | lunge, forward-lunge, dumbbell-lunge, row and calf-raise. Resolve educational copy via ExerciseCatalog.legacyDuplicateOf where appropriate. Preserve original IDs and history. |

Automated signals overlap. They route a human review, never a defect count or score.

- **compact** 33 below 100 words. **setup** 38 below 12 setup words. **cues** 92 and **errors** 76 below 10 words in the respective combined list. A short drill can pass unchanged.
- **repeat** 28 with an exact setup, full cue list or full mistake list repeated in another guide after joining list items. **stockSafety** 72 with identical safety text in at least five guides. **noSafety** 216 with optional safety absent. Check whether risk is already addressed in steps.
- **brace** 26 technical guides without brac, trunk, core, ribs or abdomin in the copy. A short rope skip needs different guidance from a loaded dip. Shared breathing is intentional. The most common wording occurs 134 times. breath_uses and safety_uses give the frequency of each exact phrase.
- **repair** 435 mistake lists lacking common corrective signals such as “if”, “instead”, “try”, “reduce”, “use”, “keep”, “avoid”, “rather than”, “slow down”, “reset” or “correct”. A cue elsewhere may already solve it. Even “avoid” alone does not teach a remedy.
- **benefit** 287 overviews without purpose markers such as training, strength, practice, balance, control, mobility or resistance. **easier** 441 and **harder** 483 without common scaling terms in the eight fields (lighter, shorter, reduce, start with, simpler, heavier, progress, increase and related words). These probes miss synonyms and may match unrelated wording. They exclude coaching and substitution logic. The current schema has no dedicated how-to-scale or benefits fields.
- Map columns record source expressions, including local constants. Primary and supporting sets checked for overlap after expanding local sets. No overlap detected. Five rows with no visible region use an explicit deep note. Preserve the wording for toe-yoga, short-foot-exercise, plantar-fascia-stretch, chin-tuck and levator-scapulae-stretch. Do not invent a coloured region for fascia or equate stretched muscles with strength stimulus. No confirmed primary-map mismatch in the sample. Semantic agreement for every image and map remains unverified.

## Manual findings

22 selected text reviews, marked yes in the register. Compared the first 19 with current thumbnail artwork and mapped targets. The final three below are additional text checks prompted by the brace signal. This supplements the prior 37-image review and does not imply 516 visual approvals.

| Guide or family | Observation and requested action |
| --- | --- |
| overhead-dumbbell-lunge, plank-hip-dip | Confirmed visual discrepancies. Use the existing PR candidates after approval. Keep the one-arm stack and show rotation through centre, respectively. No change to muscle roles. |
| pull-up, dip | Base setup and pictures show unassisted support. Explain how to check the band or machine, mount and exit according to its instructions, and distinguish help from extra weight. Do not suggest an unreviewed band attachment. |
| clean-jerk | Strong existing coaching warning and recovery sequence. Replace an isolated “dipping forwards” error with a response such as resetting at the shoulders, reducing load and rehearsing a vertical dip under supervision. |
| banded-pause-squat | Two mistakes repeat bouncing. Keep one and explain what to do if the loop rolls or knees are forced out. Distinguish above-knee pause from the proposed below-knee bell exercise. |
| suitcase-march, overhead-march | One uses time per holding side and the other counts knee raises per side. Suitcase breathing says “as you walk” although the movement stays in place. Cue short breaths while marching and reduce knee height if leaning. Overhead setup should surface selected grip and lowering instructions. |
| anchored-band-flutter-kick | Low anchor, recoil warning and straight-arm tension are informative. Keep these. Do not imply the unknown board drill uses this setup. |
| plate-squat-to-press | Steps explicitly finish standing before the press. Retain this distinction in the overview and contrast the proposed continuous ground-tap drive. |
| plank-dumbbell-pull-through | Setup and mat-level drag are clear. Pair “lifting into a row” with lighter load, planted-hand pressure and a level pelvis. Reset breath before the next reach. |
| kettlebell-clean, kettlebell-swing | Single-bell guides distinguish rack versus float. Explain how to shorten the clean path if the bell hits the forearm and how to reset a swing driven by the arms. Preserve one-bell art. |
| chest-supported-row, machine-row | Both already establish chest contact. Keep incline support separate from machine seat and pad adjustment. Add a check for reach without lifting off the pad and a lighter-load response to shrugging. |
| close-grip-pulldown | “Set the thigh pad” needs an outcome. Explain snug contact without lifting off the seat. If rocking, lower the stack selection and pause before pulling. |
| floor-crunch | Image shows the curl, steps give its range. Replace “pulling on the neck” as the main example when arms are crossed with how to shorten the lift if the chin juts. |
| arm-circles | Simple drill already states its warm-up purpose. Prefer clear arm space and pain-free size over generic stable-surface advice. No need for heavy loading progressions. |
| back-squat | Useful example of specific preparation, bracing, safety arms and failed-rep handling. Preserve this detail in long-form copy. |
| weighted-pull-up, weighted-dip | Belt and suspended load are described. Add a pre-lift brace, still-weight check and a supported dismount. Preserve the pull-up step and shoulder-tolerated dip depth. |
| single-arm-dumbbell-thruster | “Keep hips square” and general breathing do not explain lateral resistance. Brace before descent, exhale on drive and reduce load if trunk or hips shift. |

## Recommended 0.43 editorial order

1. Use the current exercise ID, display name, aliases and selected equipment setup. Start with one sentence explaining purpose and the defining difference from the closest alternative.
2. Keep the workout guide short. Reuse ExerciseInstructionCatalog and ExerciseGuideLibrary as the source for overview, equipment, setup, steps, cues, mistakes, breathing and safety. Link existing technique variations to the relevant setup. Do not duplicate short instructions in a second catalogue.
3. In the expanded view show the same canonical image and phase captions with start, action, finish and safe reset. Explain any unpictured transition. Use MuscleTargets and its accessibleDescription, including stretched regions and deep notes. Explain why the prime movers and stabilisers matter.
4. Pair each important fault with an observable correction and a stop condition when needed. Add one easier and one harder option where useful. Distinguish same-movement scaling from another ID via ReviewedAlternatives. Explain the specific benefit without promising injury prevention or automatic progression.
5. Keep counts and measurements generated by ExerciseLoggingGuidance, ExerciseConventions, ExerciseMeasurements and the active configuration. Do not prescribe loads, hold times or programmes in static copy. Assistance, resistance and added weight must stay distinct.
6. Pilot an overhead lunge, assisted pull-up, machine row, arm circle, deep-note stretch and one technical lift. Compare the selected configuration, image, map, spoken description and recorded unit in both interfaces. Follow current assurance rules for real screen evidence. Review P1 before widening the editorial pass. No request here to implement these changes.
