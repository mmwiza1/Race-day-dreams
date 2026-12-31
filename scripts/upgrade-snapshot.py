#!/usr/bin/env python3
"""Snapshots and compares an app's on-device data for the signed upgrade check.

`snapshot DIR OUT` reads every SQLite database in DIR/databases (with its WAL, if any) and the
preference files in DIR/shared_prefs. It records each table's rows, PRAGMA integrity_check and
PRAGMA foreign_key_check, and fails if a database is damaged or has a foreign-key violation.
Device-local files in DIR/no_backup are included: the diagnostic history event by event, any other
file (the widget's prepared content, which the app rewrites when it runs) as a checksum.

`match-schema FIXTURE BASELINE` prepares seeded data for an older published app. When the seed was
written with a newer schema than BASELINE's own database, the tables BASELINE does not have are
dropped and user_version is set back, so the published app opens data it could have written itself.
A shared table may only have gained columns at the end: it is rebuilt with BASELINE's own definition,
without the rows that use a new column. Every other difference is refused.

`compare BEFORE AFTER --mode identical|preserved` compares two snapshots:
  identical  every table and preference file is exactly the same (before the new version runs);
  preserved  every row and preference key that existed before still exists unchanged (after the
             new version has run, which may add rows, for example its weekly review). The same
             holds for diagnostic events, whose repeat count may rise; other device-local files
             are only compared in identical mode. A table may gain columns at the end, which must
             be empty in every existing row.

`coverage SNAPSHOT MANIFEST` checks the seeded data against scripts/upgrade-fixture.json, which
names every table as seeded or not seeded with the reason. It fails when a table is unnamed, when
a table named as seeded is empty, or when one named as not seeded has gained rows. A new table can
therefore not reach a release with nobody having decided how its upgrade is tested.
"""
import argparse
import hashlib
import json
import shutil
import sqlite3
import sys
import tempfile
import xml.etree.ElementTree as ET
from pathlib import Path


def _rows(connection, table):
    columns = [row[1] for row in connection.execute(f'PRAGMA table_info("{table}")')]
    values = connection.execute(f'SELECT * FROM "{table}"').fetchall()
    rows = sorted(json.dumps([_cell(v) for v in row], ensure_ascii=False) for row in values)
    return {'columns': columns, 'rows': rows}


def _cell(value):
    if isinstance(value, bytes):
        return {'blob': value.hex()}
    if isinstance(value, float):
        return {'real': repr(value)}
    return value


def _database(path):
    with tempfile.TemporaryDirectory() as work:
        # Read a copy (with its WAL and shared memory) so the device files are never changed.
        copy = Path(work) / path.name
        for suffix in ('', '-wal', '-shm'):
            source = path.with_name(path.name + suffix)
            if source.exists():
                shutil.copyfile(source, copy.with_name(copy.name + suffix))
        connection = sqlite3.connect(copy)
        try:
            integrity = [row[0] for row in connection.execute('PRAGMA integrity_check')]
            violations = connection.execute('PRAGMA foreign_key_check').fetchall()
            tables = [
                row[0]
                for row in connection.execute(
                    "SELECT name FROM sqlite_master WHERE type='table' ORDER BY name"
                )
            ]
            return {
                'integrity': integrity,
                'foreign_key_violations': len(violations),
                'user_version': connection.execute('PRAGMA user_version').fetchone()[0],
                'tables': {table: _rows(connection, table) for table in tables},
            }
        finally:
            connection.close()


def _preferences(path):
    entries = {}
    for element in ET.parse(path).getroot():
        name = element.get('name')
        if element.tag == 'set':
            value = sorted(child.text or '' for child in element)
        elif element.tag == 'string':
            value = element.text or ''
        else:
            value = element.get('value')
        entries[name] = [element.tag, value]
    return entries


def _event(line):
    # A repeated event is merged into the earlier one, which keeps its start and takes the newest
    # occurrence's count, last time, measured duration and operation number (Diagnostics.kt).
    event = json.loads(line)
    for newest in ('repeat', 'lastAt', 'durationMillis', 'operationId'):
        event.pop(newest, None)
    return json.dumps(event, sort_keys=True, ensure_ascii=False)


def _device_files(directory):
    events, others = [], {}
    for path in sorted(directory.rglob('*')) if directory.is_dir() else ():
        if not path.is_file():
            continue
        name = path.relative_to(directory).as_posix()
        if name == 'diagnostics/events.jsonl':
            events = [_event(line) for line in path.read_text().splitlines() if line.strip()]
        else:
            others[name] = hashlib.sha256(path.read_bytes()).hexdigest()
    return {'events': events, 'others': others}


