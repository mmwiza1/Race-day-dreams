#!/usr/bin/env python3
"""Audit only: real updates from published versions to the audited one, on a rootable emulator.

Usage: old_versions.py OUT SEED.tar.gz each VERSION...   every version straight to app.apk
       old_versions.py OUT SEED.tar.gz data VERSION...   the same with invented data, naming each changed row
       old_versions.py OUT SEED.tar.gz chain VERSION...  one phone, updated through every version

`each` first runs the release's own check (verify-signed-upgrade.sh: invented data in every table that
version had). Where the old version cannot take that data, the attempt is reported as it failed, and a
smaller one follows: only runs, weights and settings. The two are never reported as the same thing."""
import json, os, pathlib, shutil, subprocess, sys, tarfile, time
OUT, SEED, MODE, VERSIONS = pathlib.Path(sys.argv[1]), sys.argv[2], sys.argv[3], sys.argv[4:]
HERE = pathlib.Path(__file__).resolve().parents[2]; PKG = "org.racedaydreams"; DATA = f"/data/data/{PKG}"
SITE = "https://github.com/mmwiza1/Race-day-dreams/releases/download/development/"
OUT.mkdir(parents=True, exist_ok=True); LOG = open(OUT / "log.txt", "a", buffering=1)
PLAIN = ("activities", "activity_annotations", "shoes", "manual_results", "best_efforts", "run_responses", "run_feedback", "settings", "user_profile", "race_goal", "training_preferences", "availability_day", "body_heights", "health_observations", "android_metadata")
def log(t): LOG.write(t + "\n"); print(t, flush=True)
def run(*a, t=240): r = subprocess.run(a, capture_output=True, text=True, timeout=t, errors="replace"); return r.returncode, r.stdout + r.stderr
def sh(c): return run("adb", "shell", c)[1].strip()
def need(ok, why):
    if not ok: raise RuntimeError(why)
def fetch(v):
    name = f"Race-Day-Dreams-{v}-test1.apk"
    if not pathlib.Path(name).exists():
        for f in (name, name + ".sha256"): need(run("curl", "-fsSLO", "--retry", "3", SITE + f)[0] == 0, "no file " + f)
        need(run("sha256sum", "-c", name + ".sha256")[0] == 0, "checksum of " + name)
    return name
def snap(name):
    d = OUT / name; shutil.rmtree(d, ignore_errors=True); d.mkdir()
    for p in ("databases", "shared_prefs", "no_backup"): run("adb", "pull", f"{DATA}/{p}", str(d))
    code, text = run("python3", str(HERE / "scripts/upgrade-snapshot.py"), "snapshot", str(d), str(OUT / (name + ".json"))); need(code == 0, text)
    s = json.load(open(OUT / (name + ".json"))); return s, text.strip()
def launch(what):
    run("adb", "logcat", "-c"); a = sh(f"cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER {PKG} | tail -1")
    sh(f"am start -W -n {a}")
    for _ in range(60):
        if f"{PKG}/" in sh("dumpsys window | grep mCurrentFocus"): break
        time.sleep(1)
    else: raise RuntimeError(what + " never showed its window; " + sh("dumpsys window | grep mCurrentFocus") + " " + run("adb", "logcat", "-d", "-b", "crash")[1][:1200])
    time.sleep(8); need(sh(f"pidof {PKG}"), what + " is not running")
    crash = run("adb", "logcat", "-d", "-b", "crash")[1]; need(f"Process: {PKG}" not in crash, what + " crashed\n" + crash[:3000])
