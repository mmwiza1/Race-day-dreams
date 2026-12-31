# The owner's brief for 0.44

Verbatim. Later direction from the owner: treat geography proportionately; an approximate start is fine when marked as such, landmarks are desirable but optional, distances and attribution must stay exact.

---

Race Day Dreams 0.44 — Dream Route 2.0

Authorisation

You are authorised to commence and deliver 0.44.

The current published baseline is 0.43.0-test1 / build 61.

PR #138 has been merged into main, completing the 0.43 closeout.

Review the latest repository state, authoritative development instructions, roadmap, outstanding findings and existing Dream Locations implementation before making changes.

Follow our established development approach:

- One coordinated draft development PR.
- Sequential checkpoints A–I.
- Commit and push completed checkpoints.
- Maintain accurate handover documentation.
- Avoid unnecessary parallel agents.
- Reuse existing architecture and applicable validation evidence.
- Follow the revised PR readiness sequence agreed during the 0.43 closeout.
- Complete the mandatory publication rehearsal.
- Publish one coordinated development release.
- Do not automatically commence 0.45 or Assurance Campaign 002.

Product vision

Dream Locations should become an engaging virtual running experience that allows athletes to explore recognised running routes through their ordinary training.

An athlete should be able to complete the London Marathon virtually over multiple training sessions, whether running outdoors or on a treadmill.

This feature should encourage consistency and enjoyment without encouraging unnecessary mileage, excessive training or changes to the athlete's prescribed programme.

Actual training records and virtual achievements must remain clearly separated.

The feature must remain offline, free, account-free and independent of paid mapping services.

---

Checkpoint A — Existing implementation and research

A1. Current implementation

Review the existing Dream Locations and Dream Route functionality across Android and iPhone.

Document:

- Available routes.
- Bundled geographical data.
- Route geometry accuracy.
- Official course distances.
- Current virtual starting-position behaviour.
- Distance-to-route-position calculations.
- Existing route rendering.
- Activity Analysis integration.
- Treadmill compatibility.
- Existing storage and backup behaviour.
- Outstanding Dream Route findings.

Review the previous investigation into route geometry and proportional distance calculations.

Do not assume that existing route geometry is sufficiently accurate simply because it renders correctly.

A2. Competitor research

Review publicly available approaches to virtual running journeys, including relevant features from:

- The Conqueror.
- Run the Edge.
- Virtual race platforms.
- Treadmill-based virtual running products.
- Other relevant fitness applications.

Assess:

- Journey selection.
- Cumulative progress.
- Milestones.
- Route visualisation.
- Completion history.
- Motivation.
- Activity attribution.

Do not copy proprietary content, maps, illustrations or branding.

A3. Geographical data

Investigate suitable lawful, openly licensed or otherwise appropriately reusable geographical sources.

Prioritise existing bundled assets where they are sufficiently accurate.

Record source provenance, course edition, licence, attribution requirements and geographical limitations.

Do not assume publicly accessible race maps or GPX files are automatically licensed for redistribution.

Do not introduce:

- Paid mapping APIs.
- Recurring mapping costs.
- Mandatory online map tiles.
- Runtime internet dependencies.
- Unlicensed geographical assets.

Provide an implementation plan before proceeding.

---

Checkpoint B — Route geometry and accuracy

B1. Route catalogue

Review every existing Dream Location.

For each route, verify where possible:

- Route name.
- Country and location.
- Official or published distance.
- Course edition or year.
- Starting point.
- Finishing point.
- Route direction.
- Geographical geometry.
- Known limitations.

Retain existing routes unless there is a material accuracy, licensing or usability problem.

Do not unnecessarily expand the route catalogue during this release.

B2. Distance-indexed geometry

Improve the existing route-position calculation where necessary.

Support reliable positioning along the ordered route geometry according to virtual distance completed.

Distinguish between:

- Official course distance.
- Calculated geometry length.
- Distance travelled virtually.
- Actual athlete-recorded distance.

Where route geometry is simplified or scaled to an official distance, document the approximation.

Avoid implying surveyed accuracy where only approximate geometry is available.

