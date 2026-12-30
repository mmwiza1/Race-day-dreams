# The owner's brief for 0.41, 30 December 2026

Word for word.

---

Race Day Dreams 0.41 — Adaptive Coaching 2.0

I approve commencement of 0.41.

Version 0.40.0-test1 / build 58 is our published baseline. Campaign 001 is closed, and PR #130 has been merged.

The objective of 0.41 is to significantly improve the intelligence, flexibility, personalisation and longitudinal effectiveness of our coaching system.

This should be one coordinated major feature release, rather than several overlapping implementations.

Our product philosophy remains:

The app recommends. The athlete decides. The plan adapts.

Permanent development requirements

- Maintain one draft development PR with sequential checkpoints.
- Do not launch parallel development agents.
- Push completed checkpoints to GitHub with clear handover documentation.
- Maintain CONTINUE_CODEX.md and the authoritative development documentation.
- Follow our established risk-based Testing and Assurance policy.
- Reuse existing functionality, successful test evidence and compatible build artifacts wherever appropriate.
- Do not introduce duplicate coaching engines, exercise databases, progression systems or workout representations.
- Do not introduce external AI services or runtime LLM dependencies.
- Preserve our free, open-source, offline-first and account-free product philosophy.
- Maintain Android and iPhone functionality through shared architecture wherever practical.
- Do not expand unrelated scope without approval.

Checkpoint A — Research, baseline and architecture

Before implementing changes, review:

- Campaign 001 findings and the reconciled roadmap.
- The current shared programme generator.
- Gym Now.
- Structured workout generation.
- Running programme generation.
- Strength goals and progression.
- HYROX and hybrid coaching.
- Exercise measurements and metadata.
- Programme storage, editing and lifecycle.
- The Real-World Workout Reference Library.
- Outstanding findings in docs/assurance/OUTSTANDING.md.

Research current evidence and recognised guidance concerning:

- Resistance training progression.
- Strength and hypertrophy programming.
- Muscular endurance.
- Concurrent endurance and resistance training.
- Calisthenics progression.
- Resistance-band training.
- AMRAP, EMOM and circuit training.
- Running endurance development.
- Periodisation, tapering and recovery.
- Mobility, balance and maintenance training.

Prioritise peer-reviewed research, systematic reviews, recognised professional organisations and relevant position statements.

Distinguish established evidence, reasonable coaching conventions and implementation judgement.

Do not imply that one training approach is universally optimal.

Establish quantitative baseline results against 0.40 before changing the coaching logic.

Investigate the programme stagnation identified during Campaign 001, including:

- Half-marathon long runs remaining at 16 km for extended periods.
- Strength programmes remaining substantially unchanged between early and late weeks.
- Conditioning programmes repeatedly rotating through a small number of workouts.
- Strength-first preferences not producing meaningful additional strength stimulus.
- Resistance bands and weighted calisthenics equipment having insufficient influence on generated programmes.

Establish an architecture and implementation plan before substantial changes.

Checkpoint B — Programme storage and shared training models

Review how programmes, planned workouts, completed workouts, exercise prescriptions and adaptations are stored.

Address the programme storage improvements identified in the reconciled roadmap.

Maintain one authoritative representation for:

- Training objectives.
- Programme phases.
- Planned sessions.
- Training locations.
- Available equipment.
- Exercise prescriptions.
- Structured workout blocks.
- Progression rules.
- Completed performance.
- User-approved adaptations.

Avoid unnecessary regeneration of active programmes.

Preserve:

- Existing training history.
- Personal bests.
- Active and historical programmes.
- Strength goals.
- Planned races.
- Saved workouts and structures.
- Accepted adaptations.
- User preferences.

Any migration must be safe, idempotent and tested using real production storage.

Do not reinterpret historical measurements without sufficient evidence.

Checkpoint C — Flexible exercise measurements

Extend the existing exercise measurement architecture so that appropriate exercises can support combinations of:

- Repetitions.
- External weight.
- Duration.
- Distance.
- Resistance-band settings.
- Machine settings.
- Bodyweight.
- Assistance.
- Unilateral results.

Do not restrict exercises to a single measurement type where meaningful combinations exist.

Examples:

- Pull-ups: repetitions, added weight, assistance or repetitions within a specified time.
- Push-ups: repetitions, added weight or timed repetition trials.
- Plank: duration, optionally with added weight.
- Kettlebell swings: weight and repetitions, or weight and repetitions within a time limit.
- Farmer's carries: weight, distance and duration.
- SkiErg and rowing: distance, duration and available machine results.
- Resistance-band exercises: repetitions, duration and band configuration where appropriate.

Distinguish prescribed targets from actual recorded performance.

Support maximum repetitions within a specified time and completion of a prescribed workload as quickly as appropriate.

Do not invent measurements that the athlete has not recorded.

Weighted and assisted calisthenics

Support meaningful progression for exercises such as:

- Pull-ups.
- Chin-ups.
- Dips.
- Push-ups.
- Squats.
- Lunges.
- Relevant core exercises.

Recognise weighted vests, dip belts, suitable resistance bands and assistance equipment.

Distinguish bodyweight, externally loaded and assisted performance.

Maintain comparable PBs and progression histories without treating assistance as added load.

Do not automatically equate different band colours, manufacturers or assistance configurations.

Ensure live logging, historical logging, programmes, Gym Now, structured workouts, analytics, backup and restore all use the same measurement rules.

Checkpoint D — Training locations and equipment intelligence

Introduce or extend reusable training-location and equipment profiles.

Support environments including:

- Commercial gym.
- Home.
- Outdoor park.
- Hotel.
- Travel.
- Custom locations.

Users should be able to define available equipment for each location.

Support different locations and equipment on different training days within one programme.

Allow temporary equipment changes for an individual workout without permanently modifying the profile.

Outdoor training

Recognise equipment such as:

- Fixed overhead pull-up bars.
- Suitable low bars.
- Parallel bars.
- Benches.
- Resistance bands.
- Weighted vests.
- Dip belts.
- Portable dumbbells and kettlebells.
- Bodyweight-only training.

Distinguish actual equipment capabilities and setup requirements.

A fixed overhead pull-up bar must not automatically qualify as an inverted-row station.

Resistance bands

Make resistance bands meaningfully influence exercise selection and progression.

Support relevant band types, anchor requirements and resistance configurations.

Do not invent kilogram equivalents for unspecified resistance bands.

Multiple training locations

Maintain continuity in training objectives across locations while allowing different suitable exercises.

For example, a gym-based barbell squat and a home-based goblet squat may serve a related objective but must retain separate performance histories.

Do not transfer PBs or progression loads between non-comparable exercises.

Checkpoint E — Muscle-group targeting and training preferences

Allow users to select the muscle groups they want to prioritise.

Support:

- Full-body training.
- Upper-body and lower-body training.
- Push and pull.
- Multiple selected muscle groups.
- Different muscle priorities on different days.
- Muscle groups to avoid or temporarily deprioritise.
- Coach-selected balanced coverage.

Reuse our existing muscle-region metadata and muscle maps.

Distinguish primary and supporting muscle involvement.

Do not count every secondary muscle as receiving the same stimulus as a primary muscle.

Allow users to pursue goals including:

- Strength.
- Hypertrophy.
- Muscular endurance.
- General fitness.
- Power.
- Mobility.
- Balance and stability.
- Maintaining fitness.
- Supporting running.
- Supporting climbing.
- Supporting HYROX.

The coach should explain meaningful compromises when selected preferences conflict with recovery, equipment availability or other goals.

Do not force every session to train every muscle group.

Checkpoint F — Duration-first programme generation

Allow users to select session durations in five-minute increments, including:

10, 15, 20, 25, 30, 35, 40, 45, 50, 55 and 60 minutes, alongside longer durations and appropriate custom values.

