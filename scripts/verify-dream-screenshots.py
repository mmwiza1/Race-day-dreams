#!/usr/bin/env python3
"""Validate all canonical captures, including Dream panels; not visual fidelity or API hashes."""
import argparse
from pathlib import Path
import struct
import sys
import zlib

CITIES = ("london", "berlin", "paris", "tokyo", "new-york", "dark", "large-font")
DREAM_REQUIRED = tuple(f"dream-route-{city}{suffix}.png" for city in CITIES for suffix in ("", "-landmarks"))
# Preserve every established whole-app capture when adding the seven lower Dream panels.
OTHER_REQUIRED = (

    'activity-detail.png',
    'body-weight.png',
    'calendar-month.png',
    'calendar-week.png',
    'data-sources.png',
    'dream-route.png',
    'exercise-ankle-rocks.png',
    'exercise-arnold-press-howto.png',
    'exercise-bench-howto.png',
    'exercise-bulgarian-howto.png',
    'exercise-bulgarian-split-squat.png',
    'exercise-cable-crunch-howto.png',
    'exercise-cable-row-howto.png',
    'exercise-clean-jerk-howto.png',
    'exercise-farmers-carry-howto.png',
    'exercise-front-squat-howto.png',
    'exercise-hack-squat-howto.png',
    'exercise-lat-pulldown-howto.png',
    'exercise-leg-press-howto.png',
    'exercise-plank-howto.png',
    'exercise-rdl-howto.png',
    'exercise-rdl.png',
    'exercise-search.png',
    'exercise-seated-leg-curl-howto.png',
    'exercise-static-stretch.png',
    'exercise-walking-lunge.png',
    'exercise-weighted-wall-sit-howto.png',
    'gym-programme-setup.png',
    'gym-running-support.png',
    'gym-strength-first.png',
    'gym-workout-detail.png',
    'health-context.png',
    'history-filters.png',
    'history.png',
    'home-dark.png',
    'home-large-font.png',
    'home.png',
    'live-coach.png',
    'mobility-dark.png',
    'mobility.png',
    'onboarding.png',
    'plan-dark.png',
    'plan-large-font.png',
    'planned-workout.png',
    'post-run-route.png',
    'progress.png',
    'race-day.png',
    'record-run.png',
    'run-comparison.png',
    'run-feedback.png',
    'run-now.png',
    'running-pbs.png',
    'settings.png',
    'shoes.png',
    'strength-log-distance.png',
    'strength-log-previous.png',
    'strength-log-timed.png',
    'strength-pbs.png',
    'strength.png',
    'training-plan.png',
    'training-trends.png',
    'warm-up.png',
    'weekly-review.png',
)
STRENGTH_REQUIRED = (
    'strength-home.png',
    'strength-home-dark.png',
    'strength-home-large-font.png',
)
GYM_REQUIRED = (
    'exercise-excluded.png',
    'gym-association-review.png',
    'gym-association-saved.png',
    'exercise-browse.png',
    'gym-equipment-alternatives.png',
    'gym-now.png',
    'gym-workout-builder.png',
    'gym-workout.png',
    'gym-workout-saved.png',
    'gym-workout-dark.png',
    'gym-workout-large-font.png',
)
PROGRAMMING_REQUIRED = (
    'strength-programme-builder.png',
    'strength-programme-builder-dark.png',
    'strength-programme-builder-large-font.png',
    'strength-programme-preview.png',
    'strength-programme-preview-dark.png',
    'strength-programme-preview-large-font.png',
    'strength-custom-exercise.png',
)
TEMPLATE_REQUIRED = tuple(f"{scene}{suffix}.png"
    for scene in ("strength-templates", "strength-generated-preview", "strength-generated-workout", "strength-template-settings")
    for suffix in ("", "-dark", "-large-font"))
REVISION_REQUIRED = tuple(f"{scene}{suffix}.png"
    for scene in ("strength-future-preview", "strength-future-settings")
    for suffix in ("", "-dark", "-large-font"))
