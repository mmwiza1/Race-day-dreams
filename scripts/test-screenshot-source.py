#!/usr/bin/env python3
"""The release pictures are asked for again only when something they show has changed, and never silently left out."""
import importlib.util, os, re, shutil, subprocess, sys, tempfile, unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def load(name):
    spec = importlib.util.spec_from_file_location(name.replace('-', '_'), ROOT / 'scripts' / (name + '.py'))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


gate = load('release-gate')
source = load('screenshot-source')
WORKFLOW = (ROOT / source.WORKFLOW).read_text()


class FingerprintTest(unittest.TestCase):
    def test_every_production_file_is_covered_or_left_out_on_purpose(self):
        covered = {path.relative_to(ROOT).as_posix() for path in source.inputs()}
        modules = [module for module in (ROOT / 'app', ROOT / 'domain', *ROOT.glob('shared*')) if module.is_dir()]
        self.assertEqual(6, len(modules))
        for module in modules:
            for part in (module / 'src').iterdir():
                if part.name == 'main' or part.name.endswith('Main') or part.name == 'nativeInterop':
                    for path in part.rglob('*'):
                        name = path.relative_to(ROOT).as_posix()
                        if path.is_file() and not any(p.fullmatch(name) for p in source.NOT_SHOWN):
                            self.assertIn(name, covered)

    def test_what_the_pictures_show_counts(self):
        for path in ('app/src/main/java/org/racedaydreams/coach/New.kt', 'app/src/main/java/org/racedaydreams/newthing/A.kt',
                     'app/src/main/res/values/strings.xml', 'app/src/main/assets/a.webp', 'sharedUi/src/commonMain/kotlin/A.kt',
                     'sharedDomain/src/commonMain/kotlin/A.kt', 'app/build.gradle', *source.FILES):
            self.assertTrue(source.shown(path), path)

    def test_documents_storage_iphone_and_tests_do_not_count(self):
        for path in ('docs/a.md', 'README.md', 'CONTINUE_CODEX.md', 'docs/screenshots/home.png', 'iosApp/A.swift',
                     'sharedUi/src/iosMain/kotlin/A.kt', 'sharedStorage/src/commonMain/kotlin/A.kt', 'sharedHealth/src/androidMain/A.kt',
                     'app/src/main/java/org/racedaydreams/recording/A.kt', 'app/src/test/A.kt', 'sharedUi/src/commonTest/A.kt',
                     'scripts/screenshot-source.py', 'scripts/release-gate.py'):
            self.assertFalse(source.shown(path), path)
        self.assertEqual([], [p for p in source.inputs() if any(part.endswith('Test') for part in p.relative_to(ROOT).parts[:3])
                              and p.name != 'CoachingScreenshotTest.kt'])

    def test_only_the_android_job_of_the_workflow_counts(self):
        for edit, answer in ((('emulator-build: 16740729', 'emulator-build: 1'), [source.WORKFLOW + ' (build job)']),
                             (('python3 scripts/test-showcase.py', 'true'), [])):
            self.assertIn(edit[0], WORKFLOW)
            self.assertEqual(answer, source.touches([source.WORKFLOW], WORKFLOW, WORKFLOW.replace(*edit)))


class GateTest(unittest.TestCase):
    """The answer of the release gate, with an invented source."""
    def answer(self, changed, stale='', event='pull_request', branch='work', tip='old', complete=lambda: None, base='b' * 40):
        class Pictures:
            PICTURES, WORKFLOW, REMEDY = source.PICTURES, source.WORKFLOW, source.REMEDY
            touches = staticmethod(source.touches)
            problem = staticmethod(lambda: stale)
            fingerprint = staticmethod(lambda: 'now')
            recorded = staticmethod(lambda name: 'c' * 40)

        def git(command, *more):
            return '' if command == 'fetch' else tip + '\n' if more[0].startswith('FETCH_HEAD') else WORKFLOW
        return gate.pictures(event, changed, base, branch, git, Pictures, complete)[1:]

    UI = ['sharedUi/src/commonMain/kotlin/A.kt', 'docs/a.md']

    def test_a_change_the_pictures_do_not_show_is_never_held_up(self):
        for changed in (['docs/a.md'], ['sharedStorage/src/commonMain/A.kt'], ['iosApp/A.swift'], ['scripts/release-gate.py', source.WORKFLOW]):
            self.assertEqual('not_needed', self.answer(changed, stale='an older fault')[0], changed)

    def test_outdated_pictures_are_refused_and_named(self):
        self.assertEqual(('outdated', 'because'), self.answer(self.UI, stale='because'))
        self.assertNotIn('outdated', gate.ACCEPTED)
        self.assertIn('visible in them: a, b, c, d and 1 more', source.explain(list('abcde')))

    def test_current_pictures_or_those_this_run_added_are_accepted(self):
        self.assertEqual('passed', self.answer(self.UI)[0])
        answer, reason = self.answer(self.UI, stale='because', tip='now')
        self.assertEqual('passed', answer)
        self.assertIn('pull before you go on', reason)

    def test_main_must_hold_them_itself(self):
        self.assertEqual('outdated', self.answer(None, stale='because', event='push', tip='now', base='')[0])
        self.assertEqual('passed', self.answer(None, event='push', base='')[0])

    def test_a_missing_picture_or_an_unknown_answer_is_refused(self):
        def missing():
            raise ValueError('missing real capture: home.png')
        self.assertEqual('missing', self.answer(['docs/screenshots/home.png'], complete=missing)[0])
        self.assertEqual('outdated', self.answer(None, stale='because', base='')[0])
        self.assertIn('home.png', self.answer(self.UI, complete=missing)[1])

    def test_the_check_starts_no_phone(self):
        job = re.split(r'\n  [\w-]+:\n', WORKFLOW.split('\n  canonical-screenshots:\n', 1)[1])[0]
        for text in (job, re.split(r'\n  [\w-]+:\n', WORKFLOW.split('\n  release-gate:\n', 1)[1])[0]):
            self.assertNotRegex(text, r'emulator-runner|macos|gradlew')


