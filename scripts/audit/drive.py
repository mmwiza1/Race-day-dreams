#!/usr/bin/env python3
"""Audit only: drives an Android emulator with the published app, in batches.

Usage: drive.py OUTDIR step [step ...]      Steps:
  tap:LABEL  tapx:EXACT  tapn:N:LABEL  stap:LABEL (scroll until found)  xy:X,Y
  type:TEXT  clear:N  back  key:NAME  down  up  wait:SECONDS  shot:NAME  dump  deep:URI
shot saves NAME.png and the accessibility tree NAME.xml. Stops at the first step that fails.
Not part of the app or its build.
"""
import os, re, subprocess, sys, time
import xml.etree.ElementTree as ET

ADB = os.environ.get("ADB", "/opt/android-sdk/platform-tools/adb")
WAIT = float(os.environ.get("AUDIT_WAIT", "1.5"))
PKG = "org.racedaydreams"

def adb(*a, binary=False):
    r = subprocess.run([ADB, *a], capture_output=True, timeout=120)
    return r.stdout if binary else r.stdout.decode(errors="replace")

def tree():
    for _ in range(4):
        x = adb("exec-out", "sh", "-c", "uiautomator dump /sdcard/u.xml >/dev/null 2>&1; cat /sdcard/u.xml; rm -f /sdcard/u.xml")
        if "Pixel Launcher isn" in x and 'text="Wait"' in x:  # the emulator's home screen hung; a hang of the app itself is never dismissed
            b = re.search(r'text="Wait".*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x)
            a = list(map(int, b.groups()))
            print("NOTE dismissed the emulator launcher's hang message")
            adb("shell", "input", "tap", str((a[0] + a[2]) // 2), str((a[1] + a[3]) // 2))
            time.sleep(3)
            continue
        if "<hierarchy" in x:
            return x[x.index("<hierarchy"):]
        time.sleep(1.5)
    return ""

def nodes(x):
    out = []
    for n in ET.fromstring(x).iter("node") if x else []:
        b = list(map(int, re.findall(r"-?\d+", n.get("bounds", ""))))
        if len(b) == 4 and b[2] > b[0] and b[3] > b[1]:
            out.append((n.get("text", ""), n.get("content-desc", ""), b, n.get("clickable") == "true", n.get("checked") == "true" or n.get("selected") == "true", n.get("enabled") == "true"))
    return out

def find(label, exact):
    l = label.lower()
    return [n for n in nodes(tree()) if any((v.lower() == l) if exact else (l in v.lower()) for v in n[:2] if v)]

def swipe(up):
    a, b = ("560", "1400") if up else ("1400", "560")
    adb("shell", "input", "swipe", "540", a, "540", b, "450"); time.sleep(WAIT)

def tap(n):
    b = n[2]; adb("shell", "input", "tap", str((b[0] + b[2]) // 2), str((b[1] + b[3]) // 2)); time.sleep(WAIT)

def main():
    out, steps = sys.argv[1], sys.argv[2:]
    os.makedirs(out, exist_ok=True)
    for s in steps:
        c, _, a = s.partition(":")
        if c in ("tap", "tapx", "stap", "tapn"):
            k = 0
            if c == "tapn":
                k, a = a.split(":", 1); k = int(k) - 1
            hit = None
            for i in range(9 if c == "stap" else 1):
                h = find(a, c == "tapx")
                if len(h) > k:
                    hit = h[k]; break
                if c == "stap": swipe(False)
            if not hit:
                print(f"FAILED {s}"); 
                for n in nodes(tree()):
                    if n[0] or n[1]: print("  ", (n[0] or "[" + n[1] + "]")[:90].replace("\n", " / "))
                sys.exit(2)
            tap(hit)
        elif c == "xy": x, y = a.split(","); adb("shell", "input", "tap", x, y); time.sleep(WAIT)
        elif c == "type": adb("shell", "input", "text", a.replace(" ", "%s")); time.sleep(.7)
        elif c == "clear": adb("shell", "input", "keyevent", "KEYCODE_MOVE_END", *["KEYCODE_DEL"] * int(a or 12)); time.sleep(.5)
        elif c == "back": adb("shell", "input", "keyevent", "KEYCODE_BACK"); time.sleep(WAIT)
        elif c == "key": adb("shell", "input", "keyevent", "KEYCODE_" + a); time.sleep(.7)
        elif c in ("down", "up"): swipe(c == "up")
        elif c == "wait": time.sleep(float(a))
        elif c == "deep": print(adb("shell", "am", "start", "-W", "-a", "android.intent.action.VIEW", "-d", a, PKG)[-200:]); time.sleep(WAIT)
        elif c == "shot":
            open(f"{out}/{a}.xml", "w").write(tree())  # first: it waits until the screen is idle
            open(f"{out}/{a}.png", "wb").write(adb("exec-out", "screencap", "-p", binary=True))
        elif c == "dump":
            for t, d, b, k, on, en in nodes(tree()):
                if t or d: print(f"{(b[0]+b[2])//2},{(b[1]+b[3])//2} {b[2]-b[0]}x{b[3]-b[1]}{' C' if k else ''}{' ON' if on else ''}{'' if en else ' OFF'} {t!r}{' desc=' + repr(d) if d else ''}"[:210])
        else: sys.exit(f"unknown step {s}")
    print("ok")

main()
