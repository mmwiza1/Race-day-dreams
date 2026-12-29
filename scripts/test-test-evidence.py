#!/usr/bin/env python3
"""Reused test evidence must be complete, recent, ours and matching: every doubtful case runs the job."""
import datetime, importlib.util, re, unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
spec = importlib.util.spec_from_file_location('evidence', ROOT / 'scripts/test-evidence.py')
evidence = importlib.util.module_from_spec(spec)
spec.loader.exec_module(evidence)
SUITES = evidence.SUITES
spec = importlib.util.spec_from_file_location('ios_app', ROOT / 'scripts/audit/ios_app.py')
ios_app = importlib.util.module_from_spec(spec)
spec.loader.exec_module(ios_app)
WORKFLOWS = {path: (ROOT / path).read_text() for path in (evidence.ANDROID, evidence.MULTIPLATFORM)}
NOW = datetime.datetime(2026, 12, 23, tzinfo=datetime.timezone.utc)
REPOSITORY, TESTED = 'owner/app', 'a' * 40
DEVICE = ('android-28', 'android-35', 'android-36')
PHONE = ('ios', 'ios-files')
FILES = ('ios-files', 'android-files')


def a_run(**change):
    return {'id': 1, 'head_sha': TESTED, 'html_url': 'https://run/1', 'event': 'pull_request', 'path': evidence.ANDROID,
            'repository': {'full_name': REPOSITORY}, 'head_repository': {'full_name': REPOSITORY}, **change}


def a_job(suite, steps=None, **change):
    results = {**dict.fromkeys(suite.steps, 'success'), **(steps or {})}
    return {'id': 5, 'name': suite.name, 'status': 'completed', 'conclusion': 'success', 'run_id': 1,
            'completed_at': '2026-12-22T00:00:00Z', 'steps': [{'name': k, 'conclusion': v} for k, v in results.items()], **change}


def a_git(changed=(), workflows=None):
    def git(command, *arguments):
        if command == 'show':
            commit, path = arguments[0].split(':')
            return (workflows or {}).get(path, WORKFLOWS[path]) if commit == TESTED else WORKFLOWS[path]
        return {'fetch': '', 'diff': ''.join(path + '\0' for path in changed)}[command]
    return git


