"""Development-only: build SCREENSHOT_INDEX.md for the interactive product review."""
import os
import re

DOC = os.path.join(os.path.dirname(__file__), "..", "..", "docs", "post-0.26-interactive-product-review")
GROUPS = [
    ("e0-", "E0 — environment gate"),
    ("e1-", "E1 — onboarding and first use (HYB profile)"),
    ("e2-run-", "E2 — running, preparation and GPS recording"),
    ("e2-plan-", "E2 — Plan tab"),
    ("e2-cal-", "E2 — Calendar"),
    ("e2-prog-create-", "E2 — strength programme creation"),
    ("e2-prog-", "E2 — Progress"),
    ("e2-gym-", "E2 — Gym Now and generated workouts"),
    ("e2-str-", "E2 — programme workout, logging and recovery"),
    ("e2-boulder-", "E2 — bouldering"),
    ("e2-lib-", "E2 — exercise library"),
    ("e2-resume", "E2 — after emulator restart"),
    ("e3-settings", "E3 — settings, backup and restore"),
    ("e3-restore", "E3 — settings, backup and restore"),
    ("e3-dark", "E3 — dark theme"),
    ("e3-font200", "E3 — font scale 2.0"),
    ("e3-font130", "E3 — font scale 1.3"),
    ("e3-compact", "E3 — compact width (360 dp)"),
    ("e4-", "E4 — user journeys"),
    ("guides/", "Exercise guide sample (52, interactive)"),
]


def label(name):
    base = re.sub(r"\.(webp|png)$", "", name)
    return base


def main():
    shots = os.path.join(DOC, "screens")
    files = sorted(f for f in os.listdir(shots) if f.endswith(".webp"))
    gfiles = []
    gdir = os.path.join(shots, "guides")
    if os.path.isdir(gdir):
        gfiles = sorted("guides/" + f for f in os.listdir(gdir) if f.endswith(".webp"))
    out = ["# Screenshot index", "",
           "All screenshots were captured from the published 0.26.0-test1 APK on the API 28 emulator "
           "(1080 × 2280, 440 dpi unless the group says otherwise), as 1080-px-wide WebP files. "
           "Names carry the checkpoint (e0–e4), the area and a sequence number. Total: "
           f"**{len(files) + len(gfiles)}** images.", ""]
    used = set()
    for prefix, title in GROUPS:
        items = [f for f in files + gfiles if f.startswith(prefix) and f not in used]
        if not items:
            continue
        used.update(items)
        out += [f"## {title} ({len(items)})", ""]
        out += [f"- [{label(f)}](screens/{f})" for f in items]
        out.append("")
    rest = [f for f in files + gfiles if f not in used]
    if rest:
        out += [f"## Other ({len(rest)})", ""] + [f"- [{label(f)}](screens/{f})" for f in rest] + [""]
    with open(os.path.join(DOC, "SCREENSHOT_INDEX.md"), "w") as fh:
        fh.write("\n".join(out))


if __name__ == "__main__":
    main()
