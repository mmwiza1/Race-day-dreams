# The owner's brief for 0.42, word for word

Received after 0.41.0-test1 was published. Not edited.

Race Day Dreams 0.42 — Connected Workout Intelligence

I approve commencement of 0.42.

The published baseline is 0.41.0-test1 / version code 59.

Do not create a separate 0.41.1 release. I explicitly approve carrying C1-05 and the associated outstanding coaching corrections into 0.42.

There is insufficient justification for repeating release validation, packaging, upgrade verification and publication for a standalone non-critical patch when the next development cycle is about to commence.

The primary objective of 0.42 is to allow Race Day Dreams to intelligently import, enrich, analyse and integrate strength and conditioning workouts recorded using connected health platforms and wearable devices.

Our product philosophy remains:

The app recommends. The athlete decides. The plan adapts.

Permanent development requirements

- Maintain one coordinated draft development PR.
- Complete checkpoints sequentially.
- Do not launch parallel development agents.
- Push completed checkpoints to GitHub with appropriate handover documentation.
- Maintain CONTINUE_CODEX.md and the authoritative repository instructions.
- Follow the established risk-based Testing and Assurance policy.
- Reuse applicable successful test evidence, compiled test applications and eligible release artifacts.
- Maintain one authoritative exercise catalogue, workout representation, coaching architecture, recovery system and PB calculation architecture.
- Avoid duplicate platform implementations where shared functionality is practical.
- Preserve the offline-first, account-free, free and open-source product philosophy.
- Do not introduce external AI services, paid APIs, subscriptions or unnecessary dependencies.
- Do not expand unrelated scope without approval.

Checkpoint A — Release reconciliation, research and architecture

A1 — Reconcile 0.41

Review the published 0.41 release, delivery report, Campaign 001 findings, approved requirements and outstanding findings register.

Explicitly record:

- C1-05 was not completed in 0.41.
- The owner has approved deferral to 0.42.
- No standalone 0.41.1 release is required.
- Any other partially completed or unverified requirements remain accurately classified.

Correct misleading documentation, including the claim that strength-first programming always separates demanding lower-body training from demanding runs.

Correct the published release description if the available permissions and tools permit. Otherwise, document the exact outstanding correction and inform the owner.

A2 — Connected workout research

Before implementing changes, review current official documentation for:

- Android Health Connect.
- Apple HealthKit.
- Samsung Health interoperability.
- Relevant Garmin, Fitbit and other wearable interoperability where supported by the existing health platforms.

Investigate:

- Supported exercise session types.
- Strength and conditioning workout records.
- Exercise segments.
- Repetition information.
- Workout duration.
- Active and total energy expenditure.
- Heart-rate samples.
- Workout-associated heart-rate data.
- Distance where applicable.
- Source application and device metadata.
- External record identifiers.
- Record modification and deletion behaviour.
- Incremental synchronisation.
- Permission handling.
- Historical data availability.
- Platform and provider restrictions.

Distinguish:

1. Data supported by the platform API.
2. Data actually supplied by individual wearable manufacturers.
3. Data Race Day Dreams can reliably associate with an imported workout.
4. Data that is unavailable or requires additional permissions.

Do not assume that Samsung Health, Garmin, Fitbit and Apple Watch expose identical information.

Do not promise functionality based solely on a field existing in an API specification.

Review established fitness applications and their approaches to imported workout enrichment, source attribution and duplicate prevention.

Research the appropriate use and limitations of heart rate, workout duration, energy expenditure and perceived effort in strength and conditioning analysis.

Distinguish established evidence, reasonable coaching conventions and implementation judgement.

A3 — Baseline

Establish the existing behaviour before implementation.

Review:

- Current Health Connect and Apple Health import pipelines.
- Existing running imports.
- Existing workout writeback.
- Shared workout storage.
- Structured workout storage.
- Historical workout logging.
- Flexible exercise measurements introduced in 0.41.
- Training-location profiles.
- Strength goals and progression.
- Recovery calculations.
- Source duplicate handling.
- Backup and restore.
- Diagnostic reporting.

