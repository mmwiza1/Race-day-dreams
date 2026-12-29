# The owner's brief, 29 December 2026

Copied word for word.

---

Race Day Dreams — Comprehensive Product Assurance Campaign 001

1. Authorisation and objective

I approve your recommendation to undertake the full Comprehensive Product Assurance Programme against the published Race Day Dreams 0.39.0-test1, build 57.

This is the first formal campaign under our newly established permanent Testing and Assurance philosophy.

We have completed five development cycles since the previous comprehensive product audit, resolving 60 of the original 65 findings, with one partially resolved, two dependent on physical devices and two reserved for future development.

The purpose of this campaign is to establish how well Race Day Dreams now performs as a complete, integrated product.

I want an independent, evidence-led assessment of the entire application, not simply confirmation that previous development work was successful.

Be critical, objective and thorough. Identify weaknesses, regressions, architectural concerns, unnecessary complexity, missed opportunities and areas where the application performs particularly well.

Do not inflate scores or interpret passing automated tests as proof of complete product quality.

2. Scope and operating rules

Use the exact published 0.39 baseline. Record the source commit, build identity, published artifact checksums and relevant environment details.

Create one dedicated draft assurance PR.

Complete the campaign through sequential, resumable checkpoints, pushing completed evidence and updating handover documentation after each checkpoint.

Do not:

- Modify production application code.
- Automatically correct discovered defects.
- Introduce new features.
- Begin 0.40 development.
- Publish another application release.
- Merge the assurance PR without my approval.
- Modify Codex's showcase PR #114.
- Activate CI Stage 2.
- Change GitHub repository protection settings.

Audit-specific test harnesses, synthetic fixtures, investigation scripts and reporting tools are permitted where necessary. Keep them clearly separated from production functionality.

If you discover a critical data integrity, security or safety issue, notify me immediately with the evidence and recommended response.

Otherwise, continue through the checkpoints without requiring approval between each one.

Follow the authoritative Testing and Assurance policy and repository agent instructions throughout.

3. Permanent testing philosophy

Our development philosophy is now:

Test what needs testing, retain trustworthy evidence, avoid unnecessary repetition, and periodically assess the entire product.

This campaign is intentionally comprehensive. It must not become a mandatory full-app testing requirement for every ordinary development release.

During this campaign:

- Reuse existing evidence where the tested functionality, relevant code, dependencies, resources, configuration and environment remain equivalent.
- Distinguish reused evidence from newly executed testing.
- Retain successful results between checkpoints.
- Avoid rebuilding identical application artifacts unnecessarily.
- Avoid rerunning successful unrelated checks after failures.
- Use Linux for suitable shared-code, compilation, analytical and automated investigations.
- Use macOS for native iOS testing and Apple-specific verification.
- Use Android emulators and iOS simulators for genuine interactive testing.
- Respect the established release and evidence integrity requirements.
- Never count skipped, cancelled, missing, expired or mismatched evidence as passed.

The previous estimate of approximately 700 Linux and 640 Mac runner minutes is a planning estimate, not an arbitrary limit.

Report actual runner usage without double-counting jobs repeated in GitHub's retry history.

Keep Stage 2 disabled. Retain its observation mechanism where relevant, but do not initiate unnecessary release workflows solely to collect observations.

Checkpoint 25A — Baseline, inventory and assurance planning

Review the authoritative repository documentation, previous audits, findings registers, release records, current test inventory and Testing and Assurance policy.

Establish a complete and current inventory of:

- Features and subfeatures.
- Screens, dialogs, sheets, forms and meaningful screen states.
- Navigation routes and entry points.
- User journeys.
- Shared and platform-specific functionality.
- Storage and backup responsibilities.
- Coaching engines and decision policies.
- External integrations.
- Permissions.
- Dependencies.
- Accessibility requirements.
- Existing automated and interactive test coverage.

The current inventory contains approximately 51 features, 150 pages and 28 journeys. Treat these as starting figures, not fixed limits.

Discover any missing functionality or meaningful screen states.

Explicitly identify:

- The 31 pages previously never opened on at least one platform.
- The 102 pages changed since their last walkthrough.
- The 14 journeys unfinished on at least one platform.
- All outstanding and partially resolved findings.
- Any previously resolved findings requiring renewed verification.

Produce a coverage matrix showing what will be tested, how it will be tested and what constitutes sufficient evidence.

Every inventory entry must receive a final disposition.

Do not silently remove difficult-to-test functionality from the inventory.

