#!/usr/bin/env python3
"""Fault tests for bounded capture validation; fixtures are not app screenshot evidence."""
import importlib.util
from pathlib import Path
import struct
import tempfile
import unittest
import zlib

SPEC = importlib.util.spec_from_file_location("dream_screenshots", Path(__file__).with_name("verify-dream-screenshots.py"))
captures = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(captures)


def chunk(kind, payload):
    return struct.pack(">I", len(payload)) + kind + payload + struct.pack(">I", zlib.crc32(kind + payload) & 0xffffffff)


def png(width=320, height=640, pixels=None):
    header = chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
    raw = pixels if pixels is not None else (b"\0" + b"\0\x44\x88\xff" * width) * height
    return captures.PNG_SIGNATURE + header + chunk(b"IDAT", zlib.compress(raw)) + chunk(b"IEND", b"")


class CaptureValidationTest(unittest.TestCase):
    def test_plain_backup_keeps_all433_existing_frames_and_requires_three_modes(self):
        expected = {f'{scene}{suffix}.png' for scene in ('settings-backup-plain', 'settings-backup-actions-plain', 'health-context-plain', 'health-measurement-plain', 'running-task-plain', 'running-target-plain') for suffix in ('', '-dark', '-large-font')}
        self.assertEqual(expected, set(captures.PLAIN_LANGUAGE_REQUIRED))
        self.assertTrue(expected.issubset(captures.REQUIRED))
        self.assertEqual(439, len(set(captures.REQUIRED) - set(captures.TRAINING_REVIEW_REQUIRED) - set(captures.DASHBOARD_REQUIRED) - set(captures.BOULDERING_REQUIRED) - set(captures.UPDATES_REQUIRED) - set(captures.BUGFIX_REQUIRED) - set(captures.UX_REQUIRED) - expected))

    def test_library_refinement_preserves_all_421_frames_and_requires_new_modes(self):
        expected = {f'{scene}{suffix}.png' for scene in ('exercise-library-refined', 'exercise-library-rows-refined', 'exercise-filters-refined', 'exercise-detail-tabs-refined') for suffix in ('', '-dark', '-large-font')}
        self.assertEqual(expected, set(captures.LIBRARY_REFINEMENT_REQUIRED))
        self.assertTrue(expected.issubset(captures.REQUIRED))
        self.assertEqual(427, len(set(captures.REQUIRED) - set(captures.TRAINING_REVIEW_REQUIRED) - set(captures.DASHBOARD_REQUIRED) - set(captures.BOULDERING_REQUIRED) - set(captures.UPDATES_REQUIRED) - set(captures.BUGFIX_REQUIRED) - set(captures.UX_REQUIRED) - set(captures.PLAIN_LANGUAGE_REQUIRED) - expected))

    def test_material_variants_extend_the_existing_capture_set(self):
        expected = {f'{scene}-material-{mode}.png' for scene in ('home','live') for mode in ('brand-light','device-light','brand-dark','device-dark','brand-large-font','device-large-font')}
        expected.update(('onboarding-material-dark.png','onboarding-material-large-font.png','home-material-wide.png','plan-material-wide.png','home-material-wide-large-font.png','plan-material-wide-large-font.png','live-material-finish-brand-large-font.png','live-material-finish-device-large-font.png'))
        self.assertEqual(expected, set(captures.MATERIAL_REQUIRED))
        self.assertEqual(365, len(set(captures.REQUIRED) - set(captures.TRAINING_REVIEW_REQUIRED) - set(captures.DASHBOARD_REQUIRED) - set(captures.BOULDERING_REQUIRED) - set(captures.UPDATES_REQUIRED) - set(captures.BUGFIX_REQUIRED) - set(captures.UX_REQUIRED) - set(captures.PLAIN_LANGUAGE_REQUIRED) - set(captures.LIBRARY_REFINEMENT_REQUIRED) - expected - set(captures.PERMISSION_REQUIRED) - set(captures.RUNNING_REFINEMENT_REQUIRED) - set(captures.RUNNING_REFINEMENT_DETAIL_REQUIRED)))
        self.assertTrue(expected.issubset(captures.REQUIRED))

    def test_native_permission_surface_requires_modes_and_large_text_actions(self):
        expected = {'permission-rationale-light.png', 'permission-rationale-dark.png', 'permission-rationale-large-font.png', 'permission-rationale-actions-large-font.png'}
        self.assertEqual(expected, set(captures.PERMISSION_REQUIRED))
        self.assertEqual(385, len(set(captures.REQUIRED) - set(captures.TRAINING_REVIEW_REQUIRED) - set(captures.DASHBOARD_REQUIRED) - set(captures.BOULDERING_REQUIRED) - set(captures.UPDATES_REQUIRED) - set(captures.BUGFIX_REQUIRED) - set(captures.UX_REQUIRED) - set(captures.PLAIN_LANGUAGE_REQUIRED) - set(captures.LIBRARY_REFINEMENT_REQUIRED) - expected - set(captures.RUNNING_REFINEMENT_REQUIRED) - set(captures.RUNNING_REFINEMENT_DETAIL_REQUIRED)))
        self.assertTrue(expected.issubset(captures.REQUIRED))

    def test_running_refinement_requires_actual_statistics_route_analytics_and_missing_states(self):
        scenes = ('live-refined-statistics', 'live-refined-route', 'live-refined-paused',
                  'running-records-refined', 'running-trends-distance', 'running-trends-pace',
                  'running-trends-time', 'running-heart-rate', 'running-heart-rate-empty',
                  'run-summary-refined', 'run-splits-refined')
        expected = {f'{scene}{suffix}.png' for scene in scenes for suffix in ('', '-dark', '-large-font')}
        expected.add('live-refined-route-empty-large-font.png')
        self.assertEqual(34, len(expected))
        self.assertEqual(expected, set(captures.RUNNING_REFINEMENT_REQUIRED))
        self.assertTrue(expected.issubset(captures.REQUIRED))
        self.assertEqual(389, len(set(captures.REQUIRED) - set(captures.TRAINING_REVIEW_REQUIRED) - set(captures.DASHBOARD_REQUIRED) - set(captures.BOULDERING_REQUIRED) - set(captures.UPDATES_REQUIRED) - set(captures.BUGFIX_REQUIRED) - set(captures.UX_REQUIRED) - set(captures.PLAIN_LANGUAGE_REQUIRED) - set(captures.LIBRARY_REFINEMENT_REQUIRED) - expected - set(captures.RUNNING_REFINEMENT_DETAIL_REQUIRED)))

    def test_narrow_clock_and_large_text_tail_captures_extend_the_complete_417_set(self):
        expected = {'live-refined-narrow-large-font.png', 'live-refined-narrow-metrics-large-font.png',
                    'running-records-third-large-font.png', 'running-heart-rate-chart-large-font.png'}
        self.assertEqual(expected, set(captures.RUNNING_REFINEMENT_DETAIL_REQUIRED))
        self.assertTrue(expected.issubset(captures.REQUIRED))
        self.assertEqual(423, len(set(captures.REQUIRED) - set(captures.TRAINING_REVIEW_REQUIRED) - set(captures.DASHBOARD_REQUIRED) - set(captures.BOULDERING_REQUIRED) - set(captures.UPDATES_REQUIRED) - set(captures.BUGFIX_REQUIRED) - set(captures.UX_REQUIRED) - set(captures.PLAIN_LANGUAGE_REQUIRED) - set(captures.LIBRARY_REFINEMENT_REQUIRED) - expected))
        self.assertEqual(389, len(set(captures.REQUIRED) - set(captures.TRAINING_REVIEW_REQUIRED) - set(captures.DASHBOARD_REQUIRED) - set(captures.BOULDERING_REQUIRED) - set(captures.UPDATES_REQUIRED) - set(captures.BUGFIX_REQUIRED) - set(captures.UX_REQUIRED) - set(captures.PLAIN_LANGUAGE_REQUIRED) - set(captures.LIBRARY_REFINEMENT_REQUIRED) - expected - set(captures.RUNNING_REFINEMENT_REQUIRED)))

    def test_catalogue_expansion_has_every_display_mode(self):
        import re
        guide_source = (Path(__file__).resolve().parent.parent / 'sharedDomain/src/commonMain/kotlin/org/racedaydreams/domain/strength/ExpandedExerciseGuides.kt').read_text()
        identities = set(re.findall(r'add\(\s*out,\s*"([^"]+)"', guide_source))
        self.assertEqual(identities, set(captures.CATALOGUE_EXPANSION_IDS))
        expected = {f'exercise-{identity}-howto{suffix}.png' for identity in identities for suffix in ('', '-dark', '-large-font')}
        expected |= {f'exercise-{identity}-howto-details-large-font.png' for identity in ('side-lying-dumbbell-external-rotation', 'back-extension-forty-five-degree', 'glute-kickback-machine')}
        self.assertEqual(expected, set(captures.CATALOGUE_EXPANSION_REQUIRED))
        self.assertTrue(expected.issubset(captures.REQUIRED))

    def test_progression_and_history_require_three_actual_modes(self):
        self.assertEqual(len(captures.PROGRAMME_REVIEW_REQUIRED), 36)
        for scene in ('progression', 'history', 'progression-details', 'progression-instructions', 'progression-weight', 'progression-controls', 'progression-context', 'progression-evidence', 'progression-unchanged', 'progression-targets', 'progression-safeguards', 'progression-evidence-actions'):
            for suffix in ('', '-dark', '-large-font'):
                self.assertIn(f'strength-programme-{scene}{suffix}.png', captures.REQUIRED)

    def test_storage_requires_real_policy_preview_and_confirmation_in_three_modes(self):
        expected={f'{scene}{suffix}.png' for scene in ('storage-management','storage-retention','storage-preview','storage-confirmation','storage-confirmation-details') for suffix in ('','-dark','-large-font')}
        self.assertEqual(expected,set(captures.STORAGE_REQUIRED))
        self.assertTrue(expected.issubset(captures.REQUIRED))

    def test_analytics_dashboards_extend_the_451_set_in_all_modes_and_empty_states(self):
        expected = {'progress-dashboard-trends.png', 'strength-dashboard-analytics.png'} | {
            f'{scene}-dashboard-{mode}.png' for scene in ('progress', 'strength')
            for mode in ('dark', 'large-font', 'empty')}
        self.assertEqual(expected, set(captures.DASHBOARD_REQUIRED))
        self.assertTrue(expected.issubset(captures.REQUIRED))
        self.assertTrue({'progress.png', 'strength.png'}.issubset(captures.REQUIRED))
        self.assertEqual(480, len(set(captures.REQUIRED) - set(captures.TRAINING_REVIEW_REQUIRED) - set(captures.UX_REQUIRED)))

    def test_ux_review_requires_scrolled_home_focus_progress_settings_and_onboarding_modes(self):
        expected = {'today-scrolled.png', 'today-more.png', 'today-strength-scrolled.png',
                    'progress-strength-focus.png', 'settings-training-open.png', 'progress-hybrid-focus.png',
                    'home-hybrid.png', 'home-hybrid-dark.png', 'home-hybrid-large-font.png',
                    'home-hybrid-same-day.png',
                    'progress-trend-time.png', 'progress-trend-pace.png',
                    'progress-trend-selected-week.png', 'progress-trend-selected-week-runs.png',
                    'progress-strength-single-week.png', 'progress-controls-large-font.png',
                    'home-next-7-days-selected.png',
                    'trends-distance-12-weeks.png', 'trends-distance-6-months.png',
                    'trends-distance-1-year.png', 'trends-pace-1-year.png',
                    'trends-heart-rate-1-year.png', 'trends-selected-week.png',
                    'trends-selected-week-runs.png', 'trends-distance-1-year-dark.png',
                    'trends-large-font.png', 'trends-chart-large-font.png',
                    'strength-progression-12-weeks.png', 'strength-progression-selected-week.png',
                    'strength-progression-1-year.png', 'strength-muscle-workload.png',
                    'strength-progression-dark.png',
                    'strength-progression-large-font.png', 'strength-chart-large-font.png',
                    'starting-path-light.png', 'starting-path-dark.png', 'starting-path-large-font.png',
                    'onboarding-material-light.png', 'onboarding-week-options-light.png'} | {
            f'onboarding-{step}-{mode}.png' for step in ('approach', 'week')
            for mode in ('light', 'dark', 'large-font')}
        self.assertEqual(expected, set(captures.UX_REQUIRED))
        self.assertTrue(expected.issubset(captures.REQUIRED))
        # Every earlier capture, including the before images of redesigned screens, stays required.
        self.assertTrue({'home.png', 'onboarding.png', 'progress.png', 'strength.png',
                         'strength-home.png', 'settings.png'}.issubset(captures.REQUIRED))
        self.assertEqual(525, len(set(captures.REQUIRED) - set(captures.TRAINING_REVIEW_REQUIRED)))

    def test_training_review_extends_the_existing_set_with_all_five_states(self):
        expected = {'plan-readiness-limited.png', 'plan-readiness-not-supported.png',
                    'planned-workout-timed-recovery.png', 'weekly-review-rebuild-preview.png',
                    'weekly-review-progress-preview.png'}
        self.assertEqual(expected, set(captures.TRAINING_REVIEW_REQUIRED))
        self.assertTrue(expected.issubset(captures.REQUIRED))
        self.assertEqual(530, len(captures.REQUIRED))

    def test_bouldering_requires_real_empty_data_session_dark_and_large_font_captures(self):
        expected = {'bouldering-empty.png', 'bouldering-home.png', 'bouldering-home-analytics.png',
                    'bouldering-session.png', 'bouldering-home-dark.png', 'bouldering-home-large-font.png'}
        self.assertEqual(expected, set(captures.BOULDERING_REQUIRED))
        self.assertTrue(expected.issubset(captures.REQUIRED))
        self.assertTrue(expected.isdisjoint(captures.DASHBOARD_REQUIRED))

    def test_catalogue_corrections_require_alias_and_rename_captures_in_all_modes(self):
        expected = {f'{scene}{suffix}.png' for scene in ('exercise-alias-search', 'exercise-thruster-renamed') for suffix in ('', '-dark', '-large-font')}
        self.assertEqual(expected, set(captures.CATALOGUE_CORRECTIONS_REQUIRED))
        self.assertTrue(expected.issubset(captures.REQUIRED))

    def test_reported_bug_cases_require_weekly_sources_and_onboarding_review_captures(self):
        expected = {'progress-weekly-run-sources.png', 'onboarding-review-distance.png',
                    'onboarding-review-actions.png'}
        self.assertEqual(expected, set(captures.BUGFIX_REQUIRED))
        self.assertTrue(expected.issubset(captures.REQUIRED))
        self.assertTrue(expected.isdisjoint(captures.UPDATES_REQUIRED))

    def test_app_updates_require_real_states_dark_and_large_font_captures(self):
        expected = {'settings-app-updates-available.png', 'settings-app-updates-available-dark.png',
                    'settings-app-updates-available-large-font.png', 'settings-app-updates-downloading.png',
                    'settings-app-updates-ready.png', 'settings-app-updates-test-build.png'}
        self.assertEqual(expected, set(captures.UPDATES_REQUIRED))
        self.assertTrue(expected.issubset(captures.REQUIRED))
        self.assertTrue(expected.isdisjoint(captures.BOULDERING_REQUIRED))

    def test_required_five_cities_and_two_accessibility_modes_have_both_panels(self):
        self.assertEqual(14, len(captures.DREAM_REQUIRED))
        self.assertEqual(77, len(captures.OTHER_REQUIRED) + len(captures.DREAM_REQUIRED))
        self.assertEqual(457, len(set(captures.REQUIRED) - set(captures.TRAINING_REVIEW_REQUIRED) - set(captures.DASHBOARD_REQUIRED) - set(captures.BOULDERING_REQUIRED) - set(captures.UPDATES_REQUIRED) - set(captures.BUGFIX_REQUIRED) - set(captures.UX_REQUIRED)))
        self.assertEqual(423, len(set(captures.REQUIRED) - set(captures.TRAINING_REVIEW_REQUIRED) - set(captures.DASHBOARD_REQUIRED) - set(captures.BOULDERING_REQUIRED) - set(captures.UPDATES_REQUIRED) - set(captures.BUGFIX_REQUIRED) - set(captures.UX_REQUIRED) - set(captures.PLAIN_LANGUAGE_REQUIRED) - set(captures.LIBRARY_REFINEMENT_REQUIRED) - set(captures.RUNNING_REFINEMENT_DETAIL_REQUIRED)))
        self.assertEqual(389, len(set(captures.REQUIRED) - set(captures.TRAINING_REVIEW_REQUIRED) - set(captures.DASHBOARD_REQUIRED) - set(captures.BOULDERING_REQUIRED) - set(captures.UPDATES_REQUIRED) - set(captures.BUGFIX_REQUIRED) - set(captures.UX_REQUIRED) - set(captures.PLAIN_LANGUAGE_REQUIRED) - set(captures.LIBRARY_REFINEMENT_REQUIRED) - set(captures.RUNNING_REFINEMENT_REQUIRED) - set(captures.RUNNING_REFINEMENT_DETAIL_REQUIRED)))
        self.assertEqual(len(captures.REQUIRED), len(set(captures.REQUIRED)))
        self.assertEqual(63, len(captures.OTHER_REQUIRED))
        for city in ("london", "berlin", "paris", "tokyo", "new-york", "dark", "large-font"):
            self.assertIn(f"dream-route-{city}.png", captures.REQUIRED)
            self.assertIn(f"dream-route-{city}-landmarks.png", captures.REQUIRED)

    def test_strength_first_home_requires_all_three_real_capture_modes(self):
        self.assertEqual({"strength-home.png", "strength-home-dark.png", "strength-home-large-font.png"},
                         set(captures.STRENGTH_REQUIRED))
        for name in captures.STRENGTH_REQUIRED:
            self.assertIn(name, captures.REQUIRED)

    def test_strength_intelligence_requires_all_three_modes_and_evidence_panels(self):
        self.assertEqual(18, len(captures.STRENGTH_INTELLIGENCE_REQUIRED))
        for name in captures.STRENGTH_INTELLIGENCE_REQUIRED:
            self.assertIn(name, captures.REQUIRED)

    def test_gym_preparation_requires_real_light_dark_and_large_views(self):
        self.assertEqual(15, len(captures.GYM_TOOLS_REQUIRED))
        for name in captures.GYM_TOOLS_REQUIRED:
            self.assertIn(name, captures.REQUIRED)

    def test_gym_now_requires_hub_builder_actuals_completion_and_accessibility_captures(self):
        self.assertEqual({"exercise-excluded.png", "gym-association-review.png", "gym-association-saved.png", "exercise-browse.png", "gym-equipment-alternatives.png", "gym-now.png", "gym-workout-builder.png", "gym-workout.png",
                          "gym-workout-saved.png", "gym-workout-dark.png", "gym-workout-large-font.png"},
                         set(captures.GYM_REQUIRED))
        for name in captures.GYM_REQUIRED:
            self.assertIn(name, captures.REQUIRED)

    def test_programme_builder_requires_real_preview_and_accessibility_captures(self):
        self.assertEqual({
            "strength-programme-builder.png", "strength-programme-builder-dark.png",
            "strength-programme-builder-large-font.png", "strength-programme-preview.png",
            "strength-programme-preview-dark.png", "strength-programme-preview-large-font.png",
            "strength-custom-exercise.png",
        }, set(captures.PROGRAMMING_REQUIRED))
        for name in captures.PROGRAMMING_REQUIRED:
            self.assertIn(name, captures.REQUIRED)

    def test_templates_require_real_configuration_dated_previews_and_accessibility(self):
        self.assertEqual(12, len(captures.TEMPLATE_REQUIRED))
        for scene in ("strength-templates", "strength-generated-preview", "strength-generated-workout", "strength-template-settings"):
            for suffix in ("", "-dark", "-large-font"):
                self.assertIn(f"{scene}{suffix}.png", captures.REQUIRED)

    def test_future_review_requires_both_real_screens_in_every_accessibility_mode(self):
        self.assertEqual(6, len(captures.REVISION_REQUIRED))
        for scene in ("strength-future-preview", "strength-future-settings"):
            for suffix in ("", "-dark", "-large-font"):
                self.assertIn(f"{scene}{suffix}.png", captures.REQUIRED)

    def test_programme_replacement_requires_real_dialog_in_all_accessibility_modes(self):
        self.assertEqual(3, len(captures.PROGRAMME_SWAP_REQUIRED))
        for suffix in ("", "-dark", "-large-font"):
            self.assertIn(f"strength-programme-alternatives{suffix}.png", captures.REQUIRED)

    def test_complete_capture_set_validates_without_requiring_equal_api_hashes(self):
        with tempfile.TemporaryDirectory() as temp:
            directory = Path(temp)
            for index, name in enumerate(captures.REQUIRED):
                (directory / name).write_bytes(png(320 + index))
            result = captures.validate_captures(directory)
            self.assertEqual(len(captures.REQUIRED), len(result))
            self.assertEqual((320 + len(captures.REQUIRED) - 1, 640), result[captures.REQUIRED[-1]])

    def test_missing_or_symlink_capture_rejected(self):
        with tempfile.TemporaryDirectory() as temp:
            directory = Path(temp)
            for name in captures.REQUIRED:
                (directory / name).write_bytes(png())
            missing = directory / captures.REQUIRED[-1]
            missing.unlink()
            with self.assertRaisesRegex(ValueError, "missing real capture"):
                captures.validate_captures(directory)
            missing.symlink_to(directory / captures.REQUIRED[0])
            with self.assertRaisesRegex(ValueError, "missing real capture"):
                captures.validate_captures(directory)

    def test_bad_signature_truncation_checksum_and_trailing_bytes_rejected(self):
        good = png()
        bad_crc = good[:40] + bytes([good[40] ^ 1]) + good[41:]
        for data in (b"", b"not png", good[:20], good[:-1], bad_crc, good + b"extra"):
            with self.subTest(size=len(data)), self.assertRaises(ValueError):
                captures.png_dimensions(data)

    def test_impossible_dimensions_and_pixel_streams_rejected(self):
        for data in (png(319), png(height=639), png(1601), png(height=3201),
                     png(pixels=b"short"), png(pixels=b"\0" * (640 * 1281 + 1)),
                     png(pixels=(b"\5" + b"\0" * 1280) * 640)):
            with self.subTest(size=len(data)), self.assertRaises(ValueError):
                captures.png_dimensions(data)

    def test_duplicate_header_or_missing_image_data_rejected(self):
        good = png()
        header = good[8:33]
        for data in (good[:33] + header + good[33:],
                     captures.PNG_SIGNATURE + header + chunk(b"IEND", b""),
                     captures.PNG_SIGNATURE + header + chunk(b"IDAT", b"invalid-zlib") + chunk(b"IEND", b"")):
            with self.subTest(size=len(data)), self.assertRaises(ValueError):
                captures.png_dimensions(data)


if __name__ == "__main__":
    unittest.main(verbosity=2)
