"""Development-only builder for the interactive product assessment report (MD, DOCX, PDF).

Composes the report from the audit documents in docs/post-0.26-interactive-product-review,
draws two static charts with PIL, makes JPEG thumbnails of selected screenshots, then
converts with pandoc (DOCX) and LibreOffice (PDF). Nothing here ships in the application.
"""

import csv
import os
import re
import subprocess

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
D = os.path.normpath(os.path.join(ROOT, "docs", "post-0.26-interactive-product-review"))
ASSETS = os.path.join(D, "report-assets")
NAME = "Race_Day_Dreams_Interactive_Product_Assessment"
TITLE = "Race Day Dreams — Interactive Product Assessment and Competitive Market Review"

FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
FONT_B = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
SURFACE, TEXT, TEXT2, GRID = "#ffffff", "#191919", "#666666", "#e6e6e6"
S1, S2 = "#257de0", "#f47230"  # validated default categorical slots 1 and 2


def font(size, bold=False):
    return ImageFont.truetype(FONT_B if bold else FONT, size)


def read(name):
    with open(os.path.join(D, name)) as f:
        return f.read()


NARROW = {
    "ID|Feature|Correctness": ["ID", "Feature", "Overall", "Band", "Coverage", "Standing"],
    "Area|Weight|Previous": ["Area", "Weight", "Previous (PR #72)", "Interactive", "Confidence", "Recommendation ref."],
    "#|Recommendation|Findings|Benefit": ["#", "Recommendation", "Findings", "Complexity"],
    "ID|Feature|Discipline": ["ID", "Feature", "Discipline", "Interactive status", "Result"],
}


def narrow(text):
    """Keep only the key columns of wide tables so they stay readable on a portrait page."""
    out, lines, i = [], text.split("\n"), 0
    while i < len(lines):
        ln = lines[i]
        if ln.startswith("| ") and i + 1 < len(lines) and lines[i + 1].startswith("|-") or (ln.startswith("| ") and i + 1 < len(lines) and lines[i + 1].startswith("|---")):
            hdr = [c.strip() for c in ln.strip().strip("|").split("|")]
            keep = None
            for k, cols in NARROW.items():
                if "|".join(hdr).startswith(k):
                    keep = [hdr.index(c) for c in cols if c in hdr]
            if keep:
                j = i
                while j < len(lines) and lines[j].startswith("|"):
                    cells = [c.strip() for c in lines[j].strip().strip("|").split("|")]
                    if j == i + 1:
                        out.append("|" + "---|" * len(keep))
                    else:
                        out.append("| " + " | ".join(cells[k] if k < len(cells) else "" for k in keep) + " |")
                    j += 1
                i = j
                continue
        out.append(ln)
        i += 1
    return "\n".join(out)


def body(name, demote=1):
    """Document text without its H1, links flattened, headings demoted."""
    s = read(name)
    s = re.sub(r"^# .*\n", "", s, count=1)
    s = re.sub(r"\[([^\]]+)\]\((?!https?://)[^)]*\)", r"\1", s)
    s = re.sub(r"^(#+) ", lambda m: "#" * (len(m.group(1)) + demote) + " ", s, flags=re.M)
    return narrow(s.strip()) + "\n"


def bar_chart(path, title, rows, series, xmax=100, note=None):
    """Horizontal bars: rows = [(label, [v1, v2..])], series = [(name, colour)]."""
    n = len(series)
    bar_h, gap_in, gap_row = 18, 2, 16
    row_h = n * bar_h + (n - 1) * gap_in + gap_row
    left, right, top = 470, 70, 110
    W = 1400
    H = top + len(rows) * row_h + 70
    im = Image.new("RGB", (W, H), SURFACE)
    dr = ImageDraw.Draw(im)
    dr.text((30, 24), title, fill=TEXT, font=font(30, True))
    x = 30
    for name, col in series:  # legend
        dr.rounded_rectangle([x, 72, x + 18, 90], 4, fill=col)
        dr.text((x + 26, 70), name, fill=TEXT, font=font(20))
        x += 40 + dr.textlength(name, font=font(20))
    pw = W - left - right
    for t in range(0, xmax + 1, 20):
        gx = left + pw * t / xmax
        dr.line([gx, top - 6, gx, H - 60], fill=GRID, width=1)
        dr.text((gx - 10, H - 52), str(t), fill=TEXT2, font=font(18))
    y = top
    for label, vals in rows:
        dr.text((30, y + (n * bar_h) / 2 - 12), label, fill=TEXT, font=font(20))
        for i, ((_, col), v) in enumerate(zip(series, vals)):
            if v is None:
                continue
            by = y + i * (bar_h + gap_in)
            bx = left + pw * v / xmax
            dr.rounded_rectangle([left, by, bx, by + bar_h], 4, fill=col)
            dr.text((bx + 8, by - 2), str(v), fill=TEXT, font=font(18))
        y += row_h
    if note:
        dr.text((30, H - 26), note, fill=TEXT2, font=font(16))
    im.save(path, "PNG")