Produce a concise architecture and implementation plan before substantial changes.

Checkpoint B — Outstanding 0.41 coaching corrections

B1 — Beginner 5K preparation

Resolve C1-05.

Ensure first-time 5K runners receive appropriate preparation for the anticipated duration of their event.

Consider:

- Recent running experience.
- Current comfortable exercise duration.
- Run/walk strategies.
- Training availability.
- Recovery.
- Race proximity.
- Realistic beginner finishing durations.

Do not impose an arbitrary requirement to run the entire race distance continuously before race day.

Do not introduce unsafe progression merely to satisfy a duration target.

Add representative beginner regression scenarios, including slower runners and returning athletes.

B2 — Missed training and excessive mileage reduction

Investigate the reported behaviour where missing approximately one in four runs causes excessive reductions in planned mileage.

Distinguish:

- Occasional missed sessions.
- Repeated non-adherence.
- Reduced training availability.
- Illness or injury.
- Reported fatigue.
- Extended training interruptions.

An occasional missed run should not automatically trigger a persistent downward spiral in training volume.

Equally, do not preserve demanding training prescriptions when sustained evidence indicates that the athlete cannot tolerate them.

Use the existing adaptation architecture and explain meaningful changes.

B3 — Repetitive plateau advice

Investigate the reported frequency of approximately two plateau remarks per week.

Ensure plateau advice:

- Is based on sufficient comparable performance evidence.
- Distinguishes genuine stagnation from maintenance goals.
- Accounts for deliberate easier weeks, race preparation and recovery.
- Is not repeatedly presented when circumstances have not materially changed.
- Offers actionable advice rather than repeatedly stating the same observation.

Reuse the existing coaching note suppression and acknowledgement mechanisms.

B4 — Strength-first recovery conflicts

Investigate demanding lower-body sessions immediately before demanding runs.

Ensure strength-first preferences produce meaningful additional strength stimulus while respecting the athlete's other commitments.

Where a conflict cannot reasonably be avoided:

- Explain the compromise.
- Offer suitable alternatives.
- Preserve athlete control.
- Do not claim the conflict has been eliminated.

Compare balanced, running-first and strength-first scenarios.

Do not introduce another major coaching redesign.

B5 — Scope control

Retain limited exercise variety with bands or bodyweight equipment as an outstanding improvement unless a small, well-supported correction is appropriate.

Do not expand this checkpoint into another Adaptive Coaching release.

Use targeted regression tests and consolidate applicable release validation at the end of 0.42.

Checkpoint C — Shared workout and import architecture

Extend the existing workout architecture to support externally recorded strength, conditioning and other supported gym activities.

Do not create a separate exercise logging system specifically for imported workouts.

Maintain clear distinctions between:

- Original provider-recorded workout information.
- User-entered exercise and performance information.
- Derived analytics.
- Planned workout prescriptions.
- Subsequent provider updates.
- User corrections.

An imported workout should be capable of containing:

- Source application.
- Source device where available.
- External workout identifier.
- Original activity classification.
- Start and end timestamps.
- Recorded duration.
- Active duration where available.
- Recorded energy expenditure where available.
- Associated heart-rate samples.
- Average and maximum heart rate where supported.
- Distance where meaningful.
- User-entered perceived effort.
- Exercises and structured workout blocks.
- Sets, repetitions, resistance and other supported measurements.
- Training-location information.
- Planned workout association.
- User notes.

Use the existing flexible measurement architecture from 0.41.

Do not invent unavailable measurements.

Distinguish missing information from a genuine recorded zero.

Data ownership and provenance

Preserve the original provider information separately from user enrichment where necessary.

A provider refresh must not silently overwrite:

- User-entered exercises.
- Weights and repetitions.
- User-entered effort.
- Notes.
- Planned workout links.
- Training-location selections.
- User-approved corrections.

Define explicit behaviour for external modifications, deletions and unavailable source records.

Preserve user-entered training information where appropriate, with clear provenance and source-status explanations.

Storage compatibility

Review whether a database or backup migration is necessary.

If required, migrations must be safe, idempotent and tested using real production storage.

