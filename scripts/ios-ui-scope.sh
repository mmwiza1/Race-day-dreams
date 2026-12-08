#!/usr/bin/env bash
# Reads changed file paths (one per line) on standard input and prints "true" when a draft PR's
# changes need the iOS launch and UI suite (N23-25). The whole list is read into a variable and
# matched with a here-string, never a pipe: under pipefail, `printf … | grep -q` failed with a
# broken pipe on large lists once grep stopped early, which silently skipped the suite.
set -euo pipefail
changed=$(cat)
if grep -Eq '^(iosApp/|scripts/(check-ios-startup|ios-ui-scope)|\.github/workflows/multiplatform\.yml$|[^/]+/src/(ios|apple|native)[A-Za-z]*/)' <<<"$changed"; then
  echo true
else
  echo false
fi
