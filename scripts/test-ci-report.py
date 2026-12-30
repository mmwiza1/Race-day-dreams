#!/usr/bin/env python3
"""Each job is counted once, and the Stage 2 observation reports its own mistakes."""
import importlib.util, json, subprocess, sys, tempfile, unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
spec = importlib.util.spec_from_file_location('report', ROOT / 'scripts/ci-report.py')
report = importlib.util.module_from_spec(spec)
spec.loader.exec_module(report)
evidence = report.evidence


def job(name, start, length, conclusion='success', attempt=1, label='ubuntu-latest', run=1, runner='r', steps=()):
    return {'run_id': run, 'name': name, 'run_attempt': attempt, 'conclusion': conclusion, 'status': 'completed', 'labels': [label],
            'runner_name': runner, 'started_at': f'2026-12-20T0{start}:00:00Z', 'completed_at': f'2026-12-20T0{start}:{length:02}:00Z',
            'steps': [{'name': step, 'conclusion': 'success'} for step in steps]}


def suite_job(key, start, length, conclusion='success', **more):
    suite = evidence.SUITES[key]
    return job(suite.name, start, length, conclusion, steps=suite.steps, **more)


RUN = {'id': 1, 'path': evidence.ANDROID, 'created_at': '2026-12-20T00:00:00Z', 'html_url': 'https://run/1', 'head_sha': 'a' * 40}


class ReportTest(unittest.TestCase):
    def test_a_copy_under_a_later_attempt_is_not_counted_again(self):
        first = job('build (28)', 1, 40), job('build (36)', 1, 30, 'failure')
        second = job('build (28)', 1, 40, attempt=2), job('build (36)', 3, 20, attempt=2)
        figures = report.summary([RUN], [*first, *second])
        self.assertEqual((90, 1, 40, 1, 1), (figures['linux'], figures['copies'], figures['copied_minutes'],
                                             len(figures['failed']), len(figures['repeated'])))

    def test_macs_walks_and_jobs_without_a_machine_are_kept_apart(self):
        walk = {**RUN, 'id': 2, 'path': report.WALKS}
        jobs = [job('apple / apple-shared', 1, 50, label='macos-26'), job('ios (a)', 1, 20, run=2, label='macos-26'),
                job('apple / apple-device', 1, 15, 'cancelled', runner='')]
        figures = report.summary([RUN, walk], jobs)
        self.assertEqual((0, 50, 20), (figures['linux'], figures['mac'], figures['walks_mac']))
        self.assertEqual((0, 1), (len(figures['cancelled']), len(figures['never_started'])))
        self.assertIn('| Checks, Mac | 50 min |', report.efficiency(figures))

    def decisions(self, *changed):
        return {key: answer for key, (answer, _) in report.stage_two(list(changed)).items()}

    def test_past_changes_are_classified_as_the_history_demands(self):
        # 0.31: a widget layout looked wrong on Android 9 only. 0.33: a goal rule broke Gym Now.
        self.assertEqual('run', self.decisions('app/src/main/res/layout/widget_training.xml')['android-28'])
        goal = self.decisions('sharedDomain/src/commonMain/kotlin/org/racedaydreams/domain/strength/goal/Goal.kt')
        self.assertEqual({'host', 'compile', 'android-35', 'ios', 'ios-files'}, {k for k, a in goal.items() if a == 'run'})
        for path in ('sharedStorage/src/commonMain/kotlin/A.kt', 'app/src/main/AndroidManifest.xml', 'app/build.gradle'):
            self.assertEqual({'run'}, {a for k, a in self.decisions(path).items() if k.startswith('android')}, path)

    def test_doubt_and_a_new_version_need_everything(self):
        for changed in ([], ['newModule/A.kt'], ['app/src/main/java/A.kt', 'iosApp/Info.plist']):
            self.assertEqual({'run'}, set(self.decisions(*changed).values()))
        self.assertEqual({'skip'}, set(self.decisions('docs/a.md').values()))

    def test_a_fault_stage_two_would_have_missed_is_named(self):
        changed = ['app/src/main/java/A.kt']
        jobs = [suite_job('android-35', 1, 40), suite_job('android-28', 1, 30, 'failure'), suite_job('ios', 1, 50, label='macos-26')]
        text = report.observe(RUN, jobs, changed)
        self.assertIn('Android 28 tests failed, but Stage 2 would have answered "could wait"', text)
        self.assertIn('**80 min**', text)
        self.assertIn('50 min side by side (now), 90 min with Android 15 first', text)

    def test_jobs_after_a_failed_android_15_are_held_back(self):
        changed = ['sharedStorage/src/commonMain/kotlin/A.kt']
        jobs = [suite_job('android-35', 1, 40, 'failure'), suite_job('ios', 1, 50, label='macos-26')]
        text = report.observe(RUN, jobs, changed)
        self.assertIn('| iPhone simulator tests | passed | 50 | held back |', text)
        self.assertIn('Mistakes: none seen', text)


class InventoryTest(unittest.TestCase):
    def test_the_coverage_inventory_is_consistent_and_its_page_shows_the_same_figures(self):
        done = subprocess.run([sys.executable, str(ROOT / 'scripts/audit/coverage.py')], capture_output=True, text=True)
        self.assertEqual('', done.stderr)
        page = (ROOT / 'docs/assurance/INVENTORY.md').read_text().split('## Pages never walked', 1)[0]
        shown = [line.split('|')[2].strip() for line in page.splitlines() if line.startswith('| ') and line.split('|')[2].strip().isdigit()]
        counted = [word.strip(',:') for line in done.stdout.splitlines() for word in line.split() if word.strip(',:').isdigit()]
        self.assertEqual(counted, shown)



def load(path):
    spec = importlib.util.spec_from_file_location(Path(path).stem.replace('-', '_'), ROOT / path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


class AvoidableWorkTest(unittest.TestCase):
    def test_a_walk_needs_a_reason_and_more_than_looking(self):
        walks = load('scripts/audit/check-walks.py')
        with tempfile.TemporaryDirectory() as folder:
            (Path(folder) / 'look.txt').write_text('tab:Home\nstap:Start\nshot:home\n')
            (Path(folder) / 'use.txt').write_text('stap:Weight\ntype:20\nrelaunch\nsee:20 kg\n')
            plan = lambda name, **more: {'ios': [], 'android': [{'name': 'x', 'walks': name, **more}]}
            why = {'proves': 'A typed weight is kept after closing'}
            self.assertEqual([], walks.refusals(plan('use', **why), Path(folder)))
            self.assertEqual(1, len(walks.refusals(plan('use'), Path(folder))))
            self.assertEqual(1, len(walks.refusals(plan('look', **why), Path(folder))))
            self.assertEqual([], walks.refusals(plan('look', pictures_because='No screen test can show it', **why), Path(folder)))
            self.assertEqual([('look', 'Start')], walks.unknown(plan('look'), 'Text("Home")', Path(folder)))
        self.assertEqual([], walks.refusals(json.loads((walks.WALKS / 'plan.json').read_text())))

    def test_a_text_that_left_the_app_is_found_in_its_tests(self):
        outdated = load('scripts/outdated-tests.py').outdated
        tests = {'ATest.kt': 'onNodeWithText("Rest is over, start").click()', 'BTest.kt': 'see("Still here now")'}
        self.assertEqual([('ATest.kt', 'Rest is over')], outdated('Text("Rest is over$more")\nText("Still here now")', 'Text("Still here now")', tests))


if __name__ == '__main__':
    unittest.main()
