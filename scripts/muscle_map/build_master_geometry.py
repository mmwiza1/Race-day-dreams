#!/usr/bin/env python3
"""Builds the proposed Race Day Dreams muscle-map master from the upstream body-muscles geometry.

Upstream: body-muscles 1.0.0 (package.json version 1.0.0) (https://github.com/vulovix/body-muscles, commit 15c8085e),
Apache-2.0, Copyright 2024 Ivan Vulović. See body-muscles-LICENSE.txt / body-muscles-NOTICE.txt.

Modifications made here (Apache-2.0 section 4(b) requires stating them):
- every upstream path is reassigned to a Race Day Dreams canonical region from a visual review of
  a numbered index render, because several upstream labels do not match their shapes (for example
  upstream "shoulder-front" is a clavicle-level trapezius sliver, "serratus-anterior" and
  "obliques" are rectus abdominis rows, and "abs-upper" is the lateral oblique panel);
- the upstream front "shoulder-side" path is split into its two subpaths: the outer strip becomes
  the lateral deltoid and the inner cap the anterior deltoid;
- the upstream front "forearm" path is split into its two subpaths: the inner (medial) band is the
  forearm flexor group and the outer (lateral, thumb-side) band is the brachioradialis/extensor
  group, which is anatomically part of the lateral/posterior compartment;
- the back-view outer shoulder sliver is mapped to the lateral deltoid, the back-view shoulder
  blade wedge to the posterior deltoid;
- upstream serratus is not offered as a separate region.

Output: muscle-map-geometry.json — {"front": [...], "back": [...]} where each entry is
{"region": canonical id or null for non-muscle anatomy, "side": "left"|"right"|null,
 "upstream": upstream id, "path": SVG path data}. The back view keeps the upstream x offset (37).
"""
import json
import pathlib
import re

HERE = pathlib.Path(__file__).resolve().parent
UPSTREAM = json.loads((HERE / "body-muscles-geometry.json").read_text())

# Upstream stem -> canonical region, decided from the numbered index render (not upstream names).
FRONT = {
    "head": None, "face": None, "neck": "neck",
    "shoulder-front": "trapezius_upper",
    "shoulder-side": ("deltoid_lateral", "deltoid_anterior"),  # split into two subpaths
    "biceps": "biceps",
    "forearm": ("forearm_flexors", "forearm_extensors"),  # split: medial, lateral
    "chest-upper": "pectorals", "chest-lower": "pectorals",
    "abs-upper": "obliques",
    "serratus-anterior": "rectus_abdominis", "obliques": "rectus_abdominis",
    "abs-lower": "rectus_abdominis",
    "hip-flexor": "hip_flexors", "quads": "quadriceps", "adductors": "adductors",
    "tibialis-anterior": "tibialis_anterior",
    "foot": None, "knee": None, "elbow": None, "hand": None,
}
BACK = {
    "head-back": None, "nape": "neck",
    "traps-upper": "trapezius_upper", "traps-mid": "upper_back", "traps-lower": "upper_back",
    "lats-upper": "deltoid_posterior", "deltoid-rear": "deltoid_lateral",
    "lats-mid": "latissimus", "lats-lower": "latissimus",
    "triceps-long": "triceps", "triceps-lateral": "triceps",
    "forearm-flexors": "forearm_flexors", "forearm-extensors": "forearm_extensors",
    "hand-back": None, "spine": None,
    "lower-back-erectors": "lower_back", "lower-back-ql": "lower_back",
    "gluteus-medius": "glute_med", "gluteus-maximus": "glute_max",
    "knee-back": None,
    "calves-gastroc-medial": "calves", "calves-gastroc-lateral": "calves",
    "calves-soleus": "calves",
    "foot-back": None,
    "hamstrings-medial": "hamstrings", "hamstrings-lateral": "hamstrings",
}


def split_side(upstream_id):
    for side in ("left", "right"):
        if upstream_id.endswith("-" + side):
            return upstream_id[: -len(side) - 1], side
    return upstream_id, None


def split_subpaths(d):
    """Splits a path whose first command is a relative/absolute move into independent subpaths.

    After 'z' the current point returns to the subpath start, so a following relative 'm' is
    resolved against that start and rewritten as an absolute 'M'.
    """
    parts = re.split(r"(?<=[zZ])\s*", d.strip())
    parts = [p for p in parts if p]
    out = []
    start = (0.0, 0.0)
    for i, part in enumerate(parts):
        m = re.match(r"([mM])\s*(-?[\d.]+)[ ,]\s*(-?[\d.]+)(.*)", part, re.S)
        cmd, x, y, rest = m.group(1), float(m.group(2)), float(m.group(3)), m.group(4)
        if cmd == "m" and i > 0:
            x, y = start[0] + x, start[1] + y
        start = (x, y)
        # Following implicit coordinate pairs after a relative 'm' are relative lineto commands.
        rest = rest.strip()
        if cmd == "m" and rest and not rest[0].isalpha():
            rest = "l " + rest
        out.append(f"M {x:.6f},{y:.6f} {rest}")
    return out


def build():
    master = {}
    for view, table in (("front", FRONT), ("back", BACK)):
        entries = []
        for region in UPSTREAM[view]:
            stem, side = split_side(region["id"])
            target = table[stem]
            if isinstance(target, tuple):
                subpaths = split_subpaths(region["path"])
                assert len(subpaths) == len(target), region["id"]
                for canonical, sub in zip(target, subpaths):
                    entries.append({"region": canonical, "side": side,
                                    "upstream": region["id"], "path": sub})
            else:
                entries.append({"region": target, "side": side, "upstream": region["id"],
                                "path": region["path"]})
        master[view] = entries
    return master


if __name__ == "__main__":
    master = build()
    (HERE / "muscle-map-geometry.json").write_text(json.dumps(master, indent=1) + "\n")
    regions = sorted({e["region"] for v in master.values() for e in v if e["region"]})
    print(len(regions), "regions:", ", ".join(regions))
    print(sum(len(v) for v in master.values()), "paths")
