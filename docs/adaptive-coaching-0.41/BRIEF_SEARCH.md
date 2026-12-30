# Owner's addition: exercise discoverability and intelligent search

Received 30 December 2026. Word for word. Done as part of Checkpoint K, before its screens are finished.

Additional 0.41 requirement — exercise discoverability and intelligent search.

Recent real-world gym sessions have highlighted that users cannot always locate exercises because gyms and trainers use different terminology.

Review the entire existing exercise catalogue and search architecture.

Implement or extend a single shared exercise search engine across Android and iPhone.

Requirements:

- Expand verified alternative exercise names and aliases across the entire catalogue.
- Support common abbreviations, British and American terminology, spelling variations, singular/plural forms and different word orders.
- Support reasonable typo tolerance.
- Rank exact names and verified aliases above approximate and related matches.
- Include equipment and movement terminology in search.
- Clearly distinguish exact matches from related exercises.
- Display existing exercise illustrations within search results.
- Allow users to assign personal searchable aliases to existing exercises.
- Preserve personal aliases through backup and restore.
- Maintain one canonical exercise identity and comparable performance history.
- Do not merge biomechanically distinct exercises merely because their names are similar.
- Keep all search functionality offline, without external services or runtime AI.

Apply the same search behaviour to Exercise Library, Gym Now, programme builders, structured workout builders, exercise substitutions and historical workout logging.

Use recent Real-World Workout Reference Library sessions as regression scenarios, particularly:

- Dumbbell incline row.
- Kettlebell marches.
- Cuban rotations.
- Dumbbell plank pull-through.
- Plate squat thrust.

Determine whether each is an existing exercise, an alias issue, an equipment configuration issue or a genuinely missing movement.

Update the missing-exercise register accordingly. Retain the threshold of seven confirmed missing exercises before commissioning another artwork batch.

Integrate this into the existing 0.41 checkpoints without creating a separate release or duplicating the catalogue.

Verify search accuracy, ranking, performance, personal alias persistence and platform parity using targeted tests and existing CI sessions.
