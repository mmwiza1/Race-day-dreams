# The owner's brief for 0.43

Verbatim, as received on 31 December 2026.

---

Race Day Dreams 0.43 — Comprehensive Exercise Wiki

1. Authorisation and development approach

You are authorised to commence and deliver 0.43.

The current published baseline is 0.42.0-test1 / build 60.

PR #135 has been merged into main. Codex has completed the artwork and educational preparation in draft PR #136, with final reported commit c8807a33f43162caa69ae6cbc37875a7f70f6eb2.

Review the latest repository state, authoritative instructions, outstanding findings, roadmap and Codex handover before implementation.

Follow our established development approach:

- One coordinated application development PR.
- Sequential checkpoints A–K.
- Commit and push completed checkpoints.
- Maintain accurate handover documentation throughout.
- Avoid unnecessary parallel agents, repeated builds and duplicate testing.
- Reuse applicable existing evidence and compiled applications.
- Follow the existing artifact promotion and release policies.
- Complete acceptance reconciliation before merging.
- Publish one coordinated 0.43 development release.
- Do not automatically commence 0.44.

You may progress through the checkpoints without requesting routine approval. Stop for genuinely material architectural, safety, scope or exercise identity decisions that cannot be resolved from existing requirements.

2. Product vision

The Exercise Wiki must be a comprehensive educational resource, not another interface displaying the existing exercise guides.

Our fundamental distinction is:

The workout guide teaches the athlete how to perform an exercise. The Exercise Wiki teaches the athlete how, why, when and whether to perform it.

Race Day Dreams should help athletes understand:

- What an exercise develops.
- How to perform it effectively.
- Why it might be included in their programme.
- How it relates to their personal goals.
- How to make it easier or more challenging.
- How to recognise and correct common mistakes.
- What alternatives are available.
- How exercises support different sports and training objectives.

Maintain our established product philosophy:

The app recommends. The athlete decides. The plan adapts.

The Wiki must remain free, offline, account-free and independent of external AI services or paid content providers.

---

Checkpoint A — Research and educational standards

Conduct proportionate research before implementation.

A1. Exercise science

Review credible sources covering:

- Resistance training.
- Exercise technique and biomechanics.
- Muscular strength and hypertrophy.
- Muscular endurance.
- Balance and coordination.
- Joint and trunk stability.
- Mobility and flexibility.
- Unilateral training.
- Plyometrics and power.
- Cardiovascular conditioning.
- Running-specific strength training.
- Climbing-specific conditioning.
- HYROX and hybrid training.
- Exercise progression and regression.

Prioritise systematic reviews, meta-analyses, recognised professional organisations, established exercise science textbooks and relevant peer-reviewed research.

Distinguish between:

- Established evidence.
- Indirect or population-level evidence.
- Common coaching practice.
- Biomechanical reasoning.
- Exercise-specific coaching judgement.

Do not imply that every exercise has individually validated research.

Avoid unsupported claims that particular exercises prevent injuries, guarantee performance improvements, correct posture or treat medical conditions.

Do not copy proprietary exercise descriptions or illustrations.

Maintain a research and evidence register in the repository.

A2. Competitor research

Review publicly available educational approaches from relevant products and resources, including where appropriate:

- StrengthLog.
- MuscleWiki.
- ExRx.
- JEFIT.
- Hevy.
- Fitbod.
- Nike Training Club.
- Crimpd.
- Other credible exercise education resources.

Assess their approaches to:

- Exercise discovery.
- Technique explanations.
- Muscle maps.
- Training benefits.
- Alternatives.
- Progressions.
- Common mistakes.
- Equipment requirements.
- Educational usability.

Do not copy their proprietary content, branding or visual designs.

Identify useful principles and opportunities for Race Day Dreams to provide a more coherent educational experience.

A3. Codex preparation

Review the complete PR #136 handover.

Account for:

