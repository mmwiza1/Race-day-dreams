#!/usr/bin/env python3
"""The plan starts what is needed, and the gate accepts only what really passed or is really proved."""
import contextlib, datetime, importlib.util, io, json, os, re, subprocess, sys, tempfile, unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def load(name):
    made = importlib.util.spec_from_file_location(name.replace('-', '_'), ROOT / 'scripts' / (name + '.py'))
    module = importlib.util.module_from_spec(made)
    made.loader.exec_module(module)
    return module


gate = load('release-gate')
planning, evidence = gate.planning, gate.evidence
SUITES = evidence.SUITES
NOW = datetime.datetime(2026, 12, 23, tzinfo=datetime.timezone.utc)
REPOSITORY, TESTED, MAIN = 'owner/app', 'a' * 40, 'refs/heads/main'
WORKFLOWS = {path: (ROOT / path).read_text() for path in (evidence.ANDROID, evidence.MULTIPLATFORM)}
PUBLISHER = WORKFLOWS[evidence.ANDROID]
OLD = {'commit': TESTED, 'run': 1, 'job': 5, 'finished': '2026-12-22T00:00:00Z', 'url': 'https://run/1/job/5'}


def record(name, steps=(), conclusion='success', **change):
    return {'id': 5, 'run_id': 1, 'name': name, 'status': 'completed', 'conclusion': conclusion,
            'completed_at': '2026-12-22T00:00:00Z', 'steps': [{'name': s, 'conclusion': 'success'} for s in steps], **change}


def finished(event='pull_request', **conclusions):
    """Every job of a complete run. android-35 and android-files are one job. conclusions: by check, None leaves it out."""
    jobs = {name: record(name, conclusion=conclusions.pop(name.replace('-', '_'), 'success')) for name in gate.ALWAYS.values()}
    for key in planning.required(event):
        suite = SUITES[key]
        job = jobs.setdefault(suite.name, record(suite.name))
        job['steps'] += [{'name': step, 'conclusion': 'success'} for step in suite.steps]
        if key.replace('-', '_') in conclusions:
            job['conclusion'] = conclusions[key.replace('-', '_')]
    return [job for job in jobs.values() if job['conclusion'] is not None]


