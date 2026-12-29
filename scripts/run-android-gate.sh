#!/bin/sh
# One shell owns the filtered diagnostic reader and its cleanup. The emulator action
# executes each YAML script line in a separate shell, so keep this sequence here.
set -eu

rdd_project_dir=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
cd "$rdd_project_dir"
rdd_test_log_pid=

rdd_cleanup() {
    rdd_gate_status=$?
    trap - 0 1 2 15
    if [ "$rdd_gate_status" -ne 0 ]; then
        # Public CI-device state only, so an overlay/keyguard failure is distinguishable
        # from app layout. Bound diagnostics and retain the original test exit status.
        timeout 10 adb shell dumpsys power | awk '/mWakefulness=|mInteractive=|Display Power/' || true
        timeout 10 adb shell dumpsys window | awk '/mCurrentFocus=|mFocusedApp=|mShowingLockscreen=/' || true
        # The lastanr dump has a Reason but no leading process identity on these APIs.
        # Use real AMS events instead: exact platform process identity and reason, capped
        # at five. Never print other application events or an unfiltered lastanr dump.
        timeout 10 adb logcat -b events -d -v brief -s am_anr '*:S' |
            awk '/\[[[:space:]]*[0-9]+,[[:space:]]*[0-9]+,[[:space:]]*com\.android\.(systemui|launcher3),/ { print }' | tail -n 5 || true
    fi
    if [ -n "$rdd_test_log_pid" ]; then
        kill "$rdd_test_log_pid" 2>/dev/null || true
        wait "$rdd_test_log_pid" 2>/dev/null || true
    fi
    exit "$rdd_gate_status"
}
trap rdd_cleanup 0
trap 'exit 129' 1
trap 'exit 130' 2
trap 'exit 143' 15

# sys.boot_completed precedes outstanding system broadcasts. Drain actual delivery
# before changing display configuration and between its independent size/density updates.
# This supported API28+ barrier is bounded; it is not an arbitrary settling sleep.
timeout 20 adb shell am wait-for-broadcast-idle
adb shell wm size 540x1200
timeout 20 adb shell am wait-for-broadcast-idle
adb shell wm density 210
timeout 20 adb shell am wait-for-broadcast-idle
# UI capture requires an awake, unlocked virtual device. This changes CI setup only;
# it is not evidence that locked-screen recording has been physically accepted.
adb shell svc power stayon true
adb shell settings put system screen_off_timeout 1800000
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard

rdd_wait_for_platform_focus() {
    # Activity launch/broadcast completion does not prove an actual input window exists.
    # Poll the real focused window within a fixed bound; do not accept mFocusedApp alone.
    timeout 20 sh -c '
        set -eu
        while :; do
            focus=$(timeout 5 adb shell dumpsys window | awk "/mCurrentFocus=/")
            case "$focus" in
                *"Application Not Responding: com.android.launcher3"*)
                    printf "%s\n" "PLATFORM_FOCUS_BLOCKED $focus"
                    exit 3
                    ;;
                *"Application Not Responding:"*)
                    printf "%s\n" "PLATFORM_FOCUS_BLOCKED $focus"
                    exit 1
                    ;;
                *"$1/"*)
                    printf "%s\n" "PLATFORM_FOCUS_READY $1"
                    exit 0
                    ;;
            esac
            sleep 0.1
        done
    ' sh "$1"
}

# Warm a real platform window, then return to the default AOSP launcher. Each step returns
# its own status because callers test it with `if`, where `set -e` does not apply.
rdd_prepare_platform_focus() {
    timeout 20 adb shell am start -W -a android.settings.SETTINGS || return $?
    rdd_wait_for_platform_focus com.android.settings || return $?
    adb shell input keyevent KEYCODE_HOME || return $?
    rdd_wait_for_platform_focus com.android.launcher3 || return $?
}

# The emulator action presses KEYCODE_MENU as soon as sys.boot_completed is set. If the AOSP
# launcher has no focused window yet, that key times out into a launcher3 ANR ("Application
# does not have a focused window") before any app test runs. CI jobs 137881465453 (API 35),
# 136748283333 and 136697098918 (API 36) failed here. Recover from exactly that platform
# state, once: report it, stop the launcher process (its ANR dialog closes with it) and
# require real Settings and launcher focus again. A SystemUI or any other ANR, or a second
# launcher ANR, still fails before the app under test starts.
if rdd_prepare_platform_focus; then
    :
else
    rdd_focus_status=$?
    if [ "$rdd_focus_status" -ne 3 ]; then
        exit "$rdd_focus_status"
    fi
    printf '%s\n' "PLATFORM_LAUNCHER_ANR_RECOVERY stopping com.android.launcher3 once before tests"
    timeout 10 adb shell am force-stop com.android.launcher3
    timeout 20 adb shell am wait-for-broadcast-idle
    rdd_prepare_platform_focus
fi
# Test-only identities and bounded stacks; never dump private application logs.
adb logcat -v raw -s RddGate:I '*:S' &
rdd_test_log_pid=$!

