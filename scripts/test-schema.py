#!/usr/bin/env python3
"""Exercise the actual Java schema with SQLite, without Android or downloaded packages.

This is a schema smoke test, not a substitute for Android repository instrumentation tests.
Run from any directory: python3 scripts/test-schema.py
"""

import ast
from pathlib import Path
import re
import sqlite3
import unittest


ROOT = Path(__file__).resolve().parents[1]
SCHEMA = ROOT / "app/src/main/java/org/racedaydreams/data/ProfileDatabase.java"


# Frozen Phase 1 fixture: migrations must accept existing installations, not only
# databases generated from the current implementation.
FROZEN_V1 = [
    "CREATE TABLE user_profile (id INTEGER PRIMARY KEY CHECK(id = 1), performance_eligible INTEGER NOT NULL CHECK(performance_eligible IN (0, 1)))",
    "CREATE TABLE race_goal (user_id INTEGER PRIMARY KEY REFERENCES user_profile(id) ON DELETE CASCADE, distance TEXT NOT NULL, race_name TEXT NOT NULL, race_date TEXT, goal_mode TEXT NOT NULL, target_seconds INTEGER CHECK(target_seconds > 0))",
    "CREATE TABLE training_preferences (user_id INTEGER PRIMARY KEY REFERENCES user_profile(id) ON DELETE CASCADE, strategy TEXT NOT NULL, runs_per_week INTEGER NOT NULL CHECK(runs_per_week BETWEEN 1 AND 7), long_run_day INTEGER CHECK(long_run_day BETWEEN 1 AND 7), schedule_type TEXT NOT NULL, units TEXT NOT NULL)",
    "CREATE TABLE availability_day (user_id INTEGER NOT NULL REFERENCES user_profile(id) ON DELETE CASCADE, kind TEXT NOT NULL CHECK(kind IN ('RUN', 'GYM')), day INTEGER NOT NULL CHECK(day BETWEEN 1 AND 7), PRIMARY KEY(user_id, kind, day))",
    "CREATE TABLE onboarding_draft (id INTEGER PRIMARY KEY CHECK(id = 1), payload TEXT NOT NULL)",
]

# Frozen public draft schema from commit 60272f4; do not read current DDL for
# upgrade fixtures, since that would hide incompatible edits to a released version.
FROZEN_V2_ADDITIONS = [
    'CREATE TABLE activities (id TEXT PRIMARY KEY NOT NULL, provider TEXT NOT NULL, record_id TEXT NOT NULL, origin_package TEXT, start_millis INTEGER NOT NULL, end_millis INTEGER NOT NULL, payload TEXT NOT NULL, UNIQUE(provider, record_id), CHECK(end_millis >= start_millis))',
    'CREATE INDEX activities_start ON activities(start_millis DESC)',
    'CREATE TABLE shoes (id TEXT PRIMARY KEY NOT NULL, payload TEXT NOT NULL, is_default INTEGER NOT NULL DEFAULT 0 CHECK(is_default IN (0, 1)))',
    'CREATE UNIQUE INDEX shoes_one_default ON shoes(is_default) WHERE is_default = 1',
    "CREATE TABLE activity_annotations (provider TEXT NOT NULL, record_id TEXT NOT NULL, notes TEXT NOT NULL DEFAULT '', rpe REAL CHECK(rpe BETWEEN 0 AND 10), shoe_id TEXT REFERENCES shoes(id) ON DELETE SET NULL, PRIMARY KEY(provider, record_id))",
    'CREATE TABLE manual_results (id TEXT PRIMARY KEY NOT NULL, activity_id TEXT, distance_code TEXT NOT NULL, distance_metres REAL NOT NULL CHECK(distance_metres > 0), result_date TEXT NOT NULL, payload TEXT NOT NULL)',
    'CREATE TABLE best_efforts (id TEXT PRIMARY KEY NOT NULL, activity_id TEXT NOT NULL REFERENCES activities(id) ON DELETE CASCADE, distance_code TEXT NOT NULL, payload TEXT NOT NULL, UNIQUE(activity_id, distance_code))',
    'CREATE TABLE preserved_best_efforts (id TEXT PRIMARY KEY NOT NULL, activity_id TEXT NOT NULL, distance_code TEXT NOT NULL, provider TEXT NOT NULL, record_id TEXT NOT NULL, origin_package TEXT, payload TEXT NOT NULL, UNIQUE(activity_id, distance_code))',
    'CREATE INDEX preserved_efforts_source ON preserved_best_efforts(provider, record_id)',
    'CREATE TABLE import_checkpoints (provider TEXT PRIMARY KEY NOT NULL, token TEXT, updated_at TEXT NOT NULL)',
    'CREATE TABLE baseline_state (id INTEGER PRIMARY KEY CHECK(id = 1), manual_json TEXT NOT NULL, manual_recorded_at TEXT, reviewed INTEGER NOT NULL DEFAULT 0 CHECK(reviewed IN (0, 1)))',
    'CREATE TABLE settings (setting_key TEXT PRIMARY KEY NOT NULL, setting_value TEXT NOT NULL)',
    'CREATE TABLE assessment_results (id TEXT PRIMARY KEY NOT NULL, activity_id TEXT, payload TEXT NOT NULL)',
    'CREATE TABLE planned_workouts (id TEXT PRIMARY KEY NOT NULL, scheduled_date TEXT NOT NULL, revision INTEGER NOT NULL CHECK(revision > 0), payload TEXT NOT NULL)',
    'CREATE TABLE training_plans (id TEXT PRIMARY KEY NOT NULL, payload TEXT NOT NULL)',
    'CREATE TABLE plan_adjustments (id TEXT PRIMARY KEY NOT NULL, plan_id TEXT, user_decision TEXT, payload TEXT NOT NULL)',
]


PROGRAMMING_TABLES = {"strength_programme_revisions", "strength_programme_blocks", "strength_programme_sessions",
    "strength_programme_current", "strength_programme_decisions", "strength_programme_drafts",
    "strength_programme_draft_blocks", "strength_custom_exercises"}

def schema_statements(version):
    """Read the marked Java literals, testing the exact DDL used on Android."""
    source = SCHEMA.read_text(encoding="utf-8")
    match = re.search(rf"// V{version}_SCHEMA_BEGIN.*?\n(.*?)// V{version}_SCHEMA_END",
                      source, flags=re.DOTALL)
    if not match:
        raise AssertionError(f"Missing schema version {version} markers")
    statements = re.findall(r"db\.execSQL\((.*?)\);", match.group(1), flags=re.DOTALL)
    if not statements:
        raise AssertionError(f"No statements for schema version {version}")
    return ["".join(ast.literal_eval(literal) for literal in
                    re.findall(r'"(?:\\.|[^"\\])*"', statement))
            for statement in statements]


def create_schema(connection, version=14, frozen=False):
    connection.execute("PRAGMA foreign_keys = ON")
    with connection:
        connection.execute("BEGIN")
        for statement in FROZEN_V1 if frozen else schema_statements(1):
            connection.execute(statement)
        for schema_version in range(2, version + 1):
            for statement in schema_statements(schema_version):
                connection.execute(statement)
        connection.execute(f"PRAGMA user_version = {version}")


def migrate_to_latest(connection, target=14):
    old = connection.execute("PRAGMA user_version").fetchone()[0]
    # Match the Java preflight guard before running any intermediate DDL.
    if target not in (14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29) or old < 1 or old >= target:
        raise ValueError("Only explicit upgrades to historical 14–28 or current 29 are supported")
    # SQLiteOpenHelper invokes the whole onUpgrade in one transaction. A failure
    # in the second migration must roll back the first migration as well.
    with connection:
        connection.execute("BEGIN")
        for version in range(old + 1, target + 1):
            for statement in schema_statements(version):
                connection.execute(statement)
        connection.execute(f"PRAGMA user_version = {target}")


def create_frozen_v2(connection, nullable_notes=False):
    connection.execute("PRAGMA foreign_keys = ON")
    with connection:
        connection.execute("BEGIN")
        for statement in FROZEN_V1 + FROZEN_V2_ADDITIONS:
            if nullable_notes:
                statement = statement.replace("notes TEXT NOT NULL DEFAULT ''", "notes TEXT")
            connection.execute(statement)
        connection.execute("PRAGMA user_version = 2")