def snapshot(directory, output):
    directory = Path(directory)
    databases = {}
    for path in sorted((directory / 'databases').glob('*')):
        if path.is_file() and not path.name.endswith(('-wal', '-shm', '-journal')):
            databases[path.name] = _database(path)
    preferences = {
        path.name: _preferences(path) for path in sorted((directory / 'shared_prefs').glob('*.xml'))
    }
    device = _device_files(directory / 'no_backup')
    if not databases:
        raise SystemExit(f'UPGRADE_SNAPSHOT no database in {directory}')
    problems = [
        f'{name}: integrity {db["integrity"]}, {db["foreign_key_violations"]} foreign-key violations'
        for name, db in databases.items()
        if db['integrity'] != ['ok'] or db['foreign_key_violations']
    ]
    Path(output).write_text(json.dumps({'databases': databases, 'preferences': preferences, 'device': device}))
    rows = sum(len(t['rows']) for db in databases.values() for t in db['tables'].values())
    tables = sum(len(db['tables']) for db in databases.values())
    print(
        f'UPGRADE_SNAPSHOT {len(databases)} databases, {tables} tables, {rows} rows, '
        f'{len(preferences)} preference files, {len(device["events"])} diagnostic events; '
        'integrity ok and 0 foreign-key violations'
        if not problems
        else 'UPGRADE_SNAPSHOT ' + '; '.join(problems)
    )
    if problems:
        raise SystemExit(1)


def _definitions(connection):
    return {
        (kind, name): (table, ' '.join((sql or '').split()))
        for kind, name, table, sql in connection.execute(
            "SELECT type,name,tbl_name,sql FROM sqlite_master "
            "WHERE name NOT LIKE 'sqlite_%' AND name<>'android_metadata'"
        )
    }


def _columns(connection, table):
    return [row[1] for row in connection.execute(f'PRAGMA table_info("{table}")')]


def _original(connection, kind, table):
    """The exact statements of BASELINE: normalised text could differ inside a quoted value."""
    return [sql for sql, in connection.execute(
        'SELECT sql FROM sqlite_master WHERE type=? AND tbl_name=? AND sql IS NOT NULL', (kind, table))]


def _without_new_columns(new, old, table):
    """Rebuilds one table as BASELINE defines it; returns how many rows used a new column."""
    kept, now = _columns(old, table), _columns(new, table)
    names = ', '.join(f'"{name}"' for name in kept)
    unused = ' AND '.join(f'"{name}" IS NULL' for name in now[len(kept):])
    rows = new.execute(f'SELECT {names} FROM "{table}" WHERE {unused}').fetchall()
    total = new.execute(f'SELECT COUNT(*) FROM "{table}"').fetchone()[0]
    new.execute(f'DROP TABLE "{table}"')
    for sql in _original(old, 'table', table) + _original(old, 'index', table) + _original(old, 'trigger', table):
        new.execute(sql)
    new.executemany(f'INSERT INTO "{table}" ({names}) VALUES ({", ".join("?" * len(kept))})', rows)
    return total - len(rows)


def _only_gained_columns(new, old, table):
    kept, now = _columns(old, table), _columns(new, table)
    return len(now) > len(kept) and now[:len(kept)] == kept


def _may_now_be_empty(new, old, table):
    """Columns BASELINE requires and the seed does not, when that is the only difference; else none."""
    before = old.execute(f'PRAGMA table_info("{table}")').fetchall()
    after = new.execute(f'PRAGMA table_info("{table}")').fetchall()
    relaxed = [b[1] for b, a in zip(before, after) if b[3] and not a[3]]

    def text(connection):
        sql = ' '.join(_original(connection, 'table', table)[0].split())
        # Renaming a rebuilt table makes SQLite store its name in quotes.
        sql = sql.replace(f'CREATE TABLE "{table}"', f'CREATE TABLE {table}', 1)
        return sql.replace(' NOT NULL', '')

    same = [(b[:3], b[4:]) for b in before] == [(a[:3], a[4:]) for a in after]
    tightened = any(a[3] and not b[3] for b, a in zip(before, after))
    return relaxed if same and not tightened and text(old) == text(new) else []


