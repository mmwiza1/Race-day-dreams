#!/usr/bin/env python3
"""Offline GitHub showcase contract. Public HTTP/download bytes are verified separately."""
from pathlib import Path
import re
import unittest
from urllib.parse import urlsplit, unquote

ROOT = Path(__file__).resolve().parents[1]
DOWNLOAD = 'https://github.com/mmwiza1/Race-day-dreams/releases/download/development/Race-Day-Dreams-latest-test.apk'
GROUPS = ('Get Started', 'Running Coach', 'Strength and Gym', 'Progress and Performance', 'Health and Recovery', 'Privacy and Data Ownership')


def validate(text, root):
    images = re.findall(r'<img\s+[^>]*src="([^"]+)"[^>]*alt="([^"]+)"[^>]*>', text)
    if len(images) != 15:
        raise ValueError('Feature showcase requires 15 real screenshots')
    if len({path for path, _ in images}) != len(images):
        raise ValueError('Showcase screenshots must be unique')
    for path, label in images:
        if not path.startswith('docs/screenshots/') or not (root / path).is_file() or len(label) < 15:
            raise ValueError('Missing screenshot or descriptive alternative')
        if f'href="{path}"' not in text:
            raise ValueError('Screenshot must link to full-resolution original')
    rows = [line for line in text.splitlines() if '<img ' in line]
    if len(rows) != 5 or any(line.count('<img ') != 3 for line in rows):
        raise ValueError('Showcase requires five three-column screenshot rows')
    for row in rows:
        cells = row.strip('|').split('|')
        if len(cells) != 3 or any('<br>' not in cell or not cell.split('<br>', 1)[1].strip() for cell in cells):
            raise ValueError('Each screenshot needs a visible caption')
    if any('width="180"' not in tag for tag in re.findall(r'<img\s+[^>]*>', text)):
        raise ValueError('Use consistent 180-pixel screenshot previews')
    for group in GROUPS:
        section = text.split('### ' + group + '\n', 1)[1].split('\n### ', 1)[0].split('\n## ', 1)[0]
        if not section.strip():
            raise ValueError('Each feature needs its description')
    coverage = (
        ('starting-path-light.png', 'home.png'),
        ('training-plan.png', 'live-refined-statistics.png'),
        ('strength-home.png', 'gym-now.png', 'strength-programme-builder.png',
         'exercise-library-refined.png', 'bouldering-home.png'),
        ('progress.png', 'progress-strength-focus.png'),
        ('training-recovery.png',),
        ('settings.png', 'storage-management.png'),
    )
    paths = {path for path, _ in images}
    if any('docs/screenshots/' + name not in paths for group in coverage for name in group):
        raise ValueError('Keep representative screenshots for every feature group')
    # One direct download after the curated showcase rather than one between every pair.
    features = text.split('## Features\n', 1)[1].split('\n## ', 1)[0]
    if DOWNLOAD not in features.rsplit('<img ', 1)[1]:
        raise ValueError('The showcase must end with a direct download')
    if DOWNLOAD not in text[:2200] or DOWNLOAD + '.sha256' not in text[:2200]:
        raise ValueError('Primary APK/checksum links must be prominent')
    if re.search(r'releases/download/development/Race-Day-Dreams-\d', text):
        raise ValueError('README must not hard-code a rolling version')
    for target in re.findall(r'(?<!!)\[[^\]]+\]\(([^)]+)\)', text):
        uri = urlsplit(target)
        if uri.scheme or target.startswith('#'):
            continue
        if not (root / unquote(uri.path)).exists():
            raise ValueError('Broken local documentation link: ' + target)
    if 'synthetic demonstration records' not in text or 'docs/screenshots)' not in text:
        raise ValueError('Fixture disclosure and full gallery link are required')


class ShowcaseTest(unittest.TestCase):
    def setUp(self):
        self.text = (ROOT / 'README.md').read_text()

    def test_readme_has_real_paths_mobile_rows_and_adjacent_downloads(self):
        validate(self.text, ROOT)

    def test_missing_image_is_rejected(self):
        with self.assertRaises(ValueError):
            validate(self.text.replace('starting-path-light.png', 'missing-image.png'), ROOT)

    def test_versioned_rolling_link_is_rejected(self):
        with self.assertRaises(ValueError):
            validate(self.text.replace(DOWNLOAD, DOWNLOAD.replace('latest-test', '0.12.3-test1')), ROOT)

    def test_missing_showcase_download_is_rejected(self):
        begin = self.text.index('### Privacy and Data Ownership')
        end = self.text.index('## Installation', begin)
        bad = self.text[:begin] + self.text[begin:end].replace(DOWNLOAD, 'https://example.org') + self.text[end:]
        with self.assertRaises(ValueError):
            validate(bad, ROOT)

    def test_feature_group_without_description_is_rejected(self):
        begin = self.text.index('### Health and Recovery')
        end = self.text.index('### Privacy and Data Ownership', begin)
        with self.assertRaises(ValueError):
            validate(self.text[:begin] + '### Health and Recovery\n\n' + self.text[end:], ROOT)

    def test_missing_caption_is_rejected(self):
        with self.assertRaises(ValueError):
            validate(self.text.replace('<br>Choose running, strength or both.', ''), ROOT)

    def test_duplicate_screenshot_is_rejected(self):
        with self.assertRaises(ValueError):
            validate(self.text.replace('dream-route-london.png', 'home.png'), ROOT)

    def test_missing_screenshot_is_rejected(self):
        with self.assertRaises(ValueError):
            validate(self.text.replace('<img ', '<removed ', 1), ROOT)

    def test_inconsistent_preview_width_is_rejected(self):
        with self.assertRaises(ValueError):
            validate(self.text.replace('width="180"', 'width="280"', 1), ROOT)

    def test_screenshot_row_without_three_columns_is_rejected(self):
        with self.assertRaises(ValueError):
            validate(self.text.replace('</a><br>', '</a>\n<br>', 1), ROOT)

    def test_stable_unsigned_ios_downloads_follow_android_link(self):
        base = DOWNLOAD.rsplit('/', 1)[0] + '/Race-Day-Dreams-latest-'
        for name in ('ios-simulator.zip', 'ios-simulator.zip.sha256', 'iphoneos-unsigned.zip',
                     'iphoneos-unsigned.zip.sha256', 'unsigned.ipa', 'unsigned.ipa.sha256', 'build-info.txt'):
            self.assertIn(base + name, self.text)
        self.assertLess(self.text.index(DOWNLOAD), self.text.index(base + 'ios-simulator.zip'))
        self.assertIn('unsigned engineering builds, not', self.text)
        self.assertNotRegex(self.text, r'Race-Day-Dreams-\d+\.\d+\.\d+-test\d+-(ios|iphoneos)')

    def test_minimum_android_matches_app_and_no_unsupported_web_features(self):
        self.assertRegex((ROOT / 'app/build.gradle').read_text(), r'minSdk\s+28')
        self.assertIn('Android 9 (API 28)', self.text)
        self.assertIn('docs/README_0_12_2_ARCHIVE.md', self.text)
        self.assertNotRegex(self.text.lower(), r'<script|<style|style=|iframe')


if __name__ == '__main__':
    unittest.main(verbosity=2)