class ProfileSchemaTest(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(":memory:")
        create_schema(self.db)

    def tearDown(self):
        self.db.close()

    def add_profile(self):
        self.db.execute("INSERT INTO user_profile VALUES (1, 0)")
        self.db.execute(
            "INSERT INTO race_goal VALUES (1, 'HALF_MARATHON', '', NULL, 'FINISH', NULL)"
        )
        self.db.execute(
            "INSERT INTO training_preferences "
            "VALUES (1, 'BALANCED', 3, 7, 'FLEXIBLE', 'METRIC')"
        )
        self.db.commit()

    def test_a_new_install_runs_every_migration_an_update_does(self):
        source = SCHEMA.read_text(encoding="utf-8")
        create = source.split("void onCreate(", 1)[1].split("\n    }\n", 1)[0]
        upgrade = source.split("void onUpgrade(", 1)[1].split("\n    }\n", 1)[0]
        steps = re.findall(r"\b(migrate\w+)\(db\)", upgrade)
        self.assertEqual(steps, re.findall(r"\b(migrate\w+)\(db\)", create))
        self.assertEqual(int(re.search(r"VERSION = (\d+)", source)[1]) - 1, len(steps))

    def test_schema_initializes_without_rows(self):
        tables = {row[0] for row in self.db.execute(
            "SELECT name FROM sqlite_master WHERE type = 'table'"
        )}
        self.assertTrue({"user_profile", "race_goal", "training_preferences",
                         "availability_day", "onboarding_draft"}.issubset(tables))
        for table in tables:
            self.assertEqual(0, self.db.execute("SELECT COUNT(*) FROM " + table).fetchone()[0])

    def test_running_and_gym_days_can_overlap(self):
        self.add_profile()
        self.db.execute("INSERT INTO availability_day VALUES (1, 'RUN', 1)")
        self.db.execute("INSERT INTO availability_day VALUES (1, 'GYM', 1)")
        self.assertEqual(2, self.db.execute(
            "SELECT COUNT(*) FROM availability_day WHERE day = 1"
        ).fetchone()[0])

    def test_schema_rejects_invalid_values_and_orphans(self):
        self.add_profile()
        invalid = [
            "INSERT INTO user_profile VALUES (2, 0)",
            "INSERT INTO availability_day VALUES (1, 'RUN', 0)",
            "INSERT INTO availability_day VALUES (1, 'RUN', 8)",
            "INSERT INTO availability_day VALUES (1, 'SWIM', 2)",
            "INSERT INTO race_goal VALUES (2, 'FIVE_K', '', NULL, 'FINISH', NULL)",
            "UPDATE training_preferences SET runs_per_week = 0",
            "UPDATE training_preferences SET runs_per_week = 8",
            "UPDATE training_preferences SET long_run_day = 8",
            "UPDATE race_goal SET target_seconds = 0",
            "UPDATE user_profile SET performance_eligible = 2",
        ]
        for statement in invalid:
            with self.subTest(statement=statement):
                with self.assertRaises(sqlite3.IntegrityError):
                    self.db.execute(statement)
                self.db.rollback()

    def test_deleting_profile_cascades_but_keeps_independent_draft(self):
        self.add_profile()
        self.db.execute("INSERT INTO availability_day VALUES (1, 'RUN', 1)")
        self.db.execute("INSERT INTO onboarding_draft VALUES (1, '{\"step\":2}')")
        self.db.commit()
        with self.db:
            self.db.execute("DELETE FROM user_profile")
        for table in ("race_goal", "training_preferences", "availability_day"):
            self.assertEqual(0, self.db.execute("SELECT COUNT(*) FROM " + table).fetchone()[0])
        self.assertEqual(1, self.db.execute(
            "SELECT COUNT(*) FROM onboarding_draft"
        ).fetchone()[0])

    def test_failed_transaction_retains_previous_profile_and_draft(self):
        self.add_profile()
        self.db.execute("INSERT INTO onboarding_draft VALUES (1, '{\"step\":2}')")
        self.db.commit()
        with self.assertRaises(sqlite3.IntegrityError):
            with self.db:
                self.db.execute("DELETE FROM user_profile")
                self.db.execute("INSERT INTO user_profile VALUES (1, 2)")
        self.assertEqual(1, self.db.execute("SELECT COUNT(*) FROM user_profile").fetchone()[0])
        self.assertEqual(1, self.db.execute("SELECT COUNT(*) FROM race_goal").fetchone()[0])
        self.assertEqual(1, self.db.execute(
            "SELECT COUNT(*) FROM onboarding_draft"
        ).fetchone()[0])


class FeatureSchemaTest(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(":memory:")
        create_schema(self.db)

    def tearDown(self):
        self.db.close()

    def add_activity(self, identifier="run", record="source-run", provider="health-connect"):
        self.db.execute(
            "INSERT INTO activities VALUES (?, ?, ?, 'writer.app', 1000, 2000, '{}')",
            (identifier, provider, record),
        )

    def test_all_feature_tables_and_indexes_are_created(self):
        tables = {row[0] for row in self.db.execute(
            "SELECT name FROM sqlite_master WHERE type='table'"
        )}
        self.assertTrue({"activities", "shoes", "activity_annotations", "manual_results",
                         "best_efforts", "preserved_best_efforts", "import_checkpoints",
                         "baseline_state", "settings", "assessment_results", "planned_workouts",
                         "training_plans", "plan_adjustments"}.issubset(tables))
        indexes = {row[0] for row in self.db.execute(
            "SELECT name FROM sqlite_master WHERE type='index'"
        )}
        self.assertTrue({"activities_start", "shoes_one_default", "preserved_efforts_source"}.issubset(indexes))
        self.assertEqual(14, self.db.execute("PRAGMA user_version").fetchone()[0])

    def test_source_record_identity_is_unique_but_other_provider_can_share_id(self):
        self.add_activity()
        self.add_activity("other-provider-run", "source-run", "another-provider")
        with self.assertRaises(sqlite3.IntegrityError):
            self.add_activity("duplicate-record", "source-run")
        self.assertEqual(2, self.db.execute("SELECT COUNT(*) FROM activities").fetchone()[0])

    def test_activity_time_and_required_identity_constraints(self):
        for statement in [
            "INSERT INTO activities VALUES ('run','provider','record',NULL,2000,1000,'{}')",
            "INSERT INTO activities VALUES (NULL,'provider','record',NULL,1000,2000,'{}')",
            "INSERT INTO activities VALUES ('run',NULL,'record',NULL,1000,2000,'{}')",
            "INSERT INTO activities VALUES ('run','provider',NULL,NULL,1000,2000,'{}')",
        ]:
            with self.subTest(statement=statement), self.assertRaises(sqlite3.IntegrityError):
                self.db.execute(statement)

    def test_activity_delete_invalidates_rolling_efforts_not_manual_results(self):
        self.add_activity()
        self.db.execute("INSERT INTO best_efforts VALUES ('effort','run','5k','{}')")
        self.db.execute("INSERT INTO manual_results VALUES ('chip','run','5k',5000,'2030-01-01','{}')")
        self.db.execute("INSERT INTO activity_annotations VALUES ('health-connect','source-run','My note',7,NULL)")
        self.db.execute("DELETE FROM activities WHERE id='run'")
        self.assertEqual(0, self.db.execute("SELECT COUNT(*) FROM best_efforts").fetchone()[0])
        self.assertEqual(1, self.db.execute("SELECT COUNT(*) FROM manual_results").fetchone()[0])
        self.assertEqual(1, self.db.execute("SELECT COUNT(*) FROM activity_annotations").fetchone()[0])

    def test_rolling_effort_requires_existing_activity_and_unique_distance(self):
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO best_efforts VALUES ('orphan','missing','5k','{}')")
        self.add_activity()
        self.db.execute("INSERT INTO best_efforts VALUES ('one','run','5k','{}')")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO best_efforts VALUES ('two','run','5k','{}')")

    def test_preserved_pb_history_can_await_reimported_activity(self):
        self.db.execute("INSERT INTO preserved_best_efforts VALUES "
                        "('pb','not-on-device','5k','health-connect','source-run','writer.app','{}')")
        self.assertEqual(1, self.db.execute("SELECT COUNT(*) FROM preserved_best_efforts").fetchone()[0])
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO preserved_best_efforts VALUES "
                            "('duplicate','not-on-device','5k','health-connect','source-run','writer.app','{}')")

    def test_only_one_default_shoe_is_allowed(self):
        self.db.execute("INSERT INTO shoes VALUES ('one','{}',1)")
        self.db.execute("INSERT INTO shoes VALUES ('two','{}',0)")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("UPDATE shoes SET is_default=1 WHERE id='two'")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO shoes VALUES ('bad','{}',2)")
        self.assertEqual("one", self.db.execute("SELECT id FROM shoes WHERE is_default=1").fetchone()[0])

    def test_shoe_delete_clears_assignment_but_keeps_annotation(self):
        self.db.execute("INSERT INTO shoes VALUES ('shoe','{}',0)")
        self.db.execute("INSERT INTO activity_annotations VALUES ('provider','record','Remember',5,'shoe')")
        self.db.execute("DELETE FROM shoes WHERE id='shoe'")
        self.assertEqual(("Remember", 5.0, None), self.db.execute(
            "SELECT notes,rpe,shoe_id FROM activity_annotations"
        ).fetchone())
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO activity_annotations VALUES ('provider','other','',NULL,'missing')")

    def test_absent_and_explicitly_cleared_note_overrides_are_distinct(self):
        self.db.execute("INSERT INTO activity_annotations (provider,record_id) VALUES ('provider','no-override')")
        self.db.execute("INSERT INTO activity_annotations VALUES ('provider','cleared','',NULL,NULL)")
        self.assertIsNone(self.db.execute(
            "SELECT notes FROM activity_annotations WHERE record_id='no-override'"
        ).fetchone()[0])
        self.assertEqual("", self.db.execute(
            "SELECT notes FROM activity_annotations WHERE record_id='cleared'"
        ).fetchone()[0])

    def test_baseline_and_workout_revision_constraints(self):
        for statement in [
            "INSERT INTO baseline_state VALUES (2,'{}',NULL,0)",
            "INSERT INTO baseline_state VALUES (1,'{}',NULL,2)",
            "INSERT INTO planned_workouts VALUES ('plan','2030-01-01',0,'{}')",
            "INSERT INTO planned_workouts VALUES ('plan','2030-01-01',-1,'{}')",
            "INSERT INTO activity_annotations VALUES ('provider','record','',11,NULL)",
            "INSERT INTO activity_annotations VALUES ('provider','record','',-1,NULL)",
        ]:
            with self.subTest(statement=statement), self.assertRaises(sqlite3.IntegrityError):
                self.db.execute(statement)

    def test_failed_import_transaction_keeps_previous_checkpoint_and_activity(self):
        self.add_activity()
        self.db.execute("INSERT INTO import_checkpoints VALUES ('health-connect','before','2030-01-01T00:00:00Z')")
        self.db.commit()
        with self.assertRaises(sqlite3.IntegrityError):
            with self.db:
                self.db.execute("DELETE FROM activities")
                self.db.execute("UPDATE import_checkpoints SET token='after'")
                self.db.execute("INSERT INTO best_efforts VALUES ('orphan','missing','5k','{}')")
        self.assertEqual("run", self.db.execute("SELECT id FROM activities").fetchone()[0])
        self.assertEqual("before", self.db.execute("SELECT token FROM import_checkpoints").fetchone()[0])


class MigrationSchemaTest(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(":memory:")
        create_schema(self.db, version=1, frozen=True)
        self.db.execute("INSERT INTO user_profile VALUES (1,1)")
        self.db.execute("INSERT INTO race_goal VALUES (1,'TEN_K','Original race','2031-04-20','TARGET_TIME',3300)")
        self.db.execute("INSERT INTO training_preferences VALUES (1,'PERFORMANCE',3,7,'FLEXIBLE','IMPERIAL')")
        self.db.execute("INSERT INTO availability_day VALUES (1,'RUN',2),(1,'RUN',4),(1,'RUN',7),(1,'GYM',2)")
        self.db.execute("INSERT INTO onboarding_draft VALUES (1,'{\"step\":2}')")
        self.db.commit()

    def tearDown(self):
        self.db.close()

    def snapshot(self):
        return {table: self.db.execute(f"SELECT * FROM {table}").fetchall()
                for table in ("user_profile", "race_goal", "training_preferences", "availability_day", "onboarding_draft")}

    def test_current_version_one_schema_matches_frozen_baseline(self):
        current = sqlite3.connect(":memory:")
        try:
            create_schema(current, version=1)
            for table in self.snapshot():
                self.assertEqual(self.db.execute(f"PRAGMA table_info({table})").fetchall(),
                                 current.execute(f"PRAGMA table_info({table})").fetchall())
                self.assertEqual(self.db.execute(f"PRAGMA foreign_key_list({table})").fetchall(),
                                 current.execute(f"PRAGMA foreign_key_list({table})").fetchall())
        finally:
            current.close()

    def test_additive_migration_preserves_all_existing_rows(self):
        before = self.snapshot()
        migrate_to_latest(self.db)
        self.assertEqual(before, self.snapshot())
        self.assertEqual(14, self.db.execute("PRAGMA user_version").fetchone()[0])
        self.db.execute("INSERT INTO shoes VALUES ('new-shoe','{}',1)")
        self.assertEqual(1, self.db.execute("SELECT COUNT(*) FROM shoes").fetchone()[0])

    def test_failed_migration_rolls_back_every_new_table_and_keeps_old_rows(self):
        before = self.snapshot()
        # A collision occurs after activities/index creation, proving earlier DDL rolls back.
        self.db.execute("CREATE TABLE shoes (collision TEXT)")
        with self.assertRaises(sqlite3.OperationalError):
            migrate_to_latest(self.db)
        self.assertEqual(1, self.db.execute("PRAGMA user_version").fetchone()[0])
        self.assertEqual(before, self.snapshot())
        self.assertIsNone(self.db.execute("SELECT name FROM sqlite_master WHERE name='activities'").fetchone())
        self.assertIsNone(self.db.execute("SELECT name FROM sqlite_master WHERE name='activities_start'").fetchone())
        self.assertEqual("collision", self.db.execute("PRAGMA table_info(shoes)").fetchone()[1])

    def test_unknown_migration_version_is_rejected_without_changes(self):
        before = self.snapshot()
        self.db.execute("PRAGMA user_version=99")
        with self.assertRaises(ValueError):
            migrate_to_latest(self.db)
        self.assertEqual(99, self.db.execute("PRAGMA user_version").fetchone()[0])
        self.assertEqual(before, self.snapshot())


class AnnotationMigrationSchemaTest(unittest.TestCase):
    def make_v2(self, nullable=False):
        connection = sqlite3.connect(":memory:")
        create_frozen_v2(connection, nullable)
        # Seed every persisted data family. The migration may only change the
        # annotation table's nullability, not user-owned or imported rows.
        rows = [
            "INSERT INTO user_profile VALUES (1,0)",
            "INSERT INTO race_goal VALUES (1,'TEN_K','Retain race','2031-04-20','TARGET_TIME',3300)",
            "INSERT INTO training_preferences VALUES (1,'BALANCED',3,7,'FIXED','METRIC')",
            "INSERT INTO availability_day VALUES (1,'RUN',7)",
            "INSERT INTO onboarding_draft VALUES (1,'{\"step\":1}')",
            "INSERT INTO activities VALUES ('run','provider','record','writer',1000,2000,'{\"distance\":5}')",
            "INSERT INTO shoes VALUES ('shoe','{\"model\":\"retain\"}',1)",
            "INSERT INTO activity_annotations VALUES ('provider','record','Kept note',6.5,'shoe')",
            "INSERT INTO activity_annotations VALUES ('provider','cleared','',NULL,'shoe')",
            "INSERT INTO manual_results VALUES ('result','run','5k',5000,'2030-01-01','{}')",
            "INSERT INTO best_efforts VALUES ('effort','run','1k','{}')",
            "INSERT INTO preserved_best_efforts VALUES ('archived','absent','5k','provider','old','writer','{}')",
            "INSERT INTO import_checkpoints VALUES ('provider','token','2030-01-01T00:00:00Z')",
            "INSERT INTO baseline_state VALUES (1,'{}','2030-01-01T00:00:00Z',1)",
            "INSERT INTO settings VALUES ('units','metric')",
            "INSERT INTO assessment_results VALUES ('assessment','run','{}')",
            "INSERT INTO planned_workouts VALUES ('planned','2030-01-02',3,'{}')",
            "INSERT INTO training_plans VALUES ('plan','{}')",
            "INSERT INTO plan_adjustments VALUES ('adjustment','plan','accepted','{}')",
        ]
        for row in rows:
            connection.execute(row)
        if nullable:
            connection.execute("INSERT INTO activity_annotations VALUES ('provider','no-override',NULL,4,'shoe')")
        connection.commit()
        return connection

    @staticmethod
    def snapshot(connection):
        return {name: connection.execute(f"SELECT * FROM {name} ORDER BY rowid").fetchall()
                for (name,) in connection.execute("SELECT name FROM sqlite_master WHERE type='table' ORDER BY name")}

    def test_both_published_v2_variants_upgrade_without_changing_any_rows(self):
        for nullable in (False, True):
            with self.subTest(nullable=nullable):
                db = self.make_v2(nullable)
                try:
                    before = self.snapshot(db)
                    migrate_to_latest(db)
                    self.assertEqual(14, db.execute("PRAGMA user_version").fetchone()[0])
                    self.assertEqual(before, {key: value for key, value in self.snapshot(db).items() if key in before})
                    columns = {row[1]: row for row in db.execute("PRAGMA table_info(activity_annotations)")}
                    self.assertEqual(0, columns['notes'][3])
                    self.assertIsNone(columns['notes'][4])
                    db.execute("INSERT INTO activity_annotations (provider,record_id) VALUES ('provider','new-no-override')")
                    self.assertIsNone(db.execute("SELECT notes FROM activity_annotations WHERE record_id='new-no-override'").fetchone()[0])
                    db.execute("DELETE FROM shoes WHERE id='shoe'")
                    self.assertEqual(0, db.execute("SELECT COUNT(*) FROM activity_annotations WHERE shoe_id IS NOT NULL").fetchone()[0])
                    self.assertEqual([], db.execute("PRAGMA foreign_key_check").fetchall())
                finally:
                    db.close()

    def test_v2_annotation_rebuild_failure_rolls_back_data_and_version(self):
        db = self.make_v2()
        try:
            db.execute("CREATE TABLE activity_annotations_v3 (collision TEXT)")
            before = self.snapshot(db)
            with self.assertRaises(sqlite3.OperationalError):
                migrate_to_latest(db)
            self.assertEqual(2, db.execute("PRAGMA user_version").fetchone()[0])
            self.assertEqual(before, self.snapshot(db))
            columns = {row[1]: row for row in db.execute("PRAGMA table_info(activity_annotations)")}
            self.assertEqual(1, columns['notes'][3])
        finally:
            db.close()

    def test_v1_failure_during_v3_rolls_back_all_intermediate_v2_tables(self):
        db = sqlite3.connect(":memory:")
        try:
            create_schema(db, version=1, frozen=True)
            db.execute("INSERT INTO onboarding_draft VALUES (1,'{\"step\":2}')")
            db.execute("CREATE TABLE activity_annotations_v3 (collision TEXT)")
            db.commit()
            before = self.snapshot(db)
            with self.assertRaises(sqlite3.OperationalError):
                migrate_to_latest(db)
            self.assertEqual(1, db.execute("PRAGMA user_version").fetchone()[0])
            self.assertEqual(before, self.snapshot(db))
            self.assertIsNone(db.execute("SELECT name FROM sqlite_master WHERE name='activities'").fetchone())
        finally:
            db.close()

    def test_unsupported_source_and_target_paths_are_rejected_before_writes(self):
        for source, target in ((0,6), (6,6), (99,6), (1,2), (2,2), (1,11), (2,11), (1,30), (2,30), (14,14)):
            with self.subTest(source=source, target=target):
                db = self.make_v2()
                try:
                    db.execute(f"PRAGMA user_version={source}")
                    before = self.snapshot(db)
                    schema_before = db.execute("SELECT type,name,sql FROM sqlite_master ORDER BY type,name").fetchall()
                    with self.assertRaises(ValueError):
                        migrate_to_latest(db, target)
                    self.assertEqual(source, db.execute("PRAGMA user_version").fetchone()[0])
                    self.assertEqual(before, self.snapshot(db))
                    self.assertEqual(schema_before, db.execute("SELECT type,name,sql FROM sqlite_master ORDER BY type,name").fetchall())
                finally:
                    db.close()


class CoachingSchemaTest(unittest.TestCase):
    def test_version_three_upgrade_preserves_every_existing_table(self):
        db = sqlite3.connect(":memory:")
        try:
            create_schema(db, version=3)
            db.execute("INSERT INTO settings VALUES ('existing','retained')")
            db.commit()
            migrate_to_latest(db)
            self.assertEqual([('existing','retained')], db.execute("SELECT * FROM settings").fetchall())
            self.assertEqual([], db.execute("PRAGMA foreign_key_check").fetchall())
            self.assertEqual(14, db.execute("PRAGMA user_version").fetchone()[0])
        finally:
            db.close()

    def test_one_current_version_foreign_keys_and_unique_versions(self):
        db = sqlite3.connect(":memory:")
        try:
            create_schema(db)
            db.execute("INSERT INTO coach_plan_versions VALUES ('v1','p',1,'{}')")
            db.execute("INSERT INTO coach_current_plan VALUES (1,'v1')")
            with self.assertRaises(sqlite3.IntegrityError):
                db.execute("INSERT INTO coach_current_plan VALUES (2,'v1')")
            with self.assertRaises(sqlite3.IntegrityError):
                db.execute("INSERT INTO coach_plan_versions VALUES ('duplicate','p',1,'{}')")
            with self.assertRaises(sqlite3.IntegrityError):
                db.execute("DELETE FROM coach_plan_versions WHERE id='v1'")
        finally:
            db.close()

    def test_failed_version_four_upgrade_rolls_back_and_retains_version_three(self):
        db = sqlite3.connect(":memory:")
        try:
            create_schema(db, version=3)
            db.execute("INSERT INTO settings VALUES ('existing','retained')")
            db.execute("CREATE TABLE strength_sessions (collision TEXT)")
            db.commit()
            with self.assertRaises(sqlite3.OperationalError):
                migrate_to_latest(db)
            self.assertEqual(3, db.execute("PRAGMA user_version").fetchone()[0])
            self.assertEqual([('existing','retained')], db.execute("SELECT * FROM settings").fetchall())
            self.assertIsNone(db.execute("SELECT name FROM sqlite_master WHERE name='coach_plan_versions'").fetchone())
        finally:
            db.close()


class EvidenceSchemaTest(unittest.TestCase):
    def test_all_prior_versions_upgrade_and_preserve_profile(self):
        for version in (1,2,3,4):
            db=sqlite3.connect(":memory:")
            try:
                create_schema(db,version=version)
                db.execute("INSERT INTO user_profile VALUES (1,0)")
                db.commit()
                migrate_to_latest(db)
                self.assertEqual([(1,0)],db.execute("SELECT * FROM user_profile").fetchall())
                self.assertEqual(14,db.execute("PRAGMA user_version").fetchone()[0])
                self.assertEqual([],db.execute("PRAGMA foreign_key_check").fetchall())
            finally: db.close()

    def test_kind_and_identity_constraints(self):
        db=sqlite3.connect(":memory:")
        try:
            create_schema(db)
            db.execute("INSERT INTO coach_evidence VALUES ('WEIGHT','w','{}')")
            with self.assertRaises(sqlite3.IntegrityError): db.execute("INSERT INTO coach_evidence VALUES ('WEIGHT','w','{}')")
            with self.assertRaises(sqlite3.IntegrityError): db.execute("INSERT INTO coach_evidence VALUES ('UNKNOWN','x','{}')")
            db.execute("INSERT INTO coach_evidence VALUES ('HISTORICAL_PB','w','{}')")
        finally: db.close()

    def test_five_migration_rolls_back_without_touching_four(self):
        db=sqlite3.connect(":memory:")
        try:
            create_schema(db,version=4)
            db.execute("INSERT INTO settings VALUES ('retained','yes')")
            db.execute("CREATE TABLE coach_evidence (collision TEXT)")
            db.commit()
            with self.assertRaises(sqlite3.OperationalError): migrate_to_latest(db)
            self.assertEqual(4,db.execute("PRAGMA user_version").fetchone()[0])
            self.assertEqual([('retained','yes')],db.execute("SELECT * FROM settings").fetchall())
        finally: db.close()


class StrengthChoicesSchemaTest(unittest.TestCase):
    def test_v5_upgrade_normalizes_only_provider_preference(self):
        db=sqlite3.connect(":memory:")
        create_schema(db,version=5)
        db.execute("INSERT INTO settings VALUES ('provider.preference','SAMSUNG_EXPERIMENTAL')")
        db.execute("INSERT INTO settings VALUES ('calendar.view','Month')")
        db.execute("INSERT INTO strength_exercises VALUES ('old','old payload')")
        db.commit()
        migrate_to_latest(db)
        self.assertEqual('HEALTH_CONNECT',db.execute("SELECT setting_value FROM settings WHERE setting_key='provider.preference'").fetchone()[0])
        self.assertEqual('Month',db.execute("SELECT setting_value FROM settings WHERE setting_key='calendar.view'").fetchone()[0])
        self.assertEqual([('old','old payload')],db.execute("SELECT * FROM strength_exercises").fetchall())
        db.close()

    def test_failed_v6_rolls_back_setting_normalization(self):
        db=sqlite3.connect(":memory:");create_schema(db,version=5)
        db.execute("INSERT INTO settings VALUES ('provider.preference','SAMSUNG_EXPERIMENTAL')")
        db.execute("CREATE TABLE strength_user_state (collision TEXT)");db.commit()
        with self.assertRaises(sqlite3.OperationalError):migrate_to_latest(db)
        self.assertEqual(5,db.execute("PRAGMA user_version").fetchone()[0])
        self.assertEqual('SAMSUNG_EXPERIMENTAL',db.execute("SELECT setting_value FROM settings").fetchone()[0]);db.close()

    def test_user_choice_constraints(self):
        db=sqlite3.connect(":memory:");create_schema(db)
        with self.assertRaises(sqlite3.IntegrityError):db.execute("INSERT INTO strength_user_state VALUES ('x',2,0)")
        db.close()

class RecordingMigrationSchemaTest(unittest.TestCase):
    def test_every_supported_version_retains_old_rows_and_adds_recording_tables(self):
        for old in range(1,7):
            db=sqlite3.connect(":memory:");create_schema(db,version=old)
            db.execute("INSERT INTO user_profile VALUES (1,0)");db.commit()
            before={name:db.execute("SELECT * FROM "+name).fetchall() for (name,) in db.execute("SELECT name FROM sqlite_master WHERE type='table'").fetchall()}
            migrate_to_latest(db)
            for name,rows in before.items():self.assertEqual(rows,db.execute("SELECT * FROM "+name).fetchall())
            self.assertEqual(14,db.execute("PRAGMA user_version").fetchone()[0]);db.close()

    def test_only_one_unfinished_run_and_orphan_points_rejected(self):
        db=sqlite3.connect(":memory:");create_schema(db)
        db.execute("INSERT INTO recording_sessions VALUES ('one','ACTIVE','2026-10-22T00:00:00Z',1,1,NULL)")
        with self.assertRaises(sqlite3.IntegrityError):db.execute("INSERT INTO recording_sessions VALUES ('two','PAUSED','2026-10-22T00:00:00Z',1,1,NULL)")
        with self.assertRaises(sqlite3.IntegrityError):db.execute("INSERT INTO recording_points VALUES ('missing',0,'{}')")
        db.close()

    def test_failed_v7_upgrade_preserves_all_old_tables_and_version(self):
        db=sqlite3.connect(":memory:");create_schema(db,version=6)
        db.execute("INSERT INTO settings VALUES ('keep','yes')");db.execute("CREATE TABLE recording_points (collision TEXT)");db.commit()
        with self.assertRaises(sqlite3.OperationalError):migrate_to_latest(db)
        self.assertEqual(6,db.execute("PRAGMA user_version").fetchone()[0]);self.assertEqual('yes',db.execute("SELECT setting_value FROM settings WHERE setting_key='keep'").fetchone()[0])
        self.assertIsNone(db.execute("SELECT name FROM sqlite_master WHERE name='health_observations'").fetchone());db.close()


class SupportMigrationSchemaTest(unittest.TestCase):
    def test_all_supported_upgrades_preserve_old_rows(self):
        for old in range(1,8):
            db=sqlite3.connect(":memory:");create_schema(db,version=old)
            db.execute("INSERT INTO user_profile VALUES (1,0)");db.commit()
            migrate_to_latest(db)
            self.assertEqual(14,db.execute("PRAGMA user_version").fetchone()[0])
            self.assertEqual(1,db.execute("SELECT COUNT(*) FROM user_profile").fetchone()[0])
            db.execute("INSERT INTO coach_support VALUES ('routine','one','{}')")
            with self.assertRaises(sqlite3.IntegrityError):db.execute("INSERT INTO coach_support VALUES ('calendar','one','{}')")
            db.close()
    def test_failure_rolls_back_v8_and_retains_v7(self):
        db=sqlite3.connect(":memory:");create_schema(db,version=7)
        db.execute("INSERT INTO settings VALUES ('keep','yes')");db.execute("CREATE TABLE coach_support (collision TEXT)");db.commit()
        with self.assertRaises(sqlite3.OperationalError):migrate_to_latest(db)
        self.assertEqual(7,db.execute("PRAGMA user_version").fetchone()[0])
        self.assertEqual('yes',db.execute("SELECT setting_value FROM settings WHERE setting_key='keep'").fetchone()[0]);db.close()

class Release08MigrationTest(unittest.TestCase):
    def test_every_supported_schema_retains_user_rows_and_adds_release08(self):
        for old in range(1,9):
            db=sqlite3.connect(":memory:")
            create_schema(db,old)
            db.execute("INSERT INTO onboarding_draft VALUES (1, '{}')")
            db.commit()
            migrate_to_latest(db)
            self.assertEqual(14,db.execute("PRAGMA user_version").fetchone()[0])
            self.assertEqual('{}',db.execute("SELECT payload FROM onboarding_draft").fetchone()[0])
            db.execute("INSERT INTO release08 VALUES ('custom','saved','{}')")
            with self.assertRaises(sqlite3.IntegrityError):db.execute("INSERT INTO release08 VALUES ('unknown','bad','{}')")
            db.close()
    def test_v9_failure_preserves_v8_support_and_schema(self):
        db=sqlite3.connect(":memory:")
        create_schema(db,8)
        db.execute("INSERT INTO coach_support VALUES ('routine','retained','{}')")
        db.execute("CREATE TABLE release08 (collision TEXT)")
        db.commit()
        with self.assertRaises(sqlite3.OperationalError):migrate_to_latest(db)
        self.assertEqual(8,db.execute("PRAGMA user_version").fetchone()[0])
        self.assertEqual('retained',db.execute("SELECT id FROM coach_support").fetchone()[0])
        db.close()

class Release081MigrationTest(unittest.TestCase):
    def test_every_supported_schema_preserves_all_rows_and_adds_history_indexes(self):
        for old in range(1,10):
            db=sqlite3.connect(":memory:");create_schema(db,old)
            db.execute("INSERT INTO onboarding_draft VALUES(1,'kept')");db.commit()
            before={name:db.execute('SELECT * FROM '+name).fetchall() for (name,) in db.execute("SELECT name FROM sqlite_master WHERE type='table'")}
            migrate_to_latest(db)
            for name,rows in before.items():self.assertEqual(rows,db.execute('SELECT * FROM '+name).fetchall())
            indexes={r[0] for r in db.execute("SELECT name FROM sqlite_master WHERE type='index'")}
            self.assertTrue({'activities_history_order','strength_history_order'}<=indexes)
            self.assertEqual(14,db.execute('PRAGMA user_version').fetchone()[0]);db.close()

    def test_history_indexes_are_used_without_raw_sample_queries(self):
        db=sqlite3.connect(":memory:");create_schema(db)
        runs=' '.join(str(r) for r in db.execute('EXPLAIN QUERY PLAN SELECT id,start_millis,payload FROM activities ORDER BY start_millis DESC,id LIMIT 30'))
        strength=' '.join(str(r) for r in db.execute("EXPLAIN QUERY PLAN SELECT id,payload FROM strength_sessions ORDER BY CAST(ROUND((julianday(started_at)-2440587.5)*86400000) AS INTEGER) DESC,id LIMIT 30"))
        self.assertIn('activities_history_order',runs);self.assertIn('strength_history_order',strength)
        self.assertNotIn('recording_points',runs+strength);db.close()

    def test_failed_tenth_schema_rolls_back_indexes_and_keeps_all_records(self):
        db=sqlite3.connect(":memory:");create_schema(db,9)
        db.execute("INSERT INTO settings VALUES('kept','value')")
        # An incompatible object prevents the second index; first index must roll back.
        db.execute('CREATE TABLE strength_history_order(collision TEXT)');db.commit()
        with self.assertRaises(sqlite3.OperationalError):migrate_to_latest(db)
        self.assertEqual(9,db.execute('PRAGMA user_version').fetchone()[0])
        self.assertIsNone(db.execute("SELECT name FROM sqlite_master WHERE name='activities_history_order'").fetchone())
        self.assertEqual('value',db.execute("SELECT setting_value FROM settings WHERE setting_key='kept'").fetchone()[0]);db.close()


class GymExecutionMigrationTest(unittest.TestCase):
    def test_every_supported_schema_retains_existing_data_and_adds_only_typed_gym_tables(self):
        for old in range(1, 14):
            with self.subTest(old=old):
                db = sqlite3.connect(":memory:")
                try:
                    create_schema(db, old)
                    db.execute("INSERT INTO user_profile VALUES(1,0)")
                    db.execute("INSERT INTO onboarding_draft VALUES(1,'retained draft')")
                    if old >= 2:
                        db.execute("INSERT INTO settings VALUES('existing','retained')")
                        db.execute("INSERT INTO activities VALUES('run','manual','run-source',NULL,1000,2000,'run evidence')")
                        db.execute("INSERT INTO shoes VALUES('shoe','shoe evidence',1)")
                        db.execute("INSERT INTO manual_results VALUES('official','run','5k',5000,'2026-10-27','result evidence')")
                        db.execute("INSERT INTO planned_workouts VALUES('planned','2026-10-28',2,'plan evidence')")
                    if old >= 4:
                        db.execute("INSERT INTO strength_sessions VALUES('strength','2026-10-27T12:00:00Z','actual sets and PB evidence')")
                        db.execute("INSERT INTO strength_exercises VALUES('custom','custom evidence')")
                    if old >= 5:
                        db.execute("INSERT INTO coach_evidence VALUES('WEEKLY_REVIEW','review','review evidence')")
                    if old >= 6:
                        db.execute("INSERT INTO strength_user_state VALUES('bench-press',1,0)")
                        db.execute("INSERT INTO gym_plan_versions VALUES('gym:v1','gym',1,'prescription evidence')")
                        db.execute("INSERT INTO gym_current VALUES(1,'gym:v1')")
                    if old >= 7:
                        db.execute("INSERT INTO health_observations VALUES('sleep','SLEEP','2026-10-27','a','b',450,'provider','imported')")
                        db.execute("INSERT INTO recording_sessions VALUES('recorded','FINISHED','2026-10-27T12:00:00Z',1,2,'run')")
                        db.execute("INSERT INTO recording_points VALUES('recorded',0,'accepted GPS evidence')")
                    if old >= 8:
                        db.execute("INSERT INTO coach_support VALUES('dream','run','immutable assignment')")
                    if old >= 9:
                        db.execute("INSERT INTO release08 VALUES('origin','run','spontaneous provenance')")
                    db.commit()
                    before = AnnotationMigrationSchemaTest.snapshot(db)
                    migrate_to_latest(db)
                    after = AnnotationMigrationSchemaTest.snapshot(db)
                    self.assertEqual(before, {name: after[name] for name in before})
                    self.assertEqual(14, db.execute("PRAGMA user_version").fetchone()[0])
                    self.assertEqual([], db.execute("PRAGMA foreign_key_check").fetchall())
                    new_strength = {name for name in set(after) - set(before)
                                    if name.startswith("strength_")}
                    old_strength = {"strength_exercises", "strength_sessions", "strength_user_state"}
                    self.assertEqual({"strength_workout_versions", "strength_workout_preferences",
                                      "strength_executions", "strength_execution_sets", "strength_execution_events",
                                      "strength_association_decisions", "strength_association_targets", "strength_exclusions"}.union(PROGRAMMING_TABLES) - set(before),
                                     new_strength - old_strength)
                finally:
                    db.close()

    def test_late_schema_eleven_failure_rolls_back_ddl_and_retains_schema_ten(self):
        db = sqlite3.connect(":memory:")
        try:
            create_schema(db, 10)
            db.execute("INSERT INTO settings VALUES('keep','yes')")
            db.execute("CREATE TABLE strength_execution_events(collision TEXT)")
            db.commit()
            before = AnnotationMigrationSchemaTest.snapshot(db)
            with self.assertRaises(sqlite3.OperationalError):
                migrate_to_latest(db)
            self.assertEqual(before, AnnotationMigrationSchemaTest.snapshot(db))
            self.assertEqual(10, db.execute("PRAGMA user_version").fetchone()[0])
            self.assertIsNone(db.execute("SELECT name FROM sqlite_master WHERE name='one_unfinished_gym_execution'").fetchone())
        finally:
            db.close()

    @staticmethod
    def add_execution(db, identity="active", state="ACTIVE", workout=None, revision=None):
        db.execute("INSERT INTO strength_executions VALUES(?,1,'CUSTOM',?,'2026-10-27T12:00:00Z','Workout',0,0,0,1,?,?, '{}',?,NULL)",
                   (identity, state, workout, revision, '{}' if state == 'FINISHED' else None))

    def test_one_unfinished_execution_and_terminal_history_coexist(self):
        db = sqlite3.connect(":memory:")
        try:
            create_schema(db)
            self.add_execution(db)
            for state in ("ACTIVE", "PAUSED", "RECOVERY_REQUIRED"):
                with self.subTest(state=state), self.assertRaises(sqlite3.IntegrityError):
                    self.add_execution(db, "second", state)
            self.add_execution(db, "completed", "FINISHED")
            self.add_execution(db, "discarded", "DISCARDED")
            self.assertEqual(3, db.execute("SELECT COUNT(*) FROM strength_executions").fetchone()[0])
        finally:
            db.close()

    def test_workout_revision_foreign_keys_and_actual_identity_constraints(self):
        db = sqlite3.connect(":memory:")
        try:
            create_schema(db)
            with self.assertRaises(sqlite3.IntegrityError):
                self.add_execution(db, workout="missing", revision=1)
            with self.assertRaises(sqlite3.IntegrityError):
                self.add_execution(db, workout="half", revision=None)
            db.execute("INSERT INTO strength_workout_versions VALUES('workout',1,NULL,NULL,'{}')")
            for statement in (
                "INSERT INTO strength_workout_versions VALUES('bad',1,'UNKNOWN','source','{}')",
                "INSERT INTO strength_workout_versions VALUES('bad',1,NULL,'source','{}')",
                "INSERT INTO strength_workout_versions VALUES('bad',1,'ACTUAL_SESSION',NULL,'{}')",
            ):
                with self.subTest(statement=statement), self.assertRaises(sqlite3.IntegrityError):
                    db.execute(statement)
            db.execute("INSERT INTO strength_workout_preferences VALUES('workout',1,1)")
            with self.assertRaises(sqlite3.IntegrityError):
                db.execute("INSERT INTO strength_workout_preferences VALUES('missing',1,1)")
            self.add_execution(db, workout="workout", revision=1)
            with self.assertRaises(sqlite3.IntegrityError):
                db.execute("UPDATE strength_executions SET state='FINISHED'")
            with self.assertRaises(sqlite3.IntegrityError):
                db.execute("UPDATE strength_executions SET accepted_actual='{}'")
            db.execute("INSERT INTO strength_execution_sets VALUES('active',0,'actual','{}')")
            db.execute("INSERT INTO strength_execution_events VALUES('active',0,'{}')")
            for statement in (
                "INSERT INTO strength_execution_sets VALUES('active',1,'actual','{}')",
                "INSERT INTO strength_execution_sets VALUES('active',0,'other','{}')",
                "INSERT INTO strength_execution_events VALUES('active',0,'{}')",
                "INSERT INTO strength_execution_sets VALUES('missing',0,'other','{}')",
                "INSERT INTO strength_execution_events VALUES('missing',0,'{}')",
                "INSERT INTO strength_execution_sets VALUES('active',10000,'other','{}')",
                "INSERT INTO strength_execution_events VALUES('active',50000,'{}')",
            ):
                with self.subTest(statement=statement), self.assertRaises(sqlite3.IntegrityError):
                    db.execute(statement)
            db.execute("DELETE FROM strength_executions WHERE id='active'")
            self.assertEqual(0, db.execute("SELECT COUNT(*) FROM strength_execution_sets").fetchone()[0])
            self.assertEqual(0, db.execute("SELECT COUNT(*) FROM strength_execution_events").fetchone()[0])
            self.assertEqual(1, db.execute("SELECT COUNT(*) FROM strength_workout_versions").fetchone()[0])
            self.assertEqual(1, db.execute("SELECT COUNT(*) FROM strength_workout_preferences").fetchone()[0])
        finally:
            db.close()

    def test_row_size_limit_counts_utf8_bytes_not_characters(self):
        db = sqlite3.connect(":memory:")
        try:
            create_schema(db)
            payload = "é" * 131073
            self.assertLess(len(payload), 262144)
            with self.assertRaises(sqlite3.IntegrityError):
                db.execute("INSERT INTO strength_workout_versions VALUES('oversized',1,NULL,NULL,?)", (payload,))
            self.add_execution(db)
            with self.assertRaises(sqlite3.IntegrityError):
                db.execute("INSERT INTO strength_execution_sets VALUES('active',0,'oversized',?)", (payload,))
            with self.assertRaises(sqlite3.IntegrityError):
                db.execute("UPDATE strength_executions SET header=?", (payload,))
        finally:
            db.close()

    def test_summary_history_uses_index_without_hydrating_sets_or_events(self):
        db = sqlite3.connect(":memory:")
        try:
            create_schema(db)
            query = "SELECT id,origin,state,title,started_at,recorded_elapsed,active_millis,set_count,revision FROM strength_executions ORDER BY started_at DESC,id LIMIT 30"
            plan = ' '.join(str(row) for row in db.execute('EXPLAIN QUERY PLAN ' + query))
            self.assertIn('strength_executions_history', plan)
            self.assertNotIn('strength_execution_sets', plan)
            self.assertNotIn('strength_execution_events', plan)
            sources = ' '.join(str(row) for row in db.execute("EXPLAIN QUERY PLAN SELECT payload FROM strength_workout_versions WHERE source_kind='ACTUAL_SESSION' AND source_id='source'"))
            self.assertIn('strength_workout_sources', sources)
        finally:
            db.close()

class GymAssociationMigrationTest(unittest.TestCase):
    def test_twelve_is_additive_from_eleven_with_native_rows_untouched(self):
        db=sqlite3.connect(':memory:')
        try:
            create_schema(db,11)
            GymExecutionMigrationTest.add_execution(db)
            db.execute("INSERT INTO strength_execution_sets VALUES('active',0,'set','retained actual')")
            db.commit();before=AnnotationMigrationSchemaTest.snapshot(db)
            migrate_to_latest(db)
            after=AnnotationMigrationSchemaTest.snapshot(db)
            self.assertEqual(before,{name:after[name] for name in before})
            self.assertEqual(14,db.execute('PRAGMA user_version').fetchone()[0])
            self.assertEqual({'strength_association_decisions','strength_association_targets','strength_exclusions'}.union(PROGRAMMING_TABLES),set(after)-set(before))
        finally:db.close()

    def test_late_twelve_failure_rolls_back_both_new_tables(self):
        db=sqlite3.connect(':memory:')
        try:
            create_schema(db,11);db.execute("INSERT INTO settings VALUES('keep','yes')")
            db.execute('CREATE INDEX strength_association_target ON settings(setting_key)');db.commit()
            before=AnnotationMigrationSchemaTest.snapshot(db)
            with self.assertRaises(sqlite3.OperationalError):migrate_to_latest(db)
            self.assertEqual(before,AnnotationMigrationSchemaTest.snapshot(db))
            self.assertEqual(11,db.execute('PRAGMA user_version').fetchone()[0])
            self.assertIsNone(db.execute("SELECT name FROM sqlite_master WHERE name='strength_association_decisions'").fetchone())
        finally:db.close()

    def test_actual_replacement_cannot_cascade_delete_choices_and_target_index_is_used(self):
        db=sqlite3.connect(':memory:')
        try:
            create_schema(db)
            db.execute("INSERT INTO strength_sessions VALUES('actual','2025-10-28','original')")
            db.execute("INSERT INTO strength_association_decisions VALUES('decision','actual','2025-10-28','{}')")
            db.execute("INSERT INTO strength_association_targets VALUES('actual','plan:v1','session','2025-10-28','decision')")
            db.execute("INSERT OR REPLACE INTO strength_sessions VALUES('actual','2025-10-28','edited')")
            self.assertEqual(1,db.execute('SELECT COUNT(*) FROM strength_association_decisions').fetchone()[0])
            self.assertEqual(1,db.execute('SELECT COUNT(*) FROM strength_association_targets').fetchone()[0])
            plan=' '.join(str(row) for row in db.execute("EXPLAIN QUERY PLAN SELECT session_id FROM strength_association_targets WHERE programme_key='plan:v1'"))
            self.assertIn('strength_association_target',plan)
        finally:db.close()

    def test_current_choice_foreign_key_bounds_and_target_pairs_are_enforced(self):
        db=sqlite3.connect(':memory:')
        try:
            create_schema(db)
            for sql in ("INSERT INTO strength_association_targets VALUES('a',NULL,NULL,NULL,'missing')",
                        "INSERT INTO strength_association_targets VALUES('a','plan:v1',NULL,'date',NULL)",
                        "INSERT INTO strength_association_targets VALUES('a',NULL,NULL,NULL,NULL)"):
                with self.subTest(sql=sql),self.assertRaises(sqlite3.IntegrityError):db.execute(sql)
            with self.assertRaises(sqlite3.IntegrityError):
                db.execute("INSERT INTO strength_association_decisions VALUES('large','a','date',?)",('é'*262145,))
            self.assertEqual([],db.execute('PRAGMA foreign_key_check').fetchall())
        finally:db.close()

class ExerciseExclusionMigrationTest(unittest.TestCase):
    def test_v12_upgrade_preserves_choices_and_does_not_infer_exclusions(self):
        db=sqlite3.connect(":memory:");create_schema(db,12)
        db.execute("INSERT INTO strength_user_state VALUES('bench-press',1,1)");db.commit()
        migrate_to_latest(db)
        self.assertEqual([('bench-press',1,1)],db.execute("SELECT * FROM strength_user_state").fetchall())
        self.assertEqual([],db.execute("SELECT * FROM strength_exclusions").fetchall());db.close()

    def test_exclusion_constraints_and_additive_migration_rollback(self):
        db=sqlite3.connect(":memory:");create_schema(db)
        for identity,reason in [('', 'OTHER'),('x','INJURY_DIAGNOSIS'),('x'*201,'OTHER')]:
            with self.assertRaises(sqlite3.IntegrityError):db.execute("INSERT INTO strength_exclusions VALUES(?,?,?)",(identity,reason,'2026-10-28T12:00:00Z'))
        db.close();db=sqlite3.connect(":memory:");create_schema(db,12)
        db.execute("CREATE TABLE strength_exclusions(collision TEXT)");db.commit()
        before=AnnotationMigrationSchemaTest.snapshot(db)
        with self.assertRaises(sqlite3.OperationalError):migrate_to_latest(db)
        self.assertEqual(before,AnnotationMigrationSchemaTest.snapshot(db))
        self.assertEqual(12,db.execute('PRAGMA user_version').fetchone()[0]);db.close()


class StrengthProgrammingMigrationTest(unittest.TestCase):
    def test_thirteen_upgrade_preserves_every_old_table(self):
        db = sqlite3.connect(':memory:')
        self.addCleanup(db.close)
        create_schema(db, 13)
        db.execute("INSERT INTO settings VALUES('preserve','yes')")
        db.execute("INSERT INTO strength_sessions VALUES('actual','2026-10-28','retained')")
        db.execute("INSERT INTO strength_exclusions VALUES('bench-press','PREFERENCE','2026-10-28T12:00:00Z')")
        db.commit()
        before = AnnotationMigrationSchemaTest.snapshot(db)
        migrate_to_latest(db)
        after = AnnotationMigrationSchemaTest.snapshot(db)
        self.assertEqual(before, {key: after[key] for key in before})
        self.assertEqual(PROGRAMMING_TABLES, set(after) - set(before))
        self.assertEqual(14, db.execute('PRAGMA user_version').fetchone()[0])

    def test_late_fourteen_collision_rolls_back_all_new_tables(self):
        db = sqlite3.connect(':memory:')
        self.addCleanup(db.close)
        create_schema(db, 13)
        db.execute('CREATE TABLE strength_custom_exercises(collision TEXT)')
        db.execute("INSERT INTO settings VALUES('preserve','yes')")
        db.commit()
        before = AnnotationMigrationSchemaTest.snapshot(db)
        with self.assertRaises(sqlite3.OperationalError):
            migrate_to_latest(db)
        self.assertEqual(before, AnnotationMigrationSchemaTest.snapshot(db))
        self.assertEqual(13, db.execute('PRAGMA user_version').fetchone()[0])

    def programming(self):
        db = sqlite3.connect(':memory:')
        self.addCleanup(db.close)
        create_schema(db)
        db.execute("INSERT INTO strength_programme_revisions VALUES('p',1,0,'Name','2026-10-28','2026-12-08','{}')")
        db.execute("INSERT INTO strength_programme_blocks VALUES('p',1,0,'block','{}')")
        return db

    def test_current_foreign_key_lineage_and_unique_dates(self):
        db = self.programming()
        for sql in ["INSERT INTO strength_programme_current VALUES(1,'missing',1)",
                    "INSERT INTO strength_programme_revisions VALUES('p',2,0,'Name','a','b','{}')",
                    "INSERT INTO strength_programme_blocks VALUES('p',1,12,'bad','{}')"]:
            with self.subTest(sql=sql), self.assertRaises(sqlite3.IntegrityError):
                db.execute(sql)
        db.execute("INSERT INTO strength_programme_sessions VALUES('p',1,'block',0,'s','2026-10-28','{}')")
        with self.assertRaises(sqlite3.IntegrityError):
            db.execute("INSERT INTO strength_programme_sessions VALUES('p',1,'block',1,'different','2026-10-28','{}')")
        db.execute("INSERT INTO strength_programme_current VALUES(1,'p',1)")
        with self.assertRaises(sqlite3.IntegrityError):
            db.execute("DELETE FROM strength_programme_revisions")
        self.assertEqual([], db.execute('PRAGMA foreign_key_check').fetchall())

    def test_utf8_limits_and_draft_deletion_do_not_delete_accepted_sessions(self):
        db = self.programming()
        db.execute("INSERT INTO strength_programme_sessions VALUES('p',1,'block',0,'s','2026-10-28','{}')")
        db.execute("INSERT INTO strength_programme_drafts VALUES('draft',1,'p',1,'Name','2026-10-28','{}')")
        db.execute("INSERT INTO strength_programme_draft_blocks VALUES('draft',0,'{}')")
        with self.assertRaises(sqlite3.IntegrityError):
            db.execute("UPDATE strength_programme_sessions SET payload=?", ('é' * 131073,))
        with self.assertRaises(sqlite3.IntegrityError):
            db.execute("INSERT INTO strength_custom_exercises VALUES('custom-x',?)", ('é' * 32769,))
        db.execute("DELETE FROM strength_programme_drafts")
        self.assertEqual(0, db.execute('SELECT COUNT(*) FROM strength_programme_draft_blocks').fetchone()[0])
        self.assertEqual(1, db.execute('SELECT COUNT(*) FROM strength_programme_sessions').fetchone()[0])

    def test_summary_query_uses_history_index_without_loading_sessions(self):
        db = self.programming()
        query = 'SELECT programme_id,revision,name,start_date,end_date FROM strength_programme_revisions ORDER BY start_date DESC,programme_id,revision DESC LIMIT 20 OFFSET 0'
        plan = ' '.join(str(row) for row in db.execute('EXPLAIN QUERY PLAN ' + query))
        self.assertIn('strength_programme_history', plan)
        self.assertNotIn('strength_programme_sessions', plan)
        self.assertNotIn('TEMP B-TREE', plan)

class ConcreteDraftMigrationTest(unittest.TestCase):
    def database(self, version=14):
        db = sqlite3.connect(':memory:')
        self.addCleanup(db.close)
        create_schema(db, version)
        return db

    def test_every_supported_schema_upgrades_to_fifteen(self):
        for version in range(1, 15):
            with self.subTest(version=version):
                db = self.database(version)
                db.execute("INSERT INTO settings VALUES('retained','yes')") if version >= 2 else None
                db.commit()
                before = AnnotationMigrationSchemaTest.snapshot(db)
                migrate_to_latest(db, 15)
                after = AnnotationMigrationSchemaTest.snapshot(db)
                self.assertEqual(before, {key: after[key] for key in before})
                self.assertEqual(15, db.execute('PRAGMA user_version').fetchone()[0])
                self.assertEqual([], db.execute('PRAGMA foreign_key_check').fetchall())

    def test_late_fifteen_collision_rolls_back_fourteen_as_well(self):
        db = self.database(13)
        db.execute('CREATE TABLE strength_concrete_draft_workouts(collision TEXT)')
        db.commit()
        before = AnnotationMigrationSchemaTest.snapshot(db)
        with self.assertRaises(sqlite3.OperationalError):
            migrate_to_latest(db, 15)
        self.assertEqual(before, AnnotationMigrationSchemaTest.snapshot(db))
        self.assertEqual(13, db.execute('PRAGMA user_version').fetchone()[0])

    def test_concrete_child_bounds_uniqueness_and_delete_preserve_actuals(self):
        db = self.database(15)
        db.execute("INSERT INTO strength_sessions VALUES('actual','2026-11-04','actual evidence')")
        db.execute("INSERT INTO strength_concrete_drafts VALUES('d',1,'p',1,'Draft','2026-11-04','2026-12-15','{}')")
        db.execute("INSERT INTO strength_concrete_draft_blocks VALUES('d','b',0,'{}')")
        db.execute("INSERT INTO strength_concrete_draft_workouts VALUES('d','b',0,'w','2026-11-04','{}')")
        for sql in ["INSERT INTO strength_concrete_draft_blocks VALUES('d','c',0,'{}')",
                    "INSERT INTO strength_concrete_draft_workouts VALUES('d','b',1,'w2','2026-11-04','{}')",
                    "INSERT INTO strength_concrete_draft_workouts VALUES('d','missing',1,'w2','2026-11-05','{}')",
                    "UPDATE strength_concrete_draft_blocks SET position=12"]:
            with self.subTest(sql=sql), self.assertRaises(sqlite3.IntegrityError):
                db.execute(sql)
        with self.assertRaises(sqlite3.IntegrityError):
            db.execute("UPDATE strength_concrete_draft_workouts SET payload=?", ('é' * 131073,))
        db.execute("DELETE FROM strength_concrete_drafts")
        self.assertEqual(0, db.execute('SELECT COUNT(*) FROM strength_concrete_draft_workouts').fetchone()[0])
        self.assertEqual(0, db.execute('SELECT COUNT(*) FROM strength_concrete_draft_blocks').fetchone()[0])
        self.assertEqual('actual evidence', db.execute('SELECT payload FROM strength_sessions').fetchone()[0])

    def test_summary_index_avoids_workout_hydration(self):
        db = self.database(15)
        plan = ' '.join(str(row) for row in db.execute('EXPLAIN QUERY PLAN SELECT id,name FROM strength_concrete_drafts ORDER BY start_date DESC,id LIMIT 20'))
        self.assertIn('strength_concrete_draft_order', plan)
        self.assertNotIn('strength_concrete_draft_workouts', plan)
        self.assertNotIn('TEMP B-TREE', plan)


class GymToolsSchemaTest(unittest.TestCase):
    def test_schema15_upgrade_keeps_history_and_adds_only_typed_tools(self):
        db=sqlite3.connect(':memory:');create_schema(db,15)
        before={r[0] for r in db.execute("SELECT name FROM sqlite_master WHERE type='table'")}
        migrate_to_latest(db,16)
        after={r[0] for r in db.execute("SELECT name FROM sqlite_master WHERE type='table'")}
        self.assertEqual(after-before,{'gym_rest_preferences','gym_rest_timers'})
        self.assertEqual(db.execute('PRAGMA foreign_key_check').fetchall(),[])
        self.assertEqual(db.execute('PRAGMA user_version').fetchone()[0],16)
        self.assertTrue(before.issubset(after))
    def test_all_supported_historical_schemas_upgrade_to_tools(self):
        for version in range(1,16):
            with self.subTest(version=version):
                db=sqlite3.connect(':memory:')
                create_schema(db,version)
                migrate_to_latest(db,16)
                self.assertEqual(db.execute('PRAGMA user_version').fetchone()[0],16)
                self.assertEqual(db.execute('PRAGMA foreign_key_check').fetchall(),[])
                self.assertIsNotNone(db.execute("SELECT name FROM sqlite_master WHERE name='gym_rest_timers'").fetchone())
                db.close()
    def test_bad_preferences_and_orphan_timers_rejected(self):
        db=sqlite3.connect(':memory:');create_schema(db,16)
        for seconds in [-1,1801]:
            with self.assertRaises(sqlite3.IntegrityError):
                db.execute('INSERT INTO gym_rest_preferences VALUES(1,?,1,0,0,0)',(seconds,))
        with self.assertRaises(sqlite3.IntegrityError):
            db.execute("INSERT INTO gym_rest_timers VALUES('missing','manual','RUNNING','epoch',0,1000,1000)")

class AchievementsSchemaTest(unittest.TestCase):
    def test_all_supported_upgrades_add_only_normalized_recognition(self):
        for version in range(1,17):
            with self.subTest(version=version):
                db=sqlite3.connect(':memory:');create_schema(db,version)
                migrate_to_latest(db,17)
                self.assertEqual(db.execute('PRAGMA user_version').fetchone()[0],17)
                self.assertEqual(db.execute('PRAGMA foreign_key_check').fetchall(),[])
                db.close()
    def test_awards_require_valid_definitions_and_unique_source_evidence(self):
        db=sqlite3.connect(':memory:');create_schema(db,17)
        with self.assertRaises(sqlite3.IntegrityError):
            db.execute("INSERT INTO training_milestones VALUES('made-up','2026-01-01','2026-01-01')")
        db.execute("INSERT INTO training_milestones VALUES('FIRST_GYM','2026-01-01','2026-01-01')")
        with self.assertRaises(sqlite3.IntegrityError):
            db.execute("INSERT INTO training_milestone_sources VALUES('FIRST_GYM',0,'GYM','one','2026-01-01',0,100)")
        db.execute("INSERT INTO training_milestone_sources VALUES('FIRST_GYM',0,'GYM','one','2026-01-01',0,NULL)")
        with self.assertRaises(sqlite3.IntegrityError):
            db.execute("INSERT INTO training_milestone_sources VALUES('FIRST_GYM',1,'GYM','one','2026-01-01',0,NULL)")
    def test_later_migration_failure_rolls_back_all_added_tables(self):
        db=sqlite3.connect(':memory:');create_schema(db,15)
        db.execute('CREATE TABLE training_milestone_sources (conflict TEXT)');db.commit()
        with self.assertRaises(sqlite3.OperationalError):migrate_to_latest(db,17)
        self.assertEqual(db.execute('PRAGMA user_version').fetchone()[0],15)
        self.assertIsNone(db.execute("SELECT name FROM sqlite_master WHERE name='gym_rest_timers'").fetchone())
        self.assertIsNone(db.execute("SELECT name FROM sqlite_master WHERE name='training_milestones'").fetchone())


class BodySchemaTest(unittest.TestCase):
    def test_all_supported_upgrades_to_eighteen_preserve_existing_settings(self):
        for version in range(1,18):
            with self.subTest(version=version):
                db=sqlite3.connect(':memory:');create_schema(db,version)
                if version >= 2: db.execute("INSERT INTO settings VALUES('old','retained')");db.commit()
                migrate_to_latest(db,18)
                self.assertEqual(18,db.execute('PRAGMA user_version').fetchone()[0])
                if version >= 2:self.assertEqual('retained',db.execute("SELECT setting_value FROM settings WHERE setting_key='old'").fetchone()[0])
                self.assertEqual(0,db.execute('SELECT COUNT(*) FROM body_heights').fetchone()[0])
                db.close()

    def test_height_source_identity_and_atomic_basis_constraints(self):
        db=sqlite3.connect(':memory:');create_schema(db,18)
        db.execute("INSERT INTO body_heights VALUES('h',1.78,'2026-11-05T12:00:00Z',1793880000,0,NULL,'manual','h',NULL,NULL)")
        with self.assertRaises(sqlite3.IntegrityError):
            db.execute("INSERT INTO body_heights VALUES('other',1.79,'2026-11-05T12:00:00Z',1793880000,0,NULL,'manual','h',NULL,NULL)")
        with self.assertRaises(sqlite3.IntegrityError):
            db.execute("INSERT INTO body_guidance_preferences VALUES(1,1,'CENTIMETRES','missing',NULL,80)")
        db.execute("INSERT INTO body_guidance_preferences VALUES(1,0,'INCHES',NULL,NULL,NULL)")
        self.assertEqual(1,db.execute('SELECT COUNT(*) FROM body_heights').fetchone()[0])
        db.close()

class DetailRetentionSchemaTest(unittest.TestCase):
    def test_all_supported_upgrades_protect_existing_detail(self):
        for old in range(1,19):
            with self.subTest(old=old):
                db=sqlite3.connect(':memory:');create_schema(db,old)
                if old>=2:db.execute("INSERT INTO settings VALUES('keep','yes')");db.commit()
                migrate_to_latest(db,19)
                self.assertEqual(('KEEP_FOREVER','EXISTING_UNREVIEWED',None,None),db.execute('SELECT policy,choice,chosen_at,choice_id FROM detail_retention_preferences').fetchone())
                self.assertEqual([],db.execute('PRAGMA foreign_key_check').fetchall())
                if old>=2:self.assertEqual('yes',db.execute("SELECT setting_value FROM settings WHERE setting_key='keep'").fetchone()[0])
                db.close()
    def test_unacknowledged_shorter_retention_is_invalid(self):
        db=sqlite3.connect(':memory:');create_schema(db,19)
        with self.assertRaises(sqlite3.IntegrityError):db.execute("UPDATE detail_retention_preferences SET policy='LAST_24_MONTHS'")
        with self.assertRaises(sqlite3.IntegrityError):db.execute("UPDATE detail_retention_preferences SET choice='ACKNOWLEDGED'")
        db.close()
    def test_failed_migration_keeps_old_database(self):
        db=sqlite3.connect(':memory:');create_schema(db,18)
        db.execute('CREATE TABLE detail_retention_state (conflict TEXT)');db.commit()
        with self.assertRaises(sqlite3.OperationalError):migrate_to_latest(db,19)
        self.assertEqual(18,db.execute('PRAGMA user_version').fetchone()[0])
        self.assertIsNone(db.execute("SELECT name FROM sqlite_master WHERE name='detail_retention_preferences'").fetchone())
        db.close()

class ClimbingSchemaTest(unittest.TestCase):
    def test_every_supported_upgrade_adds_climbing_and_keeps_existing_rows(self):
        for old in range(1,20):
            with self.subTest(old=old):
                db=sqlite3.connect(':memory:');create_schema(db,old)
                if old>=2:db.execute("INSERT INTO settings VALUES('keep','yes')");db.commit()
                migrate_to_latest(db,20)
                self.assertEqual(20,db.execute('PRAGMA user_version').fetchone()[0])
                for table in ('climbing_sessions','climbing_session_draft','climbing_preferences'):
                    self.assertEqual(0,db.execute(f'SELECT COUNT(*) FROM {table}').fetchone()[0])
                self.assertEqual([],db.execute('PRAGMA foreign_key_check').fetchall())
                if old>=2:self.assertEqual('yes',db.execute("SELECT setting_value FROM settings WHERE setting_key='keep'").fetchone()[0])
                db.close()
    def test_constraints_keep_one_draft_one_preference_and_bounded_payloads(self):
        db=sqlite3.connect(':memory:');create_schema(db,20)
        db.execute("INSERT INTO climbing_sessions VALUES('a',100,'{}')")
        with self.assertRaises(sqlite3.IntegrityError):db.execute("INSERT INTO climbing_sessions VALUES('a',101,'{}')")
        with self.assertRaises(sqlite3.IntegrityError):db.execute("INSERT INTO climbing_sessions VALUES('big',1,?)",('x'*262145,))
        db.execute("INSERT INTO climbing_session_draft VALUES(1,'{}')")
        with self.assertRaises(sqlite3.IntegrityError):db.execute("INSERT INTO climbing_session_draft VALUES(2,'{}')")
        db.execute("INSERT INTO climbing_preferences VALUES(1,'FONTAINEBLEAU')")
        with self.assertRaises(sqlite3.IntegrityError):db.execute("UPDATE climbing_preferences SET grade_system='YDS'")
        self.assertIn('climbing_sessions_by_start',[r[0] for r in db.execute("SELECT name FROM sqlite_master WHERE type='index'")])
        db.close()
    def test_failed_migration_keeps_schema_nineteen(self):
        db=sqlite3.connect(':memory:');create_schema(db,19)
        db.execute('CREATE TABLE climbing_preferences (conflict TEXT)');db.commit()
        with self.assertRaises(sqlite3.OperationalError):migrate_to_latest(db,20)
        self.assertEqual(19,db.execute('PRAGMA user_version').fetchone()[0])
        self.assertIsNone(db.execute("SELECT name FROM sqlite_master WHERE name='climbing_sessions'").fetchone())
        db.close()

class SeasonSchemaTest(unittest.TestCase):
    TABLES=('season_races','climbing_projects','planned_climbs','wellbeing_check_ins','wellbeing_adjustments')
    def goal(self,db,*row):
        db.execute("INSERT INTO user_profile VALUES(1,0)")
        db.execute("INSERT INTO race_goal(user_id,distance,race_name,race_date,goal_mode,target_seconds) VALUES(1,?,?,?,?,?)",row);db.commit()
    def test_every_supported_upgrade_copies_one_race_and_changes_nothing_else(self):
        for old in range(1,21):
            with self.subTest(old=old):
                db=sqlite3.connect(':memory:');create_schema(db,old)
                self.goal(db,'HALF_MARATHON','Spring half','2027-05-16','TARGET_TIME',6300)
                before=db.execute('SELECT * FROM race_goal').fetchall()
                migrate_to_latest(db,21)
                self.assertEqual(21,db.execute('PRAGMA user_version').fetchone()[0])
                self.assertEqual([('first-race','HALF_MARATHON','Spring half','2027-05-16','TARGET_TIME',6300,'A','UPCOMING',None,'UNKNOWN')],db.execute('SELECT * FROM season_races').fetchall())
                self.assertEqual(before,db.execute('SELECT * FROM race_goal').fetchall())
                for table in self.TABLES[1:]:self.assertEqual(0,db.execute(f'SELECT COUNT(*) FROM {table}').fetchone()[0])
                self.assertEqual([],db.execute('PRAGMA foreign_key_check').fetchall())
                self.assertEqual('ok',db.execute('PRAGMA integrity_check').fetchone()[0]);db.close()
    def test_no_race_is_invented_without_a_date(self):
        for row in (('GENERAL_FITNESS','',None,'FINISH',None),('TEN_K','',None,'FINISH',None)):
            db=sqlite3.connect(':memory:');create_schema(db,20);self.goal(db,*row);migrate_to_latest(db,21)
            self.assertEqual(0,db.execute('SELECT COUNT(*) FROM season_races').fetchone()[0]);db.close()
    def test_one_race_a_day_except_cancelled(self):
        db=sqlite3.connect(':memory:');create_schema(db,21)
        add=lambda i,state:db.execute("INSERT INTO season_races VALUES(?,'TEN_K','','2027-05-16','FINISH',NULL,'B',?,NULL,'UNKNOWN')",(i,state))
        add('a','CANCELLED');add('b','UPCOMING');add('c','CANCELLED')
        with self.assertRaises(sqlite3.IntegrityError):add('d','COMPLETED')
        db.close()
    def test_failed_migration_keeps_schema_twenty(self):
        db=sqlite3.connect(':memory:');create_schema(db,20)
        db.execute('CREATE TABLE wellbeing_adjustments (conflict TEXT)');db.commit()
        with self.assertRaises(sqlite3.OperationalError):migrate_to_latest(db,21)
        self.assertEqual(20,db.execute('PRAGMA user_version').fetchone()[0])
        self.assertIsNone(db.execute("SELECT name FROM sqlite_master WHERE name='season_races'").fetchone());db.close()

class HealthSignalSchemaTest(unittest.TestCase):
    ROW=('rhr:a','RESTING_HR','2026-12-01','2026-12-01T06:00:00Z','2026-12-01T06:00:00Z',52.0,'watch','2026-12-01T07:00:00Z')
    def test_every_supported_upgrade_keeps_readings_and_adds_empty_tables(self):
        for old in range(1,22):
            with self.subTest(old=old):
                db=sqlite3.connect(':memory:');create_schema(db,old)
                if old>=7:db.execute('INSERT INTO health_observations VALUES(?,?,?,?,?,?,?,?)',self.ROW);db.commit()
                migrate_to_latest(db,22)
                self.assertEqual(22,db.execute('PRAGMA user_version').fetchone()[0])
                self.assertEqual([self.ROW] if old>=7 else [],db.execute('SELECT * FROM health_observations').fetchall())
                for table in ('health_observation_details','health_import_state','health_exports'):self.assertEqual(0,db.execute(f'SELECT COUNT(*) FROM {table}').fetchone()[0])
                self.assertEqual([],db.execute('PRAGMA foreign_key_check').fetchall())
                self.assertEqual('ok',db.execute('PRAGMA integrity_check').fetchone()[0]);db.close()
    def test_failed_migration_keeps_schema_twenty_one(self):
        db=sqlite3.connect(':memory:');create_schema(db,21)
        db.execute('CREATE TABLE health_exports (conflict TEXT)');db.commit()
        with self.assertRaises(sqlite3.OperationalError):migrate_to_latest(db,22)
        self.assertEqual(21,db.execute('PRAGMA user_version').fetchone()[0])
        self.assertIsNone(db.execute("SELECT name FROM sqlite_master WHERE name='health_import_state'").fetchone());db.close()

class StrengthGoalSchemaTest(unittest.TestCase):
    def test_every_supported_upgrade_adds_no_goal(self):
        for old in range(1,23):
            with self.subTest(old=old):
                db=sqlite3.connect(':memory:');create_schema(db,old);migrate_to_latest(db,23)
                self.assertEqual(23,db.execute('PRAGMA user_version').fetchone()[0])
                self.assertEqual(0,db.execute('SELECT COUNT(*) FROM strength_goals').fetchone()[0])
                self.assertEqual([],db.execute('PRAGMA foreign_key_check').fetchall())
                self.assertEqual('ok',db.execute('PRAGMA integrity_check').fetchone()[0]);db.close()
    def test_failed_migration_keeps_schema_twenty_two(self):
        db=sqlite3.connect(':memory:');create_schema(db,22)
        db.execute('CREATE TABLE strength_goals (conflict TEXT)');db.commit()
        with self.assertRaises(sqlite3.OperationalError):migrate_to_latest(db,23)
        self.assertEqual(22,db.execute('PRAGMA user_version').fetchone()[0]);db.close()

class WorkoutStructureSchemaTest(unittest.TestCase):
    def test_every_supported_upgrade_adds_no_structure(self):
        for old in range(1,24):
            with self.subTest(old=old):
                db=sqlite3.connect(':memory:');create_schema(db,old);migrate_to_latest(db,24)
                self.assertEqual(24,db.execute('PRAGMA user_version').fetchone()[0])
                self.assertEqual(0,db.execute('SELECT COUNT(*) FROM workout_structures').fetchone()[0])
                self.assertEqual([],db.execute('PRAGMA foreign_key_check').fetchall())
                self.assertEqual('ok',db.execute('PRAGMA integrity_check').fetchone()[0]);db.close()
    def test_failed_migration_keeps_schema_twenty_three(self):
        db=sqlite3.connect(':memory:');create_schema(db,23)
        db.execute('CREATE TABLE workout_structures (conflict TEXT)');db.commit()
        with self.assertRaises(sqlite3.OperationalError):migrate_to_latest(db,24)
        self.assertEqual(23,db.execute('PRAGMA user_version').fetchone()[0]);db.close()

class HyroxSeasonSchemaTest(unittest.TestCase):
    def test_every_supported_upgrade_keeps_races_and_adds_no_hyrox(self):
        for old in range(1,25):
            with self.subTest(old=old):
                db=sqlite3.connect(':memory:');create_schema(db,old)
                if old>=21:
                    db.execute("INSERT INTO season_races VALUES('a','MARATHON','Spring','2027-04-18','TARGET_TIME',12600,'A','COMPLETED','run-1','HARD')")
                    db.execute("INSERT INTO season_races VALUES('b','TEN_K','','2027-04-18','FINISH',NULL,'C','CANCELLED',NULL,'UNKNOWN')");db.commit()
                before=db.execute('SELECT * FROM season_races ORDER BY id').fetchall() if old>=21 else []
                migrate_to_latest(db,25)
                self.assertEqual(before,[r[:-1] for r in db.execute('SELECT * FROM season_races ORDER BY id')])
                self.assertEqual(0,db.execute('SELECT COUNT(*) FROM season_races WHERE hyrox IS NOT NULL').fetchone()[0])
                self.assertEqual([],db.execute('PRAGMA foreign_key_check').fetchall())
                self.assertEqual('ok',db.execute('PRAGMA integrity_check').fetchone()[0]);db.close()
    def test_only_a_hyrox_race_has_details_and_days_stay_unique(self):
        db=sqlite3.connect(':memory:');create_schema(db,25)
        add=lambda id,d,day,h:db.execute("INSERT INTO season_races VALUES(?,?,'',?,'FINISH',NULL,'A','UPCOMING',NULL,'UNKNOWN',?)",(id,d,day,h))
        add('h','HYROX','2027-05-01','{}')
        for bad in (('x','HYROX','2027-05-02',None),('x','TEN_K','2027-05-02','{}'),('x','TEN_K','2027-05-01',None),('x','RELAY','2027-05-02',None)):
            with self.assertRaises(sqlite3.IntegrityError):add(*bad)
        db.close()
    def test_failed_migration_keeps_schema_twenty_four(self):
        db=sqlite3.connect(':memory:');create_schema(db,24)
        db.execute('CREATE TABLE season_races_next (conflict TEXT)');db.commit()
        with self.assertRaises(sqlite3.OperationalError):migrate_to_latest(db,25)
        self.assertEqual(24,db.execute('PRAGMA user_version').fetchone()[0]);db.close()

class AdviceChoiceSchemaTest(unittest.TestCase):
    def test_every_supported_upgrade_keeps_choices_and_check_ins(self):
        for old in range(1,26):
            with self.subTest(old=old):
                db=sqlite3.connect(':memory:');create_schema(db,old)
                if old>=21:
                    db.execute("INSERT INTO wellbeing_check_ins VALUES('c',1,'{}')")
                    db.execute("INSERT INTO wellbeing_adjustments VALUES('a','c','{}')");db.commit()
                before=db.execute('SELECT * FROM wellbeing_adjustments').fetchall() if old>=21 else []
                migrate_to_latest(db,26)
                self.assertEqual(before,db.execute('SELECT * FROM wellbeing_adjustments').fetchall())
                db.execute("INSERT INTO wellbeing_adjustments VALUES('b',NULL,'{}')")
                with self.assertRaises(sqlite3.IntegrityError):db.execute("INSERT INTO wellbeing_adjustments VALUES('x','missing','{}')")
                self.assertEqual([],db.execute('PRAGMA foreign_key_check').fetchall())
                self.assertEqual('ok',db.execute('PRAGMA integrity_check').fetchone()[0]);db.close()
    def test_failed_migration_keeps_schema_twenty_five(self):
        db=sqlite3.connect(':memory:');create_schema(db,25)
        db.execute('CREATE TABLE wellbeing_adjustments_next (conflict TEXT)');db.commit()
        with self.assertRaises(sqlite3.OperationalError):migrate_to_latest(db,26)
        self.assertEqual(25,db.execute('PRAGMA user_version').fetchone()[0]);db.close()

class TrainingPlaceSchemaTest(unittest.TestCase):
    def test_every_supported_upgrade_keeps_timers_and_adds_no_place(self):
        for old in range(1,27):
            with self.subTest(old=old):
                db=sqlite3.connect(':memory:');create_schema(db,old)
                has=db.execute("SELECT 1 FROM sqlite_master WHERE name='gym_rest_preferences'").fetchone()
                if has:
                    db.execute('INSERT INTO gym_rest_preferences VALUES(1,75,1,1,0,1)');db.commit()
                migrate_to_latest(db,27)
                self.assertEqual(27,db.execute('PRAGMA user_version').fetchone()[0])
                self.assertEqual([(1,75,1,1,0,1,None,None,None)] if has else [],db.execute('SELECT * FROM gym_rest_preferences').fetchall())
                self.assertEqual(0,db.execute('SELECT COUNT(*) FROM training_places').fetchone()[0])
                self.assertEqual(0,db.execute('SELECT COUNT(*) FROM exercise_names').fetchone()[0])
                self.assertEqual([],db.execute('PRAGMA foreign_key_check').fetchall())
                self.assertEqual('ok',db.execute('PRAGMA integrity_check').fetchone()[0]);db.close()
    def test_failed_migration_keeps_schema_twenty_six(self):
        db=sqlite3.connect(':memory:');create_schema(db,26)
        db.execute('CREATE TABLE training_places (conflict TEXT)');db.commit()
        with self.assertRaises(sqlite3.OperationalError):migrate_to_latest(db,27)
        self.assertEqual(26,db.execute('PRAGMA user_version').fetchone()[0]);db.close()

    def test_imported_workouts_start_empty_and_twenty_seven_keeps_everything(self):
        db=sqlite3.connect(':memory:');create_schema(db,27)
        db.execute("INSERT INTO strength_sessions VALUES('kept','2026-12-29','retained')");db.commit()
        migrate_to_latest(db,28)
        self.assertEqual([('kept','2026-12-29','retained')],db.execute('SELECT * FROM strength_sessions').fetchall())
        for table in ('imported_workouts','imported_workout_measures'):
            self.assertEqual(0,db.execute(f'SELECT COUNT(*) FROM {table}').fetchone()[0])
        db.execute("PRAGMA foreign_keys=ON")
        db.execute("INSERT INTO imported_workouts VALUES('import:hc:a','hc','a',1,'{}',NULL)")
        db.execute("INSERT INTO imported_workout_measures VALUES('import:hc:a','{}')")
        with self.assertRaises(sqlite3.IntegrityError):db.execute("INSERT INTO imported_workouts VALUES('other','hc','a',1,'{}',NULL)")
        db.execute("DELETE FROM imported_workouts")
        self.assertEqual(0,db.execute('SELECT COUNT(*) FROM imported_workout_measures').fetchone()[0]);db.close()
    def test_failed_migration_keeps_schema_twenty_seven(self):
        db=sqlite3.connect(':memory:');create_schema(db,27)
        db.execute('CREATE TABLE imported_workouts (conflict TEXT)');db.commit()
        with self.assertRaises(sqlite3.OperationalError):migrate_to_latest(db,28)
        self.assertEqual(27,db.execute('PRAGMA user_version').fetchone()[0]);db.close()
    def test_journeys_start_empty_from_every_schema_and_change_nothing(self):
        for old in range(1,29):
            with self.subTest(old=old):
                db=sqlite3.connect(':memory:');create_schema(db,old)
                tables=[r[0] for r in db.execute("SELECT name FROM sqlite_master WHERE type='table'")]
                migrate_to_latest(db,29)
                self.assertEqual(0,db.execute('SELECT COUNT(*) FROM dream_journeys').fetchone()[0])
                for table in tables:db.execute(f'SELECT COUNT(*) FROM "{table}"')
                self.assertEqual('ok',db.execute('PRAGMA integrity_check').fetchone()[0]);db.close()
    def test_failed_migration_keeps_schema_twenty_eight(self):
        db=sqlite3.connect(':memory:');create_schema(db,28)
        db.execute('CREATE TABLE dream_journeys (conflict TEXT)');db.commit()
        with self.assertRaises(sqlite3.OperationalError):migrate_to_latest(db,29)
        self.assertEqual(28,db.execute('PRAGMA user_version').fetchone()[0]);db.close()

if __name__ == "__main__":
    unittest.main(verbosity=2)
