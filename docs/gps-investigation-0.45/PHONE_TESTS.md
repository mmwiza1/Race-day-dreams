# Phone tests for the Galaxy S24

## First: save the old evidence

The phone keeps reports of the last **12** recordings. Every test adds one and removes the oldest.

1. Settings, Diagnostics, "Find recording troubleshooting reports".
2. Review and export the recording of 30 December, then 30 November if it is still listed, then any run that recorded well.

The files hold times, counts and phone settings. They hold no route and no health data. Share them privately, not in the public issue.

## Before 0.45: four short walks with the published app

Ten minutes each, outdoors, open sky. Wait for "GPS ready" before walking. Use the same loop and the watch each time. Auto-pause off.

| Test | Power saving | Screen | If mode 1 is the cause, expect |
| --- | --- | --- | --- |
| T1 | Off | Locked after 1 minute | Complete route |
| T2 | On | Locked after 1 minute. Wake it once, at 6 minutes, for 20 seconds | Positions stop at the lock, return while awake, stop again |
| T3 | On | Kept on, app in front | Complete route |
| T4 | Off, then on at 5 minutes | Locked, except to switch it | Positions stop from about 5 minutes |

Export the report after each walk. T1 and T2 matter most.

**Reading the result**

- T1 complete, T2 stops with the screen: confirmed on this phone.
- T2 complete: mode 1 is not the cause. Stop and think again.
- T1 also fails: a second cause exists. Its report comes first.

Optional T5: as T2, with the test choice "Use Android fused provider next run". Distance from it is not trusted. Set it back afterwards.

## After 0.45: acceptance

Use the exact published file. Prefer a running track (note the lane) or a certified course. The watch is a second comparison, not the truth.

| Run | Count | Needed |
| --- | --- | --- |
| Normal, screen locked, at least 30 minutes | 3 | Within 2 % |
| At least 90 minutes, locked | 1, may be one of the above | Within 2 %, no unexplained gap |
| Power saving on from the start | 3 | See the report, section 17 |
| Power saving changed during the run, on and off | 1 | Warning within a minute; GPS returns when it is off |
| GPS lost and back (tunnel, or location switched off for 2 minutes) | 1 | Gap shown and not filled; recording goes on |
| Restart the app and the phone after saving | 1 | Run still there |

Note for every run, and report each one by itself:

| Date | App | Course and its length | App distance | Difference | Watch distance | Time | Power saving before, during, after | Screen | Gaps and warnings | Battery start and end | Report exported |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |

Do not publish routes or health data.
