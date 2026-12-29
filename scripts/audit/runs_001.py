#!/usr/bin/env python3
"""Write every machine job of campaign 001 to data/runs.csv, and print the totals. Each job is counted once; a job that never got a machine has 0 minutes."""
import csv, json, subprocess, os, collections, datetime as D
from concurrent.futures import ThreadPoolExecutor
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "../..")); R = "repos/mmwiza1/Race-day-dreams/actions"
def api(p): return json.loads(subprocess.run(["gh", "api", f"{R}/{p}"], capture_output=True, text=True, check=True).stdout)
t = lambda x: D.datetime.fromisoformat(x.replace("Z", "+00:00"))
def jobs(run):
    out = []
    for j in api(f"runs/{run['id']}/jobs?per_page=100")["jobs"]:
        if j["name"] == "plan" or j["conclusion"] == "skipped": continue
        ran = bool(j.get("runner_id")) and j.get("completed_at")
        out.append([run["id"], run["created_at"][:16], j["name"], "Mac" if any("mac" in l for l in j["labels"]) else "Linux",
                    (j["conclusion"] or j["status"]) if ran or j["status"] != "completed" else "never got a machine", round((t(j["completed_at"]) - t(j["started_at"])).total_seconds() / 60, 1) if ran else 0])
    return out
if __name__ == "__main__":
    runs = api("runs?per_page=100&branch=audit/campaign-001")["workflow_runs"]
    with ThreadPoolExecutor(6) as p: rows = sorted(x for o in p.map(jobs, runs) for x in o)
    with open(f"{ROOT}/docs/assurance/campaign-001/data/runs.csv", "w", newline="") as f:
        w = csv.writer(f, lineterminator="\n"); w.writerow("run started job machine result minutes".split()); w.writerows(rows)
    c = collections.Counter(); n = collections.Counter()
    for r in rows: c[r[3]] += r[5]; n[r[3], r[4]] += 1
    print(len(runs), "runs", {k: round(v) for k, v in c.items()}, dict(n))
