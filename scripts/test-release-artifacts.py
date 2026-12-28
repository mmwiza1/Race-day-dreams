#!/usr/bin/env python3
"""Only equivalent, trusted and intact release files are promoted: every doubtful case builds again."""
import contextlib, datetime, hashlib, importlib.util, io, json, os, re, shutil, subprocess, sys, tempfile, unittest, zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
spec = importlib.util.spec_from_file_location('release_artifacts', ROOT / 'scripts/release-artifacts.py')
files = importlib.util.module_from_spec(spec)
spec.loader.exec_module(files)
NOW = datetime.datetime(2026, 12, 24, tzinfo=datetime.timezone.utc)
REPOSITORY, BUILT, RELEASE = 'owner/app', 'a' * 40, 'b' * 40
RUN = 'https://github.com/owner/app/actions/runs/'
VERSION = ('0.32.0-test1', 48)
WORKFLOWS = {key: (ROOT / platform.suite.workflow).read_text() for key, platform in files.PLATFORMS.items()}
PUBLISHER = (ROOT / '.github/workflows/android.yml').read_text()


def zipped(entries):
    stream = io.BytesIO()
    with zipfile.ZipFile(stream, 'w') as archive:
        for name, data in entries.items():
            archive.writestr(name, data)
    return stream.getvalue()


def apk(commit=BUILT):
    record = 'repositories {\n  system: GIT\n  local_root_path: "$PROJECT_DIR"\n  revision: "%s"\n}\n' % commit
    return zipped({'classes.dex': b'code', files.VCS_ENTRY: record})


def ipa(widgets=False):
    app = 'Payload/RaceDayDreams.app/'
    entries = {app + 'RaceDayDreams': b'program', app + 'Info.plist': b'plist'}
    if widgets:
        entries.update({app + 'PlugIns/TrainingWidget.appex/' + n: b'w' for n in ('TrainingWidget', 'Info.plist')})
    return zipped(entries)


def contents(commit=BUILT, version=VERSION):
    """What each artifact of a good run holds."""
    def with_checks(entries):
        checks = {n + '.sha256': f'{hashlib.sha256(d).hexdigest()}  {n}\n'.encode() for n, d in entries.items()}
        return {**entries, **checks, 'source-commit.txt': commit + '\n',
                'bundle-version.txt': version[0].split('-')[0] + '\n', 'bundle-build.txt': f'{version[1]}\n'}
    return {
        files.APK: {'app-release-unsigned.apk': apk(commit)},
        'upgrade-seed-api-35': {'upgrade-seed.tar.gz': b'seed'},
        'Race-Day-Dreams-release-mapping-api-35': {'mapping.txt': b'map'},
        files.DEVICE: with_checks({'RaceDayDreams-iphoneos-unsigned.zip': b'device', 'RaceDayDreams-unsigned.ipa': ipa(),
                                   'RaceDayDreams-widgets-unsigned.ipa': ipa(True)}),
    }


def badging(name=VERSION[0], code=VERSION[1], extra=''):
    return lambda apk: f"package: name='org.racedaydreams' versionCode='{code}' versionName='{name}' platform\n{extra}"