Preserve all existing:

- Runs.
- Strength workouts.
- Conditioning workouts.
- Structured workout blocks.
- Bouldering activities.
- HYROX activities.
- Active and historical programmes.
- Strength goals.
- Personal bests.
- Training locations.
- Personal exercise aliases.
- Saved workout structures.
- User settings.
- Accepted adaptations.

Do not reinterpret historical records without sufficient evidence.

Checkpoint D — Android Health Connect integration

Extend the existing Health Connect pipeline to import supported gym and conditioning activities.

Investigate appropriate mappings for activities such as:

- Strength training.
- Weightlifting.
- Calisthenics.
- Circuit training.
- High-intensity interval training.
- General gym workouts.
- Functional fitness.
- Other supported exercise classifications.

Do not indiscriminately import every activity as a strength workout.

Preserve the original source classification.

Allow the user to refine ambiguous classifications where appropriate.

Import behaviour

Support:

- Initial import.
- Incremental synchronisation.
- Historical import using existing permission and date-range policies.
- Repeated synchronisation without duplication.
- External workout modifications.
- External workout deletion handling.
- Permission changes.
- Interrupted imports.
- Expired or rejected synchronisation tokens.
- Unavailable optional measurements.
- Unusual provider records.

Reuse the resilience improvements already implemented for running and health-data imports.

An unavailable optional heart-rate or calorie record must not prevent an otherwise valid workout from being imported.

Samsung Health owner scenario

The owner uses a Samsung Galaxy S24 and Galaxy Watch 7.

The principal scenario is:

1. Record a strength or circuit-training session using Samsung Health on the watch.
2. Complete the workout.
3. Allow Samsung Health to synchronise with Health Connect.
4. Import the session into Race Day Dreams.
5. Retain the original workout duration and available physiological information.
6. Retrospectively add the actual exercises, sets, weights and repetitions.
7. Review the enriched workout in training history and analytics.

Determine exactly which parts can be verified through official documentation, synthetic provider fixtures, emulators and physical-device testing.

Do not claim physical Samsung Health interoperability has been verified unless it has actually occurred.

Health Connect foreground permission exceptions

Review the previously observed foreground-only health aggregation permission exceptions.

Ensure interrupted or restricted imports recover appropriately without losing workouts or blocking subsequent synchronisation.

Do not introduce unnecessary background health permissions or polling.

Checkpoint E — Apple Health integration

Provide equivalent connected workout functionality on iPhone using the existing HealthKit architecture.

Investigate supported strength and conditioning workout classifications and associated measurements.

Support the same core user experience:

- Import a workout.
- View its source information.
- Enrich it with exercises and performance results.
- Associate it with a planned workout.
- Review analytics.
- Retain enrichment across subsequent synchronisation.

Account for genuine platform differences.

Do not invent feature parity where HealthKit and Health Connect expose different data.

Use workout-associated samples where available and appropriate.

Avoid associating unrelated heart-rate samples with a workout merely because they were recorded on the same day.

Retain existing Apple signing and entitlement limitations.

Do not require the owner to purchase an Apple Developer membership.

Preserve the standard unsigned IPA and experimental widget-enabled IPA distribution arrangements.

Checkpoint F — Imported workout enrichment

This is the principal user-facing feature of 0.42.

F1 — Enrichment workflow

An imported workout should be visible in the existing activity history.

Where it does not yet contain exercise-level details, provide a clear action such as:

Add exercise details

The user should be able to:

- Add exercises from the existing catalogue.
- Search using canonical names, verified aliases and personal aliases.
- Reorder exercises.
- Add working sets.
- Add warm-up sets.
- Record repetitions.
- Record weights.
- Record bodyweight, weighted or assisted performance.
- Record duration.
- Record distance.
- Record band and machine settings.
- Record unilateral results.
- Add drop sets.
- Add notes.
- Record perceived effort.
- Correct or remove exercise entries.

Use the existing historical workout logging components wherever practical.

Do not require users to recreate the entire imported session as a separate workout.

F2 — Structured workouts

Allow imported sessions to be enriched using the existing structured workout representation.

