#!/usr/bin/env python3
"""Reused test evidence must be complete and must match: every doubtful case runs the suite."""
import datetime, importlib.util, unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
spec = importlib.util.spec_from_file_location('evidence', ROOT / 'scripts/test-evidence.py')
evidence = importlib.util.module_from_spec(spec)
spec.loader.exec_module(evidence)
IOS, DROID = evidence.SUITES['ios'], evidence.SUITES['android']
WORKFLOWS = {suite: (ROOT / suite.workflow).read_text() for suite in (IOS, DROID)}
NOW = datetime.datetime(2026, 12, 23, tzinfo=datetime.timezone.utc)
REPOSITORY = 'owner/app'


def jobs(suite, conclusion='success', **steps):
    """A complete pass of the suite, with some results replaced."""
    made = []
    for name, tests in suite.required.items():
        results = {step: 'success' for step in tests}
        results.update({k: v for k, v in steps.items() if k in results})
        made.append({'name': name, 'conclusion': conclusion,
                     'steps': [{'name': k, 'conclusion': v} for k, v in results.items()]})
    return made


def differs(suite, *paths, before=None, after=None):
    text = WORKFLOWS[suite]
    return evidence.differences(suite, list(paths), before or text, after or text)


class EvidenceTest(unittest.TestCase):
    def test_documents_and_screenshots_do_not_matter(self):
        for suite in (IOS, DROID):
            self.assertEqual([], differs(suite, 'docs/screenshots/home.png', 'docs/a/B.md', 'CONTINUE_CODEX.md',
                                         'scripts/audit/walks/plan.json', '.github/workflows/audit-walks.yml',
                                         'scripts/test-evidence.py', 'scripts/release-notes.py'))

    def test_source_dependencies_resources_and_test_inputs_always_matter(self):
        shared = (
            'sharedUi/src/commonMain/kotlin/A.kt',              # source
            'sharedStorage/src/commonTest/kotlin/ATest.kt',     # tests
            'gradle/libs.versions.toml', 'gradle/wrapper/gradle-wrapper.properties',  # dependencies
            'gradle.properties', 'app/build.gradle', 'sharedUi/build.gradle',         # build files
            'sharedUi/src/commonMain/composeResources/drawable/a.webp',               # resources
            'sharedDomain/src/jvmTest/resources/simulation.tsv',                      # fixtures
            'scripts/upgrade-fixture.json', 'scripts/retry.sh', 'scripts/release-notes-other.py',
            'scripts/development-assets.py', 'config/android-signing-certificate.sha256',
            'THIRD_PARTY.md', 'app/README.md', 'something-new.json',
        )
        for suite in (IOS, DROID):
            for path in shared:
                self.assertEqual([path], differs(suite, 'docs/a.md', path), path)

    def test_each_platform_ignores_only_the_other_platforms_own_files(self):
        self.assertEqual([], differs(IOS, evidence.ANDROID))
        for path in ('iosApp/UITests/NativeShellTests.swift', 'iosApp/README.md', 'sharedUi/src/iosMain/kotlin/A.kt'):
            self.assertEqual([path], differs(IOS, path))
            self.assertEqual([], differs(DROID, path))
        # The optimised tests read their class list from the other workflow.
        self.assertEqual([evidence.MULTIPLATFORM], differs(DROID, evidence.MULTIPLATFORM))

    def test_only_the_suite_part_of_the_workflow_matters(self):
        cases = {
            IOS: ((('timeout-minutes: 85', 'timeout-minutes: 90'),),
                  (('runs-on: macos-26\n    # Run', 'runs-on: macos-27\n    # Run'), ('17F113', '17F999'),
                   (':sharedUi:iosSimulatorArm64Test', ':sharedUi:help'))),
            DROID: ((('name: formatting-patch', 'name: other-patch'),),
                    (("'[28,35,36]'", "'[28,35]'"), ('emulator-build: 16740729', 'emulator-build: 1'),
                     (':sharedDomain:jvmTest', ':sharedDomain:help'), ("java-version: '17'", "java-version: '21'"))),
        }
        for suite, (harmless, relevant) in cases.items():
            text = WORKFLOWS[suite]
            for before, after in harmless:
                self.assertIn(before, text)
                self.assertEqual([], differs(suite, suite.workflow, after=text.replace(before, after)), before)
            for before, after in relevant:
                self.assertIn(before, text)
                self.assertTrue(differs(suite, suite.workflow, after=text.replace(before, after)), before)
            self.assertTrue(differs(suite, suite.workflow, before='env:\n  A: b\n' + text))

    def test_every_required_step_exists_in_the_workflow(self):
        for suite in (IOS, DROID):
            definition = evidence.suite_definition(suite, WORKFLOWS[suite])
            self.assertNotIn('\n    if: ', definition)
            for tests in suite.required.values():
                for step in tests:
                    self.assertIn(f'- name: {step}\n', definition)
        self.assertNotIn('Build for a physical iPhone', evidence.suite_definition(IOS, WORKFLOWS[IOS]))

    def test_a_missing_job_is_an_error_not_a_match(self):
        with self.assertRaises(ValueError):
            evidence.suite_definition(IOS, 'jobs:\n  other:\n    runs-on: x\n')

    def test_only_a_complete_pass_counts(self):
        for suite in (IOS, DROID):
            self.assertTrue(evidence.suite_passed(suite, jobs(suite)))
            self.assertFalse(evidence.suite_passed(suite, []))
            for conclusion in ('failure', 'cancelled', 'skipped', None):
                self.assertFalse(evidence.suite_passed(suite, jobs(suite, conclusion)))
            for missing in range(len(suite.required)):
                partial = jobs(suite)
                del partial[missing]
                self.assertFalse(evidence.suite_passed(suite, partial))
            for step in {step for tests in suite.required.values() for step in tests}:
                for result in ('skipped', 'failure', None):
                    self.assertFalse(evidence.suite_passed(suite, jobs(suite, **{step: result})), step)

    def test_old_evidence_expires(self):
        self.assertTrue(evidence.recent('2026-12-10T00:00:00Z', NOW))
        self.assertFalse(evidence.recent('2026-12-01T00:00:00Z', NOW))
        self.assertFalse(evidence.recent('2026-12-25T00:00:00Z', NOW))

    def search(self, suite, changed=(), results=None, **run):
        """The whole search over one invented pull request run."""
        entry = {'id': 1, 'head_sha': 'a' * 40, 'html_url': 'run', 'created_at': '2026-12-22T00:00:00Z',
                 'head_repository': {'full_name': REPOSITORY}, **run}

        def api(path):
            if path.endswith('jobs?per_page=100'):
                return {'jobs': jobs(suite) if results is None else results}
            self.assertIn('event=pull_request&status=success', path)
            return {'workflow_runs': [entry]}

        def git(command, *arguments):
            return {'show': WORKFLOWS[suite], 'fetch': '', 'diff': ''.join(p + '\0' for p in changed)}[command]
        return evidence.find(suite, REPOSITORY, NOW, api, git)

    def test_the_whole_search_accepts_only_matching_evidence(self):
        for suite in (IOS, DROID):
            self.assertEqual(('a' * 40, 'run'), self.search(suite, ['docs/a.md']))
            self.assertIsNone(self.search(suite, ['sharedDomain/src/commonMain/kotlin/A.kt']))
            self.assertIsNone(self.search(suite, results=jobs(suite, 'failure')))
            self.assertIsNone(self.search(suite, created_at='2026-11-01T00:00:00Z'))
            self.assertIsNone(self.search(suite, head_repository={'full_name': 'someone/fork'}))
            self.assertIsNone(self.search(suite, head_repository=None))


if __name__ == '__main__':
    unittest.main()
