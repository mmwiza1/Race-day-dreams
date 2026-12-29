# The owner's brief, 29 December 2026, word for word

Campaign 001 closure and 0.40 — Corrections, reliability and user experience

I have reviewed Campaign 001 and approve its findings as the basis for the next development cycle, subject to the outstanding evidence limitations being accurately documented.

The improvement from 76/100 to 81/100, with no critical or high findings, is encouraging.

Proceed with the following work in sequential checkpoints.

Checkpoint A — Close Campaign 001

Before starting application development:

- Reconcile the final report, spreadsheet, findings register, coverage matrix and development roadmap.
- Ensure every finding has an assigned release, disposition and acceptance criteria.
- Preserve the distinction between interactive verification, screenshot inspection, automated testing, source inspection and unverified functionality.
- Retain outstanding physical-device verification requirements.
- Do not describe partially verified functionality as fully assured.
- Retain the outstanding iPhone full-history restore journey.
- Reassess the severity of the intermittent iPhone crash, particularly its potential implications for VoiceOver users.
- Ensure destructive physical-device tests recommend disposable test data wherever practical.

I approve retaining the campaign walkthrough workflow changes, provided you confirm that they cannot weaken release checks or evidence requirements.

Review the accidentally committed 33 MB of raw walkthrough files. Confirm that they contain no sensitive information and that the intended squash merge will prevent them from entering main's reachable commit history.

Do not rewrite history or force-push.

Introduce appropriate safeguards against accidentally committing raw test outputs.

Merge the completed assurance documentation once these conditions are satisfied. Do not publish an application release for documentation-only changes.

Checkpoint B — Approved CI improvements

Complete the previously approved iPhone test application reuse improvement before starting 0.40 application development.

Apply our established build-once, verify-and-reuse principles:

- Reuse compatible iPhone test applications from existing trusted build jobs.
- Verify source, dependencies, resources, configuration, instrumentation, simulator compatibility and provenance.
- Fall back to building when suitable artifacts are unavailable.
- Retain all required interactive and release checks.
- Measure actual savings separately from estimated savings.

Assess whether Android could benefit from the same approach, but do not expand implementation scope without approval.

I also approve pinning external GitHub Actions to verified immutable commit SHAs.

I approve protecting main using the authoritative Release gate, subject to confirming that the configuration works with our single-owner development model.

Do not require an additional human reviewer.

Ensure documentation-only changes have a proportionate validation route and that branch protection cannot be accidentally bypassed or cause a permanent workflow deadlock.

If repository permissions prevent configuring branch protection, document the exact steps I need to perform.

Keep unrelated CI optimisation proposals in the backlog.

Checkpoint C — 0.40 scope and implementation plan

0.40 should primarily be a corrections, reliability and usability release.

Review all 41 Campaign 001 findings and implement those allocated to 0.40, including the additional requirements below.

Do not attempt to resolve every coaching limitation through isolated patches.

Substantial coaching improvements should be addressed coherently in the subsequent advanced coaching release.

Maintain one draft development PR for 0.40, with sequential checkpoints and clear handover documentation.

Do not launch parallel development agents.

Push completed checkpoints to GitHub using our established proportionate CI policy.

Checkpoint D — Draft persistence and data reliability

Prioritise the Android defect where unfinished historical workouts and workouts being constructed are lost when the application is dismissed.

Investigate whether the existing iPhone persistence mechanism can be shared or reused.

Cover:

- Historical strength logging.
- Workout construction.
- Structured workouts.
- Exercise selection and partially entered results.
- Other comparable unfinished forms where appropriate.

Verify persistence across:

- Application backgrounding.
- Process termination.
- Application restart.
- Navigation away and return.
- Explicit save.
- Explicit discard.
- Interrupted or failed writes.

Drafts must not be treated as completed training, generate PBs or affect coaching until appropriately saved.

Prevent duplicate workouts and stale drafts.

Use real production storage in regression tests, not solely mocked repositories.

Investigate the outstanding iPhone crash. Establish the root cause where possible and introduce a meaningful regression test.

Do not mark an intermittent crash resolved simply because it fails to reproduce after a dependency update.

Checkpoint E — Functional corrections and usability

Address the remaining findings allocated to 0.40.

Include the following:

Exercise selection and historical logging

Review the supplied screenshots and correct:

- Inconsistent exercise-list alignment.
- Unnecessary duplicate headings.
- Excessive header and control spacing.
- Keyboard obstruction of input fields.
- Poorly aligned search results and result counts.
- Inconsistent exercise selection presentation.

Reuse existing exercise illustrations where they improve recognition without introducing unnecessary clutter or performance costs.

Review common exercise aliases, including Dumbbell Squat and Press versus Dumbbell Thruster. Do not merge genuinely different movements merely because their names are similar.

Equipment correctness

Correct invalid equipment assumptions, including treating a fixed overhead pull-up bar as suitable for inverted rows.

Ensure substitutions respect actual equipment, setup requirements and movement suitability.

Workout duration

Restore and verify our established hard upper limit for requested workout duration.

Generated workouts must not silently exceed the user's available time.

