"""Library validation review sheets (development only).

    python library_comparison.py OUT_DIR
Rows: pistol, Zottman, tall-kneeling press, bird dog.
Columns: production benchmark | previous asset-based POC | reference-library candidate.
Writes library-comparison-equal-scale.webp (560x373 cells) and
library-comparison-app-size.webp (328x219 cells with 22 dp corners).
"""
import os
import sys
from PIL import Image, ImageDraw, ImageFont

ART = "app/src/main/res/drawable-nodpi"
P = "docs/strength-mobility-0.24/artwork-poc"
BENCH = f"{ART}/guide_bulgarian_split_squat.webp"
ROWS = [
    ("Pistol squat", BENCH, f"{P}/third/guide_pistol_squat.webp", None, "kept as comparison (not regenerated)"),
    ("Zottman curl", BENCH, f"{P}/third/guide_zottman_curl.webp", f"{P}/library/zottman_curl_library.webp", ""),
    ("Tall-kneeling press", BENCH, f"{P}/third/guide_tall_kneeling_overhead_press.webp",
     f"{P}/library/tall_kneeling_press_library.webp", ""),
    ("Bird dog", f"{ART}/guide_bird_dog.webp", None, f"{P}/library/bird_dog_library.webp",
     "benchmark column: existing production bird dog"),
]
COLS = ["Production benchmark", "Previous (asset-based POC)", "Reference-library candidate"]


def font(s):
    p = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
    return ImageFont.truetype(p, s) if os.path.exists(p) else ImageFont.load_default()


def rounded(img, r):
    m = Image.new("L", img.size, 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, img.size[0] - 1, img.size[1] - 1), r, fill=255)
    out = Image.new("RGB", img.size, (255, 255, 255))
    out.paste(img, (0, 0), m)
    return out


def sheet(cw, ch, corner, name):
    lw, th, gap = 190, 40, 14
    W = lw + 3 * (cw + gap) + gap
    H = th + len(ROWS) * (ch + gap + 18) + gap
    s = Image.new("RGB", (W, H), "white")
    d = ImageDraw.Draw(s)
    for i, c in enumerate(COLS):
        d.text((lw + gap + i * (cw + gap), 12), c, fill=(30, 30, 30), font=font(16))
    for r, (label, *paths, note) in enumerate(ROWS):
        y = th + r * (ch + gap + 18)
        d.text((10, y + ch // 2 - 10), label, fill=(30, 30, 30), font=font(16))
        for i, p in enumerate(paths):
            x = lw + gap + i * (cw + gap)
            if p is None:
                d.rectangle((x, y, x + cw, y + ch), outline=(200, 200, 200))
                txt = "not regenerated" if r == 0 else "none"
                d.text((x + 12, y + ch // 2 - 8), txt, fill=(120, 120, 120), font=font(14))
                continue
            im = Image.open(p).convert("RGB").resize((cw, ch), Image.LANCZOS)
            s.paste(rounded(im, corner) if corner else im, (x, y))
        if note:
            d.text((lw + gap, y + ch + 2), note, fill=(110, 110, 110), font=font(12))
    s.save(name, quality=88, method=6)


out = sys.argv[1]
sheet(560, 373, 0, f"{out}/library-comparison-equal-scale.webp")
sheet(328, 219, 22, f"{out}/library-comparison-app-size.webp")
