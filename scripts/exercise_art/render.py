"""Render scenes to SVG, rasterise with the locally installed Chromium (Playwright) and package as WebP.

Usage: python3 scripts/exercise_art/render.py OUT_DIR [scene ...]

Development-only: needs Node with Playwright/Chromium and Pillow. Nothing here ships in the app.
"""

from __future__ import annotations

import hashlib
import json
import os
import subprocess
import sys
import tempfile

sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image  # noqa: E402

from scenes import SCENES  # noqa: E402

NODE = r"""
const { chromium } = require('playwright');
(async () => {
  const jobs = JSON.parse(process.argv[2]);
  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1200, height: 800 }, deviceScaleFactor: 2 });
  for (const [svg, png] of jobs) {
    const fs = require('fs');
    await page.setContent('<html><body style="margin:0">' + fs.readFileSync(svg, 'utf8') + '</body></html>');
    await page.screenshot({ path: png, clip: { x: 0, y: 0, width: 1200, height: 800 } });
  }
  await browser.close();
})();
"""


def main():
    out = sys.argv[1]
    names = sys.argv[2:] or list(SCENES)
    os.makedirs(out, exist_ok=True)
    jobs = []
    for n in names:
        svg = os.path.join(out, f"guide_{n}.svg")
        with open(svg, "w") as f:
            f.write(SCENES[n]())
        jobs.append([svg, os.path.join(out, f"guide_{n}@2x.png")])
    with tempfile.NamedTemporaryFile("w", suffix=".js", delete=False) as js:
        js.write(NODE)
    subprocess.run(["node", js.name, json.dumps(jobs)], check=True)
    os.unlink(js.name)
    for svg, png in jobs:
        im = Image.open(png).convert("RGB").resize((1200, 800), Image.LANCZOS)
        webp = png.replace("@2x.png", ".webp")
        im.save(webp, "WEBP", quality=84, method=6)
        os.unlink(png)
        data = open(webp, "rb").read()
        print(f"{os.path.basename(webp)} {len(data)} bytes sha256={hashlib.sha256(data).hexdigest()}")


if __name__ == "__main__":
    main()