Do not artificially pad workouts to reach a duration target.

Explain meaningful shortfalls when equipment, experience, recovery or safety constraints prevent a longer suitable workout.

Post-race continuity

After the final race in a programme, offer appropriate next steps:

- Recovery.
- Maintenance training.
- Continuing general fitness.
- Selecting a new goal or race.

Do not automatically commit the athlete to a new programme without their consent.

Checkpoint F — Exercise Library access

Expose the existing exercise catalogue through Settings.

Place the entry near Training words, maintaining our established Settings design standards.

Reuse the existing catalogue, illustrations, exercise guides and muscle maps.

Provide appropriate search and existing filters where practical.

This is an accessibility and discoverability improvement, not the full future Exercise Wiki.

Do not create a second exercise database or duplicate exercise guidance.

Retain the future Exercise Wiki requirements, including detailed training benefits, sport-specific applications, progressions and educational filters, in the roadmap.

Checkpoint G — Activity Analysis redesign

I want to improve the presentation of recorded workout information.

The current recorded-route screen resembles an engineering diagnostic display rather than a polished fitness application.

Adopt the following Activity Analysis design philosophy.

Permanent workout summary

Retain prominent headline statistics above the analysis area.

For running, these should include relevant available measurements such as:

- Distance.
- Duration.
- Average pace.
- Average heart rate.

Use clear typography, compact spacing and consistent metric formatting.

Swipeable analysis cards

Introduce a reusable analysis-card component with horizontal swiping and visible navigation.

For running, consider:

- Kilometre splits.
- Pace.
- Heart rate.
- Elevation.
- Recorded route.
- Dream Route.

Users must be able to select cards directly without relying exclusively on swipe gestures.

Where useful, provide access to expanded detailed analysis.

Do not hide important information behind undiscoverable gestures.

Avoid empty cards, invented measurements and misleading zero values.

Chart presentation

Establish consistent visual standards for charts:

- Clearly labelled axes and units.
- Meaningful scales.
- Readable labels.
- Appropriate light and dark appearance.
- Accessible colours.
- Clear identification of fastest and slowest splits.
- Honest handling of missing measurements and recording gaps.
- No misleading interpolation or excessive smoothing.

Move lengthy technical explanations into appropriate information panels while retaining accessible descriptions.

Recorded GPS route

Do not integrate Google Maps, Mapbox, OpenStreetMap tile services or other external mapping infrastructure for this release.

Instead, improve our existing offline GPS route visualisation.

Display the actual recorded route outline on a clean, understated background.

Where supported by reliable recorded data, allow:

- Pace-coloured route segments.
- Heart-rate-coloured route segments.
- A plain route view.
- Start and finish markers.
- Kilometre markers.
- Clear faster-to-slower legends.

Heart-rate colouring must only be offered where readings can be reliably associated with recorded route timestamps.

Preserve genuine route geometry and recording gaps.

Do not invent geographical context or alter the route to make it aesthetically pleasing.

Ensure colour is not the only way to distinguish performance information.

Dream Route

Investigate reusing our existing Dream Location maps and course assets.

The intention is to show how far an athlete's completed run would take them along a selected dream race course, such as the London Marathon.

Where accurate course geometry and distance indexing already exist, consider displaying:

- Highlighted virtual course progress.
- Distance completed.
- Percentage completed.
- Remaining course distance.
- Relevant landmarks where verified.

Clearly distinguish virtual progress from the athlete's actual recorded GPS route.

Support treadmill and outdoor runs where applicable.

Do not introduce external mapping services, recurring costs or unnecessary network dependencies.

If the existing assets are insufficient for accurate progress visualisation, document the missing requirements rather than inventing course positions.

Individual-run visualisation is the initial priority. Persistent cumulative Dream Route challenges can remain a future enhancement if they require substantial additional work.

App-wide applicability

Design the analysis-card component so it can subsequently be reused for:

- Strength.
- Conditioning.
- Bouldering.
- HYROX.
- Health and recovery analytics.

Do not undertake an unnecessary redesign of every sport during 0.40.

Implement the running redesign first and reuse the component elsewhere only where straightforward and proportionate.

Before substantial implementation, assess the existing architecture and produce representative visual designs.

If this redesign proves materially larger than expected, explain the effort and propose a bounded 0.40 implementation rather than allowing it to delay essential corrections.

Checkpoint H — Real-World Workout Reference Library

I am supplying the original photographs of my gym workout boards alongside this prompt.

Incorporate them into the permanent reference library.

These are workout prescriptions, not necessarily records of exercises or repetitions I personally completed.

Preserve:

- Original photographs.
- Dates where known.
- Transcribed prescriptions.
- Block durations.
- Exercise choices.
- Repetition ladders.
- Optional exercises.
- Interchangeable conditioning stations.
- Finishers.
- Ambiguous or unconfirmed details.

Use them as reference scenarios for future programme generation, logging and assurance.

Exercise clarifications:

- Bird dog row on 21 December was performed on a bench with the opposite leg extended.
- Banded goblet squat was performed holding a kettlebell in the goblet position, with a resistance band just below the knees.
- Spartan Rotation refers to an alternating cross-body dumbbell lifting movement involving lateral weight transfer, hip hinging and controlled rotation. Exact technique requires further verification.
- The resistance band flutter remains unconfirmed. Do not invent its execution.

Retain our agreed threshold of at least seven confirmed missing exercises before commissioning another catalogue and illustration batch.

Check existing exercises and aliases before classifying movements as missing.

Do not treat incomplete photograph evidence as a blocker for unrelated 0.40 corrections.

Checkpoint I — Preserve and reconcile the future roadmap

Our recent discussions have established additional requirements that must not be lost.

I want the next major coaching release to address these coherently rather than creating several overlapping implementations.

Advanced strength and conditioning

Include:

- Meaningful longitudinal running and strength progression.
- Evidence-led training phases and reassessment.
- Avoidance of unjustified programme stagnation.
- Flexible exercise measurements combining weight, repetitions, duration and distance where appropriate.
- Weighted and assisted calisthenics.
- Timed repetition trials.
- Intelligent AMRAP, EMOM, circuit, ladder and interval generation.
- Greater conditioning variety.
- Muscle-group selection and prioritisation.
- Gym, home and park training.
- Resistance-band support.
- Reusable equipment and training-location profiles.
- Different session durations and locations on different days.
- Duration selection in five-minute increments, including 10, 15, 20, 25, 30, 35, 40, 45, 50, 55 and 60 minutes, longer durations and appropriate custom values.
- Optional exercises and interchangeable conditioning stations.
- Meaningful progression within the selected workout format.

For programmes covering multiple training locations, retain continuity in the training objective while selecting exercises appropriate to each location.

Do not require identical main lifts where equipment differs.

Maintain separate comparable progression histories and PBs for different exercises.

Imported gym workout enrichment

Investigate importing strength and conditioning workouts from Health Connect and Apple Health.

Allow users to open an imported workout and retrospectively add their actual exercises, sets, weights, repetitions and timed results.

Where available, retain imported:

- Session duration.
- Heart-rate readings.
- Average and maximum heart rate.
- Heart-rate timelines.
- Calories.
- Source information.

Allow linking to planned workouts and confirming or correcting actual results.

Prevent duplicate sessions, duplicate health exports and double-counting of training exposure.

Refreshing the imported record must not overwrite manually entered exercise results.

Heart rate alone must not determine muscular fatigue or strength-training recovery.

Verify what Samsung Health and Apple Health actually expose rather than assuming every measurement is available.

Future Exercise Wiki

Retain the full educational Exercise Wiki as a subsequent enhancement.

Reuse one authoritative exercise catalogue and extend its metadata rather than creating duplicate content.

Include primary and supporting training benefits, technique, common mistakes, progressions, alternatives and sport-specific applications.

Release sequencing

My preference remains to combine closely related advanced coaching, measurement, equipment and programme personalisation work into one coordinated major update, using internal checkpoints.

Do not artificially separate features that require changes to the same underlying architecture.

However, identify genuine migration, complexity or assurance risks that justify separate releases.

Present a reconciled roadmap at the end of 0.40.

Checkpoint J — Validation and publication

Follow our permanent Testing and Assurance policy.

Use the lowest verification level that provides sufficient evidence.

For visual changes:

- Reuse valid existing screenshots.
- Capture fresh screenshots of changed screens during existing test sessions.
- Batch screenshot requirements.
- Avoid unnecessary environment initialisation.
- Verify relevant light, dark, large-text and small-screen states.

For functional changes:

- Use appropriate interactive and automated verification.
- Exercise real production storage.
- Verify linked functionality and cross-platform behaviour.
- Retain meaningful regression tests.

Do not use screenshot inspection as a substitute for functional verification.

Retain all applicable release gates, signed upgrade validation, backup compatibility, artifact provenance and publication checks.

Verify that existing training records, goals, programmes, preferences, health connections and diagnostic information remain intact.

Reuse successful test evidence and compatible build artifacts where our established equivalence requirements are satisfied.

Do not rerun tests or rebuild applications solely because a merge occurred.

Update the authoritative documentation, release notes, screenshots and handover instructions proportionately.

Report actual application sizes and changes from 0.39.

Once all required conditions are met, merge 0.40 to main and publish the development build using our established release process.

Do not begin 0.41 automatically.

Final delivery report

Provide:

- Campaign 001 closure status.
- CI improvements and measured savings.
- Finding-by-finding remediation status.
- Additional defects discovered and corrected.
- Before-and-after screenshots.
- Draft persistence and real-storage evidence.
- Android and iPhone verification results.
- Activity Analysis and Dream Route implementation status.
- Outstanding physical-device requirements.
- Remaining limitations.
- Signed upgrade and backup verification.
- Release artifact sizes and checksums.
- Runner usage and evidence reuse.
- Reconciled future roadmap.

Be explicit about anything deferred, partially verified, unsupported or unresolved.

The objective of 0.40 is to conclude the current remediation phase with a reliable, polished application and establish the foundation for our next major coaching development cycle.

Proceed sequentially.