class PlanTest(unittest.TestCase):
    def answers(self, event='pull_request', ref='refs/pull/1/merge', draft=False, changed=('app/src/main/java/A.kt',),
                found=(), **more):
        plan = planning.decide(event, ref, draft, list(changed), dict.fromkeys(found, OLD), **more)
        return {key: entry['answer'] for key, entry in plan.items()}, planning.outputs(plan, 9)

    def test_without_evidence_everything_runs(self):
        answers, out = self.answers()
        self.assertEqual({'run'}, set(answers.values()))
        self.assertEqual(([28, 35, 36], [28, 35, 36], True, True, True, True, 9),
                         tuple(out[k] for k in ('levels', 'test_levels', 'host', 'compile', 'ios', 'ios_files', 'pictures_run')))

    def test_only_the_job_without_evidence_runs_again(self):
        answers, out = self.answers(found=('host', 'compile', 'android-28', 'android-35', 'ios', 'ios-files'))
        self.assertEqual(['android-36'], [key for key, answer in answers.items() if answer == 'run'])
        self.assertEqual([36], out['levels'])
        self.assertEqual(1, out['pictures_run'])  # the run whose Android 15 job is being reused

    def test_documents_need_nothing_and_one_other_file_needs_everything(self):
        self.assertEqual({'not_needed'}, set(self.answers(changed=['docs/a.md', 'README.md'])[0].values()))
        self.assertEqual([], self.answers(changed=['docs/a.md'])[1]['levels'])
        for other in ('docs/dream-route-data/a.json', 'THIRD_PARTY.md', 'scripts/retry.sh', 'new/file'):
            self.assertEqual({'run'}, set(self.answers(changed=['docs/a.md', other])[0].values()), other)
        for unknown in ([], ()):
            self.assertEqual({'run'}, set(self.answers(changed=unknown)[0].values()))
        self.assertEqual({'run'}, {e['answer'] for e in planning.decide('pull_request', '', False, None, {}).values()})

    def test_a_draft_runs_only_the_quick_checks(self):
        answers, out = self.answers(draft=True)
        self.assertEqual({'host': 'run', 'compile': 'run'}, {k: a for k, a in answers.items() if a != 'later'})
        self.assertEqual([], out['levels'])

    def test_main_builds_missing_files_without_repeating_proved_tests(self):
        tests = planning.TESTS
        answers, out = self.answers('push', MAIN, changed=(), found=tests)
        self.assertEqual(['ios-files', 'android-files'], [key for key, answer in answers.items() if answer == 'run'])
        self.assertEqual(([35], [], False, True), (out['levels'], out['test_levels'], out['ios'], out['ios_files']))
        answers, out = self.answers('push', MAIN, changed=(), found=tests, promoted={'ios-files': OLD, 'android-files': OLD})
        self.assertEqual({'reused'}, set(answers.values()))
        self.assertEqual([], out['levels'])
        # Documents alone never excuse a publishing run, and test evidence never stands in for files.
        self.assertEqual({'run'}, set(self.answers('push', MAIN, changed=['docs/a.md'])[0].values()))
        self.assertEqual('run', self.answers('push', MAIN, changed=(), found=(*tests, 'ios-files'))[0]['ios-files'])

    def test_tags_and_the_owners_switch_run_everything(self):
        everything = tuple(SUITES)
        self.assertEqual({'run'}, set(self.answers('push', 'refs/tags/v1', changed=(), found=everything)[0].values()))
        self.assertEqual({'run'}, set(self.answers(changed=['docs/a.md'], found=everything, everything=True)[0].values()))

    def test_a_lookup_problem_is_never_a_match(self):
        with tempfile.TemporaryDirectory() as directory:
            environment = {**os.environ, 'GH_TOKEN': 'x', 'GITHUB_OUTPUT': directory + '/out', 'no_proxy': '', 'NO_PROXY': '',
                           'https_proxy': 'http://127.0.0.1:9', 'HTTPS_PROXY': 'http://127.0.0.1:9'}
            subprocess.run([sys.executable, str(ROOT / 'scripts/validation-plan.py'), '--repository', REPOSITORY, '--event',
                            'pull_request', '--ref', 'x', '--base', 'f' * 40, '--run', '9'], check=True, capture_output=True, env=environment)
            lines = dict(line.split('=', 1) for line in Path(directory, 'out').read_text().splitlines())
        self.assertEqual([28, 35, 36], json.loads(lines['levels']))
        self.assertEqual('true', lines['ios'])