class Case(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.directory = Path(temporary.name)

    def promote(self, key, changed=(), run=None, steps=None, job=None, artifact=None, held=None, tamper=False,
                names=None, version=VERSION, badging=badging()):
        """The whole decision over one invented run, with one thing changed at a time."""
        platform = files.PLATFORMS[key]
        entry = {'id': 7, 'head_sha': BUILT, 'html_url': RUN + '7', 'created_at': '2026-12-23T00:00:00Z',
                 'status': 'completed', 'conclusion': 'success', 'event': 'pull_request', 'path': files.evidence.ANDROID,
                 'repository': {'full_name': REPOSITORY}, 'head_repository': {'full_name': REPOSITORY}, **(run or {})}
        archives = {name: zipped(entries) for name, entries in (held or contents()).items()}
        listed = [{'id': name, 'name': name, 'expired': False, 'expires_at': '2027-03-01T00:00:00Z',
                   'digest': 'sha256:' + hashlib.sha256(archives[name]).hexdigest(),
                   'workflow_run': {'id': 7, 'head_sha': BUILT, 'repository_id': 1, 'head_repository_id': 1},
                   **(artifact or {})} for name in (names if names is not None else platform.artifacts)]

        def api(path):
            if '/jobs?' in path:
                return {'jobs': [{'id': 5, 'name': platform.suite.name, 'status': 'completed', 'conclusion': 'success', 'steps': [
                    {'name': step, 'conclusion': (steps or {}).get(step, 'success')} for step in platform.suite.steps], **(job or {})}]}
            return {'artifacts': listed} if '/artifacts?' in path else {'workflow_runs': [entry]}

        def git(command, *arguments):
            return {'fetch': '', 'diff': ''.join(path + '\0' for path in changed)}[command]

        def download(path):
            data = archives[path.split('/')[-2]]
            return data[:-1] + bytes([data[-1] ^ 1]) if tamper else data
        with contextlib.redirect_stdout(io.StringIO()) as output:
            found = files.promote(key, REPOSITORY, NOW, self.directory, version, api, git, download, badging)
        self.said = output.getvalue()
        if not found:
            self.assertEqual([], list(self.directory.iterdir()), 'a refused file was left behind')
        return found

    def refused(self, reason, key, **change):
        self.assertIsNone(self.promote(key, **change), reason)
        self.assertIn(reason, self.said)

    # Accepted

    def test_equivalent_files_are_promoted_with_their_own_commit(self):
        harmless = ['docs/screenshots/home.png', 'CONTINUE_CODEX.md', 'scripts/release-artifacts.py']
        for key, platform in files.PLATFORMS.items():
            found = self.promote(key, harmless)
            self.assertEqual((True, BUILT, RUN + '7', 5, 3), tuple(found[k] for k in (
                'reused', 'build_commit', 'run_url', 'job', 'unrelated_files_changed')))
            self.assertEqual(set(platform.artifacts), set(found['artifacts']))
            for name, expected in platform.artifacts.items():
                self.assertEqual(sorted(expected), sorted(p.name for p in (self.directory / name).iterdir()))
                shutil.rmtree(self.directory / name)

    def test_each_platform_is_decided_on_its_own(self):
        for path, rebuilt in (('app/src/main/java/A.kt', 'android'), ('app/src/androidTest/java/A.kt', None),
                              ('iosApp/App.swift', 'ios'), ('sharedUi/src/iosMain/kotlin/A.kt', 'ios')):
            for key in files.PLATFORMS:
                found = self.promote(key, [path])
                self.assertEqual(key == rebuilt, found is None, (key, path))
                for left in list(self.directory.iterdir()):
                    shutil.rmtree(left)

    # Not equivalent

    def test_any_relevant_change_builds_again(self):
        changes = {
            'source': ('sharedUi/src/commonMain/kotlin/A.kt', 'domain/src/main/java/A.java'),
            'resource': ('sharedUi/src/commonMain/composeResources/drawable/a.webp',
                         'app/src/main/res/drawable-nodpi/guide.webp', 'app/src/main/assets/third_party.md', 'THIRD_PARTY.md'),
            'dependency': ('gradle/libs.versions.toml', 'gradle/wrapper/gradle-wrapper.properties', 'build.gradle'),
            'build configuration': ('app/build.gradle', 'app/proguard-rules.pro', 'gradle.properties', 'settings.gradle',
                                    'sharedUi/build.gradle', 'scripts/retry.sh'),
            'version': ('iosApp/Info.plist',),
            'signing': ('config/android-signing-certificate.sha256', 'scripts/sign-distribution-apk.sh'),
            'publishing rules': ('scripts/development-assets.py', '.github/workflows/multiplatform.yml'),
            'unknown': ('something-new.json',),
        }
        for kind, paths in changes.items():
            for path in paths:
                for key in files.PLATFORMS:
                    with self.subTest(kind=kind, path=path, platform=key):
                        self.refused('1 relevant differences, such as ' + path, key, changed=['docs/a.md', path])

    def test_any_change_to_the_runs_own_workflow_builds_again(self):
        for key in files.PLATFORMS:
            for workflow in (files.evidence.ANDROID, files.evidence.MULTIPLATFORM):
                self.refused('relevant differences', key, changed=[workflow])

    # Not trusted

    def test_only_this_repositorys_own_finished_pull_request_run_counts(self):
        for run in ({'head_repository': {'full_name': 'someone/fork'}}, {'head_repository': None},
                    {'repository': {'full_name': 'someone/app'}}, {'path': '.github/workflows/other.yml'},
                    {'event': 'workflow_dispatch'}, {'event': 'pull_request_target'},
                    {'path': files.evidence.MULTIPLATFORM}, {'status': 'in_progress'}, {'created_at': '2026-11-01T00:00:00Z'},
                    {'head_sha': 'main'}):
            for key in files.PLATFORMS:
                self.assertIsNone(self.promote(key, run=run), run)

    def test_another_job_may_have_failed_but_not_the_one_that_built_the_files(self):
        for key in files.PLATFORMS:
            self.assertIsNotNone(self.promote(key, run={'conclusion': 'failure'}))
            for left in list(self.directory.iterdir()):
                shutil.rmtree(left)
            for job in ({'conclusion': 'failure'}, {'conclusion': 'cancelled'}, {'conclusion': 'skipped'}, {'name': 'other'}):
                self.refused('did not run in full', key, job=job)

    def test_every_listed_build_and_check_step_must_have_passed(self):
        for key, platform in files.PLATFORMS.items():
            for step in platform.suite.steps:
                for result in ('failure', 'skipped', None):
                    self.refused('did not run in full', key, steps={step: result})

    def test_an_artifact_must_belong_to_the_run_and_still_exist(self):
        origin = {'id': 7, 'head_sha': BUILT, 'repository_id': 1, 'head_repository_id': 1}
        for key, platform in files.PLATFORMS.items():
            names = list(platform.artifacts)
            for index, name in enumerate(names):
                self.refused(f'{name}: 0 copies', key, names=names[:index] + names[index + 1:])
                self.refused(f'{name}: 2 copies', key, names=names + [name])
            self.refused('expired', key, artifact={'expired': True})
            self.refused('expired', key, artifact={'expires_at': '2026-12-01T00:00:00Z'})
            self.refused('no digest', key, artifact={'digest': None})
            for wrong in ({'id': 8}, {'head_sha': RELEASE}, {'head_repository_id': 2}):
                self.refused('does not belong', key, artifact={'workflow_run': {**origin, **wrong}})

    # Not intact

    def test_changed_bytes_or_unexpected_files_build_again(self):
        for key, platform in files.PLATFORMS.items():
            self.refused('do not match the recorded digest', key, tamper=True)
            name = next(iter(platform.artifacts))
            for extra in ('extra.txt', '../outside.txt'):
                held = contents()
                held[name][extra] = b'x'
                self.refused('unexpected files', key, held=held)

    def test_the_commit_and_version_inside_the_files_must_match(self):
        self.refused('was built from', 'android', held=contents(commit=RELEASE))
        self.refused('does not match the verified build', 'ios', held=contents(commit=RELEASE))
        held = contents()
        held[files.APK]['app-release-unsigned.apk'] = zipped({'classes.dex': b'code'})
        self.refused(files.VCS_ENTRY, 'android', held=held)
        for wrong in (badging(code=47), badging(name='0.31.1-test1')):
            self.refused('The APK is not', 'android', badging=wrong)
        self.refused('debuggable', 'android', badging=badging(extra='application-debuggable\n'))
        self.refused('does not match the verified build', 'ios', held=contents(version=('0.31.1-test1', 47)))

    def test_the_widget_and_standard_iphone_files_cannot_be_swapped(self):
        held = contents()
        device = held[files.DEVICE]
        data = device['RaceDayDreams-widgets-unsigned.ipa']
        device['RaceDayDreams-unsigned.ipa'] = data
        device['RaceDayDreams-unsigned.ipa.sha256'] = hashlib.sha256(data).hexdigest() + '  RaceDayDreams-unsigned.ipa\n'
        self.refused('must have no extension', 'ios', held=held)

    # Provenance

    def test_the_ledger_keeps_both_commits(self):
        found = {'ios': self.promote('ios')}
        record = files.ledger(RELEASE, RUN + '9', found)
        self.assertEqual((RELEASE, BUILT, RELEASE),
                         (record['release_commit'], record['ios']['build_commit'], record['android']['build_commit']))
        self.assertEqual(record, files.read_ledger(json.dumps(record), RELEASE, RUN + '9'))
        built_here = files.read_ledger('', RELEASE, RUN + '9')
        self.assertFalse(built_here['android']['reused'] or built_here['ios']['reused'])
        record['android']['build_commit'] = BUILT  # claims to be built here, from another commit
        for text, commit in ((json.dumps(record), RELEASE), (json.dumps(built_here), BUILT)):
            with self.assertRaises(ValueError):
                files.read_ledger(text, commit, RUN + '9')

    def test_the_published_page_and_information_name_both_commits(self):
        record = files.ledger(RELEASE, RUN + '9', {'ios': self.promote('ios', ['docs/a.md'])})
        digests = dict.fromkeys(('android-apk',) + files.assets.IOS_KINDS, '1' * 64)
        text = files.assets.build_info(*VERSION, RELEASE, RUN + '9', digests, provenance=record)
        self.assertIn('Release commit: ' + RELEASE, text)
        self.assertIn('Android files: built from the release commit in the publishing run.', text)
        self.assertIn(f'iPhone files: built from commit {BUILT} in {RUN}7 and reused.', text)
        self.assertNotIn('All files below', text)
        with self.assertRaises(ValueError):
            files.assets.build_info(*VERSION, BUILT, RUN + '9', digests, provenance=record)

    def test_a_lookup_problem_is_never_a_match(self):
        environment = {**os.environ, 'GH_TOKEN': 'x', 'GITHUB_OUTPUT': str(self.directory / 'out'),
                       'GITHUB_STEP_SUMMARY': str(self.directory / 'summary'), 'https_proxy': 'http://127.0.0.1:9',
                       'HTTPS_PROXY': 'http://127.0.0.1:9', 'no_proxy': '', 'NO_PROXY': ''}
        subprocess.run([sys.executable, str(ROOT / 'scripts/release-artifacts.py'), '--promote', '--repository', REPOSITORY,
                        '--commit', RELEASE, '--run-url', RUN + '9', '--directory', str(self.directory / 'x')],
                       check=True, capture_output=True, env=environment)
        lines = (self.directory / 'out').read_text().splitlines()
        self.assertEqual(['android=false', 'ios=false'], lines[:2])
        self.assertEqual(files.ledger(RELEASE, RUN + '9', {}), json.loads(lines[2].removeprefix('provenance=')))

    # The workflows

    def job(self, name, workflow=PUBLISHER):
        return re.split(r'\n  [\w-]+:\n', workflow.split(f'\n  {name}:\n', 1)[1])[0]

    def test_required_steps_and_artifacts_exist_in_the_workflows(self):
        for key, platform in files.PLATFORMS.items():
            for step in platform.suite.steps:
                self.assertIn(f'- name: {step}\n', WORKFLOWS[key])
            for name, held in platform.artifacts.items():
                self.assertIn(f'name: {name}\n', WORKFLOWS[key])
                self.assertIn(f'path: build/promoted/{name}/', self.job('release-ready'))
                for file in held:
                    self.assertIn(file, WORKFLOWS[key])

    def test_pull_request_files_record_a_commit_that_can_be_found_later(self):
        for job, workflow in (('build', PUBLISHER), ('apple-device', WORKFLOWS['ios']), ('apple-shared', WORKFLOWS['ios']),
                              ('host-tests', PUBLISHER), ('code-check', PUBLISHER), ('release-gate', PUBLISHER)):
            self.assertIn('ref: ${{ github.event.pull_request.head.sha }}', self.job(job, workflow))

    def test_the_signing_key_stays_in_the_publishing_job(self):
        for path in (ROOT / '.github/workflows').glob('*.yml'):
            text = path.read_text()
            self.assertNotIn('pull_request_target', text)
            self.assertNotIn('secrets: inherit', text)
            if path.name == 'android.yml':
                before, publisher = text.split('\n  publish-test-release:', 1)
                self.assertIn("github.event_name == 'push'", publisher)
                self.assertNotIn('actions: read', publisher)  # it never reads another run
                text = before
            elif path.name == 'signing-identity.yml':
                # The owner's manual key check: started by hand, on main only, and it publishes nothing.
                self.assertIn('on:\n  workflow_dispatch:\n\npermissions:\n  contents: read\n', text)
                self.assertIn("if: github.ref == 'refs/heads/main'", text)
                continue
            self.assertNotIn('secrets.', text)
        self.assertNotIn(': write', self.job('release-ready'))

    def test_the_called_workflow_never_asks_for_more_than_it_is_given(self):
        # GitHub refuses to start the whole calling run otherwise, even when the asking job is skipped.
        def scopes(text):
            return [set(re.findall(r'^ +([\w-]+: \w+)$', block, re.M))
                    for block in re.findall(r'^ *permissions:\n((?:^ +[\w-]+: (?:read|write|none)\n)+)', text, re.M)]
        given = scopes(self.job('apple') + '\n')
        self.assertEqual(1, len(given))
        asked = scopes(WORKFLOWS['ios'])
        self.assertGreaterEqual(len(asked), 3)
        for wanted in asked:
            self.assertLessEqual(wanted, given[0])

    def test_only_main_promotes_and_publishing_checks_again_before_signing(self):
        step = self.job('release-ready').split('id: promote', 1)[1].split('- name:', 1)[0]
        self.assertIn("if: github.event_name == 'push' && github.ref == 'refs/heads/main'", step)
        publisher = self.job('publish-test-release')
        self.assertLess(publisher.index('release-artifacts.py --verify'), publisher.index('secrets.'))
        for kept in ('sign-distribution-apk.sh', 'verify-signed-upgrade.sh', '--verify-sizes', '--verify-ios', '--update-manifest'):
            self.assertIn(kept, publisher)

    def test_publishing_accepts_a_skipped_build_only_when_its_files_were_promoted(self):
        condition = ' '.join(self.job('publish-test-release').split('if: >-', 1)[1].split('runs-on', 1)[0].split())

        def publishes(build='success', android='false', ios='false', ref='refs/heads/main', event='push', cancelled=False, **jobs):
            results = dict.fromkeys(('release-ready', 'formatting', 'host-tests', 'code-check', 'apple', 'release-gate'), 'success')
            results.update({k.replace('_', '-'): v for k, v in jobs.items()}, build=build)
            text = condition.replace('needs.release-ready.outputs.android', repr(android))
            text = text.replace('needs.release-ready.outputs.ios', repr(ios))
            for job, result in results.items():
                text = text.replace(f'needs.{job}.result', repr(result))
            text = text.replace('github.event_name', repr(event)).replace('github.ref', repr(ref))
            text = text.replace('!cancelled()', str(not cancelled)).replace('&&', 'and').replace('||', 'or')
            return eval(text, {'__builtins__': {}, 'startsWith': str.startswith})
        self.assertTrue(publishes())
        self.assertTrue(publishes('skipped', 'true'))
        self.assertTrue(publishes(ref='refs/tags/v1'))
        self.assertFalse(publishes('skipped'))
        self.assertFalse(publishes('skipped', ''))
        for result in ('failure', 'cancelled'):
            self.assertFalse(publishes(result, 'true'))
        self.assertTrue(publishes('skipped', 'true', 'true', apple='skipped', host_tests='skipped', code_check='skipped'))
        self.assertFalse(publishes(apple='skipped'))
        for job in ('release_ready', 'formatting', 'host_tests', 'code_check', 'apple', 'release_gate'):
            for result in ('failure', 'cancelled'):
                self.assertFalse(publishes('skipped', 'true', 'true', **{job: result}), (job, result))
        for job in ('release_ready', 'formatting', 'release_gate'):
            self.assertFalse(publishes('skipped', 'true', 'true', **{job: 'skipped'}), job)
        self.assertFalse(publishes(event='pull_request'))
        self.assertFalse(publishes(ref='refs/heads/other'))
        self.assertFalse(publishes(cancelled=True))


if __name__ == '__main__':
    unittest.main()
