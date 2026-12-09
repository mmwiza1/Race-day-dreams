"""Reference-library validation candidates (development only, never shipped).

Builds three candidates from docs/exercise-artwork/reference-library only:
  zottman       poses/dumbbell-curl-supinated + poses/dumbbell-curl-pronated
  kneeling      poses/tall-kneeling-press-start + poses/tall-kneeling-press-finish
  bird_dog      poses/quadruped + a bounded limb-composite attempt
                (far arm from poses/standing-forward-reach, extended leg from poses/high-plank)
Kit crops are upscaled (Lanczos + light unsharp mask) into the 1200x800 house layout.
Usage: python kit_validation.py OUT_DIR
"""
import sys

sys.path.insert(0, "scripts/exercise_art_assets")
from PIL import Image, ImageFilter  # noqa: E402
from artlib import *  # noqa: E402,F401,F403

LIB = "docs/exercise-artwork/reference-library"
OUT = sys.argv[1]
W, H = 1200, 800


def kit(rel):
    im = Image.open(f"{LIB}/{rel}").convert("RGB")
    return np.asarray(im, np.float32) / 255.0


def cut(rel):
    img = kit(rel)
    return img, figure_mask(img, min_area=600)


def up(rgb, a, s):
    """Lanczos upscale with a light unsharp mask on colour, smooth alpha."""
    h, w = a.shape
    size = (int(round(w * s)), int(round(h * s)))
    im = Image.fromarray((np.clip(rgb, 0, 1) * 255).astype(np.uint8)).resize(size, Image.LANCZOS)
    im = im.filter(ImageFilter.UnsharpMask(radius=2, percent=60, threshold=2))
    al = cv2.resize(a, size, interpolation=cv2.INTER_CUBIC)
    return np.asarray(im, np.float32) / 255.0, np.clip(al, 0, 1)


def feet_y(a):
    rows = np.where(a.max(1) > 0.5)[0]
    return rows.max()


def put(dst, rgb, a, cx, base, s):
    """Upscale by s and place so the figure's lowest point sits on `base`, centred on cx."""
    r, al = up(rgb, a, s)
    cols = np.where(al.max(0) > 0.5)[0]
    x = int(cx - (cols.min() + cols.max()) / 2)
    y = int(base - feet_y(al))
    paste(dst, r, al, x, y)
    return x, y, r.shape[1], r.shape[0]


# ---------------------------------------------------------------- Zottman curl
def zottman():
    sup, sa = cut("poses/dumbbell-curl-supinated.png")
    pro, pa = cut("poses/dumbbell-curl-pronated.png")
    img = house_background()
    base = 728
    for cx in (360, 840):
        img = floor_shadow(img, cx, base + 4, 150, 22)
    s = 2.15
    put(img, sup, sa, 360, base, s)
    put(img, pro, pa, 840, base, s)
    # rotation cue between the two grips, and a lowering arrow on the second frame
    img = rotate_arrow(img, (600, 395), r=46, start=200, sweep=260, width=8, head=22)
    img = arrow(img, (1010, 330), (1010, 520), bend=-0.18)
    save(img, f"{OUT}/zottman_curl_library.webp")


# ------------------------------------------------- Tall-kneeling overhead press
def kneeling():
    st, sa = cut("poses/tall-kneeling-press-start.png")
    fi, fa = cut("poses/tall-kneeling-press-finish.png")
    img = house_background()
    base = 735
    for cx in (360, 840):
        img = floor_shadow(img, cx, base + 2, 170, 24)
    s = 2.45
    put(img, st, sa, 360, base, s)
    put(img, fi, fa, 840, base, s)
    img = arrow(img, (600, 520), (640, 230), bend=-0.25)
    save(img, f"{OUT}/tall_kneeling_press_library.webp")


# ---------------------------------------------------------------- Bird dog
def bird_dog():
    q, qa = cut("poses/quadruped.png")
    pl, pla = cut("poses/high-plank.png")
    rc, rca = cut("poses/standing-forward-reach.png")
    # native-scale working canvas around the quadruped
    CW, CH, OX, OY = 640, 260, 190, 30
    bg = np.zeros((CH, CW, 3), np.float32)
    acc = np.zeros((CH, CW), np.float32)

    def lay(rgb, a, M):
        nonlocal bg, acc
        r = cv2.warpAffine(rgb, M, (CW, CH), flags=cv2.INTER_CUBIC)
        al = np.clip(cv2.warpAffine(a, M, (CW, CH), flags=cv2.INTER_LINEAR), 0, 1)
        bg = r * al[..., None] + bg * (1 - al[..., None])
        acc = al + acc * (1 - al)

    def T(angle, pivot, dst, scale=1.0):
        M = cv2.getRotationMatrix2D(tuple(map(float, pivot)), angle, scale)
        M[:, 2] += np.array(dst, float) - np.array(pivot, float)
        return M

    shade = 0.82
    # 1. far support knee: the quadruped's own kneeling leg, darkened, shifted slightly back
    leg_poly = [(95, 98), (165, 98), (165, 200), (10, 200), (10, 140), (95, 140)]
    lm = poly_mask(qa.shape, leg_poly, 2) * qa
    lay(q * shade, lm, T(0, (0, 0), (OX - 10, OY - 3)))
    # 2. far arm reaching forward, darkened, behind the near shoulder
    arm_poly = [(60, 50), (190, 54), (190, 76), (60, 80)]
    am = poly_mask(rca.shape, arm_poly, 2) * rca
    lay(rc * shade, am, T(-4, (66, 64), (OX + 226, OY + 70)))
    # 3. quadruped body without the near kneeling leg (keep hip / buttock)
    body = qa * (1 - poly_mask(qa.shape, [(98, 112), (170, 112), (170, 205), (0, 205), (0, 140), (98, 140)], 3))
    lay(q, body, T(0, (0, 0), (OX, OY)))
    # 4. near leg extended straight back, from the high-plank legs, levelled to hip height
    leg2 = [(214, 64), (214, 118), (150, 124), (100, 140), (66, 150), (64, 186), (12, 186), (12, 128),
            (50, 120), (100, 102), (160, 80), (190, 62)]
    lm2 = poly_mask(pla.shape, leg2, 2) * pla
    lay(pl, lm2, T(-18, (205, 90), (OX + 132, OY + 86), 1.04))
    return bg, acc, q, qa


def bird_dog_sheet():
    bd, bda, q, qa = bird_dog()
    img = house_background()
    base = 610
    img = floor_shadow(img, 300, base + 4, 230, 22)
    img = floor_shadow(img, 850, base + 4, 300, 22)
    s = 1.55
    put(img, q, qa, 300, base, s)
    put(img, bd, bda, 850, base, s)
    save(img, f"{OUT}/bird_dog_library.webp")
    save(np.dstack([bd, bda]).mean(2)[..., None].repeat(3, 2) * 0 + bd * bda[..., None] + (1 - bda[..., None]),
         f"{OUT}/_bird_dog_native.png")


if __name__ == "__main__":
    which = sys.argv[2:] or ["zottman", "kneeling", "bird"]
    if "zottman" in which:
        zottman()
    if "kneeling" in which:
        kneeling()
    if "bird" in which:
        bird_dog_sheet()
