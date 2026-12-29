#!/usr/bin/env python3
"""Audit only: the Android half of the walk language (see ios/AuditWalk.swift). Drives the published app on an
emulator that allows `adb root`. Usage: android_walk.py OUTDIR SEEDDIR WALKFILE...
Lines starting "i " are for iPhone only, "a " for Android only."""
import os, re, subprocess, sys, time, xml.etree.ElementTree as ET
ADB = os.environ.get("ADB", "adb"); PKG = "org.racedaydreams"; OUT, SEEDS = sys.argv[1], sys.argv[2]
W, H = 1080, 1920; os.makedirs(OUT + "/shots", exist_ok=True); LOG = open(OUT + "/log.txt", "a", buffering=1)
class Stop(Exception): pass
def log(t): LOG.write(t + "\n"); print(t, flush=True)
def adb(*a, binary=False, timeout=90):
    r = subprocess.run([ADB, *a], capture_output=True, timeout=timeout); return r.stdout if binary else (r.stdout + r.stderr).decode(errors="replace")
def sh(*a): return adb("shell", *a)
def tree():
    for _ in range(5):
        x = adb("exec-out", "sh", "-c", "f=/dev/u.xml; touch $f 2>/dev/null || f=/sdcard/u.xml; uiautomator dump $f >/dev/null 2>&1; cat $f; rm -f $f")
        if "<hierarchy" in x: return x[x.index("<hierarchy"):x.rindex(">") + 1]
        time.sleep(1)
    return ""