Checkpoint 25B — Comprehensive Android assessment

Interactively assess the entire reachable Android application using the published release artifact wherever practical.

Use the supported Android version matrix, including Android 9, 15 and 16, with Android 15 as the principal environment for comprehensive visual walkthroughs.

Use version-specific testing where platform behaviour differs.

For every screen and meaningful state, assess:

- Correct functionality.
- Navigation and back behaviour.
- Loading, empty, populated and error states.
- Data entry and validation.
- Saving, editing and deletion.
- Confirmation and cancellation.
- Responsiveness.
- Visual hierarchy.
- Text readability.
- Touch targets.
- Accessibility semantics.
- Light and dark appearance.
- Large text.
- Narrow screen layouts.
- Consistency with our established UI design standards.

Where appropriate, test normal, invalid, boundary and unusually large inputs.

Actually operate controls and verify their outcomes. Opening a screen and capturing a screenshot is not sufficient to establish that its functionality works.

Capture and index meaningful visual evidence.

Distinguish emulator observations from physical-device verification.

Checkpoint 25C — Comprehensive iOS assessment

Conduct an equivalent native assessment of the iPhone application using macOS and iOS simulators.

Do not rely predominantly on shared Kotlin code inspection or Android behaviour to infer iOS correctness.

Cover:

- Every reachable iOS screen and meaningful state.
- Native navigation and presentation.
- Forms, keyboard behaviour and input validation.
- Workout recording and interruption recovery.
- Programme creation and activation.
- Running, strength, bouldering and HYROX functionality.
- Goals, races and calendar functionality.
- History, filters and analytics.
- Backup, restore and deletion.
- Widget configuration and supported simulator behaviour.
- Accessibility semantics.
- Large text, narrow displays and appearance modes.

Revisit the incomplete sixth iOS journey from 0.39.

Investigate the previously intermittent return-to-recording stall.

Produce a detailed Android/iOS parity matrix.

For each difference, classify it as:

- Intentional platform convention.
- Equivalent functionality with different presentation.
- Missing functionality.
- Confirmed defect.
- External platform restriction.
- Unverified behaviour.

Where simulator signing or entitlements prevent testing, record the limitation rather than marking the functionality as passed.

Do not reintroduce the public simulator download.

Checkpoint 25D — End-to-end journeys and cross-feature integration

Expand the existing journey inventory wherever necessary.

Test complete journeys using realistic synthetic athlete profiles and actual production storage paths.

Include at least the following scenarios:

1. New athlete onboarding through first completed workout.
2. Beginner runner preparing for a first race.
3. Experienced runner managing multiple races.
4. Strength athlete creating a programme and pursuing a measurable goal.
5. Hybrid athlete balancing running and gym sessions.
6. Boulderer recording sessions, attempts, sends and projects.
7. HYROX athlete progressing through training and race preparation.
8. Athlete training with limited home equipment.
9. Athlete returning after prolonged inactivity.
10. Athlete experiencing fatigue, illness or interrupted training.
11. Athlete changing goals, race priorities or available training days.
12. Athlete moving, skipping, replacing or partially completing sessions.
13. Athlete recording historical workouts.
14. Athlete correcting or deleting previously recorded activities.
15. Athlete importing health and activity data.
16. Athlete backing up, restoring or migrating their data.
17. Athlete experiencing an interrupted recording or application restart.
18. Athlete using the application offline.

Explicitly test linked functionality.

Examples:

- Completing a workout updates History, Progress, personal bests, recovery, adherence and relevant coaching decisions.
- Editing a workout correctly recalculates dependent metrics.
- Deleting an imported activity does not cause unwanted reimport.
- Changing a goal affects the appropriate programme without corrupting existing history.
- Moving a session updates Calendar, Today, Plan and applicable widgets.
- Completing a race influences subsequent recovery and training.
- Accepting or reversing a coaching recommendation produces consistent results.
- Correcting strength data updates personal bests and progression decisions.
- Restoring a backup reconstructs relevant functionality, not merely database rows.

Verify outcomes after closing and reopening the application.

Test Android and iOS separately where native implementation or presentation differs.

Record expected outcomes, actual outcomes, evidence and any discrepancies.

Checkpoint 25E — Coaching intelligence and longitudinal assessment

Conduct a comprehensive, research-led assessment of all coaching disciplines:

- Running.
- Strength.
- Hypertrophy.
- Conditioning.
- Mobility and stability.
- Bouldering.
- HYROX.
- Hybrid and concurrent training.
- Recovery and health-informed recommendations.

Review applicable authoritative guidance and research, including ACSM, NSCA, relevant endurance and concurrent-training research, climbing research and official HYROX requirements.

Distinguish full-text research from abstracts, professional guidance, established coaching conventions and engineering judgement.

Do not claim scientific validation where evidence is insufficient.

Athlete profiles

Assess a representative range of athletes, including:

- Complete beginners.
- Returning athletes.
- Intermediate and experienced athletes.
- Strength-focused athletes.
- Hypertrophy-focused athletes.
- Runners targeting 5K, 10K, half marathon and marathon distances.
- Hybrid athletes.
- Bouldering-focused athletes.
- HYROX Singles and Doubles athletes.
- Athletes with limited equipment.
- Athletes with restricted training time.
- Athletes with multiple competing goals.
- Athletes experiencing fatigue, illness or training interruptions.
- Athletes with missing, inconsistent or limited historical data.

Generate and inspect programmes over 4, 8, 12 and 24 weeks, and 52 weeks where appropriate to the objective.

Use deterministic, reproducible simulations and realistic variations in athlete behaviour.

Do not simply test whether programme generation succeeds.

Assess whether the resulting programmes are actually appropriate.

Running assessment

Examine:

- Weekly mileage and progression.
- Long-run development.
- Easy and quality session distribution.
- Race-specific preparation.
- Tapering and recovery.
- Multiple race priorities.
- Missed training.
- Return after illness or inactivity.
- Pace and effort prescriptions.
- Adaptation to recorded performance.
- Feasibility relative to athlete history.

Strength assessment

Examine:

- Exercise selection.
- Equipment compatibility.
- Training specificity.
- Progressive overload.
- Repetition and load progression.
- Strength and hypertrophy volume.
- Direct and indirect muscle exposure.
- Movement balance.
- Unilateral training.
- Core stability.
- Exercise difficulty.
- Rest intervals.
- Session duration accuracy.
- Meaningful variety.
- Goal-specific exercise frequency.
- Personal best recognition.
- Plateau management.
- Deloading and recovery.

Review whether the engine produces useful workouts rather than filling time with unnecessary exercises or excessive volume.

Pay particular attention to experienced sessions with unusually high working-set counts and beginner sessions with limited equipment.

Conditioning and HYROX assessment

Examine:

- Exercise combinations.
- Block structures.
- Work-to-rest relationships.
- Progression of conditioning demands.
- Station exposure.
- Compromised running.
- Equipment substitutions.
- Training versus race performance.
- Race-specific preparation.
- Fatigue management.
- Suitability for beginners.
- Preservation of strength and running objectives.

Investigate the previously observed HYROX running-distance reset after the final half marathon.

Hybrid assessment

Assess the entire athlete rather than treating each discipline as an isolated programme.

Investigate:

- Consecutive demanding lower-body days.
- Strength work before demanding runs.
- Grip-intensive training before climbing.
- Accumulated fatigue.
- Recovery opportunities.
- Full rest days.
- Race prioritisation.
- Competing strength goals.
- Coaching recommendation frequency.
- Repeated or contradictory guidance.
- Athlete control over adaptations.

Revisit the 0.37 findings concerning prolonged periods without full rest, strength-first scheduling conflicts and repeated coaching recommendations.

Determine whether the 0.38 message-repetition improvements have preserved the visibility of important guidance.

Do not impose arbitrary universal rest requirements or introduce unsupported readiness scores.

Permanent owner regression scenario

Include a representative scenario based on my own objectives:

- Three half marathons in May 2027.
- A sub-two-hour objective for the principal half marathon.
- Three gym sessions per week.
- Typical gym availability of 45–60 minutes.
- Existing squat benchmark of 87 kg for 10 repetitions.
- Long-term goal of 100 kg for 10 repetitions.
- Running and strength development without unnecessarily compromising either discipline.
- A separate hypothetical HYROX scenario after the half-marathon season.

Clearly label any synthetic race dates, priorities, training history or other assumptions.

Test running-first, balanced and strength-first preferences.

Show actual generated weekly schedules, not merely aggregate statistics.

Include ordinary development weeks, demanding weeks, race preparation, the periods between all three half marathons, post-race recovery and subsequent strength development.

Do not promise that the athlete will achieve a particular result.

Checkpoint 25F — Real-World Workout Reference Library

This is a major component of the campaign.