B3. Geometry quality

Review:

- Large gaps between consecutive geographical points.
- Incorrect shortcuts.
- Missing sections.
- Reversed routes.
- Incorrect start or finish positions.
- Loops and overlapping sections.
- Implausible geometry.
- Course changes between editions.

Prioritise improvements to the least accurate existing routes.

Do not fabricate missing geographical sections.

Where better lawful geometry cannot be obtained, retain a clearly documented approximate representation or withhold unsupported precision.

B4. Landmarks

Introduce meaningful landmarks where their position along the relevant course can be verified.

Examples for the London Marathon may include recognised locations such as Tower Bridge or the finishing area, subject to the actual course edition and verified route position.

Store landmarks against the relevant route version.

Do not infer exact course distances solely from straight-line geographical proximity.

Do not display invented landmarks or unsupported kilometre markers.

---

Checkpoint C — Virtual journey architecture

C1. Journey modes

Support two clearly distinguished experiences.

Single-activity experience

Retain the existing ability to experience a virtual route during an individual run.

Allow the athlete to start at the official beginning or another supported route position.

Preserve any existing random-section functionality as an explicitly labelled optional experience where appropriate.

Cumulative journey

Allow the athlete to select a virtual course and complete it across multiple training activities.

For example:

London Marathon — 42.195 km

- Activity one: 5 km.
- Activity two: 8 km.
- Activity three: 10 km.
- Total journey progress: 23 km.
- Remaining distance: 19.195 km.

The athlete's actual activities remain independent training records.

C2. Journey lifecycle

Support:

- Create journey.
- Start journey.
- View progress.
- Pause or resume.
- Complete.
- Archive.
- Restart or repeat a completed course.
- Remove a journey without deleting training activities.

Allow multiple journeys to exist, with one clearly selected primary journey for automatic attribution.

Do not automatically count one activity towards several journeys unless the athlete explicitly chooses to do so.

Keep the interface simple.

C3. Journey data model

Use a shared Android and iPhone model.

Store sufficient information to support:

- Stable journey identity.
- Route identity and version.
- Creation and completion dates.
- Journey status.
- Attribution preferences.
- Contributing activity identities.
- Eligible distance contributions.
- Manual exclusions.
- Progress recalculation.
- Historical journey presentation.

Do not create duplicate copies of underlying workout records.

Use stable activity references and deterministic progress calculations.

Preserve journey history if bundled course geometry is subsequently updated.

C4. Storage compatibility

Review whether a database or backup format migration is necessary.

If required:

- Use the existing migration architecture.
- Preserve all previous training records.
- Support older backups.
- Validate journey restoration.
- Ensure interrupted migrations cannot destroy existing data.

Do not introduce a separate storage engine.

---

Checkpoint D — Activity attribution and data integrity

D1. Eligible activities

Support eligible running activities from existing sources, including:

- Outdoor GPS runs.
- Treadmill runs.
- Manual running activities.
- Imported Health Connect runs.
- Imported Apple Health runs.

Use the application's existing validated distance and activity classification rules.

Do not invent distance for time-only activities.

Do not include invalid or excluded distances.

Do not automatically include walking, cycling or unrelated activities.

D2. Athlete control

Allow the athlete to choose whether eligible activities contribute automatically to the selected journey.

Provide a manual method to include or exclude individual activities.

Historical activities should only contribute through an explicit athlete action.

Clearly explain which activities are eligible and why.

Avoid requiring the athlete to manually manage every run when automatic attribution is enabled.

D3. Corrections and deletions

Journey progress must remain correct when:

- A contributing run is edited.
- Its distance is corrected.
- A contributing activity is deleted.
- An imported activity is refreshed.
- A duplicate activity is detected.
- An activity is excluded.
- An activity is restored through a backup.
- A journey is paused or resumed.

Recalculate from authoritative activity records.

Do not rely solely on an incrementing distance counter that can drift away from the underlying records.

If a correction changes a previously completed journey's progress, explain the change and preserve an accurate historical record.

D4. Journey completion

When an activity exceeds the remaining journey distance:

