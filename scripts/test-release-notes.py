#!/usr/bin/env python3
"""Offline release-note validation; never calls GitHub or publishes."""
import importlib.util
import json
from pathlib import Path
import tempfile
import unittest

spec = importlib.util.spec_from_file_location(
    'release_notes', Path(__file__).with_name('release-notes.py')
)
notes = importlib.util.module_from_spec(spec)
spec.loader.exec_module(notes)


class ReleaseNotesTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        (self.root / 'app').mkdir()
        (self.root / 'docs').mkdir()
        (self.root / 'app/build.gradle').write_text(
            "versionName '0.8.1-test1'\nversionCode 10\n"
        )
        (self.root / 'docs/RELEASE_0_8_1.md').write_text(
            "# Race Day Dreams 0.8.1-test1\n\n"
            "A concise user-facing summary of this build.\n\n"
            "## What's new\nReadable features\n\n"
            "## Improvements\nRefinements\n\n## Fixes\nResolved bugs\n\n"
            "## Known limitations\nPhysical checks pending\n"
        )
        self.sha = 'a' * 40
        self.url = 'https://github.com/mmwiza1/Race-day-dreams/actions/runs/123'

    def test_the_current_release_notes_can_be_published(self):
        # The maintained notes themselves, so a missing section fails here and not while publishing.
        root = Path(__file__).resolve().parents[1]
        result = notes.render(root, self.sha, self.url, development=True, signing_certificate='b' * 64,
                              sizes={'apk': 1, 'ipa': 2, 'ipa-widgets': 3})
        self.assertIn('Latest Development Build', result)

    def test_downloads_show_real_sizes_and_the_change(self):
        version, sizes = '0.8.1-test1', {'apk': 30_000_000, 'ipa': 53_380_371, 'ipa-widgets': 54_000_000}
        for kind, size in sizes.items():
            with (self.root / notes.file_name(version, kind)).open('wb') as file:
                file.truncate(size)
        self.assertEqual(sizes, notes.prepared_sizes(self.root, version))
        listing = json.dumps({'assets': [{'name': 'Race-Day-Dreams-0.8.0-test1.apk', 'size': 29_974_647}]})
        before, previous = notes.previous_sizes(listing, json.dumps({'versionName': '0.8.0-test1'}), version)
        result = notes.render(self.root, self.sha, self.url, development=True, sizes=sizes, before=before, previous=previous)
        self.assertIn('28.6 MB (30,000,000 bytes) | +0.0 MB |', result)
        self.assertIn('50.9 MB (53,380,371 bytes) | – |', result)
        self.assertIn('iPhone with widgets (experimental)', result)
        self.assertLess(result.index('28.6 MB'), result.index('## Installation'))
        # Publishing the same version again has nothing to compare with.
        self.assertEqual((None, {}), notes.previous_sizes(listing, json.dumps({'versionName': version}), version))

    def test_permanent_release_retains_sections_and_honest_signing(self):
        result = notes.render(self.root, self.sha, self.url, tag='v0.8.1-test1')
        for text in (
            "What's new", 'Improvements', 'Fixes', 'Known limitations',
            'Download', 'Installation and first launch', 'Build information',
            'debug-signed', 'Galaxy S24', 'versionCode 10', self.sha,
        ):
            self.assertIn(text, result)
        self.assertNotIn('Latest Development Build', result)
        # Permanent tag releases stay Android-only; iOS builds are rolling development assets.
        self.assertNotIn('iphoneos-unsigned', result)

    def test_release_signed_builds_explain_in_place_updates_and_the_one_time_move(self):
        cert = 'b' * 64
        signed = notes.render(self.root, self.sha, self.url, development=True, signing_certificate=cert)
        self.assertIn('release key (certificate SHA-256 `' + cert + '`)', signed)
        self.assertIn('Settings › App updates', signed)
        self.assertIn('Complete backup (app + recordings)', signed)
        self.assertNotIn('debug-signed', signed)
        unsigned = notes.render(self.root, self.sha, self.url, development=True)
        self.assertIn('cannot be updated in place', unsigned)
        with self.assertRaises(ValueError):
            notes.render(self.root, self.sha, self.url, development=True, signing_certificate='debug')

    def test_rolling_release_is_clearly_development(self):
        self.assertIn(
            'Latest Development Build',
            notes.render(self.root, self.sha, self.url, development=True),
        )

    def test_public_sections_are_in_required_order(self):
        result = notes.render(self.root, self.sha, self.url, development=True)
        ordered = (
            '# Race Day Dreams 0.8.1-test1',
            '## Download',
            '## Installation and first launch',
            "## What's new",
            '## Improvements',
            '## Fixes',
            '## Known limitations',
            '## Build information',
        )
        positions = [result.index(section) for section in ordered]
        self.assertEqual(positions, sorted(positions))

    def test_development_notes_offer_labelled_unsigned_ios_builds_from_same_commit(self):
        result = notes.render(self.root, self.sha, self.url, development=True)
        base = '/releases/download/development/Race-Day-Dreams-0.8.1-test1'
        for suffix in ('-ios-simulator.zip', '-ios-simulator.zip.sha256', '-iphoneos-unsigned.zip',
                       '-iphoneos-unsigned.zip.sha256', '-unsigned.ipa', '-unsigned.ipa.sha256',
                       '-build-info.txt'):
            self.assertIn(base + suffix, result)
        self.assertIn('unsigned engineering builds, not installable consumer apps', result)
        self.assertIn('Published files: built from this commit in the publishing run.', result)

    def test_reused_files_name_the_commit_and_run_that_built_them(self):
        built = {'reused': True, 'build_commit': 'c' * 40, 'run_url': self.url + '9', 'unrelated_files_changed': 4}
        here = {'reused': False, 'build_commit': self.sha, 'run_url': self.url}
        record = {'release_commit': self.sha, 'android': built, 'ios': here}
        result = notes.render(self.root, self.sha, self.url, development=True, provenance=record)
        self.assertIn(f'- Commit: `{self.sha}`', result)
        self.assertIn(f"- Android files: built from commit {'c' * 40} in {self.url}9 and reused.", result)
        self.assertIn('- iPhone and simulator files: built from the release commit in the publishing run.', result)
        self.assertNotIn('Published files: built from this commit', result)
        self.assertLess(result.index('### Unsigned iOS'), result.index('## Installation and first launch'))

    def test_previews_use_existing_commit_pinned_images_and_direct_download(self):
        folder = self.root / 'docs/screenshots'
        folder.mkdir()
        for name in ('home-material-brand-light.png', 'exercise-library-refined-dark.png',
                     'running-trends-distance.png', 'training-recovery.png'):
            (folder / name).write_bytes(b'unit-test-image-path')
        result = notes.render(self.root, self.sha, self.url, development=True)
        self.assertEqual(4, result.count('<img '))
        self.assertIn('/releases/download/development/Race-Day-Dreams-0.8.1-test1.apk', result)
        self.assertIn('/' + self.sha + '/docs/screenshots/', result)
        self.assertNotIn('src="docs/', result)
        self.assertIn('synthetic demonstration records', result)
        (folder / 'training-recovery.png').unlink()
        with self.assertRaises(ValueError):
            notes.render(self.root, self.sha, self.url, development=True)

    def test_tag_mismatch_is_rejected(self):
        for tag in ('v0.8.0-test1', 'main', 'development', 'v0.8.1', 'v0.8.1-test1;false'):
            with self.subTest(tag=tag), self.assertRaises(ValueError):
                notes.render(self.root, self.sha, self.url, tag=tag)

    def test_missing_human_sections_is_rejected(self):
        (self.root / 'docs/RELEASE_0_8_1.md').write_text(
            '# Race Day Dreams 0.8.1-test1\n\nraw commit messages'
        )
        with self.assertRaises(ValueError):
            notes.render(self.root, self.sha, self.url, tag='v0.8.1-test1')

    def test_wrong_release_title_is_rejected(self):
        path = self.root / 'docs/RELEASE_0_8_1.md'
        path.write_text(path.read_text().replace('0.8.1-test1', '0.8.0-test1', 1))
        with self.assertRaises(ValueError):
            notes.render(self.root, self.sha, self.url, tag='v0.8.1-test1')

    def test_generated_sections_cannot_be_duplicated_in_maintained_notes(self):
        path = self.root / 'docs/RELEASE_0_8_1.md'
        path.write_text(path.read_text() + '\n## Download\nDuplicate\n')
        with self.assertRaises(ValueError):
            notes.render(self.root, self.sha, self.url, tag='v0.8.1-test1')

    def test_next_patch_uses_its_own_maintained_notes_and_download_name(self):
        (self.root / 'app/build.gradle').write_text(
            "versionName '0.8.2-test1'\nversionCode 11\n"
        )
        current = (
            (self.root / 'docs/RELEASE_0_8_1.md').read_text()
            .replace('0.8.1-test1', '0.8.2-test1', 1)
            .replace('Readable features', 'Premium Dream Routes patch')
        )
        (self.root / 'docs/RELEASE_0_8_2.md').write_text(current)
        result = notes.render(self.root, self.sha, self.url, tag='v0.8.2-test1')
        for text in ('Premium Dream Routes patch', 'Race-Day-Dreams-0.8.2-test1.apk', 'versionCode 11'):
            self.assertIn(text, result)
        self.assertNotIn('Readable features', result)
        self.assertNotIn('Race-Day-Dreams-0.8.1-test1.apk', result)

    def test_incomplete_identity_or_untrusted_url_is_rejected(self):
        for sha, url in (
            ('short', self.url),
            (self.sha, 'https://example.org'),
            ('a' * 40 + '\n', self.url),
        ):
            with self.subTest(sha=sha, url=url), self.assertRaises(ValueError):
                notes.render(self.root, sha, url, tag='v0.8.1-test1')


if __name__ == '__main__':
    unittest.main(verbosity=2)
