#!/bin/sh
# Authentic signed in-place upgrade, run by the publish job BEFORE anything is published (0.23 6E).
#
#   sh scripts/verify-signed-upgrade.sh BASELINE.apk CANDIDATE.apk FIXTURE.tar.gz PIN_FILE
#
# BASELINE is the APK currently published (downloaded and checked against the live update
# manifest by the caller); CANDIDATE is the exact production-signed file that will be published.
# Neither APK is modified, re-signed or made debuggable. On a connected rootable emulator:
#   1. both APKs are the same package, signed by the pinned certificate, and the version rises;
#   2. BASELINE is installed and launched empty to learn its database schema, then seeded with representative user data (FIXTURE: the data directory
#      written by the seeding upgrade test) and launched once;
#   3. CANDIDATE is installed with `adb install -r` (no uninstall): same uid, same first-install
#      time, new versionCode, and every database row, preference and diagnostic event unchanged;
#   4. CANDIDATE launches without a crash, and afterwards every existing row and preference is
#      still present and unchanged, with integrity_check ok and no foreign-key violation.
# Root is used only to read and seed the app's private data on the emulator.
set -eu

baseline=$1
candidate=$2
fixture=$3
pin_file=$4
root=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
pkg=org.racedaydreams
tools=${ANDROID_HOME:?}/build-tools/35.0.0
work=$(mktemp -d "${RUNNER_TEMP:-${TMPDIR:-/tmp}}/rdd-signed-upgrade.XXXXXX")
trap 'rm -rf "$work"' 0

fail() {
    echo "SIGNED_UPGRADE FAILED: $*" >&2
    exit 1
}

# 1. Static identity, on the host.
pin=$(tr -d '[:space:]' < "$pin_file" | tr 'A-F' 'a-f')
certificate() {
    "$tools/apksigner" verify --print-certs "$1" |
        sed -n 's/^Signer #1 certificate SHA-256 digest: \([0-9a-f]*\)$/\1/p'
}
badging() { "$tools/aapt" dump badging "$1" | sed -n 1p; }
code_of() { badging "$1" | sed -n "s/.*versionCode='\([0-9]*\)'.*/\1/p"; }
for apk in "$baseline" "$candidate"; do
    test "$(badging "$apk" | sed -n "s/^package: name='\([^']*\)'.*/\1/p")" = "$pkg" ||
        fail "$apk is not $pkg"
    test "$(certificate "$apk")" = "$pin" || fail "$apk is not signed by the pinned certificate"
done
old_code=$(code_of "$baseline")
new_code=$(code_of "$candidate")
test "$new_code" -gt "$old_code" || fail "versionCode $old_code -> $new_code does not increase"
echo "SIGNED_UPGRADE both APKs are $pkg, signed by $pin; versionCode $old_code -> $new_code"

# 2. Install the published baseline and seed it.
# The emulator now and then drops the connection while adb changes to root (0.26.1, 0.28, 0.40).
for _ in 1 2 3 4 5; do
    adb root >/dev/null 2>&1 || true
    adb wait-for-device
    test "$(adb shell id -u 2>/dev/null | tr -d '\r')" != 0 || break
    sleep 3
done
test "$(adb shell id -u | tr -d '\r')" = 0 || fail 'the emulator does not provide adb root'
adb uninstall "$pkg" >/dev/null 2>&1 || true
adb install "$baseline" | grep -q Success || fail 'the baseline did not install'
data=/data/data/$pkg

activity=$(adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER "$pkg" |
    tr -d '\r' | tail -n 1)
