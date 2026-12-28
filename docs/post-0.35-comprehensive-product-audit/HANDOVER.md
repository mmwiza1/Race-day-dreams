# Handover and how to repeat the audit

**State:** checkpoints 20A to 20I are finished as far as this environment allows. The draft pull request is #110, branch `audit/post-0.35-product-audit`. The owner approved the audit and its
merge without an app release. Fixes belong in their own branch, starting from `main`.

**Since then:** 0.35.1 is published and resolved its 26 findings ([evidence](../reliability-parity-0.35.1/PUBLICATION_EVIDENCE.md)). 0.36 is published and resolved its 8 ([evidence](../programme-intelligence-0.36/PUBLICATION_EVIDENCE.md)). 0.37 is published and resolved its 7 ([evidence](../hybrid-coaching-0.37/PUBLICATION_EVIDENCE.md)). 0.38 is published and resolved its 15 ([evidence](../usability-0.38/PUBLICATION_EVIDENCE.md)). The next release in [ROADMAP.md](ROADMAP.md) is 0.39, which waits for the owner's approval.

## Not done, and what it needs

Every single screen is listed with its reason in [COMPLETION_20I.md](COMPLETION_20I.md).

| Missing | Why | Needs |
|---|---|---|
| Anything on a phone or watch | None here | The owner and [DEVICE_CHECKLIST.md](DEVICE_CHECKLIST.md) |
| Health Connect and Apple Health with real data | No provider on the emulator; unsigned iPhone build | A phone; a signing identity for Apple Health |
| iPhone widgets on a Home or Lock Screen | They need a signed build with a shared container | A signing identity |
| Restoring a backup on iPhone by hand | Apple's file page cannot be driven by the walker | A person with the simulator, or a phone |
| Screen readers | VoiceOver does not run in the simulator; TalkBack is not on the emulator image | A phone |
| A HYROX result, a changed weekly plan, a rebuilt season | They appear only after a race or change the made-up athlete does not have | A longer made-up history |
| The last iPhone walks: finishing early, deleting a workout, blocks in a past workout | GitHub gave the job no Mac within 15 minutes, twice (runs 51952472837 and 51954605061) | `audit-walks.yml` with `end` on a quieter day |

## The walker (20I)

`.github/workflows/audit-walks.yml` installs the **published** files, checks their SHA-256 and presses through text files in `scripts/audit/walks/`. `plan.json` says which files run on which device. It starts by hand, or when
a push without the skip marker changes `plan.json`; it has read access only, uses no secret and never touches the release workflows. Android uses `android_walk.py`; iPhone uses `ios/AuditWalk.swift`. Some walks failed because the walker looked for the wrong
words; they were corrected and run again. A picture that shows another page than its name is in the `INVALID` list of `evidence_20i.py` and counts for nothing.

## Rules for the data

Edit only the sources: `scripts/audit/inventory.py` (features, screens, journeys), `findings_data.py`, `findings_20i.py`, `scores_20i.py`, `journeys_20i.py`, `parity_20i.py`, `evidence_20i.py`, `screen_reviews.py`, `journeys.py`, `consolidate.py`, and the written
documents. FINDINGS, SCREENS, JOURNEYS, INVENTORY, COVERAGE, BACKLOG, ROADMAP, SCORECARD, SCREENSHOTS, REPORT and the workbook are generated.

## Rebuild and check

```
python3 scripts/audit/findings.py && python3 scripts/audit/consolidate.py && python3 scripts/audit/screens_catalogue.py
python3 scripts/audit/journeys.py && python3 scripts/audit/coverage.py && python3 scripts/audit/pictures.py
# WALKS is a folder RUN/walk-PLATFORM-NAME/shots with the unpacked results of the walks; without it, skip the evidence and picture lines
python3 scripts/audit/journeys_20i.py && python3 scripts/audit/evidence_20i.py $WALKS && python3 scripts/audit/completion.py
python3 scripts/audit/scores_20i.py && python3 scripts/audit/parity_20i.py && python3 scripts/audit/pictures_20i.py $WALKS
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
