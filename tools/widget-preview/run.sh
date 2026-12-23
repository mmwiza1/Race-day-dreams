#!/bin/sh
# Draws every preview, checks contrast and cut-off content, and lays out the sheets.
# Usage: tools/widget-preview/run.sh [output directory]   (needs the Android SDK, Python 3 and Pillow)
set -e
cd "$(dirname "$0")"
OUT="${1:-build/sheets}"
python3 contrast.py
../../gradlew -q testDebugUnitTest
cat build/previews/cut-off.csv
python3 sheets.py build/previews "$OUT"