PROGRAMME_REVIEW_REQUIRED = tuple(f"strength-programme-{scene}{suffix}.png" for scene in ("progression", "history", "progression-details", "progression-controls", "progression-context", "progression-evidence", "progression-instructions", "progression-weight", "progression-unchanged", "progression-targets", "progression-safeguards", "progression-evidence-actions") for suffix in ("", "-dark", "-large-font"))
PROGRAMME_SWAP_REQUIRED = tuple(f"strength-programme-alternatives{suffix}.png" for suffix in ("", "-dark", "-large-font"))
GYM_TOOLS_REQUIRED = tuple(f"{scene}{suffix}.png" for scene in ("gym-rest-timer", "gym-rest-settings", "gym-warmup", "gym-warmup-evidence", "gym-superset") for suffix in ("", "-dark", "-large-font"))
STRENGTH_INTELLIGENCE_REQUIRED = tuple(f"{scene}{suffix}.png" for scene in ("strength-analytics", "strength-analytics-details", "strength-records", "strength-records-history", "training-milestones", "training-milestones-evidence") for suffix in ("", "-dark", "-large-font"))
RECOVERY_REQUIRED = tuple(f"{scene}{suffix}.png" for scene in ("training-recovery", "training-recovery-evidence") for suffix in ("", "-dark", "-large-font"))
BODY_REQUIRED = tuple(f"{scene}{suffix}.png" for scene in ("body-protein", "body-protein-details", "body-measurements") for suffix in ("", "-dark", "-large-font"))
STORAGE_REQUIRED = tuple(f"{scene}{suffix}.png" for scene in ("storage-management", "storage-retention", "storage-preview", "storage-confirmation", "storage-confirmation-details") for suffix in ("", "-dark", "-large-font"))
CATALOGUE_EXPANSION_IDS = ('hip-abductor-machine', 'hip-adductor-machine', 'wall-push-up', 'knee-push-up', 'side-lying-hip-abduction', 'chair-sit-to-stand', 'cable-hip-abduction', 'cable-hip-adduction', 'cable-glute-kickback', 'seated-dumbbell-calf-raise', 'bear-plank', 'scapular-push-up', 'copenhagen-plank-short-lever', 'copenhagen-plank-long-lever', 'dead-bug-heel-tap', 'single-leg-glute-bridge', 'standing-pallof-hold', 'overhead-dumbbell-carry', 'side-lying-hip-adduction', 'scapular-pull-up', 'prone-y-raise', 'cable-external-rotation', 'smith-romanian-deadlift', 'smith-split-squat', 'smith-incline-bench-press', 'smith-standing-calf-raise', 'dumbbell-floor-press', 'kettlebell-floor-press', 'single-leg-hip-thrust', 'lateral-step-down', 'plank-shoulder-tap', 'side-plank-hip-lift', 'single-arm-overhead-carry', 'single-leg-seated-leg-curl', 'single-leg-leg-extension', 'reverse-hyperextension', 'supported-single-leg-squat', 'supported-hip-airplane', 'reverse-nordic', 'bear-crawl', 'glute-kickback-machine', 'back-extension-forty-five-degree', 'incline-push-up', 'cable-y-raise', 'side-lying-dumbbell-external-rotation', 'cable-internal-rotation')
CATALOGUE_EXPANSION_REQUIRED = tuple(f"exercise-{identity}-howto{suffix}.png" for identity in CATALOGUE_EXPANSION_IDS for suffix in ("", "-dark", "-large-font")) + tuple(f"exercise-{identity}-howto-details-large-font.png" for identity in ('side-lying-dumbbell-external-rotation', 'back-extension-forty-five-degree', 'glute-kickback-machine'))
MATERIAL_REQUIRED = tuple(f"{scene}-material-{mode}.png" for scene in ("home", "live") for mode in ("brand-light", "device-light", "brand-dark", "device-dark", "brand-large-font", "device-large-font")) + ("onboarding-material-dark.png", "onboarding-material-large-font.png", "home-material-wide.png", "plan-material-wide.png", "home-material-wide-large-font.png", "plan-material-wide-large-font.png", "live-material-finish-brand-large-font.png", "live-material-finish-device-large-font.png")
PERMISSION_REQUIRED = ('permission-rationale-light.png', 'permission-rationale-dark.png', 'permission-rationale-large-font.png', 'permission-rationale-actions-large-font.png')
RUNNING_REFINEMENT_REQUIRED = tuple(f"{scene}{suffix}.png" for scene in ("live-refined-statistics", "live-refined-route", "live-refined-paused", "running-records-refined", "running-trends-distance", "running-trends-pace", "running-trends-time", "running-heart-rate", "running-heart-rate-empty", "run-summary-refined", "run-splits-refined") for suffix in ("", "-dark", "-large-font")) + ("live-refined-route-empty-large-font.png",)
DASHBOARD_REQUIRED = ("progress-dashboard-trends.png", "strength-dashboard-analytics.png", "progress-dashboard-dark.png", "strength-dashboard-dark.png", "progress-dashboard-large-font.png", "strength-dashboard-large-font.png", "progress-dashboard-empty.png", "strength-dashboard-empty.png")
UPDATES_REQUIRED = ("settings-app-updates-available.png", "settings-app-updates-available-dark.png", "settings-app-updates-available-large-font.png", "settings-app-updates-downloading.png", "settings-app-updates-ready.png", "settings-app-updates-test-build.png")
BUGFIX_REQUIRED = ("progress-weekly-run-sources.png", "onboarding-review-distance.png", "onboarding-review-actions.png")
BOULDERING_REQUIRED = ("bouldering-empty.png", "bouldering-home.png", "bouldering-home-analytics.png", "bouldering-session.png", "bouldering-home-dark.png", "bouldering-home-large-font.png")
RUNNING_REFINEMENT_DETAIL_REQUIRED = ("live-refined-narrow-large-font.png", "live-refined-narrow-metrics-large-font.png", "running-records-third-large-font.png", "running-heart-rate-chart-large-font.png")
CATALOGUE_CORRECTIONS_REQUIRED = tuple(f"{scene}{suffix}.png" for scene in ("exercise-alias-search", "exercise-thruster-renamed") for suffix in ("", "-dark", "-large-font"))
LIBRARY_REFINEMENT_REQUIRED = tuple(f"{scene}{suffix}.png" for scene in ("exercise-library-refined", "exercise-library-rows-refined", "exercise-filters-refined", "exercise-detail-tabs-refined") for suffix in ("", "-dark", "-large-font"))
PLAIN_LANGUAGE_REQUIRED = tuple(f"{scene}{suffix}.png" for scene in ("settings-backup-plain", "settings-backup-actions-plain", "health-context-plain", "health-measurement-plain", "running-task-plain", "running-target-plain") for suffix in ("", "-dark", "-large-font"))
# UX simplification review: scrolled Home and Strength Today, strength-first Progress, an open
# Settings section and the simplified later onboarding steps in every display mode.
UX_REQUIRED = ("today-scrolled.png", "today-more.png", "today-strength-scrolled.png", "progress-strength-focus.png", "settings-training-open.png", "progress-hybrid-focus.png", "home-hybrid.png", "home-hybrid-dark.png", "home-hybrid-large-font.png", "home-hybrid-same-day.png", "progress-trend-time.png", "progress-trend-pace.png", "progress-trend-selected-week.png", "progress-trend-selected-week-runs.png", "progress-strength-single-week.png", "progress-controls-large-font.png", "home-next-7-days-selected.png", "trends-distance-12-weeks.png", "trends-distance-6-months.png", "trends-distance-1-year.png", "trends-pace-1-year.png", "trends-heart-rate-1-year.png", "trends-selected-week.png", "trends-selected-week-runs.png", "trends-distance-1-year-dark.png", "trends-large-font.png", "trends-chart-large-font.png", "strength-progression-12-weeks.png", "strength-progression-selected-week.png", "strength-progression-1-year.png", "strength-muscle-workload.png", "strength-progression-dark.png", "strength-progression-large-font.png", "strength-chart-large-font.png", "starting-path-light.png", "starting-path-dark.png", "starting-path-large-font.png", "onboarding-material-light.png", "onboarding-week-options-light.png") + tuple(f"onboarding-{step}-{mode}.png" for step in ("approach", "week") for mode in ("light", "dark", "large-font"))
TRAINING_REVIEW_REQUIRED = (
    'plan-readiness-limited.png',
    'plan-readiness-not-supported.png',
    'planned-workout-timed-recovery.png',
    'weekly-review-rebuild-preview.png',
    'weekly-review-progress-preview.png',
)
REQUIRED = tuple(sorted(CATALOGUE_CORRECTIONS_REQUIRED + TRAINING_REVIEW_REQUIRED + UX_REQUIRED + BUGFIX_REQUIRED + UPDATES_REQUIRED + BOULDERING_REQUIRED + DASHBOARD_REQUIRED + PLAIN_LANGUAGE_REQUIRED + LIBRARY_REFINEMENT_REQUIRED + RUNNING_REFINEMENT_DETAIL_REQUIRED + RUNNING_REFINEMENT_REQUIRED + PERMISSION_REQUIRED + MATERIAL_REQUIRED + CATALOGUE_EXPANSION_REQUIRED + STORAGE_REQUIRED + BODY_REQUIRED + RECOVERY_REQUIRED + STRENGTH_INTELLIGENCE_REQUIRED + GYM_TOOLS_REQUIRED + PROGRAMME_REVIEW_REQUIRED + PROGRAMME_SWAP_REQUIRED + REVISION_REQUIRED + TEMPLATE_REQUIRED + OTHER_REQUIRED + DREAM_REQUIRED + STRENGTH_REQUIRED + GYM_REQUIRED + PROGRAMMING_REQUIRED))
PNG_SIGNATURE = b"\x89PNG\r\n\x1a\n"
MAX_FILE_BYTES = 16 * 1024 * 1024
MAX_DECODED_BYTES = 42 * 1024 * 1024


