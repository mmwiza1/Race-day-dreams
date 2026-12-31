# Three sections for every release report

Copy all three into the release's `PUBLICATION_EVIDENCE.md` and into the report to the owner. Write "none" rather than leaving a line out.

## Requirements

From `python3 scripts/release-requirements.py` and the release's `RECONCILIATION.md`.

```text
Requirements, <version>
- Asked for: <n>. Done: <n>
- Partly, unverified or deferred: <each, with the date of the owner's approval>
- Process steps missed: <none, or which; the list before "ready" and the rehearsal among them>
- Not known before publication, found afterwards: <none, or which, and why the gate missed it>
```

## CI efficiency

Start with `python3 scripts/ci-report.py --branch <release branch>`. It counts each job once. Add the publishing run on `main`, and evidence branches with `--branch`.

```text
CI efficiency, <version>
- Machine time, checks: <Linux> + <Mac> = <together> min. Walks: <Linux> + <Mac> min
- Waiting: <first ready run to published>, of which publishing <min>
- Walks: <what each proved that only a running app could show; min for pictures only>
- Money: nothing (public repository)
- Full runs: <n>. Failed jobs: <n, min>. Repeated jobs: <n>. Cancelled or never given a machine: <n>
- Results reused: <check, from which run>
- Checks left out: <check, reason accepted by the gate>
- Release pictures: asked for <n> times, <n> not needed, <min> extra (also in OUTSTANDING.md, until five versions after 0.40)
- Failures by cause: app faults <n>, outdated tests <n>, machines <n>
- App faults found, and by which check:
- Stage 2 observation (0.39): <minutes it would save, extra waiting, mistakes>
- Compared with 511 Linux and 417 Mac min, the average of the last five releases before this policy:
```

## Product assurance

Figures come from `python3 scripts/audit/coverage.py` and [RECORD.md](RECORD.md). Update the record's "Now" table at the same time.

```text
Product assurance
- Last comprehensive assurance: <version, date>
- Published versions since: <n of 5>
- Important changes since: <one line>
- Gaps built up: <pages, journeys, phone checks>
- Risk signs: <none, or which>
- Recommended now? <yes / no / targeted: which modules>
- Why:
- When:
- If it waits: <consequence>
- Meanwhile: <checks>
```