- 516 catalogue definitions.
- 511 currently selectable exercises.
- Five historical duplicate identities.
- 22 targeted manual educational reviews.
- 51 priority-one exercises.
- 214 priority-two exercises.
- 246 priority-three exercises.
- All automated educational review indicators.
- Existing and proposed artwork corrections.
- Seven prepared movement illustrations.
- Six proposed new canonical identities.
- One proposed equipment configuration.

Automated content indicators are not independently confirmed defects.

Use the findings to prioritise work, not to limit educational coverage.

Deliver an educational content standard and implementation plan before proceeding.

---

Checkpoint B — Shared educational architecture

B1. Single authoritative exercise catalogue

Retain one canonical exercise identity system.

Do not create a separate Wiki catalogue containing duplicated exercise identities, conflicting technique instructions or independent muscle classifications.

Reuse existing:

- Exercise definitions.
- Exercise identifiers.
- Aliases.
- Equipment requirements.
- Muscle maps.
- Illustrations.
- Performance measurements.
- Exercise history.
- Training classifications.

Extend the shared educational content architecture where necessary.

The concise workout guide and comprehensive Wiki should use the same authoritative underlying information, presented at different levels of detail.

B2. Educational content model

Support structured educational information covering:

- Exercise overview.
- Equipment requirements.
- Starting position.
- Equipment setup.
- Movement execution.
- Breathing and bracing.
- Helpful technique cues.
- Common mistakes.
- Specific corrections.
- Primary muscles.
- Supporting muscles.
- Primary training benefits.
- Supporting training benefits.
- Regressions.
- Progressions.
- Alternative exercises.
- Relevant sporting applications.
- Safety considerations.
- Exercise-specific measurement guidance where useful.

Not every section needs identical length or complexity.

Do not invent content simply to populate a field.

Allow genuinely inapplicable sections to be omitted without creating an incomplete or broken page.

B3. Shared implementation

Use shared models, classifications, search rules and educational content across Android and iPhone.

Avoid maintaining separate platform-specific educational databases.

Retain compatibility with existing exercise history, saved programmes, backups, goals and performance analytics.

Keep historical exercise identities readable.

Do not introduce unnecessary database migrations if static educational catalogue extensions are sufficient.

---

Checkpoint C — Comprehensive educational content

C1. Catalogue-wide coverage

Provide meaningful educational content for every selectable exercise after integration.

This is a release requirement, not an aspirational future backlog.

Codex's priority classifications determine the order and depth of review, not whether an exercise receives educational content.

Review all existing guidance and extend it where needed.

Retain accurate existing material rather than rewriting it unnecessarily.

C2. Content quality

Educational content must be:

- Exercise-specific.
- Technically accurate.
- Understandable to beginners.
- Useful to experienced athletes.
- Concise enough for mobile reading.
- Consistent with illustrations and muscle maps.
- Free from unnecessary repetition.
- Written in accessible British English.

Avoid generic advice repeatedly applied across unrelated exercises.

For example, do not rely solely on statements such as:

- Maintain good form.
- Engage your core.
- Avoid excessive weight.
- Increase the difficulty gradually.

Explain what those instructions mean for the particular exercise.

C3. Technique and common mistakes

Where relevant, explain:

- Grip and hand positioning.
- Foot positioning.
- Joint alignment.
- Range of motion.
- Controlled movement.
- Breathing.
- Bracing.
- Equipment positioning.
- Appropriate tempo.
- How to finish the movement safely.

Pair common mistakes with practical corrections.

For example, identifying knee collapse during a split squat is less useful without explaining an appropriate corrective cue, load adjustment or regression.

Do not present one rigid technique as universally appropriate where legitimate anatomical or equipment variations exist.

C4. Regressions and progressions

Provide meaningful ways to make exercises easier or harder.

Examples may include:

- Reduced load.
- Additional support.
- Reduced range of motion.
- Increased range of motion.
- Slower controlled execution.
- Longer holds.
- Increased repetitions.
- More demanding leverage.
- Unilateral variations.
- Appropriate equipment changes.

Progressions must be relevant to the exercise and training objective.

Do not automatically equate greater instability or complexity with better training.

Where a progression or regression exists in the catalogue, link to its canonical exercise identity.

C5. Quality review

Use automated checks to identify:

