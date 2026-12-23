#!/usr/bin/env python3
"""Reused iOS evidence must be complete and must match: every doubtful case runs the suite."""
import datetime, importlib.util, unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
spec = importlib.util.spec_from_file_location('evidence', ROOT / 'scripts/ios-evidence.py')
evidence = importlib.util.module_from_spec(spec)
spec.loader.exec_module(evidence)
WORKFLOW = (ROOT / evidence.WORKFLOW).read_text()


def job(name=evidence.JOB, conclusion='success', **steps):
    results = {step: 'success' for step in evidence.TEST_STEPS}
    results.update(steps)
    return {'name': name, 'conclusion': conclusion,
            'steps': [{'name': k, 'conclusion': v} for k, v in results.items()]}


class EvidenceTest(unittest.TestCase):
    def test_documents_and_screenshots_do_not_matter(self):
        changed = ['docs/screenshots/home.png', 'docs/a/B.md', 'CONTINUE_CODEX.md', '.github/workflows/android.yml']
        self.assertEqual([], evidence.differences(changed, WORKFLOW, WORKFLOW))

    def test_every_source_build_and_test_file_matters(self):
        for path in ('iosApp/UITests/NativeShellTests.swift', 'iosApp/README.md', 'sharedUi/src/commonMain/kotlin/A.kt',
                     'sharedDomain/src/commonTest/kotlin/ATest.kt', 'app/build.gradle', 'gradle.properties',
                     'gradle/wrapper/gradle-wrapper.properties', 'scripts/retry.sh',
                     'scripts/check-ios-startup.swift', 'something-new.json'):
            self.assertEqual([path], evidence.differences(['docs/a.md', path], WORKFLOW, WORKFLOW), path)

    def test_only_the_suite_part_of_the_workflow_matters(self):
        path = [evidence.WORKFLOW]
        for before, after in (('timeout-minutes: 85', 'timeout-minutes: 90'),):
            self.assertIn(before, WORKFLOW)
            self.assertEqual([], evidence.differences(path, WORKFLOW, WORKFLOW.replace(before, after)))
        for before, after in (('runs-on: macos-26\n', 'runs-on: macos-27\n'), ('17F113', '17F999'),
                              (':sharedUi:iosSimulatorArm64Test', ':sharedUi:help')):
            self.assertIn(before, WORKFLOW)
            self.assertTrue(evidence.differences(path, WORKFLOW, WORKFLOW.replace(before, after)), before)
        self.assertTrue(evidence.differences(path, WORKFLOW, 'env:\n  A: b\n' + WORKFLOW))

    def test_when_the_suite_runs_is_not_part_of_what_it_tests(self):
        definition = evidence.suite_definition(WORKFLOW)
        self.assertNotIn('needs.ios-evidence', definition)
        for step in evidence.TEST_STEPS:
            self.assertIn(f'- name: {step}', definition)
        self.assertNotIn('Build for a physical iPhone', definition)

    def test_a_missing_job_is_an_error_not_a_match(self):
        with self.assertRaises(ValueError):
            evidence.suite_definition('jobs:\n  other:\n    runs-on: x\n')

    def test_only_a_complete_pass_counts(self):
        self.assertIsNotNone(evidence.suite_passed([job()]))
        self.assertIsNone(evidence.suite_passed([]))
        self.assertIsNone(evidence.suite_passed([job(name='android-shared')]))
        for conclusion in ('failure', 'cancelled', 'skipped', None):
            self.assertIsNone(evidence.suite_passed([job(conclusion=conclusion)]))
        for step in evidence.TEST_STEPS:
            self.assertIsNone(evidence.suite_passed([job(**{step: 'skipped'})]), step)

    def test_old_evidence_expires(self):
        now = datetime.datetime(2026, 12, 23, tzinfo=datetime.timezone.utc)
        self.assertTrue(evidence.recent('2026-12-10T00:00:00Z', now))
        self.assertFalse(evidence.recent('2026-12-01T00:00:00Z', now))


if __name__ == '__main__':
    unittest.main()