class ToolsTest(unittest.TestCase):
    """A change to how the app is tested needs the checks that use it, and nothing else."""
    BASE = 'f' * 40

    def needed(self, *changed, edit=None):
        def git(command, name):
            commit, path = name.split(':')
            text = WORKFLOWS[path]
            return text.replace(*edit) if edit and commit == 'HEAD' else text
        if edit:
            self.assertTrue(any(edit[0] in text for text in WORKFLOWS.values()), edit[0])
        plan = planning.decide('pull_request', 'x', False, list(changed), {}, base=self.BASE, git=git)
        return {key for key, entry in plan.items() if entry['answer'] == 'run'}

    def test_tools_that_no_app_check_reads_need_none(self):
        self.assertEqual(set(), self.needed('docs/a.md', 'scripts/release-gate.py', 'scripts/test-android-gate.py', 'scripts/development-assets.py',
                                            'scripts/ci-report.py', 'scripts/audit/coverage.py', '.github/workflows/audit-walks.yml',
                                            'scripts/sign-distribution-apk.sh', '.github/workflows/signing-identity.yml'))

    def test_a_tool_needs_the_checks_that_use_it(self):
        devices = {'android-28', 'android-35', 'android-36'}
        for tool, needed in (('scripts/run-android-gate.sh', devices), ('scripts/upgrade-snapshot.py', {'android-35'}),
                             ('scripts/check-ios-kotlin.sh', {'compile', 'ios', 'ios-files'}), ('scripts/test-domain.sh', {'host'}),
                             ('scripts/retry.sh', set(planning.required('pull_request'))),
                             ('scripts/something-new.sh', set(planning.required('pull_request')))):
            self.assertEqual(needed, self.needed('docs/a.md', tool), tool)

    def test_a_workflow_needs_the_jobs_whose_own_part_changed(self):
        android, iphone = evidence.ANDROID, evidence.MULTIPLATFORM
        self.assertEqual(set(), self.needed(android, edit=('python3 scripts/test-showcase.py', 'true')))
        self.assertEqual({'host'}, self.needed(android, edit=(':sharedDomain:jvmTest', ':sharedDomain:help')))
        self.assertEqual({'android-28', 'android-35', 'android-36'}, self.needed(android, edit=('emulator-build: 16740729', 'emulator-build: 1')))
        # Android 15 takes its list of optimised tests from the iPhone workflow's file.
        self.assertEqual({'ios', 'android-35'}, self.needed(iphone, edit=(':sharedUi:iosSimulatorArm64Test', ':sharedUi:help')))
        self.assertEqual({'ios-files', 'android-35'}, self.needed(iphone, edit=('runs-on: macos-26-intel', 'runs-on: x')))

    def test_one_app_file_or_an_unknown_base_needs_everything(self):
        everything = set(planning.required('pull_request'))
        for app in ('app/src/main/java/A.kt', 'iosApp/Info.plist', 'app/build.gradle', 'config/android-signing-certificate.sha256', 'new/file'):
            self.assertEqual(everything, self.needed('scripts/release-gate.py', app), app)
        plan = planning.decide('pull_request', 'x', False, ['scripts/release-gate.py'], {})
        self.assertEqual({'run'}, {entry['answer'] for entry in plan.values()})

    def test_the_gate_works_the_answer_out_again(self):
        plan = {key: {'answer': 'not_needed', 'reason': ''} for key in planning.required('pull_request')}
        jobs = finished(**{key.replace('-', '_'): 'skipped' for key in plan})

        def refused(*changed):
            results = gate.assess('pull_request', plan, jobs, list(changed), REPOSITORY, NOW, None,
                                  lambda command, name: WORKFLOWS[name.split(':')[1]], self.BASE)
            return {title: answer for title, answer, _ in results if answer not in gate.ACCEPTED}
        self.assertEqual({}, refused('scripts/release-gate.py', 'docs/a.md'))
        self.assertEqual({SUITES[key].title: 'skipped' for key in ('android-28', 'android-35', 'android-36')}, refused('scripts/run-android-gate.sh'))
        self.assertEqual(len(plan), len(refused('scripts/release-gate.py', 'app/src/main/java/A.kt')))


