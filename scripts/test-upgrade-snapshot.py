#!/usr/bin/env python3
"""Offline tests for scripts/upgrade-snapshot.py (the signed upgrade check's data comparison)."""
import importlib.util
import json
import re
import sqlite3
import tempfile
import unittest
from pathlib import Path

SCRIPTS = Path(__file__).parent


def load(name):
    spec = importlib.util.spec_from_file_location(name.replace('-', '_'), SCRIPTS / f'{name}.py')
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


snapshot = load('upgrade-snapshot')
schema = load('test-schema')

PREFS = """<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <string name="units">{units}</string>
    <boolean name="reminders" value="true" />
    {extra}
</map>
"""


class UpgradeSnapshotTest(unittest.TestCase):
    def setUp(self):
        self.work = tempfile.TemporaryDirectory()
        self.root = Path(self.work.name)

    def tearDown(self):
        self.work.cleanup()

    def device(self, name, rows, units='metric', extra='', violate=False, events=(), widget='{}'):
        directory = self.root / name
        (directory / 'databases').mkdir(parents=True)
        (directory / 'shared_prefs').mkdir()
        db = sqlite3.connect(directory / 'databases' / 'coach.db')
        db.execute('PRAGMA foreign_keys = OFF')
        db.execute('CREATE TABLE plans (id TEXT PRIMARY KEY, name TEXT)')
        db.execute('CREATE TABLE runs (id TEXT PRIMARY KEY, plan TEXT REFERENCES plans(id), km REAL)')
        db.execute("INSERT INTO plans VALUES ('p1', 'Upgrade Half')")
        for row in rows:
            db.execute('INSERT INTO runs VALUES (?, ?, ?)', row)
        if violate:
            db.execute("INSERT INTO runs VALUES ('orphan', 'missing', 1.0)")
        db.commit()
        db.close()
        (directory / 'shared_prefs' / 'settings.xml').write_text(
            PREFS.format(units=units, extra=extra)
        )
        (directory / 'no_backup' / 'diagnostics').mkdir(parents=True)
        (directory / 'no_backup' / 'diagnostics' / 'events.jsonl').write_text('\n'.join(events))
        (directory / 'no_backup' / 'training-widget.json').write_text(widget)
        output = self.root / f'{name}.json'
        snapshot.snapshot(directory, output)
        return output

    def database(self, name, *statements, version=20):
        directory = self.root / name / 'databases'
        directory.mkdir(parents=True)
        db = sqlite3.connect(directory / 'coach.db')
        for statement in statements:
            db.execute(statement)
        db.execute(f'PRAGMA user_version = {version}')
        db.commit()
        db.close()
        return self.root / name

    GOAL = 'CREATE TABLE race_goal (user_id INTEGER PRIMARY KEY, race_date TEXT)'
    SEASON = 'CREATE TABLE season_races (id TEXT PRIMARY KEY, race_date TEXT)'

    def test_a_newer_seed_becomes_data_the_published_app_could_have_written(self):
        seed = self.database(
            'seed', self.GOAL, self.SEASON, 'CREATE INDEX season_date ON season_races(race_date)',
            "INSERT INTO race_goal VALUES (1, '2027-02-10')",
            "INSERT INTO season_races VALUES ('a', '2027-02-10')", version=21,
        )
        published = self.database('published', self.GOAL)
        snapshot.match_schema(seed, published)
        db = sqlite3.connect(seed / 'databases' / 'coach.db')
        self.assertEqual(20, db.execute('PRAGMA user_version').fetchone()[0])
        self.assertEqual([('race_goal',)], db.execute('SELECT name FROM sqlite_master').fetchall())
        self.assertEqual([(1, '2027-02-10')], db.execute('SELECT * FROM race_goal').fetchall())
        db.close()

    def test_a_changed_shared_table_is_refused(self):
        published = self.database('published', self.GOAL)
        changes = {
            'type': self.GOAL.replace('race_date TEXT', 'race_date BLOB'),
            'renamed': self.GOAL.replace('race_date', 'day'),
            'middle': self.GOAL.replace('race_date', 'extra TEXT, race_date'),
            'removed': 'CREATE TABLE race_goal (user_id INTEGER PRIMARY KEY)',
        }
        for name, statement in changes.items():
            with self.subTest(name), self.assertRaises(SystemExit):
                snapshot.match_schema(self.database(name, statement, version=21), published)

    def test_a_table_that_gained_a_column_is_rebuilt_as_published(self):
        index = "CREATE UNIQUE INDEX one_a_day ON season_races(race_date) WHERE id <> 'a  b'"
        published = self.database('published', self.SEASON, index)
        seed = self.database(
            'seed', self.SEASON.replace('race_date TEXT', 'race_date TEXT, hyrox TEXT'), index,
            "INSERT INTO season_races VALUES ('a', '2027-02-10', NULL)",
            "INSERT INTO season_races VALUES ('h', '2027-03-10', '{}')", version=21,
        )
        snapshot.match_schema(seed, published)
        with sqlite3.connect(seed / 'databases' / 'coach.db') as db:
            self.assertEqual([('a', '2027-02-10')], db.execute('SELECT * FROM season_races').fetchall())
            self.assertIn((index,), db.execute('SELECT sql FROM sqlite_master').fetchall())
            with self.assertRaises(sqlite3.IntegrityError):
                db.execute("INSERT INTO season_races VALUES ('c', '2027-02-10')")

    def test_a_gained_column_must_be_empty_in_every_existing_row(self):
        def saved(name, columns, *rows):
            tables = {'season_races': {'columns': columns, 'rows': [json.dumps(row) for row in rows]}}
            path = self.root / f'{name}.json'
            path.write_text(json.dumps({
                'databases': {'coach.db': {'user_version': 1, 'tables': tables}},
                'preferences': {}, 'device': {'events': [], 'others': {}}}))
            return path

        before = saved('before', ['id', 'day'], ['a', '1'])
        snapshot.compare(before, saved('good', ['id', 'day', 'hyrox'], ['a', '1', None]), 'preserved')
        bad = {
            'filled': (['id', 'day', 'hyrox'], ['a', '1', '{}']),
            'changed': (['id', 'day', 'hyrox'], ['a', '2', None]),
            'lost': (['id', 'day', 'hyrox'],),
            'middle': (['id', 'hyrox', 'day'], ['a', None, '1']),
        }
        for name, (columns, *rows) in bad.items():
            with self.subTest(name), self.assertRaises(SystemExit):
                snapshot.compare(before, saved(name, columns, *rows), 'preserved')
        with self.assertRaises(SystemExit):
            snapshot.compare(before, self.root / 'good.json', 'identical')

    def test_the_saved_race_must_reach_the_season_with_its_objective(self):
        columns = ['id', 'distance', 'race_name', 'race_date', 'goal_mode', 'target_seconds']

        def tables(**rows):
            return {
                'tables': {
                    name: {'columns': columns, 'rows': [json.dumps(value) for value in values]}
                    for name, values in rows.items()
                }
            }

        race = ['HALF_MARATHON', 'Upgrade Half', '2027-02-10', 'TARGET_TIME', 7199]
        old = tables(race_goal=[[1, *race]])
        moved = lambda *values: snapshot._race_moved(
            old, tables(race_goal=[], season_races=[['first-race', *value] for value in values]))
        self.assertTrue(moved(race))
        self.assertFalse(moved())
        self.assertFalse(moved(race, race))
        for i, other in enumerate(['TEN_K', 'Other', '2027-02-11', 'FINISH', None]):
            self.assertFalse(moved(race[:i] + [other] + race[i + 1:]))
        undated = tables(race_goal=[[1, 'HALF_MARATHON', '', None, 'FINISH', None]])
        self.assertTrue(snapshot._race_moved(undated, tables(season_races=[])))

    def test_an_upgrade_invents_no_projects_or_check_ins(self):
        old = {'tables': {'climbing_sessions': {'columns': ['id'], 'rows': ['["a"]']}}}
        new = {'tables': {'climbing_projects': {'columns': ['id'], 'rows': []}}}
        self.assertEqual([], snapshot._invented(old, new))
        new['tables']['climbing_projects']['rows'] = ['["p"]']
        self.assertEqual(['climbing_projects'], snapshot._invented(old, new))
        self.assertEqual([], snapshot._invented(new, new))
        goals = {'tables': {'strength_goals': {'columns': ['id'], 'rows': ['["g"]']}}}
        self.assertEqual(['strength_goals'], snapshot._invented(old, goals))

    def test_identical_data_passes_both_modes(self):
        before = self.device('before', [('r1', 'p1', 5.0)])
        after = self.device('after', [('r1', 'p1', 5.0)])
        snapshot.compare(before, after, 'identical')
        snapshot.compare(before, after, 'preserved')

    def test_added_rows_are_preserved_but_not_identical(self):
        before = self.device('before', [('r1', 'p1', 5.0)])
        after = self.device('after', [('r1', 'p1', 5.0), ('r2', 'p1', 8.0)])
        snapshot.compare(before, after, 'preserved')
        with self.assertRaises(SystemExit):
            snapshot.compare(before, after, 'identical')

    def test_a_changed_or_removed_row_fails(self):
        before = self.device('before', [('r1', 'p1', 5.0), ('r2', 'p1', 8.0)])
        changed = self.device('changed', [('r1', 'p1', 5.5), ('r2', 'p1', 8.0)])
        removed = self.device('removed', [('r1', 'p1', 5.0)])
        for after in (changed, removed):
            with self.assertRaises(SystemExit):
                snapshot.compare(before, after, 'preserved')

    def test_a_changed_or_removed_preference_fails(self):
        before = self.device('before', [], extra='<int name="week" value="3" />')
        changed = self.device('changed', [], units='imperial', extra='<int name="week" value="3" />')
        removed = self.device('removed', [])
        for after in (changed, removed):
            with self.assertRaises(SystemExit):
                snapshot.compare(before, after, 'preserved')

    def test_diagnostic_events_are_kept_while_repeats_and_new_events_are_allowed(self):
        kept = '{"at": "2026-12-01T09:00:00Z", "operation": "run_check"}'
        repeated = kept[:-1] + ', "repeat": 2, "lastAt": "2026-12-02T09:00:00Z"}'
        started = '{"at": "2026-12-02T09:00:00Z", "operation": "process_start"}'
        before = self.device('before', [], events=[kept])
        after = self.device('after', [], events=[repeated, started], widget='{"day": 2}')
        snapshot.compare(before, after, 'preserved')
        lost = self.device('lost', [], events=[started])
        for changed, mode in ((after, 'identical'), (lost, 'preserved')):
            with self.assertRaises(SystemExit):
                snapshot.compare(before, changed, mode)

    def test_the_fixture_manifest_names_every_table_of_the_current_schema(self):
        """A new table needs a decision on how its upgrade is tested before it can be merged."""
        connection = sqlite3.connect(':memory:')
        versions = re.findall(r'V(\d+)_SCHEMA_BEGIN', schema.SCHEMA.read_text(encoding='utf-8'))
        schema.create_schema(connection, max(map(int, versions)))
        tables = {row[0] for row in connection.execute(
            "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'")}
        manifest = json.loads((SCRIPTS / 'upgrade-fixture.json').read_text())
        self.assertEqual([], snapshot.unnamed_tables(tables, manifest))
        for section in ('seeded', 'notSeeded'):
            for table, reason in manifest[section].items():
                self.assertTrue(reason.strip(), table)

    def test_coverage_fails_for_missing_empty_or_unexpected_rows(self):
        manifest = {'database': 'app.db', 'seeded': {'kept': 'x'}, 'notSeeded': {'other': 'y'},
                    'preferences': ['look.xml']}

        def check(kept=1, other=0, extra=None, preferences=None, events=('e',)):
            tables = {'kept': {'rows': [[1]] * kept}, 'other': {'rows': [[1]] * other}}
            if extra:
                tables[extra] = {'rows': []}
            data = {'databases': {'app.db': {'tables': tables}},
                    'preferences': {'look.xml': ['a']} if preferences is None else preferences,
                    'device': {'events': list(events)}}
            with tempfile.TemporaryDirectory() as folder:
                a, b = Path(folder, 'a.json'), Path(folder, 'b.json')
                a.write_text(json.dumps(data))
                b.write_text(json.dumps(manifest))
                snapshot.coverage(a, b)

        check()
        for broken in ({'kept': 0}, {'other': 1}, {'extra': 'new_table'}, {'preferences': {}},
                       {'events': ()}):
            with self.assertRaises(SystemExit, msg=str(broken)):
                check(**broken)

    def test_a_foreign_key_violation_fails_the_snapshot(self):
        with self.assertRaises(SystemExit):
            self.device('broken', [], violate=True)


if __name__ == '__main__':
    unittest.main()