I have supplied nine photographs covering six gym sessions from December 2026.

Two sessions were previously incorporated into the repository. Expand and reconcile the library so that all six are represented without duplication.

These are real-world workout prescriptions, not confirmed completed workouts.

Do not invent completed repetitions, weights, rounds, effort ratings or results.

Where the original photographs are available, retain them alongside the transcriptions, subject to appropriate privacy and repository-size considerations.

If you cannot access the original photographs, record that limitation and request them rather than creating substitute images.

Reference 1 — 5 December 2026

Structure: four seven-minute blocks, followed by a Trial by Fire endurance challenge.

Block 1 — 7 minutes

- Incline dumbbell press: 10/8/6/4 repetitions.
- Seated rear delt fly: 12–14 repetitions.

Block 2 — 7 minutes

- Adductor sliders: 6–8 repetitions.
- Side clamshells: 12 repetitions.
- Optional Q-rope pulldowns: 20, measurement unit unconfirmed.

Block 3 — 7 minutes

- Zottman curls: 8–10 repetitions.
- Bulgarian split squats: 8–10 repetitions.

Block 4 — 7 minutes

- Kettlebell tightrope rotations: 10 each side.
- Kneeling overhead press: 8–10 repetitions.

Trial by Fire

The board identifies:

- Single-leg wall sit: one minute per leg.
- Plank hold.
- Resistance band flutter for one minute followed by a one-minute hold.
- Plate squat to overhead press, with one-minute and two-minute half-weight options indicated.

The board describes a two-minute Trial by Fire. The exact selection and sequencing rules are unconfirmed. Do not assume all four challenges are compulsory or invent the resistance band movement.

Reference 2 — 11 December 2026

Structure: five blocks of 5.5 minutes, followed by a one-minute finisher.

Block 1

- Foot-elevated single-leg hip thrust: 10–12 repetitions.
- Air bike: 6–8, measurement unit unconfirmed.

Block 2

- Medicine ball dead bugs: 16–20 repetitions.
- Incline dumbbell press: three-repetition warm-up followed by an 8RM retest.

Block 3

- Cable face pulls: 10–12 repetitions.
- Kettlebell swings: 10–12 repetitions.

Block 4

- Trap-bar deadlift: 5–7 repetitions.
- Dumbbell thrusters: 10–12 repetitions.

Block 5

- Single-arm dumbbell row: 6–8 repetitions.
- Q-rope pulldowns: 20, measurement unit unconfirmed.

One-minute finisher — athlete choice

- Overhead marches.

OR

- Jumping lunge and jump squat combination.

Reference 3 — 21 December 2026

Structure: three nine-minute blocks, a three-minute core block and a separate finisher.

Block 1

- Bird dog row: 8 repetitions each side.
- Kettlebell sumo deadlift: 8 repetitions.
- Weighted dead bug: 20 repetitions.

Block 2

- Banded pause squat: 10 repetitions.
- Standing dumbbell Arnold press: 10 repetitions.
- Bicep curl: 10 repetitions.

Block 3

- Single-arm dumbbell bench press: 8 repetitions each side.
- Alternating reverse lunges: 16 repetitions.
- SkiErg sprint: 100 metres.

Core — 3 minutes

- Plank leg raises: 10 repetitions.
- Side V-ups: 10 repetitions.
- Bicycle kicks: 10 repetitions.

Finisher

- Kettlebell swings.
- Medicine ball slams.

The board marks the finisher as 30 × 2. Thirty-second intervals repeated twice are a plausible interpretation, but this is not confirmed.

The weighted dead bug variation previously described involves holding a weight above the chest with extended arms while alternating leg movements.

Reference 4 — 23 December 2026

Structure: Pods, 14/7/7/3 minutes.

Block 1 — 14 minutes

- Barbell squat: 10/8/6/8/10 repetitions.
- Single-arm kettlebell gorilla row: 8 repetitions.
- Medicine ball slams: 10 repetitions.

Block 2 — 7 minutes

- Split squats: 8 repetitions.
- Single-arm dumbbell bench press: 8 repetitions.
- Kettlebell swings: 10 repetitions.

Block 3 — 7 minutes

- Single-leg glute bridges: 10 repetitions.
- Dumbbell Arnold press: 8 repetitions.

Finisher — 3 minutes

Repetition ladder: 2/4/6/8/6/4/2.

- Plank shoulder taps.
- Jumping jacks.
- V-ups.

