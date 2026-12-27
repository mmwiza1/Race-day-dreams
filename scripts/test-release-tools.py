#!/usr/bin/env python3
"""Offline tests for the version tool, download retries and the signed upgrade's start check."""
import importlib.util
import os
from pathlib import Path
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]
spec = importlib.util.spec_from_file_location('app_version', ROOT / 'scripts/app-version.py')
version = importlib.util.module_from_spec(spec)
spec.loader.exec_module(version)

ADB = '''#!/bin/sh
case "$*" in
    *initial_dashboard_load*) cat "$0.started" 2>/dev/null ;;
    *"am start"*) echo "Status: $RDD_START"; [ "$RDD_LOADS" = no ] || echo x >> "$0.started" ;;
    *"dumpsys window"*) [ "$RDD_SHOWN" = no ] || echo "mCurrentFocus=Window{1 u0 org.racedaydreams/.Main}" ;;
    *pidof*) [ "$RDD_ALIVE" = no ] && exit 1; echo 42 ;;
    *"-b crash"*) [ "$RDD_CRASH" = yes ] && echo "Process: org.racedaydreams, PID: 42" ;;
esac
exit 0
'''


class ReleaseToolsTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)

    def test_one_version_reaches_every_source(self):
        for path in ('app/build.gradle', 'iosApp/Info.plist'):
            (self.root / path).parent.mkdir(parents=True)
            (self.root / path).write_text((ROOT / path).read_text())
        (self.root / 'docs').mkdir()
        (self.root / '.github/workflows').mkdir(parents=True)
        version.write(self.root, '9.8.7-test6', 543)
        self.assertEqual(('9.8.7-test6', 543), version.read(self.root))
        self.assertEqual(1, len(version.problems(self.root)))
        (self.root / 'docs/RELEASE_9_8_7.md').write_text('# Race Day Dreams 9.8.7-test6\n')
        self.assertEqual([], version.problems(self.root))
        (self.root / '.github/workflows/a.yml').write_text('name: app-9.8.7-test6')
        self.assertEqual(1, len(version.problems(self.root)))
        plist = self.root / 'iosApp/Info.plist'
        plist.write_text(plist.read_text().replace('>543<', '>542<'))
        self.assertEqual(2, len(version.problems(self.root)))
        with self.assertRaises(ValueError):
            version.write(self.root, '9.8.7', 544)

    def test_only_downloads_are_retried_and_a_lasting_failure_stays_one(self):
        count = self.root / 'count'
        script = f'echo x >> "{count}"; [ "$(wc -l < "{count}")" -ge "$1" ]'

        def run(needed):
            count.unlink(missing_ok=True)
            result = subprocess.run(['sh', str(ROOT / 'scripts/retry.sh'), '3', 'sh', '-c', script, 'x', str(needed)],
                                    env=dict(os.environ, RDD_RETRY_SECONDS='0'), capture_output=True)
            return result.returncode, len(count.read_text().splitlines())
        self.assertEqual((0, 1), run(1))
        self.assertEqual((0, 3), run(3))
        code, tries = run(9)
        self.assertNotEqual(0, code)
        self.assertEqual(3, tries)
        for workflow in (ROOT / '.github/workflows').glob('*.yml'):
            for line in workflow.read_text().splitlines():
                if 'retry.sh' in line:
                    self.assertRegex(line, r'retry\.sh 3 (sdkmanager |\./gradlew --version$)')

    def test_a_slow_start_passes_only_if_the_app_really_appears(self):
        text = (ROOT / 'scripts/verify-signed-upgrade.sh').read_text()
        launch = text[text.index('loads() {'):text.index('\npull() {')]
        adb = self.root / 'adb'
        adb.write_text(ADB)
        adb.chmod(0o755)
        (self.root / 'check.sh').write_text(
            'set -eu\npkg=org.racedaydreams\ndata=/data\nactivity=$pkg/.Main\nwork=$1\n'
            'fail() { echo "FAILED: $*" >&2; exit 1; }\n' + launch + '\nlaunch app $2\n')

        def run(start='ok', shown='yes', alive='yes', crash='no', loads='yes', seeded=''):
            env = dict(os.environ, PATH=f'{self.root}:{os.environ["PATH"]}', RDD_WINDOW_SECONDS='2',
                       RDD_START=start, RDD_SHOWN=shown, RDD_ALIVE=alive, RDD_CRASH=crash, RDD_LOADS=loads)
            return subprocess.run(['sh', str(self.root / 'check.sh'), str(self.root), seeded], env=env,
                                  capture_output=True, text=True, timeout=20).returncode
        self.assertEqual(0, run())
        self.assertEqual(0, run(start='timeout'))
        self.assertEqual(0, run(seeded='seeded'))
        self.assertNotEqual(0, run(seeded='seeded', loads='no'))
        for bad in (dict(start='timeout', shown='no'), dict(start='timeout', crash='yes'),
                    dict(start='timeout', alive='no'), dict(start='error'), dict(crash='yes'), dict(shown='no')):
            with self.subTest(**bad):
                self.assertNotEqual(0, run(**bad))


if __name__ == '__main__':
    unittest.main(verbosity=2)