- Missing educational sections.
- Excessive duplication.
- Invalid exercise references.
- Unsupported equipment combinations.
- Contradictory instructions.
- Unreasonable benefit classifications.
- Placeholder content.
- Missing corrections.
- Inconsistent terminology.

Supplement these checks with substantive manual review.

Review all 51 priority-one exercises and a representative selection across the remaining priority groups, equipment categories and movement types.

Expand the sample if recurring inaccuracies are discovered.

Do not claim that all exercises received independent manual review unless that actually occurred.

---

Checkpoint D — Exercise Wiki interface

D1. Navigation

Develop the comprehensive Exercise Wiki within the existing Settings structure, near Training Words.

Reuse or evolve the existing exercise library entry rather than creating competing libraries.

Do not introduce a new primary navigation tab.

Retain convenient access to concise exercise guides from:

- Live workouts.
- Programme previews.
- Historical workouts.
- Workout builders.
- Gym Now.
- Relevant progress screens.

Provide a clear route from the concise guide to the comprehensive Wiki article.

Returning from the Wiki must preserve the athlete's previous context.

D2. Wiki home

Provide a useful discovery experience containing:

- Prominent exercise search.
- Browse by training benefit.
- Browse by muscle group.
- Browse by equipment.
- Browse by movement or exercise category.
- Relevant sporting applications.
- Clear access to the complete exercise catalogue.

Avoid overwhelming users with a large collection of competing cards.

Follow the established application design standards.

D3. Exercise article

Create a consistent, readable educational article structure.

Recommended hierarchy:

1. Exercise name and overview.
2. Approved exercise illustration.
3. Primary and supporting training benefits.
4. Muscle map.
5. Equipment and setup.
6. Step-by-step execution.
7. Helpful technique tips.
8. Common mistakes and corrections.
9. Regressions and progressions.
10. Alternatives.
11. Sporting applications.
12. Relevant safety and measurement guidance.

Use expandable sections where appropriate.

The most useful information should be immediately visible without excessive scrolling.

Retain the existing muscle-map conventions, including primary and supporting regions and per-side highlighting.

Do not imply exact muscle activation percentages.

D4. Navigation between exercises

Allow users to open related exercises, alternatives, progressions and regressions directly.

Use canonical exercise references.

Avoid circular navigation traps or broken links.

Where appropriate, provide a direct route to the athlete's existing exercise history without creating duplicate analytics.

Opening an exercise article must not start a workout, change a programme or modify a goal.

D5. Accessibility

Follow existing application-wide accessibility standards.

Verify:

- Large text.
- Light and dark themes.
- Screen reader labels.
- Logical reading order.
- Touch target sizes.
- Image descriptions.
- Accessible muscle-map explanations.
- Small phones.
- Larger phones and tablets where supported.

Do not rely on colour alone to communicate primary and supporting benefits.

---

Checkpoint E — Educational search and discovery

E1. Search by desired capability

Users must be able to discover exercises based on what they want to improve, not only by exercise name.

Support meaningful searches such as:

- Improve my balance.
- Strengthen my hips.
- Improve running stability.
- Develop grip endurance.
- Improve ankle mobility.
- Strengthen my core.
- Improve shoulder stability.
- Develop explosive power.
- Improve single-leg strength.
- Strengthen my upper back.
- Improve muscular endurance.
- Improve coordination.

Implement this through structured educational classifications, verified synonyms and shared offline search logic.

Do not introduce runtime AI, external search services or an internet dependency.

E2. Training benefit taxonomy

Establish a controlled, meaningful classification of training benefits.

Include where appropriate:

- Muscular strength.
- Muscle development.
- Muscular endurance.
- Balance.
- Coordination.
- Joint stability.
- Trunk stability.
- Mobility.
- Flexibility.
- Power.
- Grip strength.
- Grip endurance.
- Cardiovascular conditioning.
- Movement control.
- Unilateral strength.
- Rotational control.
- Anti-rotation.
- Anti-extension.
- Anti-lateral flexion.

Avoid excessive overlapping classifications.