class GateTest(unittest.TestCase):
    def results(self, jobs, event='pull_request', plan=None, changed=('app/src/main/java/A.kt',), since=(), run=None, job=None,
                broken=False):
        """The gate over one invented run. since: files changed after the evidence was made. run/job: changes to the evidence."""
        plan = plan if plan is not None else {key: {'answer': 'run', 'reason': ''} for key in planning.required(event)}

        def fetch(run_id, job_id):
            if broken:
                raise OSError('no answer')
            key = next(k for k, entry in plan.items() if entry.get('run') == run_id and entry.get('job') == job_id)
            suite = SUITES[key]
            return ({'id': run_id, 'head_sha': TESTED, 'html_url': 'https://run/1', 'event': 'pull_request', 'path': evidence.ANDROID,
                     'repository': {'full_name': REPOSITORY}, 'head_repository': {'full_name': REPOSITORY}, **(run or {})},
                    record(suite.name, suite.steps, id=job_id, run_id=run_id, **(job or {})))

        def git(command, *arguments):
            if command == 'show':
                return WORKFLOWS[arguments[0].split(':')[1]]
            return {'fetch': '', 'diff': ''.join(p + '\0' for p in since)}[command]
        return {title: answer for title, answer, _ in
                gate.assess(event, plan, jobs, list(changed) if changed is not None else None, REPOSITORY, NOW, fetch, git)}

    def refused(self, *arguments, **options):
        return {title: answer for title, answer in self.results(*arguments, **options).items() if answer not in gate.ACCEPTED}

    def plan(self, reused=(), event='pull_request'):
        return {key: ({'answer': 'reused', 'reason': '', **OLD, 'job': 50 + n} if key in reused else {'answer': 'run', 'reason': ''})
                for n, key in enumerate(planning.required(event))}

    # Accepted

    def test_a_clean_run_is_accepted_on_a_pull_request_and_on_main(self):
        for event in ('pull_request', 'push'):
            results = self.results(finished(event), event)
            self.assertEqual({'passed'}, set(results.values()))
            self.assertEqual(len(planning.required(event)) + len(gate.ALWAYS), len(results))

    def test_valid_evidence_is_accepted_for_the_jobs_that_did_not_run(self):
        reused = ('android-28', 'android-36', 'ios', 'ios-files')
        jobs = finished(android_28=None, android_36=None, ios=None, ios_files=None)
        results = self.results(jobs, plan=self.plan(reused), since=['docs/a.md'])
        self.assertEqual({'passed', 'reused'}, set(results.values()))
        self.assertEqual({SUITES[key].title for key in reused}, {t for t, a in results.items() if a == 'reused'})

    def test_a_document_needs_only_the_quick_jobs(self):
        plan = {key: {'answer': 'not_needed', 'reason': ''} for key in planning.required('pull_request')}
        nothing = {key.replace('-', '_'): 'skipped' for key in planning.required('pull_request')}
        self.assertEqual({}, self.refused(finished(**nothing), plan=plan, changed=['docs/a.md', 'AGENTS.md']))

    def test_main_accepts_promoted_files_and_a_rebuild_that_repeats_no_test(self):
        everything = planning.required('push')
        only_quick = [job for job in finished('push') if job['name'] in gate.ALWAYS.values()]
        self.assertEqual({}, self.refused(only_quick, 'push', self.plan(everything, 'push'), changed=None))
        rebuilt = record('build (35)', SUITES['android-files'].steps)
        rebuilt['steps'] += [{'name': step, 'conclusion': 'skipped'} for step in SUITES['android-35'].steps]
        plan = self.plan([key for key in everything if key != 'android-files'], 'push')
        self.assertEqual({}, self.refused(only_quick + [rebuilt], 'push', plan, changed=None))

    # Refused

    def test_missing_mandatory_evidence_is_refused(self):
        for key in planning.required('pull_request'):
            title = SUITES[key].title
            self.assertEqual({title: 'missing'}, self.refused(finished(**{key.replace('-', '_'): None})), key)
            forgotten = {k: entry for k, entry in self.plan().items() if k != key}
            self.assertEqual({title: 'missing'}, self.refused(finished(), plan=forgotten))
        self.assertEqual(len(planning.required('pull_request')), len(self.refused(finished(), plan={})))
        self.assertEqual({'iPhone simulator tests': 'missing'},
                         self.refused(finished(ios=None), plan=self.plan(['ios']), broken=True))

    def test_failed_and_cancelled_mandatory_tests_are_refused(self):
        for key in planning.required('pull_request'):
            for conclusion, answer in (('failure', 'failed'), ('timed_out', 'failed'), ('cancelled', 'cancelled')):
                jobs = finished(**{key.replace('-', '_'): conclusion})
                self.assertEqual({SUITES[key].title: answer}, self.refused(jobs), key)
                # Older evidence never covers a failure in this run.
                self.assertEqual({SUITES[key].title: answer}, self.refused(jobs, plan=self.plan([key])), key)
        for name in gate.ALWAYS.values():
            self.assertEqual(1, len(self.refused(finished(**{name.replace('-', '_'): 'failure'}))), name)

    def test_a_skipped_job_is_never_a_pass(self):
        for key in planning.required('pull_request'):  # GitHub itself would call every one of these a success
            self.assertEqual({SUITES[key].title: 'skipped'}, self.refused(finished(**{key.replace('-', '_'): 'skipped'})), key)

    def test_a_platform_left_out_although_shared_code_changed_is_refused(self):
        plan = self.plan()
        for key in ('ios', 'ios-files'):
            plan[key] = {'answer': 'not_needed', 'reason': 'only documents changed'}
        jobs = finished(ios='skipped', ios_files='skipped')
        for changed, answer in ((['sharedUi/src/commonMain/kotlin/A.kt'], 'skipped'), (['newModule/A.kt'], 'unclassified'), (None, 'skipped')):
            self.assertEqual({'iPhone simulator tests': answer, 'iPhone release files': answer},
                             self.refused(jobs, plan=plan, changed=changed))

    def test_a_skipped_step_inside_a_green_job_is_refused(self):
        for key in planning.required('push'):
            for step in SUITES[key].steps:
                jobs = finished('push')
                for job in jobs:
                    for entry in job['steps']:
                        if job['name'] == SUITES[key].name and entry['name'] == step:
                            entry['conclusion'] = 'skipped'
                self.assertEqual({SUITES[key].title: 'skipped'}, self.refused(jobs, 'push', changed=None), step)

    def test_incompatible_or_expired_evidence_is_refused(self):
        jobs, plan = finished(ios=None), self.plan(['ios'])
        self.assertEqual({'iPhone simulator tests': 'incompatible'},
                         self.refused(jobs, plan=plan, since=['sharedDomain/src/commonMain/kotlin/A.kt']))
        self.assertEqual({'iPhone simulator tests': 'unclassified'}, self.refused(jobs, plan=plan, since=['newModule/A.kt']))
        self.assertEqual({'iPhone simulator tests': 'expired'},
                         self.refused(jobs, plan=plan, job={'completed_at': '2026-11-01T00:00:00Z'}))

    def test_incompatible_reused_files_are_refused_before_publication(self):
        everything = planning.required('push')
        quick = [job for job in finished('push') if job['name'] in gate.ALWAYS.values()]
        refused = self.refused(quick, 'push', self.plan(everything, 'push'), changed=None, since=['app/build.gradle'])
        self.assertLessEqual({'iPhone release files', 'Android release files'}, set(refused))
        self.assertEqual({'incompatible'}, set(refused.values()))

    def test_invalid_provenance_is_refused(self):
        jobs, plan = finished(ios=None), self.plan(['ios'])
        for run in ({'head_repository': {'full_name': 'someone/fork'}}, {'event': 'workflow_dispatch'},
                    {'path': '.github/workflows/other.yml'}, {'head_sha': 'main'}):
            self.assertEqual({'iPhone simulator tests': 'untrusted'}, self.refused(jobs, plan=plan, run=run), run)
        self.assertEqual(['iPhone simulator tests'], list(self.refused(jobs, plan=plan, job={'name': 'formatting'})))
        for conclusion, answer in (('failure', 'failed'), ('skipped', 'skipped')):
            self.assertEqual({'iPhone simulator tests': answer}, self.refused(jobs, plan=plan, job={'conclusion': conclusion}))

    def test_a_database_change_needs_every_device_and_the_upgrade_rehearsal(self):
        schema = 'sharedStorage/src/commonMain/kotlin/org/racedaydreams/storage/ApplicationSchema.kt'
        self.assertTrue((ROOT / schema).is_file())
        devices = ('host', 'android-28', 'android-35', 'android-36', 'ios')
        jobs = finished(**{key.replace('-', '_'): None for key in devices})
        self.assertEqual({SUITES[key].title: 'incompatible' for key in devices},
                         self.refused(jobs, plan=self.plan(devices), changed=[schema], since=[schema]))
        # The rehearsed upgrade runs inside the Android 15 device step, and its data is needed for the signed one.
        build = PUBLISHER.split('\n  build:\n', 1)[1].split('\n  formatting:\n', 1)[0]
        step = build.split('- name: Run Android persistence and draft tests', 1)[1].split('- name:', 1)[0]
        self.assertIn('run-android-gate.sh && if [ "${{ matrix.api-level }}" = "35" ]; then RDD_UPGRADE_SEED_OUT', step)
        self.assertIn('verify-android-upgrade.sh', step)
        self.assertIn('Upload the seeded user data for the signed upgrade check', SUITES['android-files'].steps)

    def test_missing_release_files_are_refused_before_publication(self):
        for key in ('ios-files', 'android-files'):
            for step in SUITES[key].steps:
                jobs = finished('push')
                for job in jobs:
                    job['steps'] = [s for s in job['steps'] if s['name'] != step]
                self.assertEqual({SUITES[key].title: 'missing'}, self.refused(jobs, 'push', changed=None))

    def test_a_gate_that_cannot_ask_github_refuses(self):
        environment = {**os.environ, 'GH_TOKEN': 'x', 'PLAN': '{}', 'no_proxy': '', 'NO_PROXY': '',
                       'https_proxy': 'http://127.0.0.1:9', 'HTTPS_PROXY': 'http://127.0.0.1:9'}
        environment.pop('GITHUB_STEP_SUMMARY', None)
        done = subprocess.run([sys.executable, str(ROOT / 'scripts/release-gate.py'), '--repository', REPOSITORY, '--event',
                               'pull_request', '--run', '9'], capture_output=True, text=True, env=environment)
        self.assertEqual(1, done.returncode)
        self.assertIn('Refused', done.stdout)

    # The workflow around it

    def job(self, name):
        return re.split(r'\n  [\w-]+:\n', PUBLISHER.split(f'\n  {name}:\n', 1)[1])[0]

    def test_the_gate_always_runs_sees_every_job_and_holds_no_key(self):
        text = self.job('release-gate')
        self.assertIn('\n    if: always()\n', '\n' + text)
        needs = set(re.search(r'needs: \[(.*)\]', text).group(1).split(', '))
        names = set(re.findall(r'^  ([\w-]+):$', PUBLISHER.split('\njobs:\n', 1)[1], re.M))
        self.assertEqual(names - {'release-gate', 'publish-test-release'}, needs)
        self.assertNotIn('secrets.', text)
        self.assertNotIn(': write', text)
        self.assertNotIn('continue-on-error', text.split('- name: Record what Stage 2', 1)[0])

    def test_a_draft_can_never_show_a_passed_release_gate(self):
        self.assertIn("name: ${{ github.event.pull_request.draft && 'Draft checks (not a release gate)' || 'Release gate' }}",
                      self.job('release-gate'))

    def test_nothing_expensive_starts_before_the_quick_checks_pass(self):
        for name in ('build', 'apple'):
            text = self.job(name)
            self.assertIn('needs: [release-ready, formatting, host-tests, code-check]', text)
            for quick in ('release-ready', 'formatting'):
                self.assertIn(f"needs.{quick}.result == 'success'", text)
            for quick in ('host-tests', 'code-check'):
                self.assertIn(f"(needs.{quick}.result == 'success' || needs.{quick}.result == 'skipped')", text)

    def test_the_two_workflows_cannot_cancel_each_other(self):
        self.assertIn('group: kmp-${{ github.workflow }}-${{ github.ref }}-', WORKFLOWS[evidence.MULTIPLATFORM])