def _with_required_columns(new, old, table, required):
    """Rebuilds one table as BASELINE defines it; returns how many rows left a required column empty."""
    names = ', '.join(f'"{name}"' for name in _columns(old, table))
    filled = ' AND '.join(f'"{name}" IS NOT NULL' for name in required)
    rows = new.execute(f'SELECT {names} FROM "{table}" WHERE {filled}').fetchall()
    total = new.execute(f'SELECT COUNT(*) FROM "{table}"').fetchone()[0]
    if total and not rows:
        raise SystemExit(f'UPGRADE_SCHEMA {table}: the published app could not hold any seeded row')
    new.execute(f'DROP TABLE "{table}"')
    for sql in _original(old, 'table', table) + _original(old, 'index', table) + _original(old, 'trigger', table):
        new.execute(sql)
    new.executemany(f'INSERT INTO "{table}" ({names}) VALUES ({", ".join("?" * len(_columns(old, table)))})', rows)
    return total - len(rows)


def match_schema(fixture, baseline):
    for path in sorted((Path(fixture) / 'databases').glob('*')):
        if not path.is_file() or path.name.endswith(('-wal', '-shm', '-journal')):
            continue
        reference = Path(baseline) / 'databases' / path.name
        if not reference.is_file():
            raise SystemExit(f'UPGRADE_SCHEMA the published app has no {path.name}')
        old = sqlite3.connect(reference)
        new = sqlite3.connect(path)
        try:
            version = old.execute('PRAGMA user_version').fetchone()[0]
            seeded = new.execute('PRAGMA user_version').fetchone()[0]
            if seeded <= version:
                print(f'UPGRADE_SCHEMA {path.name}: seed {seeded}, published {version}; unchanged')
                continue
            wanted, found = _definitions(old), _definitions(new)
            extra = {key for key in found if key not in wanted}
            dropped = {name for kind, name in extra if kind == 'table'}
            differs = [key for key in wanted if found.get(key) != wanted[key]]
            grown = [name for kind, name in differs
                     if kind == 'table' and (kind, name) in found and _only_gained_columns(new, old, name)]
            relaxed = {name: _may_now_be_empty(new, old, name) for kind, name in differs
                       if kind == 'table' and (kind, name) in found and name not in grown}
            relaxed = {name: columns for name, columns in relaxed.items() if columns}
            differs = [key for key in differs if key[1] not in grown and key[1] not in relaxed]
            differs += [key for key in extra if key[0] != 'table' and found[key][0] not in dropped]
            if differs:
                raise SystemExit(f'UPGRADE_SCHEMA {path.name}: shared definitions differ: {differs}')
            new.execute('PRAGMA foreign_keys = OFF')
            for name in sorted(dropped):
                new.execute(f'DROP TABLE "{name}"')
            for name in grown:
                unused = _without_new_columns(new, old, name)
                print(f'UPGRADE_SCHEMA {path.name}: {name} without its new columns and the {unused} rows that use them')
            for name, columns in relaxed.items():
                unused = _with_required_columns(new, old, name, columns)
                print(f'UPGRADE_SCHEMA {path.name}: {name} requires {", ".join(columns)} again, '
                      f'without the {unused} rows that leave it empty')
            new.execute(f'PRAGMA user_version = {version}')
            new.commit()
            if _definitions(new) != wanted or new.execute('PRAGMA foreign_key_check').fetchall():
                raise SystemExit(f'UPGRADE_SCHEMA {path.name}: could not match the published schema')
            print(f'UPGRADE_SCHEMA {path.name}: seed {seeded} -> published {version}, '
                  f'without {", ".join(sorted(dropped)) or "any table"}')
        finally:
            old.close()
            new.close()


def unnamed_tables(tables, manifest):
    """Tables the manifest does not mention, names it twice, or no longer exist."""
    seeded, skipped = set(manifest['seeded']), set(manifest['notSeeded'])
    return (
        [f'{name} is not in the manifest' for name in sorted(tables - seeded - skipped)]
        + [f'{name} no longer exists' for name in sorted((seeded | skipped) - tables)]
        + [f'{name} is listed twice' for name in sorted(seeded & skipped)]
    )


def coverage(snapshot_path, manifest_path):
    manifest = json.loads(Path(manifest_path).read_text())
    data = json.loads(Path(snapshot_path).read_text())
    tables = {
        name: len(table['rows'])
        for name, table in data['databases'][manifest['database']]['tables'].items()
        if name != 'android_metadata' and not name.startswith('sqlite_')
    }
    problems = unnamed_tables(set(tables), manifest)
    problems += [f'{name} is listed as seeded but empty'
                 for name in manifest['seeded'] if tables.get(name) == 0]
    problems += [f'{name} is listed as not seeded but has {tables[name]} rows'
                 for name in manifest['notSeeded'] if tables.get(name)]
    problems += [f'{name} is missing' for name in manifest['preferences']
                 if not data['preferences'].get(name)]
    if not data['device']['events']:
        problems.append('no diagnostic event is seeded')
    if problems:
        raise SystemExit('UPGRADE_COVERAGE ' + '; '.join(problems))
    print(f'UPGRADE_COVERAGE {len(manifest["seeded"])} of {len(tables)} tables hold seeded rows; '
          f'{len(manifest["notSeeded"])} are listed as not seeded with a reason')