Support different durations on different days.

For example:

- Monday: 20-minute outdoor conditioning.
- Wednesday: 60-minute gym strength session.
- Friday: 35-minute home workout.

Allow users to adapt a planned workout when less time is available on a particular day.

The requested duration remains a hard upper limit for the planned session estimate.

Include realistic preparation, exercise execution, rest, transitions and cooldown where applicable.

Do not artificially inflate estimated duration.

Do not pad workouts with unnecessary sets, excessive rest or irrelevant exercises.

Where the full duration cannot be used safely or meaningfully, explain why.

Use our existing shared duration estimation and programme generation architecture.

Verify that short workouts remain useful rather than simply becoming incomplete versions of longer workouts.

Checkpoint G — Advanced structured workout coaching

Extend our existing structured workout functionality into more intelligent programme generation.

Support:

- AMRAP.
- EMOM.
- Alternating-minute EMOM.
- Circuits.
- Intervals.
- Ladders.
- Pyramids.
- For-time workouts.
- Self-paced timed blocks.
- Traditional strength sets.
- Mixed-format workouts.
- Finishers.

Do not assume that every timed block requires maximal effort.

Preserve appropriate intensity, technique, recovery and training objectives.

Programme generation

Users should be able to request a programme based on:

- Available training time.
- Training location.
- Equipment.
- Experience.
- Preferred workout formats.
- Muscle priorities.
- Training goals.
- Recovery and other sporting commitments.

For example, an athlete training in a park for 25 minutes with resistance bands and a pull-up bar should receive a suitable programme rather than a commercial-gym workout with unsuitable substitutions.

Real-world workout reference scenarios

Use the existing Real-World Workout Reference Library as permanent design and regression evidence.

Include the ability to represent:

- 5 × 5-minute blocks.
- 3 × 10-minute blocks.
- 2 × 14-minute blocks.
- Mixed-duration blocks.
- Repetition pyramids.
- Strength retests.
- Optional exercises.
- Interchangeable conditioning stations.
- Exercise-specific set limits.
- Unilateral repetition prescriptions.
- Rest for the remainder of a minute.
- Finishers.

In particular, the 30 December Pods session demonstrates the need for a three-set maximum on Cuban rotations within a 14-minute block, while other exercises follow different completion rules.

Do not treat workout-board prescriptions as completed athlete results.

Progression

Progress structured workouts through appropriate changes in:

- Repetitions.
- Resistance.
- Completed rounds.
- Work duration.
- Distance.
- Work-to-rest ratio.
- Movement difficulty.
- Completion time.
- Technique or consistency where meaningfully recorded.

Avoid increasing multiple demanding variables simultaneously without justification.

Do not reward incomplete repetitions, fabricated rounds or unsafe execution.

Checkpoint H — Longitudinal running coaching

Improve running programmes so they develop meaningfully over time.

Review:

- Training phases.
- Weekly mileage.
- Long-run progression.
- Easy and quality session distribution.
- Race-specific preparation.
- Recovery weeks.
- Tapering.
- Multiple-race seasons.
- Return after missed training.
- Maintenance after the final race.

Investigate the half-marathon long-run stagnation identified during Campaign 001.

Do not replace the current 16 km behaviour with an arbitrary universal minimum or maximum.

Long-run progression must reflect experience, recent training, available time, race proximity, weekly volume and recovery.

Support meaningful progression for 5K, 10K, half-marathon and marathon athletes.

Preserve appropriate conservative programmes for beginners and returning runners.

Do not increase mileage simply to demonstrate that progression exists.

Checkpoint I — Longitudinal strength coaching

Improve strength programmes so that they adapt meaningfully across weeks and months.

Review:

- Exercise specificity.
- Training frequency.
- Working-set distribution.
- Repetition progression.
- Load progression.
- Exercise difficulty.
- Goal prioritisation.
- Recovery.
- Plateaus.
- Deloading and reassessment.
- Equipment limitations.

Maintain useful exercise continuity.

