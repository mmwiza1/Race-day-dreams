"""Asset-based exercise artwork tools (development only, never shipped in the app).

Works on copies of the existing original guide illustrations: background modelling,
figure segmentation, colour-based part labels, rigid part transforms, inpainting and
compositing. Source files are only ever read, never written.
"""
from __future__ import annotations

import cv2
import numpy as np
from PIL import Image

ART = "app/src/main/res/drawable-nodpi"


def load(name: str) -> np.ndarray:
    """RGB float32 0..1 copy of guide_<name>.webp."""
    im = Image.open(f"{ART}/guide_{name}.webp").convert("RGB")
    return np.asarray(im, dtype=np.float32) / 255.0


def save(img: np.ndarray, path: str, quality: int = 84) -> None:
    Image.fromarray((np.clip(img, 0, 1) * 255 + 0.5).astype(np.uint8)).save(
        path, quality=quality, method=6) if path.endswith(".webp") else \
        Image.fromarray((np.clip(img, 0, 1) * 255 + 0.5).astype(np.uint8)).save(path)


def _design(h, w, deg=3):
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    x, y = xx / w - 0.5, yy / h - 0.5
    cols = [x ** i * y ** j for i in range(deg + 1) for j in range(deg + 1 - i)]
    return np.stack(cols, -1)


