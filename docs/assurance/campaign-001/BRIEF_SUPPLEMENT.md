<!-- The owner's supplementary brief of 29 December 2026, word for word. -->

Race Day Dreams — Comprehensive assurance and future strength coaching requirements

1. Context and scope

Continue from the current 0.39 development and comprehensive product assurance work.

I have identified several additional requirements through personally using the app, reviewing my gym sessions and considering how I previously trained outdoors with friends.

This prompt consolidates those requirements. Treat it as the authoritative supplementary brief rather than expecting separate prompts covering each item.

The objective is to make Race Day Dreams an excellent strength, conditioning and hybrid training application for conventional gym users, home users, outdoor athletes and people with limited equipment or training time.

Do not interrupt or compromise the comprehensive assurance campaign.

Investigate, reproduce, assess and document the requirements below. Distinguish confirmed defects, existing functionality, discoverability problems, incomplete functionality and genuinely new features.

Do not assume that every requested capability requires new code.

Do not implement substantial product changes or begin another release without my approval.

2. Historical workout logging — owner-reported issues

During historical workout logging on my Samsung Galaxy S24, I identified the following issues.

2.1 Exercise selection alignment

The exercise selection dialog displays exercise names and descriptions at inconsistent horizontal positions.

Some entries appear centred while others appear left-aligned.

Review the screenshots supplied by the owner and reproduce the issue.

Assess:

- Consistent leading-edge alignment.
- Exercise name and description hierarchy.
- Search result spacing.
- Long exercise names.
- Scrolling and clipped content.
- Keyboard appearance and dismissal.
- Small screens and large accessibility text.
- Light and dark appearance.
- Android and iPhone consistency.

Review other exercise selection dialogs for the same underlying problem.

Prefer correcting the shared component or design rule rather than applying an isolated workaround.

2.2 Historical workout input usability

Review the complete historical workout logging journey.

Check whether opening the keyboard obscures the active input, whether the screen scrolls appropriately and whether entering multiple exercises and sets is unnecessarily cumbersome.

Test saving, editing, removing and adding exercises, changing dates, copying previous sets, interruption recovery and reopening saved workouts.

Historical workout logging already exists. Do not create a duplicate entry point or incorrectly classify the entire feature as missing.

3. Flexible exercise measurements

Review the current exercise catalogue, measurement definitions, workout storage, logging interfaces, coaching logic and analytics.

Many exercises should support more than one valid measurement or prescription format.

Examples include:

- Bodyweight pull-ups for repetitions.
- Weighted pull-ups for repetitions.
- Pull-ups completed within a timed interval.
- Bodyweight or weighted dips.
- Timed press-ups.
- Kettlebell swings for repetitions or time.
- Weighted or unweighted lunges for repetitions or time.
- Weighted planks for duration.
- Squats performed for repetitions or during a timed conditioning station.
- Resistance band exercises measured through repetitions, duration and resistance settings.

Assess support for appropriate combinations of:

- Repetitions.
- External resistance.
- Duration.
- Distance.
- Completed rounds.
- Partial rounds.
- Resistance band or machine settings.
- Effort.
- Work and rest intervals.
- Assistance where applicable.

Do not treat these measurements as mutually exclusive when recording them together is meaningful.

For example, an athlete might perform 15 kettlebell swings with 24 kg in 30 seconds.

The app should be able to preserve all three measurements without inventing missing information.

Distinguish between:

1. The prescribed workout target.
2. The actual completed result.
3. The exercise's supported measurements.
4. The workout structure in which it appears.

A timed exercise must not automatically be considered completed simply because its timer expired.

Do not enable meaningless measurement combinations indiscriminately.

4. Weighted and assisted bodyweight exercises

Specifically investigate pull-ups, chin-ups, dips, press-ups, planks and other suitable bodyweight exercises.

Users should be able to record external resistance where appropriate, including weighted vests, belts, plates and dumbbells.

Assess whether assisted variants should use an explicit assistance measurement or a distinct exercise identity.

Preserve the distinction between:

- Bodyweight-only performance.
- Added external weight.
- Assistance.
- Unknown resistance.
- Actual recorded bodyweight, when relevant and available.

Do not treat missing weight as zero added weight unless that is explicitly established.

Do not automatically combine bodyweight, external resistance and assistance into misleading volume or personal-best calculations.

Review PB recognition, exercise history, progression, estimated strength metrics and muscle-group analytics for these exercises.

5. Exercise catalogue coverage and discoverability

Investigate whether Dumbbell Squat and Press is already represented by Dumbbell Thruster or another equivalent exercise.

If the movements are equivalent, improve aliases, search and discoverability rather than creating duplicate exercise identities.

