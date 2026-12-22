# Simulation evidence

Synthetic athletes; deterministic. Useful for comparing policies, not for predicting fitness.

- `running-matrix-before.tsv` / `running-matrix-after.tsv`: long-run share and quality sessions.
- `season-scenarios.md`: the brief's season scenarios A–H.
- `hybrid-matrix.tsv`, `hybrid-examples.md`: 72 athletes over 16 weeks (level, 3–4 runs, 0–3 strength,
  0–2 climbing, one or three races). Each day is checked against the coordination rules.

## Reviewed snapshot change

`domain/src/test/resources/coaching/half-marathon.txt` changed in two of twelve weeks:

| Week | Before | After | Why |
| --- | --- | --- | --- |
| 1 | Long run 12.0 km, others 4.3 | 11.3 km, others 4.6 | 45% long-run share (PA26-011) |
| 8 | Tempo 5.1 km, others 5.1 | Race pace 6.9 km, others 4.2 | Session kept by moving distance between easy runs; week total stays 27.9 km (PA26-012) |
