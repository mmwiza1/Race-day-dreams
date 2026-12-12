"""Review sheets: benchmark vs first proof of concept vs second proof of concept.

    python comparison_sheet.py BENCHMARK POC1_DIR POC2_DIR OUT_DIR

Writes comparison-equal-scale.webp (each image at 560 x 373) and
comparison-app-size.webp (each image at 328 x 219, the in-app 3:2 card on a
360 dp phone, with the app's 22 dp rounded corners).
"""
import os
import sys

from PIL import Image, ImageDraw, ImageFont

SCENES = ["guide_pistol_squat", "guide_zottman_curl", "guide_tall_kneeling_overhead_press"]


def font(size):
    for p in ("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
              "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"):
        if os.path.exists(p):
            return ImageFont.truetype(p, size)
    return ImageFont.load_default()


def rounded(img, r):
    m = Image.new("L", img.size, 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, img.size[0] - 1, img.size[1] - 1), r, fill=255)
    out = Image.new("RGB", img.size, (255, 255, 255))
    out.paste(img, (0, 0), m)
    return out


COLS = ["Benchmark (existing art)", "First proof of concept (rejected)", "Second proof of concept"]


def sheet(bench, poc1, poc2, out, w, h, radius, name):
    cols = COLS
    pad, head, label = 16, 44, 26
    rows = len(SCENES)
    W = pad + 3 * (w + pad)
    H = head + rows * (h + label + pad) + pad
    img = Image.new("RGB", (W, H), (255, 255, 255))
    d = ImageDraw.Draw(img)
    f, fs = font(18), font(14)
    for c, t in enumerate(cols):
        d.text((pad + c * (w + pad), 14), t, fill=(20, 30, 50), font=f)
    b = Image.open(bench).convert("RGB").resize((w, h), Image.LANCZOS)
    for r, sc in enumerate(SCENES):
        y = head + r * (h + label + pad)
        imgs = [b, Image.open(os.path.join(poc1, sc + ".webp")).convert("RGB").resize((w, h), Image.LANCZOS),
                Image.open(os.path.join(poc2, sc + ".webp")).convert("RGB").resize((w, h), Image.LANCZOS)]
        for c, im in enumerate(imgs):
            if radius:
                im = rounded(im, radius)
            img.paste(im, (pad + c * (w + pad), y))
            cap = "guide_bulgarian_split_squat" if c == 0 else sc
            d.text((pad + c * (w + pad), y + h + 4), cap, fill=(90, 100, 120), font=fs)
    img.save(os.path.join(out, name), "WEBP", quality=88, method=6)
    print(os.path.join(out, name), img.size)


if __name__ == "__main__":
    bench, poc1, poc2, out = sys.argv[1:5]
    if len(sys.argv) > 6:  # optional column labels for the 2nd and 3rd columns
        COLS[1], COLS[2] = sys.argv[5], sys.argv[6]
    sheet(bench, poc1, poc2, out, 560, 373, 0, "comparison-equal-scale.webp")
    sheet(bench, poc1, poc2, out, 328, 219, 22, "comparison-app-size.webp")