Support applicable formats including:

- Traditional strength sets.
- Supersets.
- Circuits.
- AMRAP.
- EMOM.
- Intervals.
- Pyramids.
- Ladders.
- Self-paced timed blocks.
- Finishers.

Allow the user to select an existing saved workout, structure or planned session as a starting point.

A copied prescription is not automatically completed performance.

The athlete must be able to confirm, correct or leave individual results unknown.

Do not fabricate completed sets, repetitions, rounds, weights or exercise timings.

F3 — Partial information

Users may remember only some details of a workout.

Allow partial enrichment without forcing them to invent missing results.

Examples:

- Remembering the weight but not the exact repetitions.
- Remembering the exercises but not the number of sets.
- Remembering the completed rounds but not the precise time of each round.
- Recording the total workout duration without individual exercise durations.

Retain the existing measurement validation and comparability requirements.

Incomplete information should not generate false PBs, training volume or progression evidence.

F4 — Draft persistence

Preserve enrichment drafts through:

- Navigation.
- Backgrounding.
- Process termination.
- Application restart.
- Temporary storage failures where recoverable.

Use the existing draft persistence architecture.

Ensure saving, discarding and retrying do not create duplicate workouts or duplicate exercise results.

Checkpoint G — Physiological data and workout analytics

G1 — Workout summary

Present available imported physiological information clearly.

Depending on source availability, this may include:

- Workout duration.
- Active duration.
- Average heart rate.
- Maximum heart rate.
- Heart-rate timeline.
- Recorded active energy expenditure.
- Recorded total energy expenditure.
- Distance for applicable conditioning activities.
- Source application and device.

Distinguish active calories from total calories.

Do not combine incompatible measurements or present unavailable information as zero.

Do not invent calories from generic workout assumptions.

G2 — Activity Analysis

Reuse the Activity Analysis design introduced for running in 0.40.

Extend shared chart and summary components to gym and conditioning activities where appropriate.

Potential analysis cards include:

- Heart-rate timeline.
- Exercise performance.
- Working sets.
- Comparable training volume.
- Muscle-group distribution.
- Structured workout results.
- Conditioning performance.
- Personal bests.

Use the established swipeable card design with visible navigation alternatives and accessible controls.

Only display cards that provide meaningful information.

Do not create empty charts or large unavailable-data containers.

G3 — Heart-rate interpretation

Heart rate can provide useful information about cardiovascular demand during a gym session.

However:

- Heart rate alone does not establish muscular fatigue.
- Heart rate alone does not establish mechanical loading.
- Low heart rate does not mean a heavy strength session was easy.
- High heart rate does not automatically indicate an effective hypertrophy or strength stimulus.
- Wearable heart-rate readings may be affected by gripping, wrist movement and measurement limitations.

Do not use imported heart rate as a substitute for exercise-level performance, resistance, working sets or perceived effort.

Do not introduce unsupported readiness scores or medical interpretations.

G4 — Exercise-level association

If trustworthy exercise or block timestamps exist, investigate whether physiological samples can be associated with those periods.

Do not assign precise heart-rate readings to retrospectively entered exercises when their actual timestamps are unknown.

For example, if the athlete adds bench press, deadlifts and split squats after the workout, the app must not invent the time each exercise occurred.

A workout-level heart-rate chart remains useful without false exercise-level attribution.

G5 — Existing analytics

Ensure enriched workouts contribute appropriately to the existing Strength and Progress dashboards.

Reuse existing calculations for:

- Working sets.
- Training frequency.
- Comparable volume.
- Muscle-group coverage.
- Exercise progression.
- PBs.
- Rep progression.
- Hold-duration progression.
- Band and machine setting progression.
- Weighted and assisted exercise performance.

Do not create separate analytics engines for native and imported workouts.

A comparable recorded exercise result should receive equivalent treatment regardless of how the parent workout originated.

Checkpoint H — Programme integration and duplicate prevention

H1 — Planned workout association

Allow an imported workout to be associated with an existing planned session.

Offer relevant suggestions based on available evidence such as:

