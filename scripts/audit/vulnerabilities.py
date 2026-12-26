#!/usr/bin/env python3
"""Audit only: ask api.osv.dev about every library in a Gradle dependency report. Sends public library names and versions only.
Use: vulnerabilities.py DEPENDENCY_REPORT OUT.csv"""
import csv, json, re, sys, urllib.request
libs = set()
for line in open(sys.argv[1]):
    m = re.search(r"--- ([\w.\-]+):([\w.\-]+)(?::([\w.\-]+))?(?: -> ([\w.\-]+))?", line)
    if m and (m[4] or m[3]) and "{strictly" not in line: libs.add((f"{m[1]}:{m[2]}", m[4] or m[3]))
libs = sorted(libs)
def post(url, body):
    r = urllib.request.Request(url, json.dumps(body).encode(), {"Content-Type": "application/json"})
    return json.load(urllib.request.urlopen(r, timeout=60))
rows = []
for i in range(0, len(libs), 100):
    part = libs[i:i + 100]
    got = post("https://api.osv.dev/v1/querybatch", {"queries": [{"package": {"ecosystem": "Maven", "name": n}, "version": v} for n, v in part]})
    for (n, v), g in zip(part, got["results"]): rows.append((n, v, " ".join(x["id"] for x in g.get("vulns", []))))
with open(sys.argv[2], "w", newline="") as h:
    w = csv.writer(h); w.writerow(["library", "version", "known vulnerabilities"]); w.writerows(rows)
print(len(rows), "libraries;", [r for r in rows if r[2]])
