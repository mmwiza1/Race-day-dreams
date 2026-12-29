#!/usr/bin/env python3
"""Audit only, campaign 001: one final disposition for every feature, page, question and journey, on each platform.

Reads docs/assurance/coverage.csv as it was before the campaign, the campaign's pictures.csv and the notes below; writes data/coverage.csv and prints the counts.
"Opened" always means: the published app (Android) or the simulator app of the same commit (iPhone) showed it in this campaign, and the picture is kept by GitHub."""
import collections, csv, pathlib, subprocess, sys
ROOT = pathlib.Path(__file__).resolve().parents[2]; HERE = ROOT / "docs/assurance/campaign-001"
FULL, PART, OPEN, TEST, OLD, SOURCE, NONE, NA = "Walked to the end", "Walked in part", "Opened in this campaign", "Covered by automated tests only", "Earlier walk, same code since", "Read in the source only", "Not verified", "Not on this platform"
# Questions and pop-ups the inventory did not list, found by reading every dialog in the source: id, name, feature, pictures that show it, tests or reason.
EXTRA = [l.split("|") for l in """D01|Delete a body measurement|F39|g-weight-delete done-weight-kept c-weight-delete u-body-delete|SharedBodyMeasurements tests
D02|Run Now: repeat a group|F12|run-repeat|Run step tests
D03|Remove the raw detail of a recording|F45|c-storage-remove|Storage tests
D04|Restore standard widget settings|F41|widget-reset widget-clear|Widget setting tests
D05|Replace one session after a check-in|F03|s-checkin-swap checkin-swap|CheckInTest
D06|Remove a local recording|F16|c-run-remove-recording|Run deletion tests
D07|Choose easy instead of the planned run|F12|run-easy-instead|SpontaneousRun tests
D08|Link a recorded run to the plan|F15|run-link|Association tests
D09|Delete own gym grades|F37|g-scale-delete|GymScale tests
D10|Add or edit own gym grades|F37|gym-grades g-scale g-scale-invalid|GymScale tests
D11|Delete a climbing session|F35|c-climb-delete|Bouldering tests
D12|Delete a climbing project|F36|c-project-delete|Project tests
D13|Remove exported data from the health app|F51|health-remove|Health export tests; needs a phone
D14|Remove a block from a workout|F21|g-block-remove m-block-remove|Block builder tests
D15|What did you do in this round|F22|six-round cond-round|Block round tests
D16|Start a planned session early|F19|s-early q-start-ask|Gym start tests
D17|Exercise swap for today|F20|r39-swap replace|Substitution tests
D18|Remove one set|F20|r39-set-remove o-set-options live-set-remove|Set tests
D19|Reload the saved workout after a conflict|F20||Reload tests; needs two writers at once
D20|Replace draft sets with last time's|F25|c-log-copy|Historical form tests
D21|Keep changes before switching exercise|F25|c-log-leave|Historical form tests
D22|Delete a programme preview|F26|s-preview-delete|Programme tests
D23|Swap an exercise in a programme preview|F26|q-swap s-make-preview-swap prog-swap|Programme swap tests
D24|Delete an older personal best|F30|g-pb-delete|Historical best tests
D25|Remove an entered race result|F18|race-result-remove|Race result tests
D26|Discard an interrupted recording|F13|interrupted-ask|Recovery tests
D27|Choose how long recordings are kept|F45|c-storage-keep|Retention tests
D28|Open-source notices|F43|c-licences|Licence list test""".splitlines()]
def main():
    seen = collections.defaultdict(lambda: collections.defaultdict(list))
    names = collections.defaultdict(set)
    for r in csv.DictReader(open(HERE / "data/pictures.csv")):
        stem = r["picture"].rsplit("-", 1)[0] if r["picture"].rsplit("-", 1)[-1].isdigit() else r["picture"]
        names[r["platform"]].add(stem)
        for s in r["screens"].split(): seen[r["platform"]][s].append(r)
    rows = []; base = [r for r in csv.DictReader(subprocess.run(["git", "show", "78957e4ee:docs/assurance/coverage.csv"], capture_output=True, text=True, check=True).stdout.splitlines(True)) if r["id"][0] != "D"]; notes = HERE / "data/coverage-notes.csv"
    note = {(r["id"], r["platform"]): r for r in csv.DictReader(open(notes))} if notes.exists() else {}
    where = collections.defaultdict(list)
    for r in base:
        if r["type"] not in ("feature", "journey"): [where[f].append(r["id"]) for f in r["parent_features"].split()]
    def put(i, kind, name, feature, p, what, detail, states=""): 
        n = note.get((i, p)); rows.append(dict(id=i, type=kind, name=name, feature=feature, platform=p, disposition=n["disposition"] if n else what, evidence=n["evidence"] if n else detail, states=states))
    for r in base:
        for p in ("Android", "iPhone"):
            k = p.lower()
            if p not in r["platforms"] and r["platforms"] not in ("", "Android and iPhone") or r[f"{k}_last_evidence"] == "Not applicable": put(r["id"], r["type"] if r["type"] in ("feature", "journey") else r["kind"], r["name"], r["parent_features"], p, NA, ""); continue
            if r["type"] == "journey": put(r["id"], "journey", r["name"], "", p, NONE, "No result yet"); continue
            if r["type"] == "feature":
                pages = where[r["id"]]; got = [s for s in pages if seen[p][s]]
                put(r["id"], "feature", r["name"], "", p, OPEN if got else TEST, f"{len(got)} of its {len(pages)} pages opened" if pages else "No page of its own: tests"); continue
            pics = seen[p][r["id"]]; states = "; ".join(sorted({x["state"] for x in pics} | ({"Dark"} if any(x["theme"] == "Dark" for x in pics) else set()) | ({"Largest text"} if any(x["text"] != "Normal" for x in pics) else set()) | ({"Small phone"} if any(x["size"] != "Phone" for x in pics) else set())))
            put(r["id"], r["kind"], r["name"], r["parent_features"], p, OPEN if pics else NONE, f"{len(pics)} pictures, such as {pics[0]['picture']}" if pics else r["gap_or_reason"], states)
    for i, name, f, pics, test in EXTRA:
        for p in ("Android", "iPhone"):
            got = [x for x in pics.split() if x in names[p]]; put(i, "question", name, f, p, OPEN if got else TEST, "Picture " + ", ".join(got) if got else test)
    with open(HERE / "data/coverage.csv", "w", newline="") as f:
        w = csv.DictWriter(f, list(rows[0]), lineterminator="\n"); w.writeheader(); w.writerows(rows)
    for kinds, title in (({"feature"}, "Features"), ({"journey"}, "Journeys"), ({"question"}, "Questions found new"), (None, "Pages")):
        for p in ("Android", "iPhone"):
            c = collections.Counter(r["disposition"] for r in rows if r["platform"] == p and (r["type"] in kinds if kinds else r["type"] not in ("feature", "journey", "question"))); print(title, p, dict(c))
    if "--open" in sys.argv: [print(r["id"], r["name"], r["platform"], "|", r["evidence"]) for r in rows if r["disposition"] == NONE]
main()