Do not introduce arbitrary weekly exercise changes purely for variety.

Equally, do not leave programmes unchanged for months when recorded performance supports appropriate progression.

Distinguish planned progression from progression actually supported by athlete performance.

Ensure strength-first preferences produce a meaningful difference in training stimulus without unnecessarily compromising other sporting goals.

Support maintenance as a legitimate objective.

Checkpoint J — Hybrid coaching and adaptation

Integrate the new capabilities with our existing shared recovery and training-demand architecture.

Account for:

- Running.
- Strength.
- Conditioning.
- Bouldering.
- HYROX.
- Race preparation.
- Multiple simultaneous goals.
- User-reported fatigue.
- Missed sessions.
- Temporary equipment limitations.
- Reduced training availability.

Avoid unnecessary repeated warnings.

Offer useful and reversible adaptations rather than silently changing the athlete's programme.

Retain meaningful recovery opportunities.

Investigate the outstanding coaching weaknesses from previous releases, including repeated demanding days and insufficient differentiation between training priorities.

Do not introduce a second recovery engine.

Owner reference scenario

Retain a representative regression scenario based on my training objectives:

- Three half marathons in May 2027.
- Approximately three gym sessions per week.
- A strength goal of 100 kg × 10 back squats.
- Different gym session structures.
- Appropriate running progression and recovery.

Use the actual race dates where confirmed.

Any additional hypothetical HYROX race must be clearly labelled synthetic.

The programme should support all objectives coherently without promising that a particular strength or race-performance target will be achieved.

Checkpoint K — User experience and integration

Maintain our established mobile design standards.

Programme setup should remain approachable despite the additional flexibility.

Use sensible defaults and progressive disclosure rather than presenting every possible setting on one screen.

Ensure users can:

- Understand their programme.
- See why exercises were selected.
- Modify available time.
- Change training location.
- Adjust equipment.
- Select muscle priorities.
- Choose workout formats.
- Record flexible exercise results.
- Review actual progression.
- Understand suggested adaptations.

Maintain consistent terminology and behaviour across Android and iPhone.

Reuse the existing exercise library, guides, illustrations and muscle maps.

Do not create a separate exercise catalogue.

Check exercise aliases and missing movements against the existing catalogue.

Retain our threshold of seven confirmed missing exercises before commissioning another catalogue and illustration batch, unless a separately approved essential coaching dependency justifies an exception.

Outstanding findings

Review findings allocated to 0.41 in the authoritative register.

Include the intermittent unfinished-climb notice issue and relevant coaching or integration weaknesses.

Investigate and correct confirmed defects where proportionate.

Do not classify intermittent issues as resolved solely because they fail to reproduce.

Checkpoint L — Validation, longitudinal assurance and publication

Compare 0.41 against the established 0.40 baseline using reproducible scenarios.

Longitudinal coaching simulations

Include representative athletes over suitable 4-, 8-, 12-, 24- and 52-week periods.

Cover:

- Beginners, intermediate and experienced athletes.
- Running-only athletes.
- Strength-only athletes.
- Calisthenics athletes.
- Resistance-band users.
- Home and outdoor athletes.
- Hybrid athletes.
- Bouldering and HYROX athletes.
- Multiple-race seasons.
- Multiple training locations.
- Different daily training durations.
- Muscle-group priorities.
- Maintenance goals.
- Missed sessions and changing availability.
- Fatigue and recovery constraints.

Use simulated completed performance and adherence to test adaptation, rather than only generating static plans.

Measure and compare:

- Meaningful progression.
- Programme stagnation.
- Exercise continuity and variety.
- Equipment suitability.
- Muscle-priority fulfilment.
- Goal-specific training stimulus.
- Duration compliance.
- Recovery conflicts.
- Long-run development.
- Conditioning progression.
- Appropriate progression pauses.
- Generation failures.
- Unexplained shortfalls.
- User-facing explanations.

Do not optimise one metric at the expense of overall coaching quality.

