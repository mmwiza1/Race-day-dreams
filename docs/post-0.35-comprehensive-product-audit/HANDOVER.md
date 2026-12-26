# Handover and how to repeat the audit

**State:** all eight checkpoints are finished as far as this environment allows. The draft pull request is #110, branch `audit/post-0.35-product-audit`. It waits for the owner. Do not
merge, fix or publish from it without approval. A fix belongs in its own branch, starting from `main`.

**First step after approval:** proposed release 0.35.1 in [ROADMAP.md](ROADMAP.md). Begin with NAV-01, because the test for it also covers NAV-05.

## Not done, and what it needs

| Missing | Why | Needs |
|---|---|---|
| Anything on a phone or watch | None here | The owner and [DEVICE_CHECKLIST.md](DEVICE_CHECKLIST.md) |
| Health Connect and Apple Health with real data | No provider on the emulator; unsigned iPhone build | A phone; a signing identity for Apple Health |
| New iPhone pictures and walks | No Mac here | A simulator run |
| Screen readers | Not available on the emulator image | A phone |
| About half of the dialogs and rare states by hand | Slow software emulator; time went to the main journeys | A faster emulator |
| Reading 23 linked papers again | The site asked for a robot check | A browser |

The emulator stopped once at its two-hour limit and was started again. For a while two walk scripts ran at the same time; every picture from that period was thrown away and taken again.

## Rules for the data

Edit only the sources: `scripts/audit/inventory.py` (features, screens, journeys), `findings_data.py`, `screen_reviews.py`, `journeys.py`, `consolidate.py`, and the written
documents. FINDINGS, SCREENS, JOURNEYS, INVENTORY, COVERAGE, BACKLOG, ROADMAP, SCORECARD, SCREENSHOTS, REPORT and the workbook are generated.

## Rebuild and check

```
python3 scripts/audit/findings.py && python3 scripts/audit/consolidate.py && python3 scripts/audit/screens_catalogue.py
python3 scripts/audit/journeys.py && python3 scripts/audit/coverage.py && python3 scripts/audit/pictures.py
npm i mermaid@11          # in any scratch folder
MERMAID=<folder>/node_modules/mermaid/dist/mermaid.min.js python3 scripts/audit/build_report.py
python3 scripts/audit/check_report.py
```

## Repeat the measurements

```
export AUDIT_OUT_DIR=$PWD/docs/post-0.35-comprehensive-product-audit/data
./gradlew :sharedDomain:jvmTest --tests '*AuditCatalogue035*' --tests '*AuditSeason035*' --tests '*AuditDuration035*'
./gradlew :sharedDomain:jvmTest --tests '*AuditSeed035*'        # synthetic athletes
./gradlew :sharedStorage:jvmTest --tests '*AuditStorage035*' --tests '*CriticalJourneys*'
python3 scripts/audit/vulnerabilities.py                        # needs the network
```

These tests do nothing without `AUDIT_OUT_DIR`. To walk the app: install the published Android file on an emulator, restore a synthetic backup, then use
`python3 scripts/audit/drive.py FOLDER tapx:Strength wait:3 shot:name dump`. Run one walk at a time.