If they are meaningfully different movements, document the distinction and propose the appropriate catalogue addition.

Review the other candidate exercises identified from my gym sessions, including the banded kettlebell goblet squat with a resistance band just below the knees.

Maintain the existing missing-exercise backlog and our agreed batch approach.

Do not add unnecessary exercise duplicates.

6. Exercise Library and Exercise Wiki

The Settings screen currently contains Training words but does not visibly provide the comprehensive standalone Exercise Library I previously requested.

Establish what already exists within the app, including exercise guides, catalogue browsing, muscle maps and exercise selection.

Assess the outstanding work required to provide a dedicated Exercise Library accessible directly from Settings, preferably near Training words.

Reuse the existing authoritative exercise catalogue, illustrations and muscle maps.

The proposed library should allow users to browse and search exercises independently of creating or recording a workout.

Assess filters for:

- Muscle groups.
- Equipment.
- Difficulty.
- Movement pattern.
- Training environment.
- Sporting application.
- Training benefits.

Each exercise guide should provide appropriate information about:

- Exercise setup.
- Correct execution.
- Breathing and bracing.
- Common mistakes.
- What to do and what to avoid.
- Relevant safety considerations.
- Primary and supporting muscles.
- Primary and supporting training benefits.
- Suitable alternatives.
- Progressions and regressions.
- Relevant applications to running, strength, conditioning, bouldering and HYROX.

Benefits may include strength, hypertrophy, muscular endurance, power, balance, stability, mobility, flexibility, coordination, grip strength, cardiovascular conditioning and movement control.

Distinguish primary adaptations from supporting benefits and explain where the benefit depends on how an exercise is performed.

For example, a plank primarily develops trunk stability and muscular endurance, with other supporting benefits.

Do not make unsupported claims or duplicate exercise information across separate databases.

7. Duration-first workout and programme generation

I previously performed AMRAP and EMOM workouts outdoors in parks with friends.

I want Race Day Dreams to support this style of training as effectively as conventional gym training.

Assess support for available training durations in five-minute increments:

10, 15, 20, 25, 30, 35, 40, 45, 50, 55, 60 minutes and onwards, alongside longer sessions and custom durations.

This should apply to both:

- Individual workouts generated through Gym Now.
- Progressive multi-week training programmes.

Users should be able to specify different available training durations on different days.

For example:

- Monday: 20 minutes.
- Wednesday: 35 minutes.
- Saturday: 50 minutes.

Users should also be able to temporarily shorten or extend a planned workout without unnecessarily rebuilding their entire programme.

The requested duration should represent the complete session, including appropriate preparation, working blocks, rest, transitions and cooldown where applicable.

Do not exceed a user's available time or artificially pad a workout to meet a duration target.

For shorter sessions, prioritise essential preparation and useful training rather than compressing an unrealistic amount of work into the available time.

Explain genuine limitations where the requested objective cannot reasonably be achieved within the available duration.

8. Training environments and equipment

Assess whether users can create and save training profiles for different environments.

Examples:

- Commercial gym.
- Home.
- Park or outdoor gym.
- Hotel gym.
- Travelling with limited equipment.

Outdoor training must not be assumed to mean bodyweight-only training.

A user may bring resistance bands, kettlebells, dumbbells, a skipping rope or other portable equipment.

An outdoor gym may provide pull-up bars, parallel bars, benches, boxes and other fixed equipment.

Assess support for equipment including:

- Bodyweight.
- Long resistance bands.
- Mini-loop resistance bands.
- Resistance tubes.
- Pull-up bars.
- Parallel bars.
- Benches and stable boxes.
- Dumbbells.
- Kettlebells.
- Weighted vests.
- Suspension trainers.
- Skipping ropes.
- Exercise mats.
- Existing conventional gym equipment.

Where relevant, allow users to distinguish resistance band types, available resistance levels and whether a suitable anchor is available.

Do not assume all bands are interchangeable.

Do not assign invented kilogram values to resistance bands.

The coaching engine must only prescribe exercises that can reasonably be performed with the equipment and facilities available.

Support temporary equipment changes without losing the athlete's usual preferences.

Assess whether reusable equipment profiles would reduce repeated setup.

9. Muscle-group selection

Users should be able to specify which muscles or body regions they want to train when generating individual workouts and progressive programmes.

Provide an automatic option where the coach determines appropriate muscle coverage.

Assess support for broad selections:

- Full body.
- Upper body.
- Lower body.
- Core.

And more specific selections:

- Chest.
- Back.
- Shoulders.
- Biceps.
- Triceps.
- Forearms and grip.
- Glutes.
- Quadriceps.
- Hamstrings.
- Calves.
- Adductors.
- Hip abductors.
- Other meaningful regions supported by the existing muscle map.

Support selecting multiple muscle groups.

Investigate whether the existing interactive muscle map could be reused for visual selection, alongside an accessible text-based alternative.

The user's selected muscles should influence exercise selection, working-set distribution, session structure and progression.

Distinguish between muscles the user wants to prioritise and muscles they explicitly want to avoid loading.

Do not assume that selecting chest means the shoulders and triceps cannot be involved in a compound movement.

Use the existing primary and secondary muscle classifications.

Avoid misleading direct-set counts and excessive overlapping volume.

Where appropriate, explain why a requested muscle combination, available equipment or time constraint limits the available exercises.

For multi-week programmes, consider whether users should be able to specify:

- The same muscle priorities across all sessions.
- Different muscle priorities on different days.
- Coach-selected training splits.
- Temporary muscle priorities for a single workout.

Preserve appropriate recovery and avoid unnecessarily training the same muscles hard on consecutive days.

Do not require users to understand anatomy to generate a useful programme.

10. Workout structures

Review and extend the assessment of the existing structured workout capabilities introduced in previous releases.

Assess support for generating and recording:

- Traditional strength sets.
- Supersets.
- Circuits.
- AMRAPs.
- EMOMs.
- Multi-minute EMOM variations.
- Timed intervals.
- Self-paced timed blocks.
- Ascending and descending ladders.
- Pyramid repetitions.
- For-time workouts.
- Core finishers.
- Mixed strength and conditioning sessions.

Users should be able to choose a preferred structure or allow the coaching engine to decide.

AMRAP must not automatically mean unsafe maximal effort.

EMOM prescriptions must allow realistic exercise completion and recovery within each interval.

Support appropriate exercise substitutions, optional stations and alternative equipment choices.

Assess the distinction between completing as many rounds as possible, completing as many repetitions as possible and performing self-paced work within a time limit.

Do not create separate competing workout engines for each structure.

11. Training objectives and intelligent coaching

Workout and programme generation should consider the user's objective alongside time, equipment, environment and muscle preferences.

Assess objectives including:

- General fitness.
- Strength.
- Hypertrophy.
- Muscular endurance.
- Conditioning.
- Power.
- Mobility.
- Balance and stability.
- Supporting running.
- Supporting bouldering.
- Supporting HYROX.
- Maintaining existing strength or fitness.

The coaching engine should choose appropriate exercises, training structures, volume, intensity, rest and progression based on these objectives.

Account for experience, training history, recent performance, fatigue, recovery and upcoming sporting commitments.

Do not prescribe a high-intensity conditioning session simply because an athlete has selected a short training duration.

Do not sacrifice progressive strength development solely to provide greater workout variety.

Maintain sufficient consistency to measure meaningful progress while introducing purposeful variation.

Use credible research and distinguish research-supported recommendations from coaching convention and engineering judgement.

12. Real-World Workout Reference Library

Use our existing Real-World Workout Reference Library as an additional benchmark.

Ensure all supplied gym boards are accounted for, including the sessions dated:

- 5 December 2026.
- 11 December 2026.
- 21 December 2026.
- 23 December 2026.
- 28 December 2026.
- 29 December 2026.

Some dates have multiple photographs showing different parts of the same session.

Reconcile the photographs, existing transcriptions and owner clarifications.

Where information is incomplete or ambiguous, record that explicitly rather than inventing missing exercises, timings or measurements.

These are prescribed workouts, not evidence that every exercise, repetition or round was completed.

Assess the app's ability to represent, generate, save, perform, historically record and analyse comparable sessions.

Pay particular attention to:

- Unequal block durations.
- Pyramid repetition schemes.
- Optional exercises.
- Alternative conditioning stations.
- Timed and repetition-based exercises within the same block.
- Weighted and unweighted movements.
- Short finishers.
- Unilateral exercises.
- Resistance band combinations.
- Equipment-specific exercise variations.
- Actual results differing from the prescription.

Do not simply hardcode these workouts into the coaching engine.

Use them to identify realistic workout structures and functional requirements.

13. Longitudinal programme assessment

Assess programme generation over 4, 8, 12 and 24 weeks.

Include representative scenarios such as:

1. Beginner training outdoors with no equipment.
2. Beginner training at home with resistance bands.
3. Intermediate outdoor athlete with bands and a pull-up bar.
4. Experienced athlete using weighted calisthenics.
5. Gym athlete focused on strength.
6. Athlete focused on specific muscle groups and hypertrophy.
7. Athlete performing short AMRAP and EMOM workouts.
8. Athlete with different available training times throughout the week.
9. Athlete alternating between gym and outdoor training.
10. Hybrid athlete balancing strength and running.
11. Boulderer developing pulling strength and grip.
12. HYROX athlete combining strength and conditioning.
13. Athlete returning after interrupted training.
14. Athlete temporarily reducing training time or equipment availability.

Assess all proposed five-minute duration increments through an appropriate automated test matrix, including boundary cases and custom durations.

Evaluate:

- Equipment suitability.
- Muscle-group coverage.
- Exercise difficulty.
- Realistic session duration.
- Appropriate work and rest.
- Progression.
- Exercise variety and consistency.
- Recovery.
- Conflicting training demands.
- Adaptation following missed or partial workouts.
- Personal-best and analytics accuracy.

Include actual generated example workouts and representative week-by-week programmes in the report.

14. User experience and accessibility

Maintain our established application design philosophy.

The additional flexibility must not make the app unnecessarily complicated.

Assess progressive disclosure, sensible defaults, saved preferences and optional advanced controls.

A beginner should be able to generate a useful workout without configuring every available option.

An experienced athlete should have meaningful control when they want it.

Review the relevant screens on Android and iPhone, including:

- Normal and large accessibility text.
- Small and large screens.
- Light and dark appearance.
- Keyboard interactions.
- Screen-reader semantics.
- Touch target sizes.
- Consistent alignment.
- Navigation and discoverability.

Provide actual rendered screenshots where investigating existing functionality.

Clearly label proposed mockups separately from existing application screens.

15. Architecture and data integrity

Preserve the architectural improvements delivered in 0.36 and 0.39.

Maintain one authoritative programme architecture, one exercise catalogue and shared storage, measurement and analytics rules wherever appropriate.

Do not introduce separate programme generators for parks, resistance bands, individual muscle groups, AMRAPs or EMOMs.

Assess whether the current architecture can support these requirements through extensions to existing policies and models.

Consider implications for:

- Existing workout history.
- Exercise identity.
- Personal bests.
- Progression.
- Backup and restore.
- Cross-platform compatibility.
- Health Connect and Apple Health.
- Training recovery.
- Programme adherence.
- Offline operation.
- Widgets and planned-session summaries.

Historical records must remain accurate.

Do not invent measurements, retrospectively reinterpret ambiguous data or create duplicate workout exports.

Identify any required database or backup migrations and their associated risks.

16. Assurance and testing philosophy

Follow the permanent Testing and Assurance policy introduced through the CI rationalisation work.

Use proportionate investigation and testing during this assessment.

Incorporate relevant existing evidence rather than unnecessarily repeating successful checks.

Use actual production storage paths when assessing persistence and linked functionality.

Where practical, assess the complete journey:

Preferences → generated workout → performed or historical workout → saved results → analytics → coaching adaptation → backup and restore.

Use Android, iPhone, Linux and macOS appropriately.

Distinguish simulator and emulator evidence from physical-device evidence.

Do not claim a physical-device capability has been verified when it has not.

Do not activate CI Stage 2 or alter release gates as part of this work.

Documentation-only changes must not unnecessarily trigger application test suites.

17. Required deliverables

Produce a consolidated assessment containing:

1. Existing functionality and verified capabilities.
2. Reproduced owner-reported defects.
3. Discoverability and usability issues.
4. Missing or incomplete functionality.
5. Exercise catalogue gaps and potential duplicates.
6. Proposed user experience and navigation.
7. Architecture and data-model implications.
8. Research and coaching recommendations.
9. Representative generated workouts and programmes.
10. Real-world workout compatibility assessment.
11. Testing and migration requirements.
12. Risks, dependencies and unresolved questions.
13. Recommended development priorities.
14. Proposed release sequencing.
15. Acceptance criteria for each proposed development area.

For each requirement, classify it as:

- Already supported.
- Supported but difficult to discover.
- Partially supported.
- Confirmed defect.
- New functionality.
- Requires further investigation.

Recommend which items should be addressed during 0.40 remediation and which should form subsequent feature releases.

Do not automatically place every requirement into 0.40.

If you disagree with any proposed approach, explain why and offer a better alternative.

18. Repository and handover

Record the requirements and findings in the appropriate authoritative repository documentation.

Maintain a clear handover so Claude, Codex or another development agent can continue the work without relying on conversation history.

Use the existing assurance campaign and repository workflow rather than creating competing documentation or parallel development branches unnecessarily.

Do not modify Codex's showcase PR #114.

Do not publish a new application version or begin substantial implementation without approval.

Complete the assessment, provide your recommendations and stop for my decision.