class EvidenceTest(unittest.TestCase):
    def affected(self, path):
        return {key for key, suite in SUITES.items() if suite.affected_by(path)}

    def judged(self, key, changed=(), run=None, workflows=None, **job):
        suite = SUITES[key]
        return evidence.judge(suite, a_run(**(run or {})), a_job(suite, **job), REPOSITORY, NOW, a_git(changed, workflows))

    # What a change can affect

    def test_documents_and_the_deciding_scripts_affect_nothing(self):
        for path in ('docs/screenshots/home.png', 'docs/screenshots/source.sha256', 'docs/a/B.md', 'CONTINUE_CODEX.md',
                     'scripts/audit/walks/plan.json', '.github/workflows/audit-walks.yml', 'scripts/test-evidence.py',
                     'scripts/release-gate.py', 'scripts/test-ci-report.py', 'scripts/release-notes.py', '.gitignore'):
            self.assertEqual(set(), self.affected(path), path)

    def test_data_kept_under_docs_affects_the_host_tests_that_read_it(self):
        for path in ('docs/dream-route-data/tokyo-2026.json', 'docs/exercise-artwork/asset-provenance.json',
                     'docs/dream-artwork-0.8.2.json', 'docs/strength-coaching-0.25/generation-eligibility.txt'):
            self.assertTrue((ROOT / path).is_file(), path)
            self.assertEqual({'host'}, self.affected(path), path)
            self.assertFalse(any(p.fullmatch(path) for p in evidence.PAPERS), path)

    def test_shared_source_dependencies_and_unknown_files_affect_everything(self):
        for path in ('sharedUi/src/commonMain/kotlin/A.kt', 'sharedDomain/src/commonMain/kotlin/A.kt',
                     'sharedStorage/src/commonMain/kotlin/A.kt', 'app/src/main/res/drawable-nodpi/guide.webp',
                     'app/src/main/assets/third_party.md', 'app/build.gradle', 'gradle/wrapper/gradle-wrapper.properties',
                     'gradle.properties', 'settings.gradle', 'THIRD_PARTY.md', 'scripts/retry.sh', 'iosApp/Info.plist',
                     'config/android-signing-certificate.sha256', 'something-new.json', 'newModule/src/A.kt'):
            self.assertEqual(set(SUITES), self.affected(path), path)

    def test_a_file_of_one_phone_leaves_the_other_alone(self):
        for path in ('app/src/main/java/A.kt', 'app/src/androidTest/java/ATest.kt'):
            self.assertFalse(self.affected(path) & set(PHONE), path)
            self.assertLessEqual(set(DEVICE) | {'compile'}, self.affected(path), path)
        for path in ('iosApp/RaceDayDreams.swift', 'iosApp/UITests/A.swift', 'sharedUi/src/iosMain/kotlin/A.kt'):
            self.assertFalse(self.affected(path) & {*DEVICE, 'host', 'android-files'}, path)
            self.assertIn('ios', self.affected(path))
        self.assertIn('compile', self.affected('sharedUi/src/iosMain/kotlin/A.kt'))  # it type-checks iPhone code

    def test_correcting_a_test_does_not_rebuild_files_or_repeat_other_devices(self):
        self.assertEqual({'ios'}, self.affected('iosApp/UITests/NativeShellTests.swift'))
        self.assertEqual({'host'}, self.affected('sharedDomain/src/jvmTest/kotlin/ATest.kt'))
        self.assertEqual({'host', 'compile', 'ios'}, self.affected('sharedStorage/src/commonTest/kotlin/ATest.kt'))
        self.assertEqual({'host', 'compile', *DEVICE}, self.affected('app/src/androidTest/java/ATest.kt'))

    def test_every_real_file_is_classified(self):
        import subprocess
        files = subprocess.run(['git', 'ls-files'], cwd=ROOT, capture_output=True, text=True, check=True).stdout.splitlines()
        self.assertEqual([], evidence.unclassified(files))
        self.assertEqual(['newModule/src/A.kt'], evidence.unclassified(['app/build.gradle', 'newModule/src/A.kt']))

    def test_no_raw_test_output_is_committed(self):
        """In December 2026, 33 MB of raw walk output was committed by accident."""
        import re, subprocess
        raw = re.compile(r'(^|/)(walks/\d+|walk-(android|ios)-[^/]+|[^/]+\.xcresult)/|\.(log|ipa|apk|aab|hprof|tmp)$|^[^/]+\.(zip|png|txt|log)$')
        for path in ('walks/52/walk-android-six/log.txt', 't.zip', 'docs/walk-ios-six/shots/a.png', 'a/b.xcresult/Info.plist', 'docs/x.log'):
            self.assertTrue(raw.search(path), path)
        for path in ('scripts/audit/walks/plan.json', 'scripts/audit/seeds/hybrid-5-years.zip', 'docs/screenshots/a.png'):
            self.assertFalse(raw.search(path), path)
        names = subprocess.run(['git', 'ls-files', '-z'], cwd=ROOT, capture_output=True, text=True, check=True).stdout.split('\0')[:-1]
        self.assertEqual([], [n for n in names if raw.search(n)], 'raw output does not belong in the repository')
        # Larger files need a deliberate decision: raise the limit here, and say why.
        self.assertEqual([], [n for n in names if (ROOT / n).is_file() and (ROOT / n).stat().st_size > 5_000_000], 'over 5 MB')

    # The job's own definition

    def test_only_the_jobs_own_part_of_the_workflow_matters(self):
        text = WORKFLOWS[evidence.ANDROID]
        for before, after, changed in (
                ('emulator-build: 16740729', 'emulator-build: 1', {*DEVICE, 'android-files'}),
                (':sharedDomain:jvmTest', ':sharedDomain:help', {'host'}),
                ('bash scripts/check-ios-kotlin.sh', 'true', {'compile'}),
                ('name: formatting-patch', 'name: other', set()), ("needs.formatting.result == 'success' &&", '', set())):
            self.assertIn(before, text)
            other = text.replace(before, after)
            found = {key for key, suite in SUITES.items() if suite.workflow == evidence.ANDROID
                     and evidence.differences(suite, [evidence.ANDROID], text, other)}
            self.assertEqual(changed, found, before)
        text = WORKFLOWS[evidence.MULTIPLATFORM]
        for before, after, changed in (
                (':sharedUi:iosSimulatorArm64Test', ':sharedUi:help', {'ios'}), ('runs-on: macos-26-intel', 'runs-on: x', {'ios-files'}),
                ('17F113', '17F999', {'ios', 'ios-files'})):
            self.assertIn(before, text)
            found = {key for key in PHONE if evidence.differences(SUITES[key], [evidence.MULTIPLATFORM], text, text.replace(before, after))}
            self.assertEqual(changed, found, before)
        self.assertTrue(evidence.differences(SUITES['ios'], [evidence.MULTIPLATFORM], 'env:\n  A: b\n' + text, text))
        # The optimised tests read their class list from the other workflow.
        self.assertTrue(evidence.differences(SUITES['android-35'], [evidence.MULTIPLATFORM], '', ''))

    def test_every_listed_step_exists_in_its_job(self):
        for key, suite in SUITES.items():
            definition = evidence.suite_definition(suite, WORKFLOWS[suite.workflow])
            self.assertNotRegex(definition, r'\n    (if|needs): ')
            for step in suite.steps:
                self.assertIn(f'- name: {step}\n', definition, key)
        with self.assertRaises(ValueError):
            evidence.suite_definition(SUITES['ios'], 'jobs:\n  other:\n    runs-on: x\n')

    # One job's result

    def test_a_complete_pass_is_reused_although_the_rest_of_its_run_failed(self):
        for key in SUITES:
            self.assertEqual('reused', self.judged(key, ['docs/a.md'], run={'conclusion': 'failure'})[0], key)

    def test_anything_less_than_a_complete_pass_is_refused_with_its_own_reason(self):
        for conclusion, answer in (('failure', 'failed'), ('timed_out', 'failed'), ('cancelled', 'cancelled'),
                                   ('skipped', 'skipped'), ('neutral', 'failed')):
            self.assertEqual(answer, self.judged('ios', conclusion=conclusion)[0])
        self.assertEqual('missing', self.judged('ios', status='in_progress', conclusion=None)[0])
        self.assertEqual('missing', evidence.judge(SUITES['ios'], a_run(), None, REPOSITORY, NOW, a_git())[0])
        for key, suite in SUITES.items():
            for step in suite.steps:
                self.assertEqual('skipped', self.judged(key, steps={step: 'skipped'})[0], step)
                self.assertEqual('failed', self.judged(key, steps={step: 'failure'})[0], step)
            self.assertEqual('missing', evidence.job_state(suite, a_job(suite) | {'steps': []})[0])

    def test_two_jobs_of_one_name_are_not_evidence(self):
        job = a_job(SUITES['ios'])
        self.assertIsNone(evidence.one([job, job], job['name']))

    def test_old_or_future_results_expire(self):
        self.assertEqual('reused', self.judged('ios', completed_at='2026-12-10T00:00:00Z')[0])
        for finished in ('2026-12-08T00:00:00Z', '2026-12-25T00:00:00Z'):
            self.assertEqual('expired', self.judged('ios', completed_at=finished)[0])

    def test_only_our_own_pull_request_runs_count(self):
        for run in ({'head_repository': {'full_name': 'someone/fork'}}, {'head_repository': None}, {'event': 'push'},
                    {'event': 'workflow_dispatch'}, {'event': 'pull_request_target'}, {'path': '.github/workflows/other.yml'},
                    {'path': evidence.MULTIPLATFORM}, {'repository': {'full_name': 'someone/app'}}, {'head_sha': 'main'}):
            self.assertEqual('untrusted', self.judged('ios', run=run)[0], run)
        self.assertEqual('untrusted', self.judged('ios', run_id=2)[0])
        self.assertEqual('untrusted', self.judged('ios', head_sha='b' * 40)[0])

    def test_a_relevant_change_is_incompatible_and_an_unknown_one_unclassified(self):
        self.assertEqual('incompatible', self.judged('ios', ['docs/a.md', 'sharedUi/src/commonMain/kotlin/A.kt'])[0])
        self.assertEqual('unclassified', self.judged('ios', ['newModule/A.kt'])[0])
        edited = {evidence.MULTIPLATFORM: WORKFLOWS[evidence.MULTIPLATFORM].replace('17F113', '17F999')}
        self.assertEqual('incompatible', self.judged('ios', [evidence.MULTIPLATFORM], workflows=edited)[0])

    # The search

    def search(self, wanted, runs, jobs, changed=()):
        def api(path):
            if '/jobs?' in path:
                answer = jobs[int(path.split('/runs/')[1].split('/')[0])]
                if isinstance(answer, Exception):
                    raise answer
                return {'jobs': answer}
            self.assertIn('/workflows/android.yml/runs?event=pull_request', path)
            return {'workflow_runs': runs}
        return evidence.search(wanted, REPOSITORY, NOW, api, a_git(changed), lambda text: None)

    def test_results_are_collected_from_several_runs_newest_first(self):
        runs = [a_run(id=3), a_run(id=2), a_run(id=1)]
        jobs = {3: [a_job(SUITES['android-28'], run_id=3, conclusion='failure'), a_job(SUITES['ios'], run_id=3)],
                2: OSError('gone'),
                1: [a_job(SUITES['android-28']), a_job(SUITES['ios'])]}
        found = self.search(['android-28', 'ios', 'host'], runs, jobs)
        self.assertEqual({'android-28': 1, 'ios': 3}, {key: record['run'] for key, record in found.items()})
        self.assertEqual({'commit', 'run', 'job', 'finished', 'url'}, set(found['ios']))
        self.assertEqual({}, self.search(['ios'], runs, jobs, ['iosApp/RaceDayDreams.swift']))
        self.assertEqual({}, self.search(['ios'], [a_run(id=3, head_repository={'full_name': 'x/y'})], jobs))