- Date.
- Activity type.
- Timing.
- Existing plan.
- Workout duration.

Do not silently associate ambiguous workouts.

Allow the athlete to confirm, change or remove the association.

Where a planned workout is selected, offer its exercises and structure as a starting point for enrichment.

Do not automatically mark every prescribed exercise or set as completed.

H2 — Programme adherence

Ensure imported workouts contribute appropriately to:

- Completed workout counts.
- Training frequency.
- Programme adherence.
- Weekly training summaries.
- Recovery considerations.
- Coaching progression.

Distinguish:

- A completed gym activity with no exercise-level details.
- A partially enriched workout.
- A fully recorded strength workout.
- A conditioning workout with recorded results.

An imported gym session may establish that training occurred without establishing that every prescribed strength exercise was completed.

Do not advance a specific strength goal without appropriate comparable performance evidence.

H3 — Recovery

Integrate imported workouts with the existing recovery architecture.

Use available evidence such as:

- Exercise-level loading.
- Muscle involvement.
- Recorded effort.
- Workout duration.
- Conditioning demand.
- Other relevant recorded activity.

An unclassified imported gym workout must not automatically be treated as either heavy lower-body training or complete recovery.

Where insufficient evidence exists, retain uncertainty and optionally request a simple effort or workout-focus assessment.

Do not force users to complete additional questionnaires.

H4 — Duplicate prevention

Investigate overlapping representations of the same physical workout.

Examples:

- A workout recorded in Samsung Health and imported into RDD.
- The same workout manually logged in RDD.
- An RDD workout exported to Health Connect and subsequently encountered during import.
- The same physical workout appearing through multiple connected providers.
- An imported workout enriched by the athlete and later updated by its source.

Use reliable identifiers and existing source-deduplication mechanisms wherever available.

Where overlap is ambiguous, provide a clear user-controlled reconciliation option.

Do not silently merge genuinely separate workouts.

Prevent duplicate:

- Workout counts.
- Training duration.
- Working sets.
- Training volume.
- PBs.
- Programme adherence.
- Recovery load.
- Energy expenditure.

Preserve source provenance.

H5 — Health writeback

Review the existing optional workout writeback functionality.

An externally imported workout must not be automatically exported as a new workout merely because the athlete adds exercise details.

Prevent circular imports and exports.

Do not modify or delete another application's original health record without explicit authority and supported platform behaviour.

Retain user control over RDD-originated exported records.

Test edits, deletions, repeated synchronisation and provider refreshes.

Checkpoint I — User experience and platform parity

Maintain our established mobile design standards.

Do not introduce a new main navigation tab for imported workouts.

Integrate functionality into existing:

- Home.
- Activity history.
- Strength.
- Progress.
- Calendar.
- Programme views.
- Settings.
- Health and connected data.

Imported workout presentation

Clearly identify imported workouts without making them appear inferior to native recordings.

Show:

- Workout type.
- Date.
- Duration.
- Source.
- Available physiological measurements.
- Exercise details where recorded.
- Planned workout association where applicable.

Provide clear actions to add or edit exercise details.

Use progressive disclosure to avoid overcrowding workout summaries.

Connected data settings

Allow users to understand and control supported workout imports.

Review:

- Import preferences.
- Permissions.
- Synchronisation status.
- Last successful synchronisation.
- Available data types.
- Import failures.
- Source limitations.
- Existing writeback preferences.

Do not introduce duplicate settings or unnecessary permissions.

Explain why particular information may be unavailable.

Accessibility

Verify:

- Large text.
- Screen-reader labels.
- Accessible chart summaries.
- Touch-target sizes.
- Keyboard handling.
- Inline validation.
- Error recovery.
- Clear empty states.
- Consistent Android and iPhone terminology.

Use the lowest sufficient assurance method.

Do not launch interactive walkthroughs solely to obtain pictures that can be captured through existing screenshot infrastructure.

Checkpoint J — Development efficiency and permanent release management

J1 — Mandatory release acceptance reconciliation

Before any future release is merged or published, reconcile every:

- Allocated finding.
- Approved requirement.
- Additional owner-approved scope clarification.
- Development checkpoint.
- Applicable acceptance criterion.
- Required regression scenario.
- Outstanding limitation.

Classify each item as:

- Completed.
- Partially completed.
- Unverified.
- Explicitly deferred with owner approval.

An accidentally omitted requirement must prevent release completion.

An explicitly approved deferral is acceptable and must remain visible in the authoritative register.

Integrate this requirement into the existing release gate and assurance documentation without introducing unnecessary standalone CI jobs.

The omission of C1-05 in 0.41 must not recur.

J2 — Permanent release management principle

Non-critical defects should ordinarily be incorporated into the next planned development release where practical.

Recommend standalone patch releases only where justified by:

- Severity.
- Urgency.
- Data integrity.
- Security.
- Significant functional regression.
- An unacceptable delay before the next planned release.

Consider the additional CI, packaging, verification and publication costs before recommending a separate release.

Do not automatically create patch releases for every outstanding finding.

Retain mandatory validation and obtain owner approval for material deferrals.

J3 — Walkthrough efficiency

Explain why 373 machine minutes were spent on 0.41 walkthroughs despite the established screenshot-first assurance policy.

Identify:

- Which walkthroughs were necessary for functional assurance.
- Which were performed primarily for visual inspection.
- Which duplicated existing evidence.
- Which required unnecessary environment preparation.
- Which could have used existing compiled test applications.
- Which could have used deterministic screenshots or targeted component tests.

Correct the underlying process.

Do not weaken genuine navigation, interaction, storage, keyboard, accessibility or recording assurance.

A screenshot is not sufficient evidence of functionality that requires interaction.

However, an interactive simulator session is not automatically required to verify a static visual change.

J4 — Existing CI optimisation policies

Retain and follow:

- Risk-based platform validation.
- Per-job evidence reuse.
- Compiled iPhone test application reuse.
- Artifact promotion.
- Immutable external action references.
- Screenshot freshness controls.
- Targeted development tests.
- Mandatory release gates.
- Signed upgrade verification.
- Backup compatibility verification.
- Existing periodic assurance assessment requirements.

Investigate outdated tests and repeated failures from 0.41.

Ensure intentional product changes are reflected in affected tests before triggering expensive full validation.

Do not simply remove failing tests or weaken assertions to obtain green CI.

Measure actual machine consumption and distinguish useful assurance from avoidable repeated work.

Checkpoint K — Assurance and publication

K1 — Connected workout regression scenarios

Use representative synthetic provider records covering:

1. A 45-minute strength workout with heart-rate samples.
2. A circuit-training workout with duration and energy expenditure but no heart rate.
3. A workout with exercise segments where the source genuinely provides them.
4. A workout with no exercise-level details.
5. A partially enriched imported workout.
6. A fully enriched imported workout.
7. A weighted calisthenics workout.
8. A resistance-band workout.
9. A structured AMRAP or EMOM session.
10. An imported workout linked to a planned strength session.
11. A repeated import of the same external record.
12. An externally modified workout containing existing user enrichment.
13. An externally deleted workout containing user-entered results.
14. An interrupted import.
15. A permission change during synchronisation.
16. A workout with unusual or incomplete optional measurements.
17. An RDD-originated workout exported and subsequently encountered during import.
18. Two overlapping but genuinely distinct workouts.
19. Two representations of the same physical workout.
20. A historical imported workout restored from backup.

Test appropriate Android and iPhone equivalents.

Do not claim synthetic fixtures demonstrate actual wearable manufacturer interoperability.

K2 — Owner gym scenario

Use the Real-World Workout Reference Library as regression evidence.

Include a representative imported gym session containing mixed strength and conditioning blocks, such as:

- Barbell squats.
- Incline dumbbell press.
- Deadlifts.
- Reverse lunges.
- Dumbbell shoulder exercises.
- Conditioning stations.
- Core work.
- A finisher.

Demonstrate that a user can import the overall session and subsequently add the exercises and actual performance measurements.

Preserve distinctions between the original workout-board prescription and completed performance.

