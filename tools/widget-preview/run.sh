#!/bin/sh
# Draws every preview, checks contrast and cut-off content, and lays out the sheets.
# Usage: tools/widget-preview/run.sh [output directory] [approved]
# Default: dynamic widget and Settings sheets. "approved": the baseline sheets from commit 6a426887e.
# Needs the Android SDK, Python 3, Pillow and, for the Settings screens, Node with Playwright.
set -e
cd "$(dirname "$0")"
OUT="${1:-build/sheets}"
python3 contrast.py
../../gradlew -q testDebugUnitTest
cat build/previews/cut-off-*.csv
python3 sheets.py build/previews "$OUT" "${2:-dynamic}"
[ "$2" = approved ] || node settings.js "$OUT"