def charts():
    rows = []
    for line in read("user-journeys/JOURNEY_COMPARISON.md").splitlines():
        m = re.match(r"\| \[(.+?)\]\(.+?\) \| (\d+) \| (\d+) \|", line)
        if m:
            rows.append((m.group(1).split(" (")[0].replace("Experienced performance climber", "Performance climber"), [int(m.group(2)), int(m.group(3))]))
    bar_chart(os.path.join(ASSETS, "chart-journeys.png"), "User journey scores", rows,
              [("Previous (synthetic, PR #72)", S1), ("Interactive (this review)", S2)],
              note="Same 0.26.0-test1 build in both audits; differences reflect method, not product change.")
    prow = []
    for line in read("PRODUCT_QUALITY_SCORECARD.md").splitlines():
        c = [x.strip() for x in line.split("|")]
        if len(c) > 5 and c[2].endswith("%") and c[1] != "Area":
            prev = int(c[3]) if c[3].isdigit() else None
            prow.append((c[1], [prev, int(c[4])]))
    bar_chart(os.path.join(ASSETS, "chart-product.png"), "Product quality by area", prow,
              [("Previous (PR #72)", S1), ("Interactive", S2)],
              note="Areas without a previous bar are new in this review. iOS, maintainability and release infrastructure are carried forward.")


def thumbs(names):
    out = []
    for n in names:
        src = os.path.join(D, "screens", n + ".webp")
        if not os.path.exists(src):
            continue
        im = Image.open(src).convert("RGB")
        im.thumbnail((360, 760))
        dst = os.path.join(ASSETS, n + ".jpg")
        im.save(dst, "JPEG", quality=78)
        out.append(n)
    return out


def gallery(names, caption):
    got = thumbs(names)
    if not got:
        return ""
    cells = " ".join(f"![{n}](report-assets/{n}.jpg){{width=1.45in}}" for n in got)
    return f"\n{cells}\n\n*{caption} Screens: {', '.join(got)}.*\n"


def findings_table(pred, cols=("ID", "Title", "Severity", "Priority")):
    rows = [r for r in csv.DictReader(open(os.path.join(D, "FINDINGS_REGISTER.csv"))) if pred(r)]
    t = ["| " + " | ".join(cols) + " |", "|" + "---|" * len(cols)]
    for r in rows:
        t.append("| " + " | ".join(r[c].replace("|", "/") for c in cols) + " |")
    return "\n".join(t) + "\n"


def coverage():
    import collections
    L = [l.rstrip("\n").split("\t") for l in open(os.path.join(D, "evidence", "feature-inventory.tsv")) if l.strip()]
    c = collections.Counter(x[4] for x in L)
    t = ["| Audit status | Features |", "|---|---|"] + [f"| {k} | {v} |" for k, v in c.most_common()] + [f"| **Total** | **{len(L)}** |"]
    return "\n".join(t) + "\n"