def picture(name): (OUT / f"{name}.png").write_bytes(subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True).stdout)
def small_seed(v, whole=False):
    """The seed in the version's own schema; unless `whole`, without what an old version could not read."""
    import sqlite3
    launch(v + " empty")
    for _ in range(40):
        if "racedaydreams.db" in sh(f"ls {DATA}/databases"): break
        time.sleep(1)
    time.sleep(3); sh(f"am force-stop {PKG}")
    e, f = OUT / "empty", OUT / "fixture"
    for d in (e, f): shutil.rmtree(d, ignore_errors=True); d.mkdir()
    run("adb", "pull", DATA + "/databases", str(e)); tarfile.open(SEED).extractall(f, filter="data")
    code, text = run("python3", str(HERE / "scripts/upgrade-snapshot.py"), "match-schema", str(f), str(e)); need(code == 0, "seed does not fit: " + text[-600:])
    db = next((f / "databases").glob("*.db")); c = sqlite3.connect(db); c.execute("PRAGMA foreign_keys=OFF")
    kept = {}
    for (t,) in c.execute("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'").fetchall():
        if t not in PLAIN and not whole: c.execute(f'DELETE FROM "{t}"')
        else: kept[t] = c.execute(f'SELECT count(*) FROM "{t}"').fetchone()[0]
    # Rows an empty installation has itself, such as choices with one fixed row.
    o = sqlite3.connect(next((e / "databases").glob("*.db")))
    for (t,) in o.execute("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'").fetchall():
        if t in PLAIN or whole: continue
        for r in o.execute(f'SELECT * FROM "{t}"').fetchall(): c.execute(f'INSERT INTO "{t}" VALUES ({",".join("?" * len(r))})', r)
    # Rows that pointed at what was left out go too, so the data is whole before the app sees it.
    while bad := {(r[0], r[1]) for r in c.execute("PRAGMA foreign_key_check")}:
        for t, i in bad: c.execute(f'DELETE FROM "{t}" WHERE rowid=?', (i,))
        log(f"  left out {len(bad)} rows that pointed at removed data")
    c.commit(); c.execute("PRAGMA wal_checkpoint(TRUNCATE)"); c.close()
    for x in db.parent.glob("*-*"): x.unlink()
    sh(f"rm -rf {DATA}/databases"); run("adb", "push", str(f / "databases"), DATA + "/")
    sh(f"chown -R $(stat -c %u:%g {DATA}) {DATA}/databases; chcon -R $(ls -Zd {DATA} | cut -d' ' -f1) {DATA}/databases"); log(f"  {'whole' if whole else 'small'} data in {v}: {sum(kept.values())} rows, {sum(1 for x in kept.values() if x)} tables")
def installed():
    """When the app was first installed. An empty answer is asked again: it says nothing about the app."""
    for _ in range(10):
        found = [x.strip() for x in run("adb", "shell", "dumpsys", "package", PKG)[1].splitlines() if "firstInstallTime" in x]
        if found: return found[0]
        time.sleep(1)
    raise RuntimeError("no install time")
def update(v, apk):
    first = installed(); code, text = run("adb", "install", "-r", apk); need("Success" in text, f"{v}: update refused: {text[-300:]}")
    now = installed(); need(now == first, f"reinstalled: {first!r} became {now!r}")
def compare(a, b):
    code, text = run("python3", str(HERE / "scripts/upgrade-snapshot.py"), "compare", str(OUT / (a + ".json")), str(OUT / (b + ".json")), "--mode", "preserved"); return code == 0, text.strip()[-900:]
def begin(v):
    run("adb", "uninstall", PKG); text = run("adb", "install", fetch(v))[1]; need("Success" in text, v + " did not install: " + text[-300:])
def named(v):
    """Which existing rows differ between the snapshots of one check. The data is invented, so it may be printed."""
    for work in pathlib.Path(os.environ.get("RUNNER_TEMP", "/tmp")).glob("rdd-signed-upgrade.*"):
        files = sorted(work.glob("*.json"), key=lambda p: p.stat().st_mtime); log(f"  snapshots of {v}: {[p.name for p in files]}")
        for a, b in zip(files, files[1:]):
            x, y = json.load(open(a))["databases"], json.load(open(b))["databases"]
            for n in x:
                for t, rows in x[n]["tables"].items():
                    if n in y and t in y[n]["tables"] and len(rows["columns"]) == len(y[n]["tables"][t]["columns"]):
                        for row in rows["rows"]:
                            if row not in y[n]["tables"][t]["rows"]: log(f"  CHANGED {a.name} to {b.name} {t}: {row[:300]}"); [log(f"       now {z[:300]}") for z in y[n]["tables"][t]["rows"] if z[:30] == row[:30]]
def version(s): return next(d["user_version"] for n, d in s["databases"].items() if n.endswith(".db"))
run("adb", "root"); run("adb", "wait-for-device"); results = []
def differs(a, b):
    """Every existing row that is no longer there word for word. The data is invented, so it may be printed."""
    x, y = (json.load(open(OUT / (n + ".json")))["databases"] for n in (a, b)); out = []
    for n in x:
        for t, rows in x[n]["tables"].items():
            there = y.get(n, {"tables": {}})["tables"].get(t)
            if there is None: out.append(f"{t}: table gone"); continue
            wide = len(rows["columns"]); now = {json.dumps(json.loads(r)[:wide], ensure_ascii=False) for r in there["rows"]}
            for r in rows["rows"]:
                if json.dumps(json.loads(r), ensure_ascii=False) in now: continue
                k = json.loads(r); same = [json.loads(z) for z in now if json.loads(z)[:1] == k[:1]]
                grew = t == "settings" and k[0] == "coaching.seen.notes" and any(str(z[1]).startswith(k[1]) for z in same)
                out.append(f"{t}: {'notes list grew, old entry kept' if grew else 'CHANGED ' + r[:200] + ' NOW ' + str(same)[:300]}")
    return out
