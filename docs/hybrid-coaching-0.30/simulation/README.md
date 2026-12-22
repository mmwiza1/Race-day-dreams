# Simulation evidence

Synthetic athletes; deterministic. Useful for comparing policies, not for predicting fitness.

- `running-matrix-before.tsv` / `running-matrix-after.tsv`: long-run share and quality sessions.
- `long-run-population-before.tsv` / `-after.tsv`: PA26-011 on the audit's own runners (0.29 against 0.30).
- `season-review.md`: three half marathons for runners at 22, 32 and 43 km a week, with strength.
- `season-scenarios.md`: the brief's season scenarios A–H.
- `hybrid-matrix.tsv`, `hybrid-examples.md`: 72 athletes over 16 weeks (level, 3–4 runs, 0–3 strength,
  0–2 climbing, one or three races). Each day is checked against the coordination rules.

## Reviewed plan snapshots

Five of the twelve retained plans in `domain/src/test/resources/coaching/` changed; every changed week
was read before the fixture was updated. Other weeks and the other seven plans are identical, and
changed weeks keep their total within 0.2 km (rounding).

| Plan | Changed weeks | Long run capped (PA26-011) | Session kept or restored (PA26-012) |
| --- | --- | --- | --- |
| half-marathon | 2 | 1 (12.0 → 11.3 km) | 1 (tempo 5.1 → race pace 6.9 km) |
| sub2-half | 6 | 4 (largest 12.5 → 11.3 km) | 2 |
| established-10k | 2 | 0 | 2 (tempo → intervals 7.4 km) |
| heavy-lower-body | 5 | 0 | 5 |
| three-days | 3 | 0 | 3 |

These five fixtures should have been updated with 13A; the Java suites were first run for 0.30 in 13B.