case "$activity" in "$pkg"/*) ;; *) fail "no launcher activity ($activity)" ;; esac

loads() { adb shell "grep initial_dashboard_load $data/no_backup/diagnostics/events.jsonl 2>/dev/null" | cksum; }
launch() { # label [seeded]: with seeded data, also wait until the app has read it
    loaded=$(loads)
    adb logcat -c
    adb shell am start -W -n "$activity" > "$work/start.out"
    # `am start -W` stops waiting after Android's fixed 10 seconds. That alone means slow, not failed: go on
    # to the checks below, which must all pass. Any other status fails here.
    if grep -q 'Status: timeout' "$work/start.out"; then
        echo "SIGNED_UPGRADE $1 was slow to start; checking its window"
    elif ! grep -q 'Status: ok' "$work/start.out"; then
        cat "$work/start.out" >&2
        fail "$1 did not start"
    fi
    # Bounded: the activity's own window must take focus (the app has started and drawn).
    timeout "${RDD_WINDOW_SECONDS:-60}" sh -c "until adb shell dumpsys window | grep -q 'mCurrentFocus=.*$pkg/'; do sleep 0.5; done" ||
        fail "$1 never showed its window"
    timeout 20 adb shell am wait-for-broadcast-idle >/dev/null 2>&1 || true
    adb shell pidof "$pkg" >/dev/null || fail "$1 is no longer running after launch"
    if adb logcat -d -b crash | grep -q "Process: $pkg"; then
        adb logcat -d -b crash >&2
        fail "$1 crashed"
    fi
    if [ "${2:-}" = seeded ]; then
        # The window can appear before the database opens, and opening it is what moves older data.
        waited=0
        until test "$(loads)" != "$loaded"; do
            waited=$((waited + 1))
            test "$waited" -le "${RDD_WINDOW_SECONDS:-60}" || fail "$1 never finished loading its data"
            sleep 1
        done
    fi
    adb shell am force-stop "$pkg"
    echo "SIGNED_UPGRADE $1 launched, showed its window and did not crash"
}
pull() { # name
    rm -rf "$work/$1"
    mkdir -p "$work/$1"
    adb pull "$data/databases" "$work/$1/" >/dev/null
    adb pull "$data/shared_prefs" "$work/$1/" >/dev/null 2>&1 || mkdir -p "$work/$1/shared_prefs"
    adb pull "$data/no_backup" "$work/$1/" >/dev/null
    python3 "$root/scripts/upgrade-snapshot.py" snapshot "$work/$1" "$work/$1.json"
}
# One field of `dumpsys package`: the value runs to the next field (first-install times contain a space).
package_field() {
    adb shell dumpsys package "$pkg" | tr -d '\r' |
        sed -n "s/^ *$1=\(.*\)$/\1/p" | sed 's/ [a-zA-Z]*=.*//' | head -n 1
}

# The seed is written by this source, which may use a newer schema than the published app. Give the
# published app data in its own schema, so the candidate's real migration is what gets tested.
launch "empty baseline $old_code"
mkdir -p "$work/empty" "$work/fixture"
adb pull "$data/databases" "$work/empty/" >/dev/null
tar -xzf "$fixture" -C "$work/fixture"
python3 "$root/scripts/upgrade-snapshot.py" match-schema "$work/fixture" "$work/empty"
for part in databases shared_prefs files no_backup; do
    if [ -d "$work/fixture/$part" ]; then
        adb shell rm -rf "$data/$part"
        adb push "$work/fixture/$part" "$data/" >/dev/null
    fi
done
uid=$(adb shell stat -c %u "$data" | tr -d '\r')
context=$(adb shell ls -Zd "$data" | tr -d '\r' | awk '{print $1}')
adb shell chown -R "$uid:$uid" "$data/databases" "$data/shared_prefs"
for part in files no_backup; do
    adb shell "if [ -d $data/$part ]; then chown -R $uid:$uid $data/$part && chcon -R $context $data/$part; fi"
done
adb shell chcon -R "$context" "$data/databases" "$data/shared_prefs"

launch "baseline $old_code" seeded
pull baseline
first_install=$(package_field firstInstallTime)
user_id=$(adb shell stat -c %u "$data" | tr -d '\r')

# 3. The in-place upgrade to the exact candidate.
adb install -r "$candidate" | grep -q Success || fail 'Android refused the candidate as an update'
test "$(package_field versionCode)" = "$new_code" || fail 'the installed versionCode did not change'
test "$(package_field firstInstallTime)" = "$first_install" || fail 'the first-install time changed (reinstalled)'
test "$(adb shell stat -c %u "$data" | tr -d '\r')" = "$user_id" || fail 'the app uid changed'
echo "SIGNED_UPGRADE updated in place: uid $user_id and first install $first_install kept"
pull upgraded
python3 "$root/scripts/upgrade-snapshot.py" compare "$work/baseline.json" "$work/upgraded.json" --mode identical

# 4. The candidate runs over the existing data.
launch "candidate $new_code" seeded
pull launched
python3 "$root/scripts/upgrade-snapshot.py" compare "$work/baseline.json" "$work/launched.json" --mode preserved
adb uninstall "$pkg" >/dev/null
echo "SIGNED_UPGRADE PASSED $old_code -> $new_code"