if MODE == "data":  # The invented data in the old version, then the update. The changed rows are named instead of counted.
    for v in VERSIONS:
        row = {"version": v}
        for size in ("whole", "small"):
            try:
                begin(v); small_seed(v, size == "whole"); launch(v + " with data"); picture(f"{v}-{size}-old"); sh(f"am force-stop {PKG}"); s, _ = snap("before"); row["schema"] = version(s)
                update(v, "app.apk"); launch("updated from " + v); picture(f"{v}-{size}-new"); sh(f"am force-stop {PKG}"); snap("after"); ok, text = compare("before", "after")
                row[size + "_rows"] = sum(len(t["rows"]) for d in s["databases"].values() for t in d["tables"].values()); row[size + "_differs"] = differs("before", "after"); row[size] = "passed" if ok else "DIFFERS: " + text
                break
            except Exception as e: row[size] = "FAILED: " + str(e)[:1500]
        results.append(row); log(json.dumps(row))
elif MODE == "each":
    for v in VERSIONS:
        t = time.time(); row = {"version": v}
        try:
            # The release's own check, but its snapshots stay, so that a changed row can be named.
            own = HERE / "scripts/kept-signed-upgrade.sh"; own.write_text("\n".join(l for l in (HERE / "scripts/verify-signed-upgrade.sh").read_text().split("\n") if not l.startswith("trap 'rm")))
            for x in pathlib.Path(os.environ.get("RUNNER_TEMP", "/tmp")).glob("rdd-signed-upgrade.*"): shutil.rmtree(x, ignore_errors=True)
            code, text = run("sh", str(own), fetch(v), "app.apk", SEED, str(HERE / "config/android-signing-certificate.sha256"), t=600)
            (OUT / f"{v}-full.txt").write_text(text); named(v); row["full"] = "passed" if code == 0 else "FAILED: " + " | ".join(x for x in text.splitlines() if "FAILED" in x)[-1500:]
            for size in ("whole", "small") if code else ():  # The release's check waits for a record only 0.26.1 and later write.
                try:
                    begin(v); small_seed(v, size == "whole"); launch(v + " with data"); picture(f"{v}-{size}-old"); sh(f"am force-stop {PKG}"); s, _ = snap("before"); row["schema"] = version(s)
                    update(v, "app.apk"); launch("updated from " + v); picture(f"{v}-{size}-new"); sh(f"am force-stop {PKG}"); snap("after"); ok, text = compare("before", "after")
                    row[size] = "passed" if ok else "FAILED: " + text
                except Exception as e: row[size] = "FAILED: " + str(e)[:1500]
                if row[size] == "passed": break
        except Exception as e: row["full"] = "FAILED: " + str(e)[:1500]
        row["seconds"] = round(time.time() - t); results.append(row); log(json.dumps(row))
else:
    begin(VERSIONS[0]); small_seed(VERSIONS[0]); launch(VERSIONS[0]); sh(f"am force-stop {PKG}"); snap("start")
    for v in VERSIONS[1:] + ["audited"]:
        row = {"version": v}
        try:
            update(v, "app.apk" if v == "audited" else fetch(v)); launch(v); picture("chain-" + v); sh(f"am force-stop {PKG}"); s, text = snap("now"); row["schema"] = version(s)
            ok, text = compare("start", "now"); row["kept"] = "every first row" if ok else text
        except Exception as e: row["kept"] = "FAILED: " + str(e)[:1500]
        results.append(row); log(json.dumps(row))
(OUT / "results.json").write_text(json.dumps(results, indent=1))
for d in ("empty", "fixture", "before", "after", "now", "start"): shutil.rmtree(OUT / d, ignore_errors=True)
if any(MODE == "each" and "passed" not in (r.get("full"), r.get("whole"), r.get("small")) or MODE == "chain" and r.get("kept") != "every first row" for r in results): sys.exit("not every update passed")
