#!/usr/bin/env python3
"""Development-only audit helper: drives the Android emulator through adb.

Not part of the application or its build. Used by the post-0.26 interactive
product review to tap visible controls by text or content description, type
text, scroll, capture screenshots and record an interaction log.

Usage (examples):
  ui.py dump                      # list visible text/desc and bounds
  ui.py tap "Settings"            # tap the first node whose text/desc matches
  ui.py tapc "Save" 2             # tap the 2nd match (1-based)
  ui.py type "42"                 # type text into the focused field
  ui.py shot name                 # screenshot -> $AUDIT_SHOTS/name.png
  ui.py scroll down|up
  ui.py stap "Save"               # scroll down until visible, then tap
  ui.py back
  ui.py key ENTER
"""
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

ADB = os.environ.get("ADB", "/opt/android-sdk/platform-tools/adb")
SHOTS = os.environ.get("AUDIT_SHOTS", "screens")
LOG = os.environ.get("AUDIT_LOG", "interaction-log.txt")


def adb(*args, binary=False):
    out = subprocess.run([ADB, *args], capture_output=True, timeout=180)
    return out.stdout if binary else out.stdout.decode(errors="replace")


def log(msg):
    with open(LOG, "a") as fh:
        fh.write(time.strftime("%H:%M:%S ") + msg + "\n")


def nodes():
    xml = ""
    for _ in range(5):
        adb("shell", "rm", "-f", "/sdcard/ui.xml")  # never read a stale dump
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        xml = adb("shell", "cat", "/sdcard/ui.xml")
        if "<hierarchy" in xml:
            break
        time.sleep(2)
    if "<hierarchy" not in xml:
        return []  # dump failed (screen never idle, e.g. a running clock); caller falls back to coordinates
    root = ET.fromstring(xml[xml.index("<hierarchy"):])
    result = []
    for n in root.iter("node"):
        b = re.findall(r"\d+", n.get("bounds", ""))
        if len(b) != 4:
            continue
        x1, y1, x2, y2 = map(int, b)
        result.append({
            "text": n.get("text", ""), "desc": n.get("content-desc", ""),
            "rid": n.get("resource-id", ""), "click": n.get("clickable") == "true",
            "cx": (x1 + x2) // 2, "cy": (y1 + y2) // 2, "w": x2 - x1, "h": y2 - y1,
            "bounds": (x1, y1, x2, y2), "cls": n.get("class", ""),
        })
    return result


def find(label, exact=False):
    lab = label.lower()
    hits = []
    for n in nodes():
        for v in (n["text"], n["desc"]):
            if not v:
                continue
            if (v.lower() == lab) if exact else (lab in v.lower()):
                hits.append(n)
                break
    return hits


def tap_xy(x, y):
    adb("shell", "input", "tap", str(x), str(y))
    time.sleep(float(os.environ.get("AUDIT_WAIT", "3.5")))


def main_scroll(direction):
    size = adb("shell", "wm", "size").split()[-1].split("x")
    w, h = int(size[0]), int(size[1])
    y1, y2 = (int(h * 0.75), int(h * 0.3)) if direction == "down" else (int(h * 0.3), int(h * 0.75))
    adb("shell", "input", "swipe", str(w // 2), str(y1), str(w // 2), str(y2), "400")
    time.sleep(float(os.environ.get("AUDIT_WAIT", "3.5")) + 1)
    log(f"scroll {direction}")


def main():
    cmd, args = sys.argv[1], sys.argv[2:]
    if cmd == "dump":
        for n in nodes():
            if n["text"] or n["desc"]:
                print(f'{n["cx"]:4},{n["cy"]:4} {n["w"]:4}x{n["h"]:<4} {"C" if n["click"] else " "} '
                      f'{n["text"]!r} {n["desc"]!r}')
    elif cmd in ("tap", "tapc", "tapx"):
        idx = int(args[1]) if cmd == "tapc" and len(args) > 1 else 1
        hits = find(args[0], exact=(cmd == "tapx"))
        if len(hits) < idx:
            print(f"NOT FOUND: {args[0]}")
            log(f"tap {args[0]!r} -> NOT FOUND")
            sys.exit(2)
        n = hits[idx - 1]
        tap_xy(n["cx"], n["cy"])
        log(f"tap {args[0]!r} at {n['cx']},{n['cy']}")
        print(f"tapped {args[0]!r} at {n['cx']},{n['cy']}")
    elif cmd == "stap":
        # scroll down (up to 6 times) until the label is visible, then tap it
        for _ in range(7):
            hits = find(args[0])
            if hits:
                n = hits[0]
                tap_xy(n["cx"], n["cy"])
                log(f"stap {args[0]!r} at {n['cx']},{n['cy']}")
                print(f"tapped {args[0]!r} at {n['cx']},{n['cy']}")
                return
            main_scroll("down")
        print(f"NOT FOUND: {args[0]}")
        log(f"stap {args[0]!r} -> NOT FOUND")
        sys.exit(2)
    elif cmd == "xy":
        tap_xy(int(args[0]), int(args[1]))
        log(f"tap xy {args[0]},{args[1]}")
    elif cmd == "type":
        text = args[0].replace(" ", "%s")
        adb("shell", "input", "text", text)
        time.sleep(1)
        log(f"type {args[0]!r}")
    elif cmd == "clear":
        for _ in range(int(args[0]) if args else 12):
            adb("shell", "input", "keyevent", "KEYCODE_DEL")
        log("clear field")
    elif cmd == "key":
        adb("shell", "input", "keyevent", "KEYCODE_" + args[0])
        time.sleep(1)
        log(f"key {args[0]}")
    elif cmd == "back":
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(1.5)
        log("back")
    elif cmd == "scroll":
        main_scroll(args[0])
    elif cmd == "_unused":
        size = adb("shell", "wm", "size").split()[-1].split("x")
        w, h = int(size[0]), int(size[1])
        y1, y2 = (int(h * 0.75), int(h * 0.3)) if args[0] == "down" else (int(h * 0.3), int(h * 0.75))
        adb("shell", "input", "swipe", str(w // 2), str(y1), str(w // 2), str(y2), "400")
        time.sleep(float(os.environ.get("AUDIT_WAIT", "3.5")) + 1)
        log(f"scroll {args[0]}")
    elif cmd == "shot":
        os.makedirs(SHOTS, exist_ok=True)
        png = adb("exec-out", "screencap", "-p", binary=True)
        path = os.path.join(SHOTS, args[0] + ".png")
        with open(path, "wb") as fh:
            fh.write(png)
        log(f"screenshot {path}")
        print(path)
    else:
        print(__doc__)
        sys.exit(1)


if __name__ == "__main__":
    main()
