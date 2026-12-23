#!/bin/sh
# Draws every widget page with the app's own code, fails on cut-off content, and lays out the sheets.
# Usage: tools/widget-preview/run.sh [output directory] [approved baseline directory to compare with]
# Needs the Android SDK, Python 3 and Pillow.
set -e
cd "$(dirname "$0")"
OUT="${1:-build/sheets}"
(cd ../.. && ./gradlew -q :sharedUi:compileDebugKotlinAndroid :sharedDomain:jvmJar)
../../gradlew -q testDebugUnitTest
python3 sheets.py build/previews "$OUT" approved
[ -z "$2" ] || python3 compare.py "$OUT" "$2"