Report representative complete programme weeks before and after.

Document remaining weaknesses honestly.

Real production storage

Verify end-to-end journeys covering:

- Programme creation.
- Programme editing.
- Multiple training locations.
- Flexible exercise logging.
- Weighted and assisted exercises.
- Timed repetition trials.
- Structured workout completion.
- Historical workout logging.
- PB and analytics updates.
- Accepted adaptations.
- Restart and interrupted writes.
- Backup and restore.
- Migration from the published 0.40 build.

Use actual production storage and navigation wherever appropriate.

CI efficiency

Follow the permanent Testing and Assurance policy.

- Use targeted tests during development checkpoints.
- Avoid repeatedly triggering the full release matrix.
- Batch related verification work.
- Reuse valid pre-merge evidence.
- Reuse compatible test applications.
- Reuse eligible release artifacts.
- Capture changed-screen screenshots during existing environment sessions.
- Avoid dedicated simulator sessions solely for visual inspection.
- Retain all mandatory release gates.
- Rerun affected or missing checks when evidence is insufficient.

Do not weaken validation to reduce runner usage.

Assess whether the scale of 0.41 warrants additional comprehensive assurance.

Provide a reasoned recommendation rather than automatically initiating another full campaign without approval.

GPS public-release gate

Record my approval of the following initial physical-device test requirements:

- Three normal recording runs per platform.
- Three power-saving recording runs per platform.
- One run per platform changing power-saving mode during recording.
- One long-duration recording of at least 90 minutes per platform.

A long-duration run may also satisfy a normal or power-saving scenario.

Report every run individually.

Retain the previously agreed distance accuracy, continuity, screen-locked recording and data integrity requirements.

This remains a mandatory public-release gate, not a blocker for unrelated development builds.

Do not claim physical-device verification that has not occurred.

Publication

Once all applicable requirements are satisfied:

- Update documentation and release notes.
- Update required release screenshots proportionately.
- Verify signed upgrade compatibility.
- Verify backup compatibility.
- Verify artifact provenance, checksums and download availability.
- Record actual APK and IPA sizes.
- Record screenshot freshness check outcomes.
- Report runner consumption and evidence reuse.
- Merge to main.
- Publish 0.41.0-test1 using the next available version code.

Do not begin 0.42 automatically.

Explicitly outside 0.41 scope

Retain these for subsequent releases:

0.42 — Connected workout intelligence

- Importing strength and conditioning workouts from Health Connect and Apple Health.
- Enriching imported workouts with manually entered exercises and results.
- Associating available physiological data with completed workouts.
- Linking imported sessions to planned workouts.
- Duplicate prevention and appropriate health export behaviour.

Prepare compatible shared workout and measurement models in 0.41 where justified, but do not implement the full integration yet.

0.43 — Exercise Wiki

- Detailed exercise education.
- Primary and supporting training benefits.
- Technique and common mistakes.
- Progressions and alternatives.
- Sport-specific applications.
- Educational search and filters.

Reuse the existing catalogue.

Future Dream Route enhancements

Retain O-18 to O-21 in the backlog.

Do not introduce external mapping infrastructure.

Final delivery report

Provide:

1. Research findings and coaching rationale.
2. Architectural changes.
3. Checkpoint completion status.
4. Finding-by-finding remediation status.
5. Before-and-after coaching comparisons.
6. Representative longitudinal programme examples.
7. Equipment and training-location coverage.
8. Flexible measurement and PB verification.
9. Structured workout generation and progression results.
10. Android and iPhone screenshots.
11. Real-storage and migration evidence.
12. Outstanding limitations.
13. Physical-device verification status.
14. CI consumption and evidence reuse.
15. Published artifact details.
16. Reconciled future roadmap.

The objective is not simply to generate more workouts.

The objective is to produce a coach that understands the athlete's circumstances, develops their capabilities over time and adapts intelligently without removing their control.

Proceed sequentially, beginning with Checkpoint A.