Distinguish primary from supporting benefits.

For example:

A plank may primarily develop trunk stability and muscular endurance, while balance or shoulder stability may be supporting benefits depending on the variation.

Do not classify every exercise as improving everything.

E3. Search relevance

Rank exercises according to the relevance of their verified educational classifications.

Prioritise primary benefits over incidental supporting benefits.

Respect equipment and other selected filters.

Explain why an exercise matches the user's search.

For example:

Single-leg Romanian deadlift — relevant because it challenges unilateral strength, hip control and balance.

Do not present search rankings as scientifically validated effectiveness scores.

E4. Existing exercise search

Reuse the established shared exercise search and alias architecture.

Retain:

- Verified aliases.
- British and American spelling.
- Common abbreviations.
- Singular and plural forms.
- Relevant word-order variations.
- Typographical tolerance.
- Equipment terminology.
- Personal aliases where already supported.

Do not create a second independent search implementation.

Preserve canonical exercise identity and historical records.

---

Checkpoint F — Sporting applications and exercise selection

F1. Running

Explain relevant applications to:

- Unilateral leg strength.
- Calf and ankle capacity.
- Hip control.
- Trunk stability.
- Running-related muscular endurance.
- Force production.
- General lower-body strength.

Avoid claiming that an individual exercise will automatically improve running economy, race times or prevent a particular injury.

F2. Strength training

Explain relevant applications to:

- General strength.
- Muscle development.
- Movement-specific strength.
- Supporting muscle development.
- Muscular endurance.
- Training variation.
- Progression towards specific strength goals.

F3. Bouldering and climbing

Explain relevant applications to:

- Grip strength and endurance.
- Pulling strength.
- Shoulder control.
- Trunk tension.
- Hip mobility.
- Movement control.
- General conditioning.

Distinguish climbing-specific exercises from general supporting exercises.

Include appropriate cautions for demanding finger-loading movements.

F4. HYROX and hybrid training

Explain relevant applications to:

- Repeated force production.
- Station-specific movement patterns.
- Loaded carries.
- Muscular endurance.
- Cardiovascular conditioning.
- Running under accumulated fatigue.
- General strength and conditioning.

Do not present indirect evidence as HYROX-specific scientific validation.

F5. Exercise selection

Where useful, explain when an exercise may be a suitable choice and when an alternative may be preferable.

Consider:

- Available equipment.
- Training experience.
- Desired capability.
- Movement complexity.
- Load tolerance.
- Training environment.
- Relevant sporting objectives.

Do not turn the Wiki into an automated medical assessment or diagnostic tool.

Do not change the athlete's existing programme automatically based on Wiki browsing.

---

Checkpoint G — Codex artwork and catalogue integration

G1. Independent artwork review

Independently review the artwork in PR #136.

Existing corrections:

- Overhead Dumbbell Lunge.
- Plank Hip Dip.

Prepared movements:

- Banded kettlebell goblet squat.
- Three-point supported dumbbell row.
- Barbell split squat.
- Plate squat thrust.
- Landmine clean and press.
- Double kettlebell clean.
- Double kettlebell swing.

Review against:

- Canonical exercise definitions.
- Owner technique descriptions.
- Written guidance.
- Equipment requirements.
- Muscle maps.
- Established athlete reference sheets.
- Illustration quality rubric.
- Full-resolution images.
- Mobile-size previews.

Codex's provisional scores are not independent acceptance.

Correct or return any illustration that fails review.

Do not regenerate acceptable artwork.

G2. Owner-specific exercise descriptions

Preserve the agreed descriptions.

Banded kettlebell goblet squat:

- Kettlebell held in the goblet position.
- Resistance band positioned just below the knees.

Three-point supported dumbbell row:

- Standing supported single-arm row.
- Use the documented chest-height box arrangement.
- Do not substitute a kneeling bench row or bird dog row.
- Resolve any remaining ambiguity before accepting the illustration and definition.

Plate squat thrust:

- Squat down holding a weight plate.
- Tap the plate against the ground.
- Drive upwards into a continuous overhead plate thrust.
- Distinguish from conventional bodyweight squat thrusts and burpees.