Total prescribed block time: 31 minutes.

Reference 5 — 28 December 2026

Structure: three nine-minute blocks followed by a core HIIT finisher.

Block 1

- Three-point row: 6–8 repetitions.
- Split squats: 8 repetitions.
- Medicine ball slams: 10 repetitions.

The three-point row was performed standing with support from a box reaching chest height. Do not substitute a prone chest-supported row without checking the exact movement.

Block 2

- Trap-bar deadlift: 8/6/4/6/8 repetitions.
- Lateral shoulder raises: 10 repetitions.
- Q-rope pull: 20 seconds.

Block 3

- Dumbbell squat and press: 10 repetitions.
- Pull-ups: 6 repetitions.
- Dumbbell bench press: 8 repetitions.

Core HIIT finisher — three rounds

- Swings: 30 seconds.
- Alternating reverse lunges: 30 seconds.
- Elbow plank: 30 seconds.

Total prescribed work-block duration: 31.5 minutes, excluding any unrecorded rest, preparation, transitions or cooldown.

Reference 6 — 29 December 2026

Structure: Pods, 14/7/7/2 minutes.

Block 1 — 14 minutes

- Pyramid bench press: 10/8/6/8/10 repetitions.
- Banded kettlebell goblet squat: 15 repetitions.
- Optional medicine ball slams: 6 repetitions.

The banded goblet squat was performed holding a kettlebell in the goblet position with a resistance band just below the knees.

Block 2 — 7 minutes

- Barbell split squat: 6–8 repetitions.
- Single-arm dumbbell row: 10 repetitions.
- Athlete's choice of bike, SkiErg or Q-rope: 20 seconds.

Block 3 — 7 minutes

- Romanian deadlift: 8 repetitions.
- Dumbbell shoulder press: 8 repetitions, described as core-focused.

The precise shoulder press variation is unconfirmed.

Finisher — 2 minutes

- Elbow plank: 20 seconds.
- Bicycle kicks: 20 seconds.
- Oblique heel taps: 20 seconds.

Two rounds are implied by the duration, but not explicitly stated.

Total prescribed block duration: 30 minutes.

Required benchmark assessment

For each reference session, establish whether the current application can:

1. Represent the workout accurately.
2. Find the correct exercises in the catalogue.
3. Preserve the intended block structure.
4. Represent repetition ranges and ladders.
5. Support optional exercises.
6. Support interchangeable stations.
7. Support alternative finishers.
8. Handle unilateral repetitions.
9. Handle distance, time, load and repetition targets together.
10. Represent warm-up and strength retesting correctly.
11. Execute the workout using the existing timers and logging interface.
12. Record partial rounds and unfinished work.
13. Save, reopen, correct and repeat the workout.
14. Calculate appropriate personal bests and analytics.
15. Incorporate the workout into relevant recovery and coaching decisions.
16. Preserve the structure through backup and restore.

Test on Android and iOS.

Distinguish native support, workable but imperfect alternatives, missing functionality and genuine defects.

Do not silently simplify a reference workout to make the application appear capable of supporting it.

Programme generation comparison

Separately assess whether the application can independently generate similarly purposeful workouts.

Use comparable athlete objectives, equipment and available time.

Compare actual generated workouts against the reference library for:

- Exercise selection and combinations.
- Principal strength exercise prioritisation.
- Block duration.
- Time efficiency.
- Movement balance.
- Strength and conditioning integration.
- Variety.
- Stability and core work.
- Optionality.
- Progression potential.
- Recovery demands.
- Practicality in a busy gym.

Include 20, 30, 45, 60, 75 and 90-minute requests where appropriate.

Assess how generated workouts evolve across multiple weeks.

The objective is not to reproduce these six workouts exactly or treat them as scientifically optimal. They are practical benchmarks for workout structure, flexibility and usability.

Exercise catalogue review

Check exact exercise variants against the existing catalogue.

Pay particular attention to:

- Banded kettlebell goblet squat.
- Chest-height supported three-point row.
- Foot-elevated single-leg hip thrust.
- Kettlebell tightrope rotation.
- Adductor sliders.
- Weighted dead bug.
- Standing Arnold press.
- Kneeling overhead press.
- Relevant Q-rope variations.

Do not classify an exercise as missing until you have checked existing names, aliases, equipment variants and movement descriptions.

Maintain our existing missing-exercise backlog, including Spartan Rotation.

Do not add new exercises during this campaign. We will continue to batch confirmed missing exercises when seven or more have accumulated.

