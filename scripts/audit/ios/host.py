#!/usr/bin/env python3
"""Audit only, runs on the Mac: answers the walk runner. Usage: host.py SIMULATOR FOLDER SEEDS
Commands: reset [seed=empty|keep|NAME] [theme=dark] [text=SIZE] [audit];  url LINK;  location X,Y | route FILE;
privacy grant|revoke|reset SERVICE;  theme T;  text SIZE;  lock;  memory;  background SECONDS."""
import gzip, os, pathlib, shutil, subprocess, sys, time
dev, folder, seeds = sys.argv[1], pathlib.Path(sys.argv[2]), pathlib.Path(sys.argv[3])
APP = "org.racedaydreams.ios"

def sim(*a, ok=False):
    r = subprocess.run(["xcrun", "simctl", *a], capture_output=True, text=True, timeout=90)
    if r.returncode and not ok: raise RuntimeError((r.stderr or r.stdout)[-300:])
    return r.stdout.strip()

def data(): return pathlib.Path(sim("get_app_container", dev, APP, "data"))

def reset(opts):
    sim("terminate", dev, APP, ok=True)
    o = dict(x.split("=", 1) for x in opts if "=" in x); seed = o.get("seed", "keep")
    if seed != "keep":
        d = data()
        for part in ("Library/Application Support", "Library/Preferences", "Library/Caches", "Documents", "tmp"):
            p = d / part
            if p.exists():
                for c in p.iterdir(): shutil.rmtree(c, ignore_errors=True) if c.is_dir() else c.unlink()
        sim("spawn", dev, "defaults", "delete", APP, ok=True)
        if seed != "empty":
            t = d / "Library/Application Support"; t.mkdir(parents=True, exist_ok=True)
            if not (seeds / f"{seed}.sqlite").exists():  # A start the workflow did not unpack.
                packed = pathlib.Path(__file__).resolve().parents[1] / "seeds" / f"{seed}.sqlite.gz"
                (seeds / f"{seed}.sqlite").write_bytes(gzip.decompress(packed.read_bytes()))
            shutil.copy(seeds / f"{seed}.sqlite", t / "racedaydreams.sqlite")
    sim("ui", dev, "appearance", o.get("theme", "light")); sim("ui", dev, "content_size", {"big": "extra-extra-extra-large", "huge": "accessibility-extra-large"}.get(o.get("text", ""), o.get("text", "large")))

def run(line):
    c, *a = line.split()
    if c == "reset": reset(a)
    elif c == "url": sim("openurl", dev, a[0])
    elif c == "location": sim("location", dev, "set", a[0])
    elif c == "route": sim("location", dev, "start", "--speed=" + a[0], *a[1:])
    elif c == "noroute": sim("location", dev, "clear")
    elif c == "privacy": sim("privacy", dev, a[0], a[1], APP)
    elif c == "theme": sim("ui", dev, "appearance", a[0])
    elif c == "text": sim("ui", dev, "content_size", a[0])
    elif c == "sql":  # Read only: what the app really stored.
        q = line[4:]; out = subprocess.run(["sqlite3", "-readonly", str(data() / "Library/Application Support/racedaydreams.sqlite"), q], capture_output=True, text=True)
        with open(folder / "log.txt", "a") as f: f.write(f"  SQL {q}\n    " + (out.stdout + out.stderr).strip().replace("\n", "\n    ")[:1500] + "\n")
    elif c == "save":  # Keep the data the app has now as a start for later walks.
        sim("terminate", dev, APP, ok=True); t = seeds / (a[0] + ".sqlite"); t.unlink(missing_ok=True)
        subprocess.run(["sqlite3", str(data() / "Library/Application Support/racedaydreams.sqlite"), f".backup '{t}'"], check=True)
    elif c == "seedfile": shutil.copy(seeds / a[0], data() / "Documents" / a[0])
    else: raise RuntimeError("unknown " + c)

print("host ready", flush=True)
while not (folder / "stop").exists():
    p = folder / "command"
    if p.exists():
        line = p.read_text(); p.unlink()
        try: run(line); r = "ok"
        except Exception as e: r = "error " + str(e)
        t = folder / "done.tmp"; t.write_text(r); t.rename(folder / "done"); print(line, "->", r, flush=True)
    time.sleep(.1)
