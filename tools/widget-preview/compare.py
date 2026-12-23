#!/usr/bin/env python3
"""Compares new sheets with the approved ones and fails if a visible part differs. Usage: compare.py NEW APPROVED"""
import glob, os, sys
from PIL import Image, ImageChops, ImageFilter
bad = 0
for new in sorted(glob.glob(sys.argv[1] + "/*.png")):
    old = os.path.join(sys.argv[2], os.path.basename(new))
    if not os.path.exists(old): continue
    a, b = (Image.open(p).convert("RGB") for p in (new, old))
    if a.size != b.size: print("size", new); bad += 1; continue
    d = ImageChops.difference(a, b).convert("L").point(lambda v: 255 if v > 40 else 0)
    # A percentage hides a small wrong icon, so look for any solid patch instead of single edge pixels.
    patch = d.filter(ImageFilter.MinFilter(5)).getbbox()
    print(os.path.basename(new), "%.2f%%" % (100 * d.histogram()[255] / a.width / a.height), patch or "same")
    bad += patch is not None
sys.exit(1 if bad else 0)