GOAL_FIELDS = ('distance', 'race_name', 'race_date', 'goal_mode', 'target_seconds')


def _fields(table, names):
    columns = [table['columns'].index(name) for name in names]
    return [[json.loads(row)[column] for column in columns] for row in table['rows']]


def _race_moved(old, new):
    """0.30 copies the one dated race goal, with its objective, into the new season table."""
    if 'race_goal' not in old['tables'] or 'season_races' in old['tables']:
        return True
    if 'season_races' not in new['tables']:
        return True
    goals = _fields(old['tables']['race_goal'], GOAL_FIELDS)
    wanted = [goal for goal in goals if goal[2] and goal[0] != 'GENERAL_FITNESS']
    return _fields(new['tables']['season_races'], GOAL_FIELDS) == wanted


def _records(tables, name):
    table = tables.get(name, {'columns': [], 'rows': []})
    return [dict(zip(table['columns'], json.loads(row))) for row in table['rows']]


def _repetitions(exercise):
    """An older timed or measured exercise says 0 repetitions where the current format says none."""
    counted = exercise['minReps'], exercise['maxReps']
    measured = exercise['seconds'] is not None or exercise['metres'] is not None
    return (None, None) if measured and counted == (0, 0) else counted


def _older_sessions(payload):
    """What each session of an older block asked for, in the words both formats share."""
    return [
        [s['id'], s['date'], s['title'],
         [[e['exerciseId'], e['sets'], *_repetitions(e), e['seconds'], e['metres'],
           e['minRpe'], e['maxRpe'], e['rest'], e['referenceKg']] for e in s['exercises']]]
        for s in payload['sessions']
    ]


def _current_sessions(rows):
    sessions = []
    for payload in rows:
        definition = payload['definition']
        slots = []
        for slot in definition['slots']:
            t = slot['target']
            effort = t['effort'] or {'minimum': None, 'maximum': None}
            slots.append([slot['exercise']['id'], t['sets'], t['minimumReps'], t['maximumReps'], t['seconds'],
                          t['metres'], effort['minimum'], effort['maximum'], t['restSeconds'], t['referenceLoadKg']])
        sessions.append([payload['id'], payload['date'], definition['title'], slots])
    return sessions


def _older_block_moved(old, new):
    """0.36 turns the older kind of block in use into the current programme, session by session.

    Returns the problems, and None when there was no such block. The older versions, decisions and
    linked workouts are ordinary existing rows, which the caller already requires unchanged.
    """
    pointers = _records(old['tables'], 'gym_current')
    if not pointers or _records(new['tables'], 'gym_current') == pointers and \
            new['user_version'] == old['user_version'] and new['tables'] == old['tables']:
        return None
    version = next(v for v in _records(old['tables'], 'gym_plan_versions')
                   if v['version_id'] == pointers[0]['version_id'])
    expected = f'converted:{version["plan_id"]}'
    current = [(p['programme_id'], p['revision'])
               for p in _records(new['tables'], 'strength_programme_current')]
    problems = []
    if _records(new['tables'], 'gym_current'):
        problems.append('the older block is still the one in use')
    if current != [(expected, 1)]:
        problems.append(f'the programme in use is {current}, not {expected}')
    rows = [r for r in _records(new['tables'], 'strength_programme_sessions') if r['programme_id'] == expected]
    now, before = _current_sessions([json.loads(r['payload']) for r in rows]), _older_sessions(json.loads(version['payload']))
    # A snapshot sorts rows as text, so both sides go by date and identity.
    if sorted(now, key=lambda s: (s[1], s[0])) != sorted(before, key=lambda s: (s[1], s[0])):
        problems.append('a session of the older block was lost or changed')
    decided = [json.loads(d['payload']) for d in _records(new['tables'], 'strength_programme_decisions')]
    if not any(d['before'] and d['before']['id'] == version['plan_id'] and d['after'] and d['after']['id'] == expected
               for d in decided):
        problems.append('nothing records where the older block went')
    return problems


def _invented(old, new):
    """Tables that must start empty: nothing recorded before them says what belongs in them."""
    return [
        name for name in
        ('climbing_projects', 'planned_climbs', 'wellbeing_check_ins', 'wellbeing_adjustments',
         'strength_goals', 'workout_structures', 'training_places', 'exercise_names',
         'imported_workouts', 'imported_workout_measures', 'dream_journeys')
        if name not in old['tables'] and new['tables'].get(name, {}).get('rows')
    ]