- Complete the journey at its course distance.
- Preserve the athlete's full actual activity distance.
- Clearly distinguish journey contribution from total activity distance.
- Do not silently transfer excess distance into another journey.
- Allow the athlete to explicitly allocate eligible excess distance where appropriate.

Prevent accidental double attribution.

D5. Training integrity

Virtual journeys must never:

- Create a real race result.
- Create a running PB.
- Alter actual GPS routes.
- Alter actual elevation.
- Increase recorded training mileage.
- Invent pace, heart rate or calories.
- Modify training load.
- Automatically change the athlete's programme.
- Encourage additional mileage beyond appropriate training.

Virtual achievements are separate from genuine athletic performance records.

---

Checkpoint E — User experience

E1. Navigation

Evolve the existing Dream Locations functionality rather than introducing a competing feature.

Review the most appropriate access points within existing navigation.

Do not introduce a new primary navigation tab.

Provide convenient access to:

- Available routes.
- Current journey.
- Journey progress.
- Completed journeys.
- Relevant activity details.

Preserve existing Activity Analysis navigation.

E2. Route discovery

Provide a clear route selection experience.

Where available, show:

- Route name.
- Location.
- Distance.
- Route outline.
- Course edition.
- Relevant verified landmarks.
- Whether geometry is approximate.

Use the established application design standards.

Do not require externally downloaded photographs or maps.

E3. Journey overview

Display:

- Journey name.
- Distance completed.
- Distance remaining.
- Percentage completed.
- Route progress.
- Current virtual position.
- Contributing activities.
- Next verified landmark where available.
- Journey status.

Use a meaningful route visualisation with completed and remaining sections clearly distinguished.

Do not rely on colour alone.

Avoid clutter and excessive decorative cards.

E4. Activity Analysis integration

Retain the existing swipeable Activity Analysis architecture.

Keep actual GPS and Dream Route information visually and semantically distinct.

Where an activity contributes to a journey, show relevant information such as:

- Journey name.
- Distance contributed.
- Journey position before the activity.
- Journey position after the activity.
- Relevant milestones reached.

Do not duplicate existing actual route analytics.

E5. Journey history

Provide completed and archived journey history.

Show meaningful information including:

- Course completed.
- Completion date.
- Number of contributing activities.
- Journey duration in calendar days.
- Total eligible distance contributed.

Do not present elapsed calendar time as a marathon finishing time.

Do not introduce leaderboards or competitive pressure.

E6. Motivation

Use restrained milestone and completion feedback.

Examples:

- First quarter completed.
- Halfway through the course.
- Verified landmark reached.
- Journey completed.

Do not introduce daily streak penalties, mileage pressure or notifications encouraging athletes to exceed their planned training.

---

Checkpoint F — Route rendering and accessibility

F1. Shared rendering principles

Reuse existing route rendering infrastructure wherever practical.

Maintain:

- Accurate aspect ratio.
- Clear route direction.
- Start and finish markers.
- Completed and remaining route sections.
- Relevant verified landmark markers.
- Current virtual position.
- Light and dark theme support.

Handle overlapping sections without misleading the athlete about route progression.

Do not introduce a new mapping SDK unless an unavoidable requirement is identified and approved.

F2. Actual versus virtual routes

Ensure the athlete can immediately distinguish:

- Actual GPS route.
- Virtual course route.
- Virtual journey progress.

A virtual route must never be presented as the geographical location where the athlete actually ran.

Do not combine virtual and actual geographical coordinates.

F3. Accessibility

Verify:

- Large text.
- Logical reading order.
- Screen reader descriptions.
- Touch target sizes.
- Small-phone layouts.
- Tablet layouts where supported.
- Colour contrast.
- Non-colour progress indicators.

Provide a meaningful textual alternative to the graphical route.

An athlete should be able to understand their journey progress without seeing the map.

F4. Performance

Avoid repeatedly parsing large route files or scanning the entire activity history unnecessarily.

Use appropriate existing caching and indexing mechanisms.

Ensure progress recalculation remains efficient with substantial activity histories.

Do not introduce background polling, unnecessary network activity or battery-intensive processing.

---