Checkpoint 25G — Data integrity, resilience and lifecycle testing

Given the substantial storage consolidation in 0.39, this is a high-priority checkpoint.

Assess:

- Shared storage correctness.
- Database integrity.
- Backward compatibility.
- Backup and restore.
- Cross-platform backup compatibility.
- Historical data preservation.
- Duplicate prevention.
- Interrupted writes.
- Failed transactions.
- Application termination.
- Restart recovery.
- Partial workout persistence.
- Deletion and correction.
- Migration idempotence.
- Large datasets.
- Malformed and incomplete input.
- Low-memory conditions.
- Insufficient storage where reproducible.
- Date, timezone and daylight-saving boundaries.
- Unit conversion and rounding.

Exercise actual production persistence paths rather than relying exclusively on mocks.

Use realistic synthetic datasets containing every supported activity and relevant storage state.

Review the four unpopulated tables in the 0.39 upgrade fixture. Populate them where meaningful and technically possible, or document why they cannot contain valid data.

Upgrade assurance

Assess upgrade compatibility from every previously published version.

Use authentic historical artifacts where available and practical.

Distinguish:

- Actual signed installation and upgrade.
- Historical database migration.
- Historical backup restoration.
- Source-level compatibility assessment.
- Unavailable historical evidence.

Do not imply that a backup migration test is equivalent to an authentic application upgrade.

Reuse equivalent evidence where justified and prioritise significant schema transitions and historically problematic migrations.

Revisit the 15.6 MB backup memory issue discovered during 0.39.

Test progressively larger and more complex datasets, recording memory requirements, execution time and any failures.

Do not invent device-performance conclusions from desktop results.

Checkpoint 25H — Architecture, reliability, security and performance

Conduct a fresh technical assessment of the application.

Architecture

Review:

- Shared versus platform-specific responsibilities.
- Storage consolidation.
- Gym Now decomposition.
- Coaching architecture.
- Programme generation and lifecycle.
- Duplicated business logic.
- Dependency boundaries.
- Unused code.
- Maintainability.
- Testability.
- Error handling.
- Documentation quality.

Determine whether previous architectural findings have genuinely been resolved or merely relocated.

Reliability

Investigate the remaining REL-03 issues:

- Intermittent iPhone return-to-recording stall.
- Unfinished strength set test instability.
- Previously unexplained test-page crash.
- Other intermittent failures identified during the campaign.

Distinguish application defects, test defects, infrastructure failures and unresolved causes.

Do not mark an issue resolved solely because repeated attempts did not reproduce it.

Security and privacy

Review:

- Current dependencies and known vulnerabilities.
- The remaining Kotlin build-tool security notice.
- Backup handling.
- File import and export.
- Input validation.
- Permission minimisation.
- Health data handling.
- Diagnostics sanitisation.
- Sensitive information exposure.
- Network behaviour.
- Release signing.
- Artifact provenance.
- GitHub workflow security.
- Repository protection limitations.

Use current authoritative vulnerability information where available.

Performance

Assess representative small, medium and large datasets.

Measure relevant:

- Startup behaviour.
- Screen loading.
- History filtering.
- Programme generation.
- Analytics calculations.
- Calendar rendering.
- Workout logging.
- Backup and restore.
- Memory usage.
- Storage growth.
- Widget updates.
- Recording behaviour.

Distinguish desktop, emulator, simulator and physical-device evidence.

Do not infer battery consumption from execution time alone.

Regression test effectiveness

Assess whether our tests genuinely detect important defects.

Where safe, use isolated audit-only fault injection or controlled mutation testing to verify that representative regressions are caught.

Prioritise data integrity, migration, recording, personal bests, programme persistence, recovery decisions and release-gate behaviour.

Never introduce deliberate faults into production branches or published artifacts.

CI assessment

Review the effectiveness of Stage 1 using available evidence.

Identify remaining redundancy, unreliable tests, evidence reuse opportunities and unnecessary machine usage.

Do not implement further CI changes during this campaign.

The formal CI efficiency review remains due after five releases under the new policy unless earlier intervention is justified.

Checkpoint 25I — Product quality, accessibility, artwork and competitor assessment

Assess the application as a product intended for real athletes, not simply as a technically functioning codebase.

User experience and visual design

Review:

