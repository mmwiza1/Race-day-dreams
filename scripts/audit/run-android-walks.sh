#!/bin/sh
# Audit only: installs the published app on the running emulator and walks it.
set -eu
adb install app.apk
files=""; for w in "$@"; do files="$files scripts/audit/walks/$w.txt"; done
python3 scripts/audit/android_walk.py audit-out scripts/audit/seeds $files