Checkpoint G — Outstanding findings and scope control

G1. Dream Route findings

Review and address relevant existing Dream Route findings, including the outstanding iPhone visual verification.

Capture actual rendered screenshots of the feature on both platforms.

Resolve findings only when supported by evidence.

G2. Existing Wiki visual limitations

Where they can be covered proportionately during ordinary validation, obtain evidence for:

- OUT-10: complete Android Wiki muscle-map presentation.
- OUT-11: iPhone Wiki large-text presentation.
- OUT-12: tablet Wiki presentation.

Do not initiate expensive standalone walkthroughs solely for these items.

Retain any unverified items in the outstanding register.

G3. GPS investigation

GPS issue #54 and REL-04 remain open.

Do not introduce speculative GPS recording fixes.

Continue retaining the existing physical-device acceptance criteria.

The owner will provide further real-world evidence when available.

Dream Route improvements must not be described as GPS accuracy improvements.

G4. Deferred work

Retain existing outstanding items, including:

- Galaxy Watch gym import checks G1–G10.
- Physical Health Connect and Apple Health verification.
- Physical timer and widget verification.
- Physical TalkBack and VoiceOver verification.
- OUT-09 backup scalability.
- OUT-13 unexplained Android 9 disk error.
- C1-09 deferred build-tool security notices.
- Equipment-limited programme variety.
- Exercise Wiki professional educational review.

Do not expand 0.44 into unrelated coaching, storage, security or exercise catalogue development.

---

Checkpoint H — Quality assurance and efficiency

H1. Functional scenarios

Test representative journeys covering:

- Completing a course in one activity.
- Completing a course across multiple outdoor runs.
- Completing a course using treadmill activities.
- Mixing treadmill, outdoor, manual and imported activities.
- Importing the same run repeatedly.
- Correcting a contributing distance.
- Deleting a contributing activity.
- Excluding and subsequently including an activity.
- Pausing and resuming a journey.
- Completing a journey with excess activity distance.
- Repeating a completed course.
- Managing multiple journeys.
- Restoring journeys from a backup.
- Upgrading from 0.43.
- Handling missing or invalid activity distances.
- Handling route catalogue updates.
- Handling overlapping course geometry.

Use synthetic data clearly identified as such.

H2. Mathematical correctness

Verify:

- Distance attribution.
- Percentage calculations.
- Remaining distance.
- Route-position interpolation.
- Landmark crossing.
- Completion boundaries.
- Duplicate prevention.
- Corrections and deletions.
- Unit conversions.
- Rounding behaviour.

Ensure rounding displayed to the athlete does not alter authoritative progress calculations.

H3. Regression protection

Protect existing:

- GPS recording.
- Running activity history.
- Running PBs.
- Activity Analysis.
- Treadmill logging.
- Health Connect imports.
- Apple Health imports.
- Strength training.
- Exercise Wiki.
- Programme generation.
- Backup and restore.
- Widgets.
- Existing Dream Locations functionality.

Verify that virtual distance does not contaminate genuine training analytics.

H4. Production-path assurance

Follow the permanent rule that user-facing requirements must be tested through the actual production path.

Cover journey creation, activity attribution, editing, deletion, completion and restoration using the application workflows.

Do not rely exclusively on isolated mathematical or storage tests.

H5. Visual evidence

Capture and inspect representative actual rendered application screenshots on Android and iPhone.

Include:

- Route selection.
- Active journey.
- Partial progress.
- Completed journey.
- Journey history.
- Activity Analysis integration.
- Landmark presentation.
- Empty states.
- Large text.
- Light and dark themes.

Code-generated previews do not satisfy the actual screenshot requirement.

Use existing screenshot infrastructure and retained compiled applications where applicable.

Do not require unnecessary interactive walkthroughs.

H6. CI efficiency

Follow the revised 0.43 closeout procedure.

Before full validation:

- Complete the existing five-point readiness checklist.
- Reconcile implementation checkpoints and known corrections.
- Follow the approved PR readiness sequence.
- Mark the PR ready while its last commit still carries the appropriate skip marker, then push the release candidate, subject to existing repository workflow rules.
- Verify whether this avoids the duplicate draft validation identified in 0.43.