- Overall navigation.
- Discoverability.
- Information architecture.
- Today, Plan, Calendar, Progress, Strength and Settings.
- Consistency of forms.
- Visual hierarchy.
- Information density.
- Workout logging efficiency.
- Error recovery.
- Plain-language coaching.
- Large text.
- Small displays.
- Light and dark themes.
- Accessibility.
- Consistency with our established design philosophy.

Retain the existing sport and section colour conventions.

Do not propose wholesale redesigns without evidence that the current approach causes meaningful usability problems.

Exercise illustrations and guidance

Review every unique exercise illustration and applicable exercise guide.

Reuse previous visual evidence only where the illustration, guide and relevant presentation remain unchanged and the evidence is sufficient.

Assess:

- Anatomical plausibility.
- Exercise technique.
- Equipment accuracy.
- Starting and finishing positions.
- Movement direction.
- Unilateral distinctions.
- Illustration consistency.
- Mobile readability.
- Muscle-map accuracy.
- Written instruction consistency.
- Safety guidance.
- Primary and supporting muscle classification.

Revisit the illustrations corrected in 0.38.

Identify any remaining misleading, ambiguous or low-quality artwork.

Do not generate replacement illustrations during the campaign.

Competitor assessment

Update our previous comparison against relevant running, strength, climbing, conditioning and hybrid fitness applications.

Include relevant products such as Runna, Strava, Garmin Connect, Nike Run Club, Samsung Health, Hevy, Strong, Fitbod, StrengthLog, Crimpd, KAYA, Vertical-Life and TrainingPeaks.

Consider additional relevant products where justified.

Distinguish:

- Direct hands-on testing.
- Official documentation.
- Published screenshots.
- Independent reviews.
- Marketing claims.
- Unverified functionality.

Do not imply hands-on experience where none exists.

Assess Race Day Dreams' distinctive proposition:

- Free and open source.
- Offline operation.
- No required account.
- No advertising or subscriptions.
- Integrated multi-discipline coaching.
- Athlete-controlled adaptation.

Identify where competitors provide genuinely better functionality or usability and where our approach offers meaningful advantages.

Do not recommend copying competitors merely because they implement a feature differently.

Future opportunities

Maintain a separate opportunities register for:

- Exercise Wiki and training education.
- Exercise training-benefit classifications.
- GPS recording within mixed workouts.
- Watch applications.
- Workout videos.
- Store distribution.
- Other justified product improvements.

These are not automatically defects or authorised development work.

The proposed Exercise Wiki should remain a future feature, with detailed technique, common mistakes, training benefits and sport-specific applications derived from the existing authoritative exercise catalogue.

Checkpoint 25J — Final assessment, scoring and roadmap

Produce a comprehensive final report supported by all completed checkpoints.

Scoring methodology

Retain the previous 0.35 scoring methodology wherever comparable.

The previous overall assessment was approximately 76/100 following the expanded interactive audit.

Do not change scoring weights retrospectively to make the application appear better.

Where methodology changes are necessary:

- Explain the reason.
- Provide a comparable score using the original methodology where possible.
- Present any revised score separately.
- Explain the effect of improved or reduced evidence coverage.

Provide individual assessments for:

- Overall product quality.
- Running.
- Strength.
- Conditioning.
- Bouldering.
- HYROX.
- Hybrid coaching.
- Health integration.
- Analytics.
- Usability.
- Accessibility.
- Visual design.
- Data integrity.
- Reliability.
- Performance.
- Security.
- Architecture.
- Platform parity.
- Testing and release maturity.

Provide individual screen and feature assessments.

Distinguish quality scores from evidence confidence.

An unverified feature must not receive the same assurance confidence as a comprehensively tested feature.

Findings register

Every finding must contain:

- Unique identifier.
- Title.
- Affected functionality.
- Affected platforms.
- Severity.
- Evidence.
- Reproduction steps where applicable.
- Expected behaviour.
- Observed behaviour.
- User impact.
- Root cause or current hypothesis.
- Recommended remediation.
- Suggested regression test.
- Dependencies.
- Estimated complexity.
- Recommended priority.

Classify findings as confirmed defects, probable defects, usability weaknesses, architectural debt, evidence gaps, external limitations or future opportunities.

Reconcile findings with the previous 65-item register.

Do not duplicate existing findings under new identifiers without explaining the relationship.

Development roadmap

Recommend a prioritised remediation programme beginning with 0.40.

Separate:

- Critical and high-priority corrections.
- Data integrity and reliability improvements.
- Coaching improvements.
- Usability and accessibility improvements.
- Technical debt.
- Physical-device-dependent work.
- Future functionality.