G3. Exercise identities and configurations

Review Codex's recommendation for six new canonical identities and one equipment configuration.

The double kettlebell clean may warrant a separate identity because simultaneous bilateral repetitions differ from the existing unilateral clean.

The double kettlebell swing may be represented through the existing swing identity and a dedicated two-bell configuration.

Verify this against the actual architecture.

Ensure correct:

- Equipment selection.
- Weight per implement.
- Total external load.
- Repetition counting.
- Comparable volume.
- PB eligibility.
- Historical comparisons.
- Programme generation.
- Goal tracking.
- Backup and restore.

Do not combine incompatible historical performance records.

Do not create duplicate identities simply because equipment quantities differ.

G4. Historical identities

Preserve the five historical duplicate identities and their associated workout records.

Document why they remain necessary.

Do not delete, merge or rewrite historical exercise records without a verified compatibility and migration strategy.

Calculate selectable exercise counts from the actual catalogue.

The expected total is 517 selectable exercises if all six proposed identities are accepted.

Report the actual verified count rather than assuming this figure.

G5. Outstanding candidates

Retain unresolved candidates, including:

- Cuban rotation.
- Spartan rotation.
- Resistance band flutter.
- Soldier get-ups.
- Kneeling adductor slides.
- Upward rope pulls.
- Any other outstanding candidates in the register.

Do not generate speculative exercise definitions or illustrations.

Retain the seven-confirmed-missing-exercise threshold for future artwork batches.

G6. Additional instructional panels

Review Codex's five potential instructional illustration improvements in the context of the expanded Wiki.

Determine whether additional panels would materially improve understanding.

Do not automatically commission extra illustrations for every exercise.

Keep further artwork proposals in the register unless they are necessary to correct a misleading or inaccurate existing guide.

Maintain existing asset compression and packaging standards.

---

Checkpoint H — Android backup correction

Resolve OUT-09 and the remaining user-facing component of C1-20.

The 0.42 storage implementation introduced streaming but the Android app backup button unnecessarily reloads the completed file into memory.

H1. Production correction

Ensure the finished backup is copied to the user-selected destination in bounded blocks without loading the entire file into memory.

Reuse the existing streaming architecture.

Do not introduce a competing backup implementation.

Preserve:

- Existing backup format.
- Existing 128 MB ceiling.
- Compatibility with older backups.
- Atomic restore behaviour.
- Data validation.
- Clear failure messages.
- Existing privacy protections.

H2. Production-path assurance

Test the actual application backup path, from the athlete's action through to the destination-writing operation.

A test calling only the underlying storage function is insufficient.

Use representative large histories, including approximately:

- 900 workouts.
- 1,800 workouts.
- 3,600 workouts where within the existing size limit.

Assess:

- Memory requirements.
- Successful file creation.
- Restore compatibility.
- Interrupted copying.
- Insufficient destination storage.
- Destination access failure.
- Damaged or incomplete backup files.
- Preservation of saved training data.

Distinguish desktop test memory thresholds from actual phone measurements.

H3. Remaining scalability limitations

Retain the deeper memory growth limitation and 128 MB ceiling in the outstanding findings register.

Reassess during relevant storage changes and future assurance campaigns.

Do not claim unlimited backup scalability.

Do not expand this checkpoint into a complete backup architecture rewrite unless a material correctness problem makes it necessary.

---

Checkpoint I — Outstanding visual and physical assurance

I1. Imported workout pages

Resolve OUT-08 where possible during ordinary 0.43 validation.

Capture and inspect actual rendered application screenshots of the 0.42 imported workout pages on Android and iPhone.

Include representative:

- Imported workout summary.
- Exercise enrichment.
- Relevant editing states.
- Missing measurement handling.
- Source information.
- Large-text layouts.

Use existing screenshot infrastructure and retained compiled applications where applicable.

Code-generated previews do not satisfy this requirement.

Do not commission unnecessary interactive walkthroughs solely to obtain visual evidence.

I2. Physical-device limitations