Do not use skip markers to bypass required release validation.

Retain:

- Risk-based validation.
- Per-job evidence reuse.
- Compiled iPhone application reuse.
- Build-once, verify and promote.
- Existing signing and upgrade checks.
- Existing release gate.
- Mandatory publication rehearsal.

Record the publication rehearsal run number in acceptance evidence before merging.

Do not introduce additional workflows or duplicate gates.

Report actual machine consumption, avoidable repetition and whether the revised readiness sequence worked.

---

Checkpoint I — Acceptance, release and handover

I1. Acceptance reconciliation

Reconcile every requirement against actual evidence.

Classify requirements as:

- Completed and verified.
- Partially completed.
- Implemented but unverified.
- Not applicable, with justification.
- Explicitly owner-approved deferral.

Do not mark a requirement complete solely because an underlying component passed a test.

Do not omit requirements.

Material incomplete release requirements must be resolved or explicitly approved for deferral.

I2. Final acceptance conditions

0.44 must provide:

- Improved Dream Route architecture.
- Cumulative virtual journeys.
- Retained single-activity experiences.
- Correct activity attribution.
- Accurate progress recalculation.
- Appropriate athlete control.
- Treadmill compatibility.
- Journey completion and history.
- Clear separation of actual and virtual training.
- Verified route and landmark provenance.
- Honest geographical accuracy limitations.
- Offline functionality.
- Shared Android and iPhone behaviour.
- Compatible storage and backups.
- Representative inspected application screenshots.
- Appropriate production-path and regression assurance.

I3. Publication

Once all mandatory gates are satisfied:

- Complete the publication rehearsal.
- Record its run number.
- Merge the coordinated development PR into main.
- Publish 0.44.0-test1 using the next available version code, expected to be 62.
- Promote the tested Android APK.
- Promote the tested standard unsigned iPhone IPA.
- Promote the tested experimental widget-enabled unsigned iPhone IPA.
- Verify checksums and Android signing.
- Verify upgrade compatibility from 0.43.
- Verify older backup compatibility.
- Report actual package sizes and changes.

Do not publish unnecessary simulator application artifacts.

Do not initiate a stable release.

I4. Documentation

Update:

- README.
- Release notes.
- Roadmap.
- Route catalogue documentation.
- Geographical source and licence register.
- Outstanding findings.
- Assurance evidence.
- Handover documentation.

Document route accuracy and geographical limitations honestly.

Do not advertise exact geographical precision unless verified.

I5. Final delivery report

Report:

1. Research findings.
2. Existing implementation findings.
3. Route geometry improvements.
4. Available routes and geographical provenance.
5. Landmark verification.
6. Journey architecture.
7. Activity attribution and correction behaviour.
8. User experience.
9. Storage and backup compatibility.
10. Mathematical validation.
11. Production-path verification.
12. Actual screenshots.
13. Regression and accessibility results.
14. Outstanding limitations.
15. Physical-device verification status.
16. Requirement reconciliation.
17. CI efficiency.
18. Revised PR readiness sequence outcome.
19. Publication rehearsal evidence.
20. Published files, sizes and checksums.
21. Recommended next priorities.

I6. Assurance Campaign 002 assessment

0.44 is expected to represent the fifth development cycle since the previous comprehensive assessment.

Following publication, conduct the required proportionate assurance assessment.

Recommend whether a full Campaign 002 is justified and outline its proposed scope, expected value and resource implications.

Include the previously agreed educational assurance workstream.

Do not automatically commence the full campaign.

Await owner approval.

Stop after successful publication, delivery reporting and the assurance assessment recommendation.

Do not commence 0.45.

---

Final product standard

Dream Route 2.0 should give athletes an enjoyable additional reason to remain consistent with their existing training.

An athlete completing several ordinary training runs should be able to see meaningful progress towards a virtual course without changing their training programme or compromising genuine performance records.

Deliver a reliable, geographically honest and accessible virtual running experience without paid mapping dependencies, unnecessary architectural duplication or excessive development costs.