def build_md():
    os.makedirs(ASSETS, exist_ok=True)
    charts()
    S = []
    add = S.append
    add(f"---\ntitle: \"{TITLE}\"\nsubtitle: \"Published build 0.26.0-test1 / 39 · Android emulator review · December 2026\"\n---\n")
    add("# 1. Executive summary\n" + body("EXECUTIVE_SUMMARY.md"))
    add("""# 2. Product overview

Race Day Dreams is a free, offline, account-free Android and iOS application for running, strength training and bouldering. It combines race-goal running programmes with GPS recording, a strength logger and generator (Gym Now and programmes) backed by a 382-exercise illustrated catalogue, a bouldering session logger, and a shared Progress view. Release 0.26 added intelligent workout preparation (Quick, Standard, Extended, Skip) for running and strength.
""" + gallery(["e1-home-01-after-onboarding", "e4-r1-18-home", "e4-s1-01-strength-fresh", "e4-b1-12-bouldering-empty"], "Figure 1. Home, a new runner's Today, Strength and Bouldering."))
    add("# 3. Audit methodology\n" + body("AUDIT_METHODOLOGY.md"))
    add("# 4. Emulator environment\n" + body("EMULATOR_ENVIRONMENT.md"))
    add("""# 5. Audit coverage and limitations

""" + coverage() + """
Limitations: iOS was not executed (no simulator); no screen reader was driven (TalkBack is absent from the image); GPS was injected synthetically; the emulator uses software rendering, so timings are not device evidence; every journey's data was entered on one emulator day; competitors were assessed by desk research only.
""")
    add("# 6. Application feature inventory\n" + body("FEATURE_INVENTORY.md"))
    add("# 7. Running assessment\n" + body("RUNNING_PRODUCT_REVIEW.md") + gallery(["e2-run-12-rec-moving", "e4-r1-33-treadmill-saved", "e4-r2-04-finish-dialog", "e4-r3-16-marathon-plan"], "Figure 2. Recording, treadmill result, recorder finish dialog (no discard) and the honest marathon verdict."))
    add("# 8. Strength assessment\n" + body("STRENGTH_PRODUCT_REVIEW.md") + gallery(["e4-s1-07-suggested", "e4-s1-09-replace", "e4-s1-15-optional-warmup", "e4-s1-17-saved"], "Figure 3. Generated session, empty alternatives (PA26-028), no preparation (UX26-001) and the saved summary."))
    add("# 9. Bouldering assessment\n" + body("BOULDERING_PRODUCT_REVIEW.md") + gallery(["e4-b1-14-add-problem", "e4-b1-16-v0-notsent", "e4-b1-19-saved", "e4-b3-09-climbing-stats"], "Figure 4. Add problem, flash definition, saved session and statistics."))
    add("# 10. Hybrid training assessment\n" + body("HYBRID_PRODUCT_REVIEW.md"))
    add("""# 11. Supporting functionality assessment

Settings, preparation preferences, backup and restore, the exercise library and guides, and the update section were all used in the published build. Backup and restore preserved runs, workouts, climbs and routes, but the complete backup is reached from 'Record a run' rather than Settings (PA26-016) and a restore leaves no lasting confirmation (UX26-022). The exercise library is good once found (aliases, equipment filters) but is buried under Strength → More detail (UX26-026). Details: FEATURE_SCORECARDS (Settings, Shell and Planning rows).
""" + gallery(["e3-settings-03-prep-pref", "e3-settings-07-export"], "Figure 5. Preparation preference and backup in Settings."))
    add("# 12. Visual design assessment\n" + body("evidence/visual-accessibility.md"))
    add("""# 13. Accessibility assessment

Accessibility was assessed through the accessibility tree (labels, roles, touch targets), font scale 2.0, dark mode and a compact width. Most controls are labelled and layouts hold at large text, but tiles break words mid-word (UX26-028), the Quick workout target is under 48 dp (UX26-029) and saved-set check marks are unlabelled (UX26-032). **No screen reader was driven**; physical TalkBack and VoiceOver acceptance remains outstanding (section 28).
""")
    add("# 14. Nine interactive user journeys\n" + body("user-journeys/JOURNEY_COMPARISON.md") + "\n![User journey scores](report-assets/chart-journeys.png){width=6.5in}\n")
    for j in ["R1_BEGINNER_RUNNER", "R2_HYBRID_RUNNER", "R3_MARATHON_RUNNER", "S1_HOME_BEGINNER", "S2_INTERMEDIATE_GYM",
              "S3_ADVANCED_LIFTER", "B1_BEGINNER_BOULDERER", "B2_RECREATIONAL_BOULDERER", "B3_ADVANCED_BOULDERER"]:
        t = read(f"user-journeys/{j}.md").splitlines()[0][2:]
        add(f"## {t}\n" + body(f"user-journeys/{j}.md", demote=2))
    add("# 15. Feature-level scorecards\n" + body("FEATURE_SCORECARDS.md"))
    add("# 16. Screen-level scorecards\n" + body("SCREEN_SCORECARDS.md"))
    add("# 17. Product-level scorecard\n" + body("PRODUCT_QUALITY_SCORECARD.md") + "\n![Product quality by area](report-assets/chart-product.png){width=6.5in}\n")
    add("# 18. Previous versus current audit\n" + body("PREVIOUS_AUDIT_COMPARISON.md"))
    add("# 19. Competitive market overview\n" + body("COMPETITIVE_MARKET_REVIEW.md"))
    add("# 20. Competitor feature comparison\n" + body("COMPETITOR_FEATURE_MATRIX.md"))
    add("# 21. Competitive strengths\n" + body("STRENGTHS_REGISTER.md"))
    add("""# 22. Competitive weaknesses

1. **History hygiene.** Every benchmarked running app lets users delete or correct an activity; Race Day Dreams cannot (UX26-002, UX26-030).
2. **One goal race** where Runna and Garmin support several (PA26-007).
3. **Climbing depth**: no projects, route database or board training compared with KAYA, Vertical-Life and Crimpd.
4. **No video demonstrations**, where StrengthLog and Fitbod have them.
5. **Generator credibility**: empty alternatives and requested-not-estimated durations (PA26-001, PA26-028), against Fitbod's core strength.
""")
    add("# 23. Confirmed defects\n\n" + findings_table(lambda r: r["ID"].startswith("UX26") and ("defect" in r["Classification"].lower())))
    add("# 24. Usability findings\n\n" + findings_table(lambda r: r["ID"].startswith("UX26") and r["Classification"] in ("Usability friction", "Discoverability issue", "Visual inconsistency")))
    add("""# 25. Feature gaps

- Multiple goal races (PA26-007).
- Climbing projects across sessions; colour-circuit grades; climbing in Calendar and load (PA26-008).
- Supersets and a plate calculator (common logger features).
- Short-term fatigue adjustment ("not feeling 100%") distinct from a training break (UX26-031).
- Watch integration (deliberately not prioritised).
""")
    add("# 26. Prioritised improvement recommendations\n" + body("PRIORITISED_RECOMMENDATIONS.md"))
    add("""# 27. Proposed product direction

Race Day Dreams should **finish and harden what it already has before adding new surfaces**. The recommended order is: (1) make strength preparation actually render and add end-to-end UI tests; (2) give users control of their history (discard, delete, correct) in running and live strength logging; (3) make Gym Now's equipment and duration promises credible; (4) bring climbing into the main navigation, Calendar and load picture. These keep the distinctive position — free, private, offline, three disciplines in one app, honest coaching — while closing the gaps that a new user notices first. Social, subscription and cloud features are explicitly not recommended.
""")
    add("# 28. Outstanding physical-device acceptance\n" + body("OUTSTANDING_OWNER_ACCEPTANCE.md"))
    add("""# 29. Conclusions

The published 0.26 build is reliable with recorded data and correct in its analytics, and it presents an honest, well-illustrated coaching experience across three disciplines. The interactive review found one High defect that the technical audit could not see — the headline strength-preparation feature does not render — and a cluster of error-recovery gaps around running history and live set correction. None of these requires new architecture; most are Small or Medium changes to existing screens. Physical-device, screen-reader and iOS acceptance remain outstanding and are not claimed here.
""")
    add("# 30. Research references\n" + body("COMPETITOR_RESEARCH_SOURCES.md"))
    md = "\n\n".join(S)
    with open(os.path.join(D, NAME + ".md"), "w") as f:
        f.write(md)
    return md


def convert():
    subprocess.run(["pandoc", NAME + ".md", "-o", NAME + ".docx", "--toc", "--toc-depth=1",
                    "--resource-path=."], cwd=D, check=True)
    subprocess.run(["soffice", "--headless", "--convert-to", "pdf", NAME + ".docx"], cwd=D, check=True,
                   capture_output=True)


if __name__ == "__main__":
    build_md()
    convert()
    for ext in ("md", "docx", "pdf"):
        p = os.path.join(D, f"{NAME}.{ext}")
        print(ext, os.path.getsize(p) if os.path.exists(p) else "MISSING")