# Explicit development-only filter. Mandatory release jobs never set this variable and
# run both parts below, which together are the complete suite.
if [ -n "${RDD_FOCUSED_CLASSES:-}" ]; then
    # On demand (0.22 Part 5D), drive the same classes against the R8-optimised release code
    # (optimisedTest build type) instead of the debug build.
    rdd_focused_task=:app:connectedDebugAndroidTest
    if [ "${RDD_OPTIMISED_TESTS:-}" = true ]; then
        rdd_focused_task=':app:connectedOptimisedTestAndroidTest -PrddOptimisedTests'
    fi
    # shellcheck disable=SC2086 # the task and its property are deliberately two words
    ./gradlew $rdd_focused_task \
        -Pandroid.testInstrumentationRunnerArguments.timeout_msec=600000 \
        -Pandroid.testInstrumentationRunnerArguments.listener=org.racedaydreams.coach.GateProgressListener \
        "-Pandroid.testInstrumentationRunnerArguments.class=$RDD_FOCUSED_CLASSES"
    exit 0
fi

rdd_join() {
    printf '%s' "$1"
    shift
    [ "$#" -eq 0 ] || printf ',%s' "$@"
}

# These run first, so a fault in native interaction, disclosures or the multi-window captures shows early.
# They are then left out of the second part: every test runs exactly once.
rdd_first=$(rdd_join \
    org.racedaydreams.coach.CoachOnboardingTest#canContinueWithoutHealthAndSaveGoalThroughExistingForm \
    org.racedaydreams.coach.Usability038ScreenTest \
    org.racedaydreams.coach.StrengthAnalyticsScreenTest \
    org.racedaydreams.coach.ExerciseLibraryDesignTest \
    org.racedaydreams.coach.PlainEnglishUiTest \
    org.racedaydreams.coach.AuthoredGymNowScreenTest#authoredTodayAndDetailsExposeExactPreservedTargets \
    org.racedaydreams.coach.AuthoredGymNowScreenTest#authoredTodayAndDetailsAreUsableInDarkModeAtTwoHundredPercent \
    org.racedaydreams.coach.StorageManagementScreenTest)
rdd_pictures=org.racedaydreams.coach.CoachingScreenshotTest
if [ "${RDD_PICTURE_TOUR:-true}" = false ]; then
    # Owner decision (December 2026): the picture tour runs on Android 15 only. Android 9 and 16 keep the parts that
    # depend on the version: colours taken from the phone, window sizes, permission and installer pages, very large text
    # and one walk through the real app.
    rdd_first=$rdd_first,$(rdd_join \
        "$rdd_pictures#capturesMaterialDeviceAndBrandColoursWithAccessibleLiveControls" \
        "$rdd_pictures#capturesWideWindowNavigationAndBoundedContent" \
        "$rdd_pictures#capturesPublicPermissionRationaleInLightDarkAndLargeText" \
        "$rdd_pictures#restoresUnsetFontAfterLargeTextBeforeNormalNavigation" \
        "$rdd_pictures#capturesNarrowLongElapsedAtDoubleTextWithCompleteControlsAndParagraph" \
        "$rdd_pictures#capturesAppUpdatesInSettingsInAllModes" \
        "$rdd_pictures#capturesCurrentBuildScreensAndVerifiesCoachingNavigation")
    rdd_rest_excludes=$rdd_first,$rdd_pictures
else
    rdd_first=$rdd_first,$(rdd_join \
        "$rdd_pictures#capturesMaterialDeviceAndBrandColoursWithAccessibleLiveControls" \
        "$rdd_pictures#capturesWideWindowNavigationAndBoundedContent" \
        "$rdd_pictures#capturesPublicPermissionRationaleInLightDarkAndLargeText" \
        "$rdd_pictures#capturesPlainBackupExplanationInAllModes" \
        "$rdd_pictures#capturesCompactLibraryFiltersAndRealDetailTabsInAllModes" \
        "$rdd_pictures#capturesOptionalProgressionInLightDarkAndLargeText" \
        "$rdd_pictures#capturesPlainHealthAndRunningInstructionsInAllModes")
    rdd_rest_excludes=$rdd_first
fi

rdd_run_tests() { # class filter
    ./gradlew :app:connectedDebugAndroidTest \
        -Pandroid.testInstrumentationRunnerArguments.timeout_msec=600000 \
        -Pandroid.testInstrumentationRunnerArguments.listener=org.racedaydreams.coach.GateProgressListener \
        "-Pandroid.testInstrumentationRunnerArguments.$1"
}

# The second part replaces the reports of the first, so keep those next to them.
rdd_first_status=0
rdd_run_tests "class=$rdd_first" || rdd_first_status=$?
for rdd_kept in outputs/androidTest-results reports/androidTests; do
    if [ -d "app/build/$rdd_kept/connected" ]; then
        rm -rf "app/build/$rdd_kept/first"
        cp -R "app/build/$rdd_kept/connected" "app/build/$rdd_kept/first"
    fi
done
# A failure above fails the job, but the rest still runs: one try then shows every outdated or broken test.
rdd_rest_status=0
rdd_run_tests "notClass=$rdd_rest_excludes" || rdd_rest_status=$?
if [ "$rdd_first_status" -ne 0 ]; then
    exit "$rdd_first_status"
fi
if [ "$rdd_rest_status" -ne 0 ]; then
    exit "$rdd_rest_status"
fi

# Only the named instrumentation fixture reports bounded resource measurements.
adb logcat -d -s GymBackupFixture:I '*:S'
mkdir -p build/canonical-screenshots
adb pull /data/local/tmp/racedaydreams-screenshots/. build/canonical-screenshots/
if [ "${RDD_PICTURE_TOUR:-true}" != false ]; then
    python3 scripts/verify-dream-screenshots.py build/canonical-screenshots
fi