class AddTest(unittest.TestCase):
    """The step that adds the pictures, run as it stands in the workflow, on a small invented repository."""
    def setUp(self):
        self.folder = Path(tempfile.mkdtemp())
        self.addCleanup(shutil.rmtree, self.folder)
        self.origin, self.work = self.folder / 'origin.git', self.folder / 'work'
        self.git('init', '-q', '--bare', str(self.origin), at=self.folder)
        self.git('init', '-q', '-b', 'work', str(self.work), at=self.folder)
        for name in (*source.FILES, source.WORKFLOW, 'scripts/screenshot-source.py', 'scripts/test-evidence.py'):
            (self.work / name).parent.mkdir(parents=True, exist_ok=True)
            shutil.copy(ROOT / name, self.work / name)
        (self.work / 'scripts/verify-dream-screenshots.py').write_text('')
        self.git('remote', 'add', 'origin', str(self.origin))
        self.tested = self.commit('app/src/main/A.kt', 'tested')

    def git(self, *arguments, at=None):
        return subprocess.run(('git', '-c', 'user.name=a', '-c', 'user.email=a@example.invalid') + arguments, cwd=at or self.work, check=True,
                              capture_output=True, text=True).stdout.strip()

    def commit(self, name, text):
        (self.work / name).parent.mkdir(parents=True, exist_ok=True)
        (self.work / name).write_text(text)
        self.git('add', '-A')
        self.git('commit', '-qm', name)
        self.git('push', '-q', 'origin', 'HEAD:work')
        return self.git('rev-parse', 'HEAD')

    def add(self):
        step = WORKFLOW.split('- name: Commit canonical captures when screenshot source changes', 1)[1].split('        run: |\n', 1)[1]
        lines = []
        for line in step.splitlines():
            if line.strip() and not line.startswith(' ' * 10):
                break
            lines.append(line[10:])
        (self.work / 'build/screenshots-api-35').mkdir(parents=True)
        (self.work / 'build/screenshots-api-35/home.png').write_text('picture')
        return subprocess.run(['bash', '-e', '-c', '\n'.join(lines)], cwd=self.work, capture_output=True, text=True, env={
            **os.environ, 'VERIFIED_HEAD': self.tested, 'CAPTURE_BRANCH': 'work', 'RUNNER_TEMP': str(self.folder)})

    def on_branch(self, name):
        return self.git('show', f'work:docs/screenshots/{name}', at=self.origin)

    def test_pictures_arrive_also_when_notes_were_pushed_meanwhile(self):
        """0.40: a notes commit moved the branch, the step ended without a word, and publishing stopped after the merge."""
        self.commit('docs/notes.md', 'notes')
        done = self.add()
        self.assertEqual(0, done.returncode, done.stderr)
        self.assertEqual('picture', self.on_branch('home.png'))
        self.assertEqual(self.tested, self.on_branch('source-commit.txt'))
        check = subprocess.run([sys.executable, 'scripts/screenshot-source.py', '--check'], cwd=self.work, capture_output=True, text=True)
        self.assertEqual(0, check.returncode, check.stdout)

    def test_pictures_of_an_older_page_are_refused_aloud(self):
        self.commit('app/src/main/A.kt', 'newer')
        done = self.add()
        self.assertEqual(1, done.returncode)
        self.assertIn('::error::The branch changed', done.stdout)
        self.assertNotIn('docs/screenshots', self.git('ls-tree', '-r', '--name-only', 'work', at=self.origin))

    def test_the_check_names_the_file_and_the_remedy(self):
        self.add()
        self.commit('sharedUi/src/commonMain/kotlin/Page.kt', 'new page')
        done = subprocess.run([sys.executable, 'scripts/screenshot-source.py', '--check'], cwd=self.work, capture_output=True, text=True)
        self.assertEqual(1, done.returncode)
        self.assertIn('visible in them: sharedUi/src/commonMain/kotlin/Page.kt', done.stdout)
        self.assertIn('What to do. No emulator', done.stdout)


if __name__ == '__main__':
    unittest.main()