class RequirementsTest(unittest.TestCase):
    """0.42: a requirement that was forgotten stops the release, as C1-05 did not in 0.41."""
    BRIEF = 'Checkpoint A — Coaching\n\nA1 — First 5K\n\nA2 — Missed runs\n\nCheckpoint B — Publication\n'
    LIST = ('| ID | Requirement | State | Proof |\n| --- | --- | --- | --- |\n| A1 | First 5K | done | Test |\n'
            '| A2 | Missed runs | done | Test |\n| C1-05 | Finding | done | See A1 |\n| B1 | Publication | after the merge |  |\n')
    FINDINGS = '## C1-05. Plan stops short\n\n**Medium** · planned for 0.42\n\n| | |\n\n## C1-06. Other\n\n**Low** · planned for 0.43\n'

    def problems(self, listed=None, brief=BRIEF, findings=FINDINGS, outstanding='', name='0.42.0-test1'):
        source = load('release-requirements')
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            files = {'app/build.gradle': f"versionCode 60\nversionName '{name}'\n", source.FINDINGS: findings,
                     source.OUTSTANDING: outstanding, 'docs/a-0.42/BRIEF.md': brief,
                     'docs/a-0.42/RECONCILIATION.md': self.LIST if listed is None else listed}
            for path, text in files.items():
                if text is not None:
                    (root / path).parent.mkdir(parents=True, exist_ok=True)
                    (root / path).write_text(text)
            return source.problems(root)[0]

    def test_a_complete_list_is_accepted(self):
        self.assertEqual([], self.problems())

    def test_a_forgotten_finding_checkpoint_or_part_is_refused(self):
        self.assertIn('C1-05 is planned', self.problems(self.LIST.replace('| C1-05 | Finding | done | See A1 |\n', ''))[0])
        self.assertIn('A2 of the brief', self.problems(self.LIST.replace('| A2 | Missed runs | done | Test |\n', ''))[0])
        self.assertIn('checkpoint B', self.problems(self.LIST.replace('| B1 | Publication | after the merge |  |\n', ''))[0])
        row = '| **OUT-07** | **Short plan (C1-07).** | Medium | **0.42**, moved | Tested |\n'
        self.assertIn('OUT-07 is planned', self.problems(outstanding=row)[0])
        self.assertEqual([], self.problems(outstanding=row.replace('C1-07', 'C1-05')))

    def test_only_a_proof_or_the_owner_settles_a_requirement(self):
        def state(text):
            return self.problems(self.LIST.replace('| A2 | Missed runs | done | Test |', '| A2 | Missed runs | ' + text + ' |'))
        for refused in ('open |', 'done |', ' | Test', 'partly | nearly', 'unverified | no phone', 'deferred by the owner | later',
                        'deferred by the owner | Claude, 30 Dec 2026', 'after the merge | soon', 'Done? | Test'):
            self.assertEqual(1, len(state(refused)), refused)
        for accepted in ('deferred by the owner | Owner, 30 Dec 2026: later', 'unverified | Owner, 30 Dec 2026: needs a phone'):
            self.assertEqual([], state(accepted), accepted)

    def test_a_missing_list_brief_or_a_repeated_row_is_refused(self):
        self.assertTrue(self.problems(listed=''))
        self.assertTrue(self.problems(brief=None))
        self.assertTrue(self.problems(brief='No checkpoints'))
        self.assertTrue(self.problems(self.LIST + '| A1 | Again | done | Test |\n'))
        self.assertTrue(self.problems(name='0.43.0-test1'))
        self.assertEqual([], self.problems(name='0.41.0-test1'))

    def test_the_gate_asks_only_when_the_version_rises_and_always_on_main(self):
        class Source:
            version = staticmethod(lambda root: '0.42.0-test1')
            problems = staticmethod(lambda root: (['A2 is "open"'], 4, []))
        at = lambda name: lambda *arguments: f"versionName '{name}'"
        self.assertEqual('missing', gate.requirements('pull_request', 'b' * 40, at('0.41.0-test1'), Source)[1])
        self.assertEqual('not_needed', gate.requirements('pull_request', 'b' * 40, at('0.42.0-test1'), Source)[1])
        self.assertEqual('missing', gate.requirements('push', '', at('0.42.0-test1'), Source)[1])
        self.assertIn('requirements(arguments.event, arguments.base)', (ROOT / 'scripts/release-gate.py').read_text())


if __name__ == '__main__':
    unittest.main()