Retain all outstanding physical verification requirements, including:

- Galaxy Watch gym workout import G1–G10.
- Health Connect provider behaviour.
- Apple Health behaviour.
- GPS accuracy.
- Battery-saving and background recording.
- Timer sound and vibration.
- Physical accessibility behaviour.
- Relevant widget verification.

Do not claim these are verified through synthetic tests or emulator results.

GPS issue #54 remains an evidence-collection exercise.

Do not introduce speculative GPS fixes as part of 0.43.

I3. Other outstanding items

Retain:

- C1-09 build-tool security notices.
- Dream Route physical and iPhone visual limitations.
- Equipment-limited programme variety.
- Other outstanding findings not allocated to 0.43.

Do not silently expand the release scope.

---

Checkpoint J — Quality assurance and development efficiency

J1. Educational assurance

Verify:

- Every selectable exercise has meaningful Wiki content.
- No placeholder educational content remains.
- Primary and supporting benefits are differentiated.
- Muscle classifications remain consistent.
- Related exercise references resolve correctly.
- Progressions and regressions are meaningful.
- Search results match their stated capabilities.
- Educational claims remain proportionate to available evidence.
- Exercise instructions agree with illustrations.
- No duplicate canonical identities have been introduced unintentionally.

Report automated coverage separately from manual educational review.

J2. Representative educational scenarios

Test realistic discovery journeys, including:

- A beginner wanting to improve balance.
- A runner wanting stronger hips and better single-leg control.
- A strength athlete wanting to improve squat performance.
- A climber wanting grip endurance.
- A HYROX athlete wanting loaded-carry conditioning.
- A user training at home with resistance bands.
- A user training in a park with bodyweight equipment.
- A user wanting an easier alternative to a demanding exercise.
- A user wanting to progress a familiar exercise.
- A user searching with informal terminology or a misspelling.

Verify that results are relevant, explainable and compatible with selected equipment.

J3. Regression assurance

Protect existing functionality, including:

- Exercise search.
- Gym Now.
- Programme generation.
- Workout logging.
- Historical workout editing.
- Flexible measurements.
- PB calculations.
- Strength goals.
- Running coaching.
- HYROX.
- Bouldering.
- Imported workout enrichment.
- Backup and restore.
- Existing exercise guides.
- Muscle maps.
- Saved programmes.
- Widgets.

Do not allow educational metadata to unintentionally alter coaching decisions or performance analytics.

J4. Permanent assurance rules

Follow AGENTS.md and docs/TESTING_AND_ASSURANCE.md.

In particular:

- User-facing evidence must cover the actual production path.
- Main new pages require inspected, real application screenshots.
- Code-generated previews, rendered screenshots and interactive verification are distinct evidence types.
- Use the lowest sufficient assurance method.
- Preserve screenshot-first assurance.
- Avoid unnecessary interactive walkthroughs.
- Reuse applicable existing test evidence.
- Reuse compiled iPhone test applications where appropriate.
- Rerun only affected or missing validation.
- Never bypass genuine failures.

Do not weaken assertions or remove meaningful tests to reduce CI consumption.

J5. Visual evidence

Capture and inspect representative actual application screenshots on both platforms covering:

- Wiki home.
- Exercise search.
- Capability-based discovery.
- Exercise article.
- Muscle map and benefit classifications.
- Technique guidance.
- Common mistakes and corrections.
- Related exercises.
- Equipment filtering.
- Large text.
- Light and dark appearance.

Use a representative selection of exercises rather than requiring screenshots of every article.

Inspect the actual screenshots.

Retain useful evidence and report any limitations.

J6. Release efficiency

Use the existing risk-based CI planner and release gate.

Batch corrections before final validation where practical.

Retain build-once, verify and promote.

Do not rebuild tested artifacts solely because a merge occurred.

Record:

- Total machine minutes.
- Linux and macOS consumption.
- Separate walkthrough consumption.
- Reused evidence.
- Reused compiled applications.
- Repeated jobs and their justification.
- Publication time.
- Artifact promotion outcome.

Compare against 0.42 using equivalent categories.