def background_model(img: np.ndarray, iters: int = 4, deg: int = 3):
    """Fit a smooth polynomial background; returns (bg, distance)."""
    h, w, _ = img.shape
    s = 4
    small = img[::s, ::s]
    A = _design(*small.shape[:2], deg).reshape(-1, (deg + 1) * (deg + 2) // 2)
    px = small.reshape(-1, 3)
    sel = np.zeros(small.shape[:2], bool)
    b = max(2, small.shape[0] // 40)
    sel[:b], sel[:, :b], sel[:, -b:] = True, True, True
    sel = sel.reshape(-1)
    for _ in range(iters):
        coef, *_ = np.linalg.lstsq(A[sel], px[sel], rcond=None)
        d = np.linalg.norm(px - A @ coef, axis=1)
        sel = d < max(0.035, np.percentile(d[sel], 90) * 1.5)
    Af = _design(h, w, deg)
    bg = Af @ coef
    dist = np.linalg.norm(img - bg, axis=2)
    return bg.astype(np.float32), dist.astype(np.float32)


def figure_mask(img: np.ndarray, thr: float = 0.07, min_area: int = 4000) -> np.ndarray:
    """Foreground mask (figures + equipment) as float 0..1 with a soft edge."""
    bg, dist = background_model(img)
    m = (dist > thr).astype(np.uint8)
    m = cv2.morphologyEx(m, cv2.MORPH_CLOSE, np.ones((5, 5), np.uint8))
    n, lab, stats, _ = cv2.connectedComponentsWithStats(m, 8)
    keep = np.zeros_like(m)
    for i in range(1, n):
        if stats[i, cv2.CC_STAT_AREA] >= min_area:
            keep[lab == i] = 1
    # fill interior holes
    ff = keep.copy()
    h, w = ff.shape
    flood = np.zeros((h + 2, w + 2), np.uint8)
    cv2.floodFill(ff, flood, (0, 0), 1)
    holes = (1 - ff).astype(np.uint8)
    n2, lab2, st2, _ = cv2.connectedComponentsWithStats(holes, 4)
    for i in range(1, n2):
        if st2[i, cv2.CC_STAT_AREA] < 1500:  # only small enclosed holes; large ones are background
            keep[lab2 == i] = 1
    # refine with GrabCut near the boundary
    gc = np.where(keep > 0, cv2.GC_PR_FGD, cv2.GC_BGD).astype(np.uint8)
    core = cv2.erode(keep, np.ones((9, 9), np.uint8))
    gc[core > 0] = cv2.GC_FGD
    ring = cv2.dilate(keep, np.ones((7, 7), np.uint8)) - keep
    gc[ring > 0] = cv2.GC_PR_BGD
    if not ((gc == cv2.GC_BGD) | (gc == cv2.GC_PR_BGD)).any() or not (gc == cv2.GC_FGD).any():
        return cv2.GaussianBlur(keep.astype(np.float32), (0, 0), 0.8)
    u8 = (img * 255).astype(np.uint8)
    bgd, fgd = np.zeros((1, 65), np.float64), np.zeros((1, 65), np.float64)
    cv2.grabCut(u8, gc, None, bgd, fgd, 3, cv2.GC_INIT_WITH_MASK)
    fg = np.isin(gc, (cv2.GC_FGD, cv2.GC_PR_FGD)).astype(np.float32)
    return cv2.GaussianBlur(fg, (0, 0), 0.8)


def hsv(img):
    return cv2.cvtColor((img * 255).astype(np.uint8), cv2.COLOR_RGB2HSV).astype(np.float32)


PART_COLOURS = {"skin": (230, 170, 130), "tank": (80, 150, 230), "legs": (30, 45, 90),
                "shoe": (240, 240, 245), "hair": (70, 45, 30), "metal": (50, 50, 55)}


def part_labels(img, fg):
    """Very coarse colour classes inside the figure mask (for review overlays and masks)."""
    H = hsv(img)
    h, s, v = H[..., 0], H[..., 1], H[..., 2]
    lab = np.full(img.shape[:2], -1, np.int8)
    f = fg > 0.5
    skin = f & (h < 25) & (s > 40) & (s < 170) & (v > 110)
    tank = f & (h > 95) & (h < 125) & (s > 60) & (v > 140)
    legs = f & (h > 100) & (h < 130) & (v < 140) & (s > 60)
    shoe = f & (s < 35) & (v > 190)
    hair = f & (h < 25) & (v < 110) & (s > 40)
    metal = f & (s < 60) & (v < 110)
    for i, m in enumerate([metal, hair, shoe, legs, tank, skin]):
        lab[m] = i
    return lab


def inpaint(img, mask, radius=6):
    u8 = (np.clip(img, 0, 1) * 255).astype(np.uint8)
    m = (mask > 0.5).astype(np.uint8) * 255
    return cv2.inpaint(u8, m, radius, cv2.INPAINT_TELEA).astype(np.float32) / 255.0


def remove_with_background(img, mask, grow=4):
    """Replace masked pixels with the fitted smooth background (clean on gradient backdrops)."""
    bg, _ = background_model(img)
    m = cv2.dilate((mask > 0.5).astype(np.uint8), np.ones((grow * 2 + 1,) * 2, np.uint8))
    a = cv2.GaussianBlur(m.astype(np.float32), (0, 0), 1.5)[..., None]
    return img * (1 - a) + bg * a


def rigid(img, alpha, pivot, angle_deg, shift=(0, 0), scale=1.0):
    """Rotate/scale an RGBA layer about a pivot (x, y) and translate it."""
    M = cv2.getRotationMatrix2D(tuple(map(float, pivot)), angle_deg, scale)
    M[:, 2] += shift
    h, w = alpha.shape
    rgb = cv2.warpAffine(img, M, (w, h), flags=cv2.INTER_CUBIC, borderMode=cv2.BORDER_CONSTANT)
    a = cv2.warpAffine(alpha, M, (w, h), flags=cv2.INTER_LINEAR)
    return rgb, a


def over(dst, src, a):
    a = np.clip(a, 0, 1)[..., None]
    return src * a + dst * (1 - a)


def match_colour(src, src_mask, ref, ref_mask):
    """Per-channel mean/std transfer inside masks (for mixing figures from different images)."""
    out = src.copy()
    s, r = src_mask > 0.5, ref_mask > 0.5
    for c in range(3):
        ms, ss = src[..., c][s].mean(), src[..., c][s].std() + 1e-6
        mr, sr = ref[..., c][r].mean(), ref[..., c][r].std() + 1e-6
        out[..., c] = (src[..., c] - ms) * (sr / ss) + mr
    return np.clip(out, 0, 1)


def poly_mask(shape, pts, feather=1.5):
    m = np.zeros(shape[:2], np.uint8)
    cv2.fillPoly(m, [np.asarray(pts, np.int32)], 1)
    return cv2.GaussianBlur(m.astype(np.float32), (0, 0), feather) if feather else m.astype(np.float32)


def overlay(img, fg, lab=None):
    vis = img * 0.45 + 0.55 * np.where(fg[..., None] > 0.5, img, [1.0, 0.2, 0.6])
    if lab is not None:
        cols = np.array([PART_COLOURS[k] for k in ["metal", "hair", "shoe", "legs", "tank", "skin"]]) / 255
        for i in range(6):
            vis[lab == i] = vis[lab == i] * 0.4 + cols[i] * 0.6
    return vis


def grid(img, x0, y0, x1, y1, step=20, scale=2):
    """Crop with a labelled coordinate grid, for placing parts precisely."""
    import PIL.ImageDraw as D
    c = Image.fromarray((np.clip(img[y0:y1, x0:x1], 0, 1) * 255).astype(np.uint8))
    c = c.resize((c.width * scale, c.height * scale), Image.LANCZOS)
    d = D.Draw(c)
    for x in range((x0 // step + 1) * step, x1, step):
        X = (x - x0) * scale
        d.line([(X, 0), (X, c.height)], fill=(255, 0, 0) if x % 100 == 0 else (255, 180, 180), width=1)
        if x % 100 == 0: d.text((X + 2, 2), str(x), fill=(200, 0, 0))
    for y in range((y0 // step + 1) * step, y1, step):
        Y = (y - y0) * scale
        d.line([(0, Y), (c.width, Y)], fill=(0, 0, 255) if y % 100 == 0 else (180, 180, 255), width=1)
        if y % 100 == 0: d.text((2, Y + 2), str(y), fill=(0, 0, 200))
    return c


def extract(name, box=None, thr=0.07):
    """Return (rgb, alpha) for the figure(s) inside box=(x0, y0, x1, y1) of guide_<name>."""
    img = load(name)
    if box:
        x0, y0, x1, y1 = box
        img = img[y0:y1, x0:x1].copy()
    return img, figure_mask(img, thr)


def house_background(w=1200, h=800, top=(238, 248, 255), bottom=(221, 236, 249)):
    t = np.linspace(0, 1, h)[:, None, None]
    a, b = np.array(top) / 255.0, np.array(bottom) / 255.0
    return np.broadcast_to(a * (1 - t) + b * t, (h, w, 3)).astype(np.float32).copy()


def paste(dst, rgb, alpha, x, y, scale=1.0):
    """Alpha-composite a layer at (x, y) (top-left) with optional scale."""
    if scale != 1.0:
        rgb = cv2.resize(rgb, None, fx=scale, fy=scale, interpolation=cv2.INTER_AREA if scale < 1 else cv2.INTER_CUBIC)
        alpha = cv2.resize(alpha, None, fx=scale, fy=scale, interpolation=cv2.INTER_AREA if scale < 1 else cv2.INTER_LINEAR)
    h, w = alpha.shape
    H, W = dst.shape[:2]
    xa, ya, xb, yb = max(0, x), max(0, y), min(W, x + w), min(H, y + h)
    if xa >= xb or ya >= yb:
        return dst
    s = (slice(ya - y, yb - y), slice(xa - x, xb - x))
    dst[ya:yb, xa:xb] = over(dst[ya:yb, xa:xb], rgb[s], alpha[s])
    return dst


def floor_shadow(dst, cx, cy, rx, ry, strength=0.16):
    h, w = dst.shape[:2]
    yy, xx = np.mgrid[0:h, 0:w]
    d = ((xx - cx) / rx) ** 2 + ((yy - cy) / ry) ** 2
    a = np.clip(1 - d, 0, 1) ** 1.6 * strength
    shade = np.array([0.55, 0.64, 0.75], np.float32)
    return dst * (1 - a[..., None]) + shade * a[..., None]


def arrow(dst, p0, p1, bend=0.25, width=9, colour=(43, 127, 222), head=30):
    """Curved gradient arrow in the house style, drawn supersampled."""
    from PIL import ImageDraw
    S = 4
    h, w = dst.shape[:2]
    lay = Image.new("RGBA", (w * S, h * S), (0, 0, 0, 0))
    d = ImageDraw.Draw(lay)
    p0, p1 = np.array(p0, float), np.array(p1, float)
    mid = (p0 + p1) / 2
    n = np.array([-(p1 - p0)[1], (p1 - p0)[0]])
    c = mid + n * bend
    ts = np.linspace(0, 1, 60)
    pts = [(1 - t) ** 2 * p0 + 2 * (1 - t) * t * c + t ** 2 * p1 for t in ts]
    tip, prev = pts[-1], pts[-6]
    dirv = (tip - prev) / (np.linalg.norm(tip - prev) + 1e-9)
    base = tip - dirv * head
    for i in range(len(pts) - 8):
        f = i / (len(pts) - 8)
        col = tuple(int(v * (0.55 + 0.45 * f) + 255 * 0.45 * (1 - f)) for v in colour) + (255,)
        a, b = pts[i] * S, pts[i + 1] * S
        wd = int(width * S * (0.45 + 0.55 * f))
        d.line([tuple(a), tuple(b)], fill=col, width=wd)
        d.ellipse([b[0] - wd / 2, b[1] - wd / 2, b[0] + wd / 2, b[1] + wd / 2], fill=col)
    perp = np.array([-dirv[1], dirv[0]])
    tri = [tuple(tip * S), tuple((base + perp * head * 0.55) * S), tuple((base - perp * head * 0.55) * S)]
    d.polygon(tri, fill=colour + (255,))
    lay = lay.resize((w, h), Image.LANCZOS)
    arr = np.asarray(lay, np.float32) / 255
    return over(dst, arr[..., :3], arr[..., 3])


def rotate_arrow(dst, centre, r=34, start=200, sweep=250, width=7, colour=(43, 127, 222), head=18):
    """Circular arrow showing a grip rotation, house colour."""
    from PIL import ImageDraw
    S = 4
    h, w = dst.shape[:2]
    lay = Image.new("RGBA", (w * S, h * S), (0, 0, 0, 0))
    d = ImageDraw.Draw(lay)
    cx, cy = centre
    ang = np.radians(np.linspace(start, start + sweep, 80))
    pts = [(cx + r * np.cos(a), cy + r * 0.55 * np.sin(a)) for a in ang]
    for i in range(len(pts) - 6):
        a, b = np.array(pts[i]) * S, np.array(pts[i + 1]) * S
        d.line([tuple(a), tuple(b)], fill=colour + (255,), width=width * S)
    tip, prev = np.array(pts[-1]), np.array(pts[-6])
    dv = (tip - prev) / (np.linalg.norm(tip - prev) + 1e-9)
    perp = np.array([-dv[1], dv[0]])
    base = tip - dv * head
    d.polygon([tuple(tip * S), tuple((base + perp * head * 0.6) * S), tuple((base - perp * head * 0.6) * S)],
              fill=colour + (255,))
    lay = lay.resize((w, h), Image.LANCZOS)
    arr = np.asarray(lay, np.float32) / 255
    return over(dst, arr[..., :3], arr[..., 3])


def place(dst, rgb, a, src_anchor, dst_anchor, scale):
    M = cv2.getRotationMatrix2D(tuple(map(float, src_anchor)), 0, scale)
    M[:, 2] += np.array(dst_anchor, float) - np.array(src_anchor, float)
    h, w = dst.shape[:2]
    r = cv2.warpAffine(rgb, M, (w, h), flags=cv2.INTER_AREA if scale < 1 else cv2.INTER_CUBIC)
    al = cv2.warpAffine(a, M, (w, h), flags=cv2.INTER_LINEAR)
    return over(dst, r, al)
