#!/bin/sh
# Audit only: installs the published app on the running emulator and walks it.
set -eu
if [ "$1" = updates ]; then # Real updates from old published versions, with the data of the release's own check.
    shift; mode=$1; shift
    gh run download 52511149099 -n upgrade-seed-api-35 -D seed
    test -d "$ANDROID_HOME/build-tools/35.0.0" || sh scripts/retry.sh 3 sdkmanager 'build-tools;35.0.0' >/dev/null
    exec python3 scripts/audit/old_versions.py audit-out seed/upgrade-seed.tar.gz "$mode" "$@"
fi
adb install app.apk
files=""; for w in "$@"; do files="$files scripts/audit/walks/$w.txt"; done
python3 scripts/audit/android_walk.py audit-out scripts/audit/seeds $files