Avoid a full product assurance campaign unless findings justify an earlier campaign under the permanent assurance policy.

---

Checkpoint K — Acceptance, integration and publication

K1. Acceptance reconciliation

Before merging, reconcile every requirement and checkpoint against evidence.

Classify each as:

- Completed and verified.
- Partially completed.
- Implemented but unverified.
- Not applicable, with justification.
- Explicitly owner-approved deferral.

Do not mark a requirement complete merely because its underlying component passed a test.

Do not omit requirements.

The release gate must reject forgotten or unreconciled requirements.

Material incomplete release requirements must be resolved or explicitly approved for deferral by the owner.

K2. Final acceptance conditions

0.43 must deliver:

- A comprehensive Exercise Wiki.
- Meaningful educational content for every selectable exercise.
- Shared canonical exercise identities and educational architecture.
- Capability-based exercise discovery.
- Primary and supporting training benefit classifications.
- Detailed technique guidance.
- Practical common mistakes and corrections.
- Relevant regressions, progressions and alternatives.
- Appropriate sporting applications.
- Independently approved artwork corrections.
- Verified new exercise identities and equipment configurations.
- Correct selectable exercise count.
- Android backup production-path correction.
- Representative actual Wiki screenshots on both platforms.
- Appropriate regression, storage and accessibility assurance.
- Accurate outstanding findings documentation.

Resolve C1-30 following successful artwork integration.

Update C1-20 and OUT-09 according to actual backup evidence.

Do not close deeper scalability limitations simply because the Android button is corrected.

K3. Release preparation

Update relevant:

- README.
- Release notes.
- Roadmap.
- Exercise catalogue documentation.
- Educational research register.
- Assurance documentation.
- Outstanding findings register.
- Artwork provenance.
- Missing-exercise register.
- Handover documentation.

Ensure public-facing exercise counts exclude historical non-selectable identities.

Document the educational features accurately without unsupported marketing claims.

K4. Publication

Once all mandatory gates are satisfied:

- Integrate approved PR #136 material.
- Merge the coordinated 0.43 development PR into main.
- Publish 0.43.0-test1 using the next available version code, expected to be 61.
- Promote the tested Android APK.
- Promote the tested standard unsigned iPhone IPA.
- Promote the tested experimental widget-enabled unsigned iPhone IPA.
- Retain existing signing and publication requirements.
- Verify checksums.
- Verify the Android release signature.
- Verify upgrade compatibility from 0.42.
- Verify older backup compatibility.
- Report actual package sizes and changes from 0.42.

Do not publish an unnecessary simulator application artifact.

Do not initiate a stable release.

K5. Final delivery report

Provide a comprehensive report covering:

1. Research findings and evidence limitations.
2. Educational content architecture.
3. Checkpoint completion.
4. Requirement-by-requirement reconciliation.
5. Actual selectable exercise count.
6. Educational content coverage.
7. Automated and manual educational review results.
8. Wiki functionality and navigation.
9. Capability-based search examples.
10. Sporting application coverage.
11. Artwork acceptance and corrections.
12. Exercise identity and load-accounting decisions.
13. Android backup remediation and measured results.
14. Actual application screenshots.
15. Regression and accessibility assurance.
16. Upgrade and backup compatibility.
17. Remaining physical-device limitations.
18. Outstanding findings and deferred work.
19. CI efficiency and artifact reuse.
20. Published downloads, sizes and checksums.
21. Recommended next development priorities.

Be explicit about anything not independently verified.

Do not describe provisional assessments as confirmed results.

Stop after successful publication and delivery of the report.

Do not commence 0.44 without owner approval.

---

Final product standard

The Exercise Wiki should be valuable even to someone who does not follow a Race Day Dreams training programme.

A user should be able to open the app simply because they want to understand an exercise, improve a physical capability, discover an appropriate alternative or learn how strength training supports their sport.

The educational experience must justify its existence independently of workout logging.

Deliver that experience without compromising the simplicity of the existing workout interface, duplicating the exercise catalogue or introducing unnecessary development and maintenance costs.