Use synthetic results where actual owner results are unavailable and label them accordingly.

K3 — Coaching regression

Compare the corrected coaching behaviour against 0.41.

Include:

- Beginner 5K preparation.
- Occasional missed runs.
- Repeated missed training.
- Maintenance running.
- Strength plateaus.
- Deliberate recovery weeks.
- Balanced hybrid training.
- Running-first training.
- Strength-first training.
- Imported workouts with incomplete information.
- Imported workouts with detailed exercise results.

Verify that imported physiological data does not incorrectly drive strength progression or recovery decisions.

Retain the owner three-half-marathon scenario and squat strength goal as regression evidence.

Do not present assumed race dates as confirmed.

K4 — Real production storage

Exercise actual production storage and navigation for critical journeys, including:

- Import.
- Enrichment.
- Editing.
- Draft recovery.
- Repeated synchronisation.
- External modification.
- External deletion.
- Planned workout association.
- Duplicate reconciliation.
- PB calculation.
- Analytics updates.
- Recovery integration.
- Backup and restore.
- Upgrade from the published 0.41 build.

Verify that failed or interrupted operations do not lose previously saved training data.

Do not rely exclusively on mocked repositories for critical persistence journeys.

K5 — Backup and privacy

Verify backup compatibility and preservation of user-entered enrichment.

Maintain existing privacy boundaries for imported health readings.

Do not silently expand backup content to include sensitive physiological samples or raw health records without reviewing the existing policy and obtaining approval where necessary.

Clearly distinguish:

- User-entered workout information.
- Provider workout metadata.
- Locally cached physiological samples.
- Information that can be re-imported.
- Information excluded from backups.

Ensure diagnostics remain local, bounded and privacy-conscious.

Do not include unnecessary personal health information, raw heart-rate timelines or precise locations in diagnostic exports.

K6 — Physical-device assurance

Maintain explicit distinctions between:

- Source inspection.
- Official API documentation.
- Automated tests.
- Synthetic provider fixtures.
- Emulator verification.
- Simulator verification.
- Actual physical-device verification.

Provide a concise owner testing checklist for Samsung Health and Health Connect gym imports.

The checklist should cover:

- Recording a gym session on the Galaxy Watch.
- Synchronising with Samsung Health.
- Importing into RDD.
- Checking available workout information.
- Adding exercise details.
- Linking to a planned workout.
- Synchronising again.
- Checking for duplicates.
- Verifying PB and Progress updates.
- Restarting the app.
- Checking that enrichment remains intact.

Retain outstanding physical verification for Apple Health, timer sound and vibration, locked-screen timers, battery behaviour, widgets and accessibility.

K7 — GPS evidence portfolio

GPS reliability remains an evidence-gathering investigation under GitHub issue #54.

The owner is collecting physical-device evidence before authorising further GPS remediation.

Do not:

- Interrupt 0.42 for a GPS hotfix.
- Implement speculative GPS changes.
- Relax GPS filters without supporting evidence.
- Fabricate missing distance.
- Claim physical GPS acceptance has been achieved.

Retain the existing public-release GPS acceptance gate.

Keep any unrelated GPS findings accurately documented.

K8 — Exercise catalogue backlog

Review the missing-exercise register and recent gym-session feedback.

The plate squat thrust performed on 30 December is:

- Hold a weight plate with both hands.
- Squat down and tap the plate against the ground.
- Drive upwards through the legs and hips.
- Thrust the plate overhead.
- Repeat.

This is distinct from a conventional squat thrust and a standard chest-height plate thruster.

Retain this as a candidate pending duplicate verification.

Review the other outstanding candidates, including Cuban rotations, kettlebell marches and dumbbell plank pull-throughs.

Distinguish:

- Genuinely missing exercises.
- Existing exercises with missing aliases.
- Equipment-specific variants.
- Movements awaiting technique clarification.

Retain the seven-confirmed-missing-exercise threshold.

Provide the updated register but do not commission artwork or expand the catalogue batch without owner approval.

K9 — Proportionate further assurance

I accept that another comprehensive assurance campaign is not automatically required.

