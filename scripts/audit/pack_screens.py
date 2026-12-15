#!/usr/bin/env python3
"""Development-only: convert audit PNG screenshots to WebP (quality 85) to keep the repository small."""
import pathlib, sys
from PIL import Image
d = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else "screens")
for p in sorted(d.glob("*.png")):
    Image.open(p).convert("RGB").save(p.with_suffix(".webp"), "WEBP", quality=85, method=6)
    p.unlink()
print(len(list(d.glob("*.webp"))), "webp files")
