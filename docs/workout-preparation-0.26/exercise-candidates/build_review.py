"""Re-export candidate artwork from retained masters and rebuild the two review sheets."""
import hashlib
import json
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont, ImageOps

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
BENCHMARK = "app/src/main/res/drawable-nodpi/guide_bulgarian_split_squat.webp"
CATALOGUE = json.loads((HERE / "catalogue-integration-manifest.json").read_text())
MANIFEST = HERE / "artwork-manifest.json"
PRODUCTION_SIZE = (1200, 800)
CARD_SIZE = (328, 219)


def file_metadata(path):
    with Image.open(path) as image:
        return {
            "path": path.relative_to(HERE).as_posix(),
            "dimensions": list(image.size),
            "format": image.format,
            "bytes": path.stat().st_size,
            "sha256": hashlib.sha256(path.read_bytes()).hexdigest(),
        }


def review_sheet(items, size, output):
    width, height = size
    margin = 12 if size == CARD_SIZE else 36
    font_size = 14 if size == CARD_SIZE else 30
    caption_height = font_size * 2
    font = ImageFont.load_default(size=font_size)
    spacing = height + caption_height + margin
    sheet = Image.new(
        "RGB",
        (2 * width + 3 * margin, ((len(items) + 1) // 2) * spacing + margin),
        "#f4f7fb",
    )
    draw = ImageDraw.Draw(sheet)
    for index, (title, path) in enumerate(items):
        x = margin + (index % 2) * (width + margin)
        y = margin + (index // 2) * spacing
        with Image.open(path) as image:
            panel = ImageOps.contain(image.convert("RGB"), size, Image.Resampling.LANCZOS)
            sheet.paste(panel, (x + (width - panel.width) // 2, y + (height - panel.height) // 2))
        draw.text((x, y + height + font_size // 3), title, font=font, fill="#17283a")
    sheet.save(output, lossless=True, method=6)


def build():
    manifest = json.loads(MANIFEST.read_text())
    (HERE / "webp").mkdir(exist_ok=True)
    (HERE / "review").mkdir(exist_ok=True)
    items = [("Benchmark: Bulgarian Split Squat", ROOT / BENCHMARK)]
    for exercise_id, entry in manifest["assets"].items():
        source = HERE / entry["source"]["path"]
        export = HERE / "webp" / f"guide_{exercise_id.replace('-', '_')}.webp"
        with Image.open(source) as image:
            assert image.width >= PRODUCTION_SIZE[0] and image.height >= PRODUCTION_SIZE[1], exercise_id
            assert image.width * 2 == image.height * 3, exercise_id
            image.convert("RGB").resize(PRODUCTION_SIZE, Image.Resampling.LANCZOS).save(
                export, quality=entry["webpQuality"], method=6
            )
        entry["source"] = file_metadata(source)
        entry["export"] = file_metadata(export)
        items.append((CATALOGUE[exercise_id]["name"], export))
    targets = {"fullSize": ("full-size.webp", PRODUCTION_SIZE), "cardSize": ("card-size.webp", CARD_SIZE)}
    for key, (filename, dimensions) in targets.items():
        path = HERE / "review" / filename
        review_sheet(items, dimensions, path)
        manifest["reviewSheets"][key] = file_metadata(path) | {"panelDimensions": list(dimensions)}
    manifest["totalWebpBytes"] = sum(entry["export"]["bytes"] for entry in manifest["assets"].values())
    MANIFEST.write_text(json.dumps(manifest, indent=2, ensure_ascii=False) + "\n")


if __name__ == "__main__":
    build()
