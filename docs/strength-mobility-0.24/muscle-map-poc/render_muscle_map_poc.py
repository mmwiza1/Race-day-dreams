#!/usr/bin/env python3
"""Development-only muscle-map proof of concept (not packaged in the app).

Renders ONE master geometry (muscle-map-geometry.json, built by build_master_geometry.py from the
Apache-2.0 body-muscles paths) for several exercise configurations. A configuration is only a
mapping of canonical region IDs to "primary" or "secondary"; the geometry never changes.

Usage:
  python3 build_master_geometry.py
  python3 render_muscle_map_poc.py
  NODE_PATH=$(npm root -g) node render_pages.js /tmp/muscle-map-poc-pages/jobs.json
"""
import json
import pathlib

HERE = pathlib.Path(__file__).resolve().parent
MASTER = json.loads((HERE.parents[2] / "scripts/muscle_map/muscle-map-geometry.json").read_text())

LABELS = {
    "neck": "Neck", "trapezius_upper": "Upper trapezius", "upper_back": "Mid back",
    "latissimus": "Lats", "lower_back": "Lower back", "deltoid_anterior": "Front shoulders",
    "deltoid_lateral": "Side shoulders", "deltoid_posterior": "Rear shoulders",
    "pectorals": "Chest", "biceps": "Biceps", "triceps": "Triceps",
    "forearm_flexors": "Forearm flexors", "forearm_extensors": "Forearm extensors",
    "rectus_abdominis": "Abs", "obliques": "Obliques", "hip_flexors": "Hip flexors",
    "glute_max": "Glutes", "glute_med": "Side glutes", "quadriceps": "Quads",
    "adductors": "Inner thighs", "hamstrings": "Hamstrings", "calves": "Calves",
    "tibialis_anterior": "Shins",
}

# Intended targets for these specific variations (see MUSCLE_MAP_PROPOSAL.md §5 for sources).
CONFIGS = {
    "Barbell back squat": {
        "primary": ["quadriceps", "glute_max"],
        "secondary": ["adductors", "lower_back"],
    },
    "Barbell bench press (flat)": {
        "primary": ["pectorals"],
        "secondary": ["deltoid_anterior", "triceps"],
    },
    "Conventional deadlift": {
        "primary": ["glute_max", "hamstrings", "lower_back"],
        "secondary": ["quadriceps", "adductors", "trapezius_upper", "upper_back", "latissimus",
                      "forearm_flexors"],
    },
    "Dumbbell biceps curl": {
        "primary": ["biceps"],
        "secondary": ["forearm_flexors"],
    },
}

THEMES = {
    "light": dict(bg="#FFFBFE", surface="#F3EDF7", text="#1C1B1F", sub="#49454F",
                  neutral="#D6D6D6", body="#EEEEEE", outline="#303030",
                  primary="#C81E24", secondary="#F47C7C"),
    "dark": dict(bg="#141218", surface="#211F26", text="#E6E0E9", sub="#CAC4D0",
                 neutral="#4E4E4E", body="#3A3A3A", outline="#0B0B0B",
                 primary="#FF5A5A", secondary="#B35656"),
}


def body_svg(config, theme, width, label):
    t = THEMES[theme]
    roles = {r: "primary" for r in config["primary"]}
    roles.update({r: "secondary" for r in config["secondary"]})
    groups = []
    for view, dx in (("front", 0), ("back", -1)):
        paths = []
        for e in MASTER[view]:
            if e["region"] is None:
                fill = t["body"]
            else:
                role = roles.get(e["region"])
                fill = t[role] if role else t["neutral"]
            paths.append(f'<path d="{e["path"]}" fill="{fill}" stroke="{t["outline"]}" '
                         f'stroke-width="0.22" stroke-linejoin="round"/>')
        groups.append(f'<g transform="translate({dx},0)">' + "".join(paths) + "</g>")
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="-0.5 -0.5 72 94" width="{width}" '
            f'role="img" aria-label="{label}">' + "".join(groups) + "</svg>")


def accessible_text(name, config):
    p = ", ".join(LABELS[r] for r in config["primary"])
    s = ", ".join(LABELS[r] for r in config["secondary"])
    return f"Muscles worked by {name}. Primary: {p}. Secondary: {s}."


def card(name, config, theme, w):
    t = THEMES[theme]
    a11y = accessible_text(name, config)
    p = ", ".join(LABELS[r] for r in config["primary"])
    s = ", ".join(LABELS[r] for r in config["secondary"])
    return f"""<div class="card" style="background:{t['surface']}">
<div class="title">{name}</div>
<div class="views" style="width:{w}px;color:{t['sub']}"><span>Front</span><span>Back</span></div>
{body_svg(config, theme, w, a11y)}
<div class="legend"><span class="sw" style="background:{t['primary']}"></span><span><b>Primary</b> {p}</span></div>
<div class="legend"><span class="sw" style="background:{t['secondary']}"></span><span><b>Secondary</b> {s}</span></div>
</div>"""


def page(theme, w, note, font_px=14, card_width=None):
    t = THEMES[theme]
    cw = card_width or (w + 28)
    cards = "".join(card(n, c, theme, w) for n, c in CONFIGS.items())
    return f"""<!doctype html><html><head><meta charset="utf-8"><style>
body{{margin:0;padding:16px;background:{t['bg']};font-family:Roboto,Arial,sans-serif;font-size:{font_px}px;color:{t['text']}}}
.grid{{display:flex;flex-wrap:wrap;gap:12px}}
.card{{border-radius:16px;padding:12px 14px;width:{cw}px;box-sizing:border-box}}
.title{{font-weight:600;font-size:1.1em;margin-bottom:2px}}
.views{{display:flex;justify-content:space-around;font-size:.8em}}
svg{{display:block}}
.legend{{display:flex;gap:6px;align-items:flex-start;margin-top:4px;line-height:1.35}}
.sw{{flex:none;width:.9em;height:.9em;border-radius:3px;margin-top:.2em;border:1px solid {t['outline']}}}
.note{{color:{t['sub']};margin:0 0 10px}}
</style></head><body><p class="note">{note}</p><div class="grid">{cards}</div></body></html>"""


def main():
    """Writes one HTML page per output; render_pages.js screenshots them with Playwright."""
    jobs = [
        ("muscle-map-poc-light", page("light", 260, "One master geometry, four configurations: light theme"), 1260, 2),
        ("muscle-map-poc-dark", page("dark", 260, "One master geometry, four configurations: dark theme"), 1260, 2),
        ("muscle-map-poc-phone-light", page("light", 176, "Phone size: 176 dp diagram, 328 dp card", 14, 328), 360, 3),
        ("muscle-map-poc-phone-dark", page("dark", 176, "Phone size: 176 dp diagram, 328 dp card", 14, 328), 360, 3),
        ("muscle-map-poc-phone-largetext", page("light", 176, "Phone size, 200% text", 28, 328), 360, 3),
    ]
    out = pathlib.Path("/tmp") / "muscle-map-poc-pages"
    out.mkdir(exist_ok=True)
    manifest = []
    for name, html, width, scale in jobs:
        (out / f"{name}.html").write_text(html)
        manifest.append({"html": str(out / f"{name}.html"), "png": str(HERE / f"{name}.png"),
                         "width": width, "scale": scale})
    (out / "jobs.json").write_text(json.dumps(manifest))
    print(out / "jobs.json")


if __name__ == "__main__":
    main()