Do not assume every finding should be addressed in one release.

Recommend sensible release boundaries based on dependencies, risk and verification requirements.

Do not begin implementation.

4. Required final deliverables

Retain the complete campaign evidence in a clearly organised repository directory.

Provide:

1. Executive summary.
2. Comprehensive professional PDF report.
3. Editable DOCX report.
4. Markdown report.
5. Machine-readable findings register.
6. Spreadsheet containing feature, screen and journey coverage.
7. Android/iOS parity matrix.
8. Product and screen scorecards.
9. Searchable screenshot index.
10. Relevant screenshots and visual evidence.
11. Coaching research and evidence register.
12. Actual generated programme examples.
13. Longitudinal simulation results.
14. All six real-world workout reference transcriptions.
15. Workout representation and generation comparison matrix.
16. Data integrity and migration evidence.
17. Technical, security and performance assessment.
18. Regression test effectiveness assessment.
19. Updated physical-device testing checklist.
20. Prioritised remediation roadmap.
21. Updated permanent coverage inventory.
22. Campaign resource usage and evidence-reuse report.
23. Complete handover documentation.

Ensure the PDF and editable reports are professionally presented, readable and internally consistent.

Do not rely on a large unstructured screenshot collection. Index screenshots by platform, screen, state, build and relevant finding.

Avoid committing unnecessary duplicate artifacts, sensitive information or oversized raw logs.

5. Physical-device limitations

I will continue to undertake Android physical-device testing, and I may ask friends with iPhones to assist.

Prepare practical, prioritised checklists for us covering:

- GPS accuracy.
- Health Connect and Apple Health.
- Battery consumption.
- Locked-screen recording.
- Background operation.
- Timers, sounds and vibration.
- Notifications.
- Widgets.
- TalkBack and VoiceOver.
- Native maximum text sizes.
- External keyboard behaviour.
- Real-device installation and upgrades.
- General responsiveness.

Include clear instructions, expected outcomes and the evidence we should collect.

Separate tests that genuinely require a physical device from those that can be completed in emulators or simulators.

Do not delay the entire assurance campaign solely because physical devices are unavailable.

However, do not declare physical-device functionality verified without appropriate evidence.

6. Permanent assurance governance

Reinforce our existing permanent philosophy.

Every five published development cycles, assess whether another comprehensive assurance campaign is justified.

Recommend one earlier if accumulated risk warrants it, including:

- Significant architectural changes.
- Major storage or migration changes.
- Extensive cross-feature modifications.
- Repeated regressions.
- Unexplained reliability issues.
- Growing interactive coverage gaps.
- Security concerns.
- Major coaching changes.
- Platform divergence.
- Substantial changes to the release infrastructure.

The five-cycle checkpoint is a mandatory assessment point, not an automatic instruction to execute a campaign.

I retain the decision to approve, reduce, defer or reject a recommended campaign.

When recommending assurance, explain:

- Why it is needed.
- What has changed.
- Which areas lack sufficient evidence.
- What risks arise from deferral.
- The proposed scope.
- Estimated resource requirements.
- Whether a smaller targeted campaign would be sufficient.

Record my decision and any accepted deferral risks.

Do not duplicate authoritative policy documents or introduce contradictory agent instructions.

7. Completion requirements

Before declaring the campaign complete, reconcile all reports, registers, inventories and scorecards.

Report explicitly:

- Total features discovered and assessed.
- Total screens and meaningful states discovered.
- Screens interactively tested on each platform.
- Screens assessed through other evidence.
- Screens remaining unverified.
- Journeys completed, failed, partial or blocked.
- Exercise illustrations reviewed.
- Coaching scenarios executed.
- Real-storage scenarios executed.
- Upgrade and migration coverage.
- Findings by severity and classification.
- Previous findings independently reverified.
- Overall product score and comparable 0.35 score.
- Evidence confidence.
- Actual runner usage.
- Evidence reused.
- Physical-device limitations.
- Remaining risks.
- Recommended development priorities.

Do not claim complete coverage if meaningful gaps remain.

If a screen, journey or feature cannot be tested, explain precisely why, what alternative evidence exists and what would be needed to close the gap.

Complete all ten checkpoints, push the evidence to the dedicated draft PR and stop for my review.

Do not merge, publish, implement remediation or begin 0.40.

The desired outcome is the most comprehensive, objective and reproducible assessment of Race Day Dreams undertaken to date.
