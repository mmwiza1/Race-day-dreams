# Synthetic athletes and states

Every athlete, race, date and number is invented. No personal record was used.

| Athlete | Made by | Used for |
| --- | --- | --- |
| New runner and hybrid beginner | Set up by hand in the app | Onboarding, empty states |
| New strength athlete, new climber | Set up by hand after erasing | Starting choices |
| Hybrid athlete, 26 weeks: about 104 runs, 78 gym workouts, 13 climbing sessions, three half marathons (9, 16 and 30 May 2027), a hypothetical HYROX (26 June 2027), back squat 87 kg × 10 aiming at 100 kg × 10 | `AuditSeed035Test`, exported by the app's backup writer and restored in Settings | Populated screens, owner scenario |
| Same athlete, 1, 3 and 5 years | `AuditSeed035Test` | Performance, long history |
| Beginner, experienced, strength-first, functional, returning, short sessions, home equipment | `Hyrox035SimulationTest`, `Conditioning034SimulationTest`, `StrengthGoal033SimulationTest`, `HybridSeason030Test`, `RunningPolicyMatrix030Test` | Coaching simulations |

The dates and priorities of the May races and the HYROX are examples, not commitments.

To rebuild the files: `AUDIT_SEED_DIR=/some/folder ./gradlew :sharedStorage:jvmTest --tests '*AuditSeed035*'`.