def compare(before, after, mode):
    before = json.loads(Path(before).read_text())
    after = json.loads(Path(after).read_text())
    problems, added = [], []
    for name, old in before['databases'].items():
        new = after['databases'].get(name)
        if new is None:
            problems.append(f'database {name} is missing')
            continue
        if new['user_version'] != old['user_version'] and mode == 'identical':
            problems.append(f'{name} user_version {old["user_version"]} -> {new["user_version"]}')
        if mode == 'preserved':
            if not _race_moved(old, new):
                problems.append(f'{name}: the saved race was not carried into season_races')
            moved = _older_block_moved(old, new)
            if moved is not None:
                problems += [f'{name}: {problem}' for problem in moved]
                added.append(f'{name}: the older block is now the current programme, every session the same')
            for table in _invented(old, new):
                problems.append(f'{name}.{table} has rows nobody entered')
            for table in sorted(set(new['tables']) - set(old['tables'])):
                added.append(f'{name}.{table} new, {len(new["tables"][table]["rows"])} rows')
        for table, rows in old['tables'].items():
            current = new['tables'].get(table)
            if current is None:
                problems.append(f'{name}.{table} is missing')
                continue
            # Checked above by what it became.
            expected = [] if mode == 'preserved' and table == 'gym_current' and moved is not None else rows['rows']
            gained = current['columns'][len(rows['columns']):]
            if current['columns'][:len(rows['columns'])] != rows['columns'] or gained and mode == 'identical':
                problems.append(f'{name}.{table} columns changed')
                continue
            if gained:
                empty = [None] * len(gained)
                expected = [json.dumps(json.loads(row) + empty, ensure_ascii=False) for row in expected]
                added.append(f'{name}.{table} gained {", ".join(gained)}, empty in existing rows')
            remaining = list(current['rows'])
            missing = 0
            for row in expected:
                try:
                    remaining.remove(row)
                except ValueError:
                    missing += 1
            if missing:
                problems.append(f'{name}.{table}: {missing} existing rows changed or removed')
            if remaining:
                if mode == 'identical':
                    problems.append(f'{name}.{table}: {len(remaining)} rows added before launch')
                else:
                    added.append(f'{name}.{table} +{len(remaining)}')
    for name, entries in before['preferences'].items():
        current = after['preferences'].get(name)
        if current is None:
            problems.append(f'preferences {name} are missing')
            continue
        for key, value in entries.items():
            if current.get(key) != value:
                problems.append(f'preference {name}:{key} changed or removed')
        if mode == 'identical' and set(current) != set(entries):
            problems.append(f'preferences {name} gained keys before launch')
    remaining = list(after['device']['events'])
    lost = 0
    for event in before['device']['events']:
        if event in remaining:
            remaining.remove(event)
        else:
            lost += 1
    if lost:
        problems.append(f'{lost} diagnostic events changed or removed')
    if mode == 'identical' and (remaining or before['device']['others'] != after['device']['others']):
        problems.append('device-local files changed before launch')
    if problems:
        print('UPGRADE_COMPARE ' + mode + ' FAILED: ' + '; '.join(problems))
        raise SystemExit(1)
    rows = sum(len(t['rows']) for db in before['databases'].values() for t in db['tables'].values())
    detail = f'; added: {", ".join(added)}' if added else ''
    print(f'UPGRADE_COMPARE {mode}: all {rows} existing rows, every preference and '
          f'{len(before["device"]["events"])} diagnostic events kept{detail}')


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest='command', required=True)
    take = commands.add_parser('snapshot')
    take.add_argument('directory')
    take.add_argument('output')
    match = commands.add_parser('match-schema')
    match.add_argument('fixture')
    match.add_argument('baseline')
    check = commands.add_parser('compare')
    check.add_argument('before')
    check.add_argument('after')
    check.add_argument('--mode', choices=('identical', 'preserved'), required=True)
    cover = commands.add_parser('coverage')
    cover.add_argument('snapshot')
    cover.add_argument('manifest')
    args = parser.parse_args(argv)
    if args.command == 'snapshot':
        snapshot(args.directory, args.output)
    elif args.command == 'match-schema':
        match_schema(args.fixture, args.baseline)
    elif args.command == 'coverage':
        coverage(args.snapshot, args.manifest)
    else:
        compare(args.before, args.after, args.mode)


if __name__ == '__main__':
    main(sys.argv[1:])
