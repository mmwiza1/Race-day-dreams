# Coverage

Made by `scripts/audit/coverage.py`. Reading source is never counted as interactive.

## Final result, after checkpoint 20I

| Screens and surfaces | Android | iPhone |
| --- | ---: | ---: |
| Automated native UI interaction with visual evidence | 131 | 104 |
| Partial verification | 0 | 1 |
| Applicable earlier automated evidence | 4 | 2 |
| Source inspection only | 9 | 34 |
| **In scope** | **144** | **141** |

An automatic walker did this with the published files on an emulator and simulators. No phone was used.

| Journeys J01 to J28 | Android | iPhone |
| --- | ---: | ---: |
| **Finished** | 21 | 14 |
| of those, with a fault on the way | 3 | 4 |
| **Tried, not finished** because of the app | 0 | 3 |
| **Partly walked** | 4 | 7 |
| **Not walked**, earlier tests only | 3 | 3 |
| **Not possible here** | 0 | 1 |

A journey that was tried is not a journey that works: each one is in [JOURNEYS_20I.md](JOURNEYS_20I.md). Screens still to verify, with reasons, are in
[COMPLETION_20I.md](COMPLETION_20I.md); phone checks are in [DEVICE_CHECKLIST.md](DEVICE_CHECKLIST.md). Features were not counted again in 20I.

## Original result of 20A to 20H, kept for comparison

**Features, Android** (of 51): Partially verified 16 (31%); Source inspected only 15 (29%); Verified using applicable prior evidence 14 (27%); Interactively verified 6 (12%).

**Features, iPhone** (of 51): Source inspected only 29 (57%); Verified using applicable prior evidence 22 (43%).

**Screens and surfaces, Android** (of 144): Source inspected only 74 (51%); Interactively verified 39 (27%); Verified using applicable prior evidence 31 (22%).

**Screens and surfaces, iPhone** (of 141): Source inspected only 115 (82%); Verified using applicable prior evidence 26 (18%).

**Journeys, Android** (of 28): Verified using applicable prior evidence 10 (36%); Interactively verified 6 (21%); Automatically verified against production architecture 6 (21%); Partially verified 5 (18%); Blocked by environment or device limitations 1 (4%).

**Journeys, iPhone** (of 28): Source inspected only 22 (79%); Verified using applicable prior evidence 6 (21%).