def clear_system():
    """The emulator's own "... isn't responding" may cover the app at any moment. Its name is logged, so our app hanging would show."""
    for _ in range(6):
        x = tree(); m = re.search(r'text="([^"]*(?:isn\'t|isn&apos;t|isn&#39;t) responding)"', x)
        if not m: return x
        log("  SYSTEM DIALOG " + m[1]); b = re.search(r'text="Wait"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x)
        if not b: return x
        sh("input", "tap", str((int(b[1]) + int(b[3])) // 2), str((int(b[2]) + int(b[4])) // 2)); time.sleep(3)
    return x
def nodes(x=None):
    out = []
    for n in ET.fromstring(x or clear_system() or "<a/>").iter("node"):
        b = list(map(int, re.findall(r"-?\d+", n.get("bounds", ""))))
        if len(b) == 4 and b[2] > b[0] and b[3] > b[1]:
            out.append(dict(t=n.get("text", ""), d=n.get("content-desc", ""), b=b, c=n.get("clickable") == "true", on="true" in (n.get("checked"), n.get("selected")), en=n.get("enabled") == "true", k=n.get("class", "").split(".")[-1], p=n.get("package", "")))
    return out
def dump(ns): return "\n".join(f"{n['b'][0]},{n['b'][1]} {n['b'][2]-n['b'][0]}x{n['b'][3]-n['b'][1]} {n['k']}{' C' if n['c'] else ''}{' ON' if n['on'] else ''}{'' if n['en'] else ' OFF'} {n['t']!r}{' desc=' + repr(n['d']) if n['d'] else ''}" for n in ns if n["t"] or n["d"])
def hits(a, exact, ns): a = a.lower(); return [n for n in ns if any((v.lower() == a) if exact else a in v.lower() for v in (n["t"], n["d"]) if v)]
def swipe(down, part=.45):
    # Stay inside the open window: a swipe that starts beside a dialog closes it.
    m = re.search(r'<node [^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tree()); t, e = (int(m[2]), int(m[4])) if m else (0, H)
    if e - t > H * .8: a, b = int(H * .74), int(H * (.74 - part))
    else: a, b = int(t + (e - t) * .7), int(t + (e - t) * .3)
    a, b = (a, b) if down else (b, a)
    sh("input", "swipe", "540", str(a), "540", str(b), "500"); time.sleep(.6)
def tap(a, exact=False, seek=False, k=0, hold=False):
    down, last = True, None
    for i in range(24 if seek else 4):
        ns = nodes(); now = dump(ns)
        if now == last and not down: break
        if now == last: down = False  # The end of the page: look upwards.
        last = now
        h = [n for n in hits(a, exact, ns) if 60 < (n["b"][1] + n["b"][3]) / 2 < H - (150 if seek else 5)]
        if k == 0: h.sort(key=lambda n: a.lower() not in (n["t"].lower(), n["d"].lower()))  # An exact label first.
        if len(h) > k:
            b = h[k]["b"]; x, y = str((b[0] + b[2]) // 2), str((b[1] + b[3]) // 2)
            sh("input", "swipe", x, y, x, y, "900") if hold else sh("input", "tap", x, y); time.sleep(1); return
        swipe(down) if seek else time.sleep(.8)
    raise Stop("not found: " + a)
def shot(n):
    x = clear_system(); open(f"{OUT}/shots/{n}.txt", "w").write(dump(nodes(x))); open(f"{OUT}/shots/{n}.png", "wb").write(adb("exec-out", "screencap", "-p", binary=True))
def ready(): 
    for _ in range(20):
        ns = nodes()
        if any(n["p"] == PKG and n["t"] for n in ns): return
        time.sleep(1)
    raise Stop("the app did not come to the front")
def launch(): log("  " + " ".join(sh("am", "start", "-W", "-a", "android.intent.action.MAIN", "-c", "android.intent.category.LAUNCHER", "-n", PKG + "/.coach.CoachActivity").split())[-150:]); ready(); time.sleep(1)
def save(name):
    sh("am", "force-stop", PKG); print(sh(f"cd /data/data/{PKG} && tar -cf /data/local/tmp/{name}.tar databases shared_prefs files no_backup 2>/dev/null; ls -la /data/local/tmp/{name}.tar"))
def load(name):
    if "No such" in sh("ls", f"/data/local/tmp/{name}.tar"): raise Stop("no saved data " + name)
    print(sh(f"cd /data/data/{PKG} && tar -xf /data/local/tmp/{name}.tar && chown -R $(stat -c %u:%g .) databases shared_prefs files no_backup; restorecon -R /data/data/{PKG}"))
def reset(o):
    o = dict(x.split("=", 1) for x in o if "=" in x); sh("am", "force-stop", PKG); s = o.get("seed", "keep"); sh("rm", "-f", "/data/local/tmp/fill", "/data/local/tmp/fill2")
    if s != "keep":
        sh("pm", "clear", PKG)
        for g in ("ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION", "POST_NOTIFICATIONS") if o.get("allow") else (): sh("pm", "grant", PKG, "android.permission." + g)
        if s != "empty": load(s)
    sh("cmd", "uimode", "night", "yes" if o.get("theme") == "dark" else "no")
    sh("settings", "put", "system", "font_scale", {"huge": "2.0", "big": "1.5"}.get(o.get("text", ""), "1.0"))
    sh("wm", "size", o.get("size", "reset")); sh("input", "keyevent", "KEYCODE_WAKEUP"); time.sleep(.5)
def perf(name):
    """Start-up, tabs, memory and size with the data now in the app. An emulator's numbers compare sizes of data, not phones."""
    cold = []
    for _ in range(6):
        sh("am", "force-stop", PKG); time.sleep(2); m = re.search(r"TotalTime: (\d+)", sh("am", "start", "-W", "-n", PKG + "/.coach.CoachActivity")); time.sleep(6); cold.append(int(m[1]) if m else -1)
    log(f"  PERF {name} cold start ms, first left out: {sorted(cold[1:])}")
    for t in ("Plan", "Strength", "Progress", "Home") * 2:
        sh("dumpsys", "gfxinfo", PKG, "reset"); run("tab:" + t); time.sleep(3); g = sh("dumpsys", "gfxinfo", PKG)
        log(f"  PERF {name} tab {t} " + " ".join(re.findall(r"(?:Total frames rendered|Janky frames|90th percentile|99th percentile): [^\n(]*", g)[:4]))
    log(f"  PERF {name} memory " + " ".join(re.findall(r"TOTAL PSS: +\d+|TOTAL RSS: +\d+", sh("dumpsys", "meminfo", PKG))))
    log(f"  PERF {name} database " + sh(f"ls -l /data/data/{PKG}/databases | awk '{{print $5, $NF}}' | tr '\\n' ' '"))
    e = sh(f"grep -hE 'uration|illis|_ms' /data/data/{PKG}/no_backup/diagnostics/events.jsonl | tail -60"); log("  PERF " + name + " events\n" + e)
def run(s):
    c, _, a = s.partition(":")
    if c in ("tap", "tapx", "stap", "stapx"): tap(a, c.endswith("x"), c[0] == "s")
    elif c in ("tapn", "stapn"): k, a = a.split(":", 1); tap(a, False, c[0] == "s", int(k) - 1)
    elif c == "hold": tap(a, hold=True)
    elif c == "maybe":
        h = hits(a, False, nodes())
        if h: tap(a)
    elif c == "tab":
        for _ in range(8):
            h = [n for n in hits(a, True, nodes()) if n["b"][1] > H - 330]
            if h: b = h[-1]["b"]; sh("input", "tap", str((b[0] + b[2]) // 2), str((b[1] + b[3]) // 2 - 20)); time.sleep(1.2); return
            time.sleep(1)
        raise Stop("no tab " + a)
    elif c == "nav": tap(a, True)
    elif c == "field":
        for _ in range(12):
            # A set box has no name of its own: the live workout reports it as nameless plain text.
            f = [n for n in nodes() if (n["k"] == "EditText" or n["k"] == "TextView" and n["c"] and not n["t"] and not n["d"]) and n["b"][3] - n["b"][1] > 60]
            if len(f) >= int(a): b = f[int(a) - 1]["b"]; sh("input", "tap", str((b[0] + b[2]) // 2), str((b[1] + b[3]) // 2)); time.sleep(1); return
            swipe(True, .3)
        raise Stop("no field " + a)
    elif c == "raw": [log("  RAW " + x[:420]) for x in re.findall(r"<node [^>]*>", tree()) if "EditText" in x or 'focusable="true"' in x and ' text="" ' in x and 'content-desc=""' in x]
    elif c == "xy": sh("input", "tap", *a.split(",")); time.sleep(.8)
    elif c == "type": sh("input", "text", a.replace(" ", "%s")); time.sleep(.5)
    elif c == "clear": sh("input", "keyevent", "KEYCODE_MOVE_END", *["KEYCODE_DEL"] * int(a or 12)); time.sleep(.3)
    elif c == "hide":
        if "mInputShown=true" in sh("dumpsys", "input_method"): sh("input", "keyevent", "KEYCODE_BACK")
        time.sleep(.5)
    elif c in ("back", "edge"): sh("input", "keyevent", "KEYCODE_BACK"); time.sleep(1.1)
    elif c in ("down", "up"): swipe(c == "down")
    elif c == "top": [swipe(False, .6) for _ in range(8)]
    elif c == "left": sh("input", "swipe", "900", a or "700", "150", a or "700", "300"); time.sleep(1)
    elif c == "wait": time.sleep(float(a))
    elif c == "see":
        for _ in range(12):
            if hits(a, False, nodes()): log("  seen " + a); return
            time.sleep(1)
        raise Stop("not seen: " + a)
    elif c == "unseen":
        if hits(a, False, nodes()): raise Stop("still seen: " + a)
        log("  absent " + a)
    elif c == "note": log("  " + a)
    elif c == "shot": shot(a)
    elif c == "pages":
        n, k = a.rsplit(":", 1); last = ""
        for i in range(int(k)):
            now = dump(nodes())
            if now == last: break
            last = now; shot(f"{n}-{i+1}")
            if i + 1 < int(k): swipe(True, .5)
    elif c == "dump": log(dump(nodes()))
    elif c == "sys": tap(a, True)
    elif c == "home": sh("input", "keyevent", "KEYCODE_HOME"); time.sleep(1.5)
    elif c == "open": launch()
    elif c == "relaunch": sh("am", "force-stop", PKG); launch()
    elif c == "rotate": sh("settings", "put", "system", "accelerometer_rotation", "0"); sh("settings", "put", "system", "user_rotation", "1" if a == "left" else "0"); time.sleep(2)
    elif c == "url": log("  " + sh("am", "start", "-W", "-a", "android.intent.action.VIEW", "-d", f"'{a}'", PKG)[-160:]); time.sleep(2)
    elif c == "host": host(a)
    elif c == "perf": perf(a)
    elif c == "shell": log("  " + sh(a)[:9000])
    else: raise Stop("unknown step " + c)
def host(a):
    c, _, r = a.partition(" ")
    if c == "save": save(r); launch()
    elif c == "location": lat, lon = r.split(","); adb("emu", "geo", "fix", lon, lat)
    elif c == "route":
        f = r.split(); speed, pts = float(f[0]), [tuple(map(float, p.split(","))) for p in f[1:]]
        subprocess.Popen([sys.executable, "-c", f"""
import subprocess,time,math
s,p={speed},{pts!r}
for a,b in zip(p,p[1:]):
    m=math.hypot((b[0]-a[0])*111320,(b[1]-a[1])*111320*math.cos(math.radians(a[0]))); n=max(1,int(m/s))
    for i in range(n): subprocess.run([{ADB!r},'emu','geo','fix',str(a[1]+(b[1]-a[1])*i/n),str(a[0]+(b[0]-a[0])*i/n)],capture_output=True); time.sleep(1)
"""])
    elif c == "noroute": pass
    elif c == "picker":  # Android 9 opens the file list at "Recent", where a pushed file does not appear
        if hits("No items", False, nodes()): tap("Show roots", False); time.sleep(1); tap("Downloads", False); time.sleep(2)
    elif c == "push": f, t = r.split(); adb("push", f"{SEEDS}/{f}", t); sh("am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE", "-d", "file://" + t)
    elif c == "sql": log("  SQL " + r + "\n    " + sh(f"sqlite3 $(ls /data/data/{PKG}/databases/*.db /data/data/{PKG}/databases/*.sqlite 2>/dev/null | head -1) \"{r}\"")[:1500].replace("\n", "\n    "))
    elif c == "privacy":
        w, p = r.split(); [sh("pm", "grant" if w == "grant" else "revoke", PKG, "android.permission." + q) for q in ({"location": ["ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION"]}.get(p, [p]))]
    elif c == "theme": sh("cmd", "uimode", "night", "yes" if r == "dark" else "no"); time.sleep(2)
    elif c == "text": sh("settings", "put", "system", "font_scale", "2.0" if r.startswith("acc") else "1.0"); time.sleep(2)
    else: raise Stop("unknown host " + c)
def main():
    global H
    log(adb("root")); time.sleep(3); adb("wait-for-device"); failed = []; walk = ""; bad = False; n = 0; walked = 0
    for f in sys.argv[3:]:
        for raw in open(f):
            l = raw.strip()
            if not l or l[0] == "#" or l.startswith("i "): continue
            if l.startswith("a "): l = l[2:]
            if l.startswith("== "):
                p = l[3:].split(); walk, bad, n = p[0], "ios" in p, 0
                if bad: continue
                log(f"== {l[3:]} @{int(time.time())}"); walked += 1
                try: H = int(dict(x.split("=", 1) for x in p if "=" in x).get("size", "0x1920").split("x")[1]); reset(p[1:]); launch()
                except Exception as e: log(f"FAILED {walk} reset {e}"); shot("fail-" + walk); bad = True; failed.append(walk)
                continue
            if bad: continue
            n += 1
            try: run(l)
            except Exception as e:
                log(f"FAILED {walk} step {n} [{l}] {e}"); shot("fail-" + walk); log(dump(nodes())); bad = True; failed.append(walk)
    log("WALKS DONE failed=" + ",".join(failed))
    # One failed walk is a finding; every walk failing means nothing was looked at.
    if walked and len(failed) == walked: sys.exit("No walk finished, so this run is no evidence.")
main()