However, 0.42 introduces important connected-data, storage and synchronisation behaviour.

Conduct a focused assurance review of the affected areas, including:

- Imported workout lifecycle.
- Data integrity.
- Duplicate prevention.
- Source provenance.
- User enrichment.
- Programme integration.
- Coaching corrections.
- Backup and migration.
- Android and iPhone parity.

Assess whether the existing periodic assurance policy requires additional work.

Provide a reasoned recommendation to the owner rather than automatically launching an expensive comprehensive campaign.

K10 — Final release reconciliation

Before merging:

- Reconcile every approved 0.42 requirement.
- Confirm C1-05 is resolved or obtain explicit owner approval for any further deferral.
- Confirm all checkpoints have an accurate completion status.
- Confirm applicable regression evidence exists.
- Identify every outstanding limitation.
- Verify the release notes accurately describe the actual implementation.
- Verify screenshot freshness.
- Verify required platform checks.
- Verify eligible artifact provenance.
- Confirm upgrade and backup compatibility.

Do not discover omitted requirements only after publication.

K11 — Publication

Once applicable acceptance requirements are satisfied:

- Update authoritative documentation.
- Update release notes.
- Update required screenshots proportionately.
- Reuse applicable successful validation evidence.
- Promote eligible pre-merge release artifacts.
- Verify signed Android upgrade compatibility.
- Verify backup compatibility.
- Verify artifact checksums and download availability.
- Record actual APK and both IPA file sizes.
- Record size changes from 0.41.
- Record machine consumption and evidence reuse.
- Merge to main.
- Publish 0.42.0-test1 using the next available version code.

Do not begin 0.43 automatically.

Explicitly outside 0.42 scope

0.43 — Comprehensive Exercise Wiki

The current Exercise Library accessible from Settings is only a preliminary implementation.

The full Wiki must provide substantially expanded educational content rather than simply mirror the concise workout guides.

Retain the following requirements for 0.43:

- Comprehensive exercise-specific technique instructions.
- Equipment setup.
- Breathing and bracing.
- Expanded helpful coaching tips.
- Common mistakes and corrections.
- Primary and supporting training benefits.
- Appropriate regressions and progressions.
- Alternative exercises and explanations.
- Sporting applications.
- Educational search and filters.
- Search by desired capability, such as balance, mobility, grip strength or trunk stability.

There should be no arbitrary restriction on educational content length.

Use expandable sections where appropriate.

Maintain one canonical exercise identity, shared illustrations, muscle maps and authoritative educational content.

The workout interface should present concise guidance. The Wiki should provide comprehensive educational material.

Do not implement the full Wiki during 0.42.

Other deferred work

Retain:

- GPS remediation pending owner authorisation and accumulated evidence.
- Future Dream Route enhancements.
- Unapproved catalogue illustration batches.
- Unrelated coaching redesigns.
- Direct proprietary wearable integrations where not already supported by the existing health platforms.

Do not introduce external mapping infrastructure or recurring service costs.

Final delivery report

Provide:

1. Research findings and supported platform capabilities.
2. Architectural changes.
3. Checkpoint completion status.
4. Finding-by-finding acceptance reconciliation.
5. C1-05 remediation evidence.
6. Other coaching corrections and before-and-after comparisons.
7. Health Connect import capabilities and limitations.
8. Apple Health import capabilities and limitations.
9. Supported workout classifications and measurements.
10. Imported workout enrichment examples.
11. Duplicate prevention and source-update evidence.
12. Programme, recovery, PB and analytics integration.
13. Android and iPhone screenshots.
14. Real-storage, migration and backup evidence.
15. Physical-device verification status and owner testing checklist.
16. Outstanding limitations.
17. Updated missing-exercise register.
18. CI efficiency findings, machine consumption and evidence reuse.
19. Published artifact details.
20. Reconciled roadmap.

The objective is not merely to import a gym workout.

The objective is to allow athletes to use their preferred recording devices while Race Day Dreams becomes their authoritative environment for understanding exercise performance, tracking progression and receiving personalised coaching.

Proceed sequentially, beginning with Checkpoint A.
