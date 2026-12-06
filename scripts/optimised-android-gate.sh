#!/bin/sh
# Release gate (0.22 Part 5E): run the draft gate's focused instrumentation classes against the
# R8-optimised build (optimisedTest: release code and resources, debug-signed) on the connected
# emulator. The class list is read from multiplatform.yml, so the two gates can never drift apart.
# This complements, never replaces, the full unfiltered debug suite in scripts/run-android-gate.sh.
set -eu

root=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
cd "$root"
classes=$(python3 - <<'PY'
import re
text = open('.github/workflows/multiplatform.yml', encoding='utf-8').read()
listed = re.search(r'RDD_FOCUSED_CLASSES:\s*(\S+)', text)
print(listed.group(1) if listed else '')
PY
)
if [ -z "$classes" ]; then
    echo "OPTIMISED_GATE no RDD_FOCUSED_CLASSES list found in multiplatform.yml" >&2
    exit 1
fi
echo "OPTIMISED_GATE $(printf '%s' "$classes" | tr ',' '\n' | wc -l | tr -d ' ') focused classes against the optimised build"
RDD_FOCUSED_CLASSES=$classes RDD_OPTIMISED_TESTS=true exec sh scripts/run-android-gate.sh