def png_dimensions(data):
    """Bounded PNG structure/CRC/inflate checks for non-interlaced Android captures."""
    if not 57 <= len(data) <= MAX_FILE_BYTES or not data.startswith(PNG_SIGNATURE):
        raise ValueError("invalid or unbounded PNG file")
    offset = 8
    dimensions = None
    idat = bytearray()
    idat_ended = False
    saw_palette = False
    saw_end = False
    while offset < len(data):
        if offset + 12 > len(data):
            raise ValueError("truncated PNG chunk")
        length = struct.unpack_from(">I", data, offset)[0]
        kind = data[offset + 4:offset + 8]
        end = offset + 12 + length
        if end > len(data) or not all(65 <= c <= 90 or 97 <= c <= 122 for c in kind):
            raise ValueError("invalid PNG chunk")
        payload = data[offset + 8:end - 4]
        actual_crc = struct.unpack_from(">I", data, end - 4)[0]
        if zlib.crc32(kind + payload) & 0xffffffff != actual_crc:
            raise ValueError("PNG chunk checksum mismatch")
        if dimensions is None and kind != b"IHDR":
            raise ValueError("PNG must start with IHDR")
        if kind == b"IHDR":
            if dimensions is not None or length != 13:
                raise ValueError("invalid or duplicate PNG header")
            width, height, depth, colour, compression, filtering, interlace = struct.unpack(">IIBBBBB", payload)
            depths = {0: (1, 2, 4, 8, 16), 2: (8, 16), 3: (1, 2, 4, 8), 4: (8, 16), 6: (8, 16)}
            if not 320 <= width <= 1600 or not 640 <= height <= 3200:
                raise ValueError("PNG must have bounded phone-screen dimensions")
            if depth not in depths.get(colour, ()) or compression or filtering or interlace:
                raise ValueError("unsupported PNG format for Android capture")
            channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[colour]
            row_bytes = (width * channels * depth + 7) // 8
            decoded_size = height * (row_bytes + 1)
            if decoded_size > MAX_DECODED_BYTES:
                raise ValueError("PNG decoded size is unbounded")
            dimensions = (width, height)
        elif kind == b"PLTE":
            if saw_palette or idat or not 3 <= length <= 768 or length % 3:
                raise ValueError("invalid PNG palette")
            saw_palette = True
        elif kind == b"IDAT":
            if idat_ended or (colour == 3 and not saw_palette):
                raise ValueError("invalid PNG image-data order")
            idat.extend(payload)
        elif kind == b"IEND":
            if length or not idat or end != len(data):
                raise ValueError("invalid PNG end or trailing bytes")
            saw_end = True
            offset = end
            break
        elif kind[0] & 32 == 0:
            raise ValueError("unknown critical PNG chunk")
        if kind != b"IDAT" and idat:
            idat_ended = True
        offset = end
    if not saw_end:
        raise ValueError("PNG missing complete image data/end")
    try:
        decoder = zlib.decompressobj()
        pixels = decoder.decompress(idat, decoded_size + 1)
        if len(pixels) != decoded_size or not decoder.eof or decoder.unused_data or decoder.unconsumed_tail:
            raise ValueError("invalid or unbounded PNG pixel stream")
    except zlib.error as error:
        raise ValueError("corrupt PNG pixel stream") from error
    if any(pixels[row * (row_bytes + 1)] > 4 for row in range(height)):
        raise ValueError("invalid PNG scanline filter")
    return dimensions


def validate_captures(directory):
    directory = Path(directory)
    if not directory.is_dir():
        raise ValueError(f"screenshot directory does not exist: {directory}")
    dimensions = {}
    for name in REQUIRED:
        path = directory / name
        if not path.is_file() or path.is_symlink():
            raise ValueError(f"missing real capture: {name}")
        if path.stat().st_size > MAX_FILE_BYTES:
            raise ValueError(f"unbounded capture: {name}")
        try:
            dimensions[name] = png_dimensions(path.read_bytes())
        except ValueError as error:
            raise ValueError(f"{name}: {error}") from error
    return dimensions


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory", type=Path, help="actual-build PNG directory")
    args = parser.parse_args()
    try:
        dimensions = validate_captures(args.directory)
    except (OSError, ValueError) as error:
        print(f"Dream screenshot verification failed: {error}", file=sys.stderr)
        return 1
    sizes = ", ".join(f"{width}x{height}" for width, height in sorted(set(dimensions.values())))
    print(f"Canonical screenshots verified: {len(dimensions)} required, including {len(DREAM_REQUIRED)} Dream top/landmark panels; dimensions {sizes}")
    print("File integrity is not design-reference acceptance; inspect real captures separately.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