class WalkAppTest(unittest.TestCase):
    """A walk may open the iPhone app an earlier check built. Every doubt builds a new one."""
    VERSION = ('1.2.0', '9')

    def artifact(self, commit=TESTED, kind=0x0100000C, damaged=False, **info):
        import hashlib, io, plistlib, struct, zipfile
        plist = {'CFBundleIdentifier': 'org.racedaydreams.ios', 'DTPlatformName': 'iphonesimulator', 'DTXcodeBuild': '17F113',
                 'CFBundleShortVersionString': '1.2.0', 'CFBundleVersion': '9', **info}
        app, outer = io.BytesIO(), io.BytesIO()
        with zipfile.ZipFile(app, 'w') as z:
            z.writestr('RaceDayDreams.app/Info.plist', plistlib.dumps(plist))
            z.writestr('RaceDayDreams.app/RaceDayDreams', struct.pack('>I', 0xCFFAEDFE) + struct.pack('<I', kind))
        with zipfile.ZipFile(outer, 'w') as z:
            z.writestr(ios_app.ZIP, app.getvalue() + (b'x' if damaged else b''))
            z.writestr('simulator-app.sha256', hashlib.sha256(app.getvalue()).hexdigest() + '  a.zip')
            z.writestr('source-commit.txt', commit + '\n')
        return outer.getvalue()

    def found(self, content=None, changed=(), job=None, workflows=None, listed=None):
        one = {'name': ios_app.ARTIFACT, 'id': 7, 'expired': False, 'workflow_run': {'head_sha': TESTED}}

        def api(path):
            if '/jobs?' in path:
                return {'jobs': [a_job(ios_app.APP, **(job or {}))]}
            return {'artifacts': [one] if listed is None else listed} if '/artifacts?' in path else {'workflow_runs': [a_run()]}
        run, _ = ios_app.find(REPOSITORY, self.VERSION, NOW, api, a_git(changed, workflows),
                              lambda repository, number: content or self.artifact(), lambda text: None)
        self.assertNotIn('ios-app', SUITES)
        return run

    def test_a_fitting_app_is_used_and_tests_or_documents_do_not_matter(self):
        self.assertEqual(1, self.found())
        self.assertEqual(1, self.found(changed=['docs/a.md', 'iosApp/UITests/A.swift', 'sharedUi/src/commonTest/kotlin/A.kt', 'app/src/main/java/A.kt']))

    def test_every_doubt_builds_a_new_app(self):
        for path in ('sharedUi/src/commonMain/kotlin/A.kt', 'iosApp/RaceDayDreams.swift', 'app/src/main/res/drawable-nodpi/a.webp',
                     'app/src/main/assets/a.json', 'gradle.properties', 'sharedUi/build.gradle', 'new/thing.kt'):
            self.assertIsNone(self.found(changed=[path]), path)
        for job in ({'conclusion': 'failure'}, {'conclusion': 'cancelled'}, {'completed_at': '2026-12-01T00:00:00Z'},
                    {'steps': {'Build the iOS simulator application': 'skipped'}}):
            self.assertIsNone(self.found(job=job), job)
        other = {evidence.MULTIPLATFORM: WORKFLOWS[evidence.MULTIPLATFORM].replace('17F113', '17F999')}
        self.assertIsNone(self.found(changed=[evidence.MULTIPLATFORM], workflows=other))
        self.assertIsNone(self.found(listed=[]))
        self.assertIsNone(self.found(listed=[{'name': ios_app.ARTIFACT, 'id': 7, 'expired': True, 'workflow_run': {'head_sha': TESTED}}]))
        for content in (b'not a zip', self.artifact(commit='b' * 40), self.artifact(kind=0x01000007), self.artifact(damaged=True),
                        self.artifact(DTXcodeBuild='1'), self.artifact(DTPlatformName='iphoneos'), self.artifact(CFBundleVersion='8')):
            self.assertIsNone(self.found(content))

    def test_the_mac_checks_system_and_processor(self):
        info = {'MinimumOSVersion': '16.0'}
        self.assertEqual('', ios_app.fits(info, '26.5', 'arm64', {'arm64'}))
        self.assertIn('needs iOS', ios_app.fits(info, '15.4', 'arm64', {'arm64'}))
        self.assertIn('this Mac', ios_app.fits(info, '26.5', 'arm64', {'x86_64'}))

    def test_it_is_a_choice_for_walks_and_never_evidence_for_a_release(self):
        for path in ('scripts/validation-plan.py', 'scripts/release-gate.py', 'scripts/release-artifacts.py', evidence.ANDROID, evidence.MULTIPLATFORM):
            self.assertNotIn('audit/ios_app', (ROOT / path).read_text(), path)
        walks = (ROOT / '.github/workflows/audit-walks.yml').read_text()
        self.assertNotIn('secrets.', walks)
        self.assertNotIn('write', re.search(r'\npermissions:\n(  .*\n)+', walks)[0])

    def test_every_outside_step_is_fixed_to_one_commit(self):
        for path in (ROOT / '.github/workflows').glob('*.y*ml'):
            for used in re.findall(r'uses: (.+)', path.read_text()):
                if not used.startswith('./'):
                    self.assertRegex(used, r'^[\w./-]+@[0-9a-f]{40} # v[\d.]+$', path.name)


if __name__ == '__main__':
    unittest.main()
