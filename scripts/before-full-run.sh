#!/bin/sh
# Everything that can stop a full run and can be found on this computer first (0.42, J4). About ten minutes.
#   scripts/before-full-run.sh          all of it
#   scripts/before-full-run.sh quick    without compiling
# Half of the release checks of 0.41 failed on things this finds: a version number, outdated tests, an unlisted test class.
set -u
cd "$(dirname "$0")/.."
status=0
say() { if "$@" >/tmp/before-full-run.log 2>&1; then echo "ok      $*"; else echo "FAILED  $*"; tail -15 /tmp/before-full-run.log; status=1; fi; }
# The same commands as release-ready, read from its file, so that the two lists cannot differ.
for script in $(sed -n '/Check the version, release notes/,/- name: Look for/p' .github/workflows/android.yml | sed -n 's/^ *python3 \(scripts\/test-[a-z-]*\.py\)$/\1/p'); do say python3 "$script"; done
say python3 scripts/app-version.py --check
say python3 scripts/release-requirements.py
say python3 scripts/format-code.py --check
say python3 scripts/shared-schema.py --check
say python3 scripts/test-schema.py
echo; echo "Words and numbers this branch took out of the app, but tests still use. Read each one:"
python3 scripts/outdated-tests.py || status=1
[ "${1:-}" = quick ] && exit $status
say sh scripts/test-domain.sh
say ./gradlew --offline -q --continue :sharedDomain:jvmTest :sharedStorage:jvmTest :sharedHealth:jvmTest :sharedUi:testDebugUnitTest :app:compileDebugKotlin :app:compileDebugAndroidTestKotlin
say bash scripts/check-ios-kotlin.sh
exit $status
