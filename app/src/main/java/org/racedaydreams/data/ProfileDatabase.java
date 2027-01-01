package org.racedaydreams.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteDatabaseCorruptException;
import android.database.sqlite.SQLiteException;
import android.database.sqlite.SQLiteOpenHelper;

/** Owns the local schema. Future versions must supply explicit, non-destructive migrations. */
final class ProfileDatabase extends SQLiteOpenHelper {
    static final String NAME = "racedaydreams.db";
    static final int VERSION = 29;
    private static ProfileDatabase shared;

    /** A shared helper ensures confirmed reset closes every repository's connection pool. */
    static synchronized ProfileDatabase get(Context context) {
        if (shared == null) shared = new ProfileDatabase(context);
        return shared;
    }

    ProfileDatabase(Context context) {
        super(
                context.getApplicationContext(),
                NAME,
                null,
                VERSION,
                db -> {
                    // Android's default corruption handler deletes database files. Preserve them
                    // until
                    // the runner explicitly chooses the app's confirmed local-data reset instead.
                    throw new SQLiteDatabaseCorruptException(
                            "Local data could not be read. The database files have been retained.");
                });
        setWriteAheadLoggingEnabled(true);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        db.setForeignKeyConstraintsEnabled(true);
    }

    /** Runs after any upgrade has committed. An older block that can't be carried over stays. */
    @Override
    public void onOpen(SQLiteDatabase db) {
        if (!db.isReadOnly())
            org.racedaydreams.storage.SqliteStrengthProgrammingKt.convertOlderBlock(
                    new AndroidSqlConnection(() -> db));
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        createVersionOne(db);
        migrateOneToTwo(db);
        migrateTwoToThree(db);
        migrateThreeToFour(db);
        migrateFourToFive(db);
        migrateFiveToSix(db);
        migrateSixToSeven(db);
        migrateSevenToEight(db);
        migrateEightToNine(db);
        migrateNineToTen(db);
        migrateTenToEleven(db);
        migrateElevenToTwelve(db);
        migrateTwelveToThirteen(db);
        migrateThirteenToFourteen(db);
        migrateFourteenToFifteen(db);
        migrateFifteenToSixteen(db);
        migrateSixteenToSeventeen(db);
        migrateSeventeenToEighteen(db);
        migrateEighteenToNineteen(db);
        migrateNineteenToTwenty(db);
        migrateTwentyToTwentyOne(db);
        migrateTwentyOneToTwentyTwo(db);
        migrateTwentyTwoToTwentyThree(db);
        migrateTwentyThreeToTwentyFour(db);
        migrateTwentyFourToTwentyFive(db);
        migrateTwentyFiveToTwentySix(db);
        migrateTwentySixToTwentySeven(db);
        migrateTwentySevenToTwentyEight(db);
        migrateTwentyEightToTwentyNine(db);
        // Only truly new databases receive the new-install default. Upgrades stay protected.
        db.execSQL(
                "UPDATE detail_retention_preferences SET policy='LAST_24_MONTHS',"
                        + " choice='NEW_INSTALL_DEFAULT',chosen_at=?,choice_id=? WHERE id=1",
                new Object[] {
                    java.time.Instant.now().toString(), java.util.UUID.randomUUID().toString()
                });
    }

    private static void createVersionOne(SQLiteDatabase db) {
        // V1_SCHEMA_BEGIN - retained unchanged for migration fixtures.
        db.execSQL(
                "CREATE TABLE user_profile (id INTEGER PRIMARY KEY CHECK(id = 1),"
                        + " performance_eligible INTEGER NOT NULL CHECK(performance_eligible IN (0,"
                        + " 1)))");
        db.execSQL(
                "CREATE TABLE race_goal (user_id INTEGER PRIMARY KEY REFERENCES user_profile(id) ON"
                    + " DELETE CASCADE, distance TEXT NOT NULL, race_name TEXT NOT NULL, race_date"
                    + " TEXT, goal_mode TEXT NOT NULL, target_seconds INTEGER CHECK(target_seconds"
                    + " > 0))");
        db.execSQL(
                "CREATE TABLE training_preferences (user_id INTEGER PRIMARY KEY REFERENCES"
                    + " user_profile(id) ON DELETE CASCADE, strategy TEXT NOT NULL, runs_per_week"
                    + " INTEGER NOT NULL CHECK(runs_per_week BETWEEN 1 AND 7), long_run_day INTEGER"
                    + " CHECK(long_run_day BETWEEN 1 AND 7), schedule_type TEXT NOT NULL, units"
                    + " TEXT NOT NULL)");
        db.execSQL(
                "CREATE TABLE availability_day ("
                        + "user_id INTEGER NOT NULL REFERENCES user_profile(id) ON DELETE CASCADE, "
                        + "kind TEXT NOT NULL CHECK(kind IN ('RUN', 'GYM')), "
                        + "day INTEGER NOT NULL CHECK(day BETWEEN 1 AND 7), "
                        + "PRIMARY KEY(user_id, kind, day))");
        db.execSQL(
                "CREATE TABLE onboarding_draft ("
                        + "id INTEGER PRIMARY KEY CHECK(id = 1), payload TEXT NOT NULL)");
        // V1_SCHEMA_END
    }

    /** Additive only: runner goals, availability and unfinished onboarding remain untouched. */
    private static void migrateOneToTwo(SQLiteDatabase db) {
        // V2_SCHEMA_BEGIN
        db.execSQL(
                "CREATE TABLE activities (id TEXT PRIMARY KEY NOT NULL, provider TEXT NOT NULL,"
                    + " record_id TEXT NOT NULL, origin_package TEXT, start_millis INTEGER NOT"
                    + " NULL, end_millis INTEGER NOT NULL, payload TEXT NOT NULL, UNIQUE(provider,"
                    + " record_id), CHECK(end_millis >= start_millis))");
        db.execSQL("CREATE INDEX activities_start ON activities(start_millis DESC)");
        db.execSQL(
                "CREATE TABLE shoes (id TEXT PRIMARY KEY NOT NULL, payload TEXT NOT NULL, "
                        + "is_default INTEGER NOT NULL DEFAULT 0 CHECK(is_default IN (0, 1)))");
        db.execSQL(
                "CREATE UNIQUE INDEX shoes_one_default ON shoes(is_default) WHERE is_default = 1");
        db.execSQL(
                "CREATE TABLE activity_annotations (provider TEXT NOT NULL, record_id TEXT NOT"
                    + " NULL, notes TEXT NOT NULL DEFAULT '', rpe REAL CHECK(rpe BETWEEN 0 AND 10),"
                    + " shoe_id TEXT REFERENCES shoes(id) ON DELETE SET NULL, PRIMARY KEY(provider,"
                    + " record_id))");
        db.execSQL(
                "CREATE TABLE manual_results (id TEXT PRIMARY KEY NOT NULL, activity_id TEXT,"
                        + " distance_code TEXT NOT NULL, distance_metres REAL NOT NULL"
                        + " CHECK(distance_metres > 0), result_date TEXT NOT NULL, payload TEXT NOT"
                        + " NULL)");
        db.execSQL(
                "CREATE TABLE best_efforts (id TEXT PRIMARY KEY NOT NULL, activity_id TEXT NOT NULL"
                    + " REFERENCES activities(id) ON DELETE CASCADE, distance_code TEXT NOT NULL,"
                    + " payload TEXT NOT NULL, UNIQUE(activity_id, distance_code))");
        db.execSQL(
                "CREATE TABLE preserved_best_efforts (id TEXT PRIMARY KEY NOT NULL, activity_id"
                        + " TEXT NOT NULL, distance_code TEXT NOT NULL, provider TEXT NOT NULL,"
                        + " record_id TEXT NOT NULL, origin_package TEXT, payload TEXT NOT NULL,"
                        + " UNIQUE(activity_id, distance_code))");
        db.execSQL(
                "CREATE INDEX preserved_efforts_source ON preserved_best_efforts(provider,"
                        + " record_id)");
        db.execSQL(
                "CREATE TABLE import_checkpoints (provider TEXT PRIMARY KEY NOT NULL, "
                        + "token TEXT, updated_at TEXT NOT NULL)");
        db.execSQL(
                "CREATE TABLE baseline_state (id INTEGER PRIMARY KEY CHECK(id = 1), "
                        + "manual_json TEXT NOT NULL, manual_recorded_at TEXT, "
                        + "reviewed INTEGER NOT NULL DEFAULT 0 CHECK(reviewed IN (0, 1)))");
        db.execSQL(
                "CREATE TABLE settings (setting_key TEXT PRIMARY KEY NOT NULL, setting_value TEXT"
                        + " NOT NULL)");
        db.execSQL(
                "CREATE TABLE assessment_results (id TEXT PRIMARY KEY NOT NULL, activity_id TEXT, "
                        + "payload TEXT NOT NULL)");
        db.execSQL(
                "CREATE TABLE planned_workouts (id TEXT PRIMARY KEY NOT NULL, scheduled_date TEXT"
                    + " NOT NULL, revision INTEGER NOT NULL CHECK(revision > 0), payload TEXT NOT"
                    + " NULL)");
        db.execSQL(
                "CREATE TABLE training_plans (id TEXT PRIMARY KEY NOT NULL, payload TEXT NOT"
                        + " NULL)");
        db.execSQL(
                "CREATE TABLE plan_adjustments (id TEXT PRIMARY KEY NOT NULL, plan_id TEXT, "
                        + "user_decision TEXT, payload TEXT NOT NULL)");
        // V2_SCHEMA_END
    }

    /**
     * Public draft builds used both non-null and nullable v2 annotation notes. Copying the stored
     * value unchanged supports both: null retains provider text, while empty text is an explicit
     * clearing. SQLiteOpenHelper runs the entire upgrade in one transaction.
     */
    private static void migrateTwoToThree(SQLiteDatabase db) {
        // V3_SCHEMA_BEGIN
        db.execSQL(
                "CREATE TABLE activity_annotations_v3 (provider TEXT NOT NULL, record_id TEXT NOT"
                        + " NULL, notes TEXT, rpe REAL CHECK(rpe BETWEEN 0 AND 10), shoe_id TEXT"
                        + " REFERENCES shoes(id) ON DELETE SET NULL, PRIMARY KEY(provider,"
                        + " record_id))");
        db.execSQL(
                "INSERT INTO activity_annotations_v3 (provider, record_id, notes, rpe, shoe_id)"
                    + " SELECT provider, record_id, notes, rpe, shoe_id FROM activity_annotations");
        db.execSQL("DROP TABLE activity_annotations");
        db.execSQL("ALTER TABLE activity_annotations_v3 RENAME TO activity_annotations");
        // V3_SCHEMA_END
    }

    private static void migrateThreeToFour(SQLiteDatabase db) {
        // V4_SCHEMA_BEGIN
        db.execSQL(
                "CREATE TABLE coach_plan_versions (id TEXT PRIMARY KEY NOT NULL, plan_id TEXT NOT"
                    + " NULL, version INTEGER NOT NULL CHECK(version > 0), payload TEXT NOT NULL,"
                    + " UNIQUE(plan_id, version))");
        db.execSQL(
                "CREATE TABLE coach_current_plan (id INTEGER PRIMARY KEY CHECK(id = 1), version_id"
                        + " TEXT NOT NULL REFERENCES coach_plan_versions(id))");
        db.execSQL(
                "CREATE TABLE coach_proposals (id TEXT PRIMARY KEY NOT NULL, base_version_id TEXT"
                    + " NOT NULL REFERENCES coach_plan_versions(id), payload TEXT NOT NULL,"
                    + " decision TEXT, result_version_id TEXT REFERENCES coach_plan_versions(id))");
        db.execSQL(
                "CREATE TABLE strength_exercises (id TEXT PRIMARY KEY NOT NULL, payload TEXT NOT"
                        + " NULL)");
        db.execSQL(
                "CREATE TABLE strength_sessions (id TEXT PRIMARY KEY NOT NULL, started_at TEXT NOT"
                        + " NULL, payload TEXT NOT NULL)");
        db.execSQL(
                "CREATE TABLE run_responses (activity_id TEXT PRIMARY KEY NOT NULL,"
                        + " planned_workout_id TEXT, plan_version_id TEXT REFERENCES"
                        + " coach_plan_versions(id), payload TEXT NOT NULL)");
        db.execSQL(
                "CREATE TABLE run_feedback (activity_id TEXT PRIMARY KEY NOT NULL, plan_version_id"
                    + " TEXT NOT NULL REFERENCES coach_plan_versions(id), payload TEXT NOT NULL)");
        // V4_SCHEMA_END
    }

    private static void migrateFourToFive(SQLiteDatabase db) {
        // V5_SCHEMA_BEGIN
        db.execSQL(
                "CREATE TABLE coach_evidence (kind TEXT NOT NULL CHECK(kind IN"
                    + " ('WEIGHT','HISTORICAL_PB','WEEKLY_REVIEW','REVIEW_DECISION','INTERRUPTION','STRENGTH_LINK','SESSION_DECISION')),"
                    + " id TEXT NOT NULL, payload TEXT NOT NULL, PRIMARY KEY(kind,id))");
        // V5_SCHEMA_END
    }

    private static void migrateFiveToSix(SQLiteDatabase db) {
        // V6_SCHEMA_BEGIN
        db.execSQL(
                "UPDATE settings SET setting_value='HEALTH_CONNECT' WHERE"
                        + " setting_key='provider.preference'");
        // Local user choices. Legacy activity payloads/identities remain untouched.
        db.execSQL(
                "CREATE TABLE strength_user_state (exercise_id TEXT PRIMARY KEY NOT NULL, favourite"
                    + " INTEGER NOT NULL DEFAULT 0 CHECK(favourite IN (0,1)), archived INTEGER NOT"
                    + " NULL DEFAULT 0 CHECK(archived IN (0,1)))");
        db.execSQL("CREATE TABLE pb_acknowledgements (id TEXT PRIMARY KEY NOT NULL)");
        db.execSQL(
                "CREATE TABLE gym_plan_versions (version_id TEXT PRIMARY KEY NOT NULL, plan_id TEXT"
                        + " NOT NULL, version INTEGER NOT NULL CHECK(version > 0), payload TEXT NOT"
                        + " NULL, UNIQUE(plan_id,version))");
        db.execSQL(
                "CREATE TABLE gym_current (id INTEGER PRIMARY KEY CHECK(id=1), version_id TEXT NOT"
                        + " NULL REFERENCES gym_plan_versions(version_id))");
        db.execSQL(
                "CREATE TABLE gym_progression_decisions (id TEXT PRIMARY KEY NOT NULL, payload TEXT"
                        + " NOT NULL)");
        // V6_SCHEMA_END
    }

    private static void migrateSixToSeven(SQLiteDatabase db) {
        // V7_SCHEMA_BEGIN
        db.execSQL(
                "CREATE TABLE health_observations (id TEXT PRIMARY KEY NOT NULL, metric TEXT NOT"
                    + " NULL, day TEXT NOT NULL, start_time TEXT NOT NULL, end_time TEXT NOT NULL,"
                    + " value REAL NOT NULL CHECK(value>=0), source TEXT NOT NULL, imported_at TEXT"
                    + " NOT NULL)");
        db.execSQL("CREATE INDEX health_metric_day ON health_observations(metric,day)");
        db.execSQL(
                "CREATE TABLE recording_sessions (id TEXT PRIMARY KEY NOT NULL, state TEXT NOT"
                    + " NULL, started_at TEXT NOT NULL, started_mono INTEGER NOT NULL, last_mono"
                    + " INTEGER NOT NULL, activity_id TEXT)");
        db.execSQL(
                "CREATE UNIQUE INDEX one_active_recording ON recording_sessions((1)) WHERE state IN"
                        + " ('ACTIVE','PAUSED','RECOVERABLE')");
        db.execSQL(
                "CREATE TABLE recording_points (session_id TEXT NOT NULL REFERENCES"
                        + " recording_sessions(id) ON DELETE CASCADE, sequence INTEGER NOT NULL,"
                        + " payload TEXT NOT NULL, PRIMARY KEY(session_id,sequence))");
        db.execSQL(
                "CREATE TABLE recording_events (session_id TEXT NOT NULL REFERENCES"
                        + " recording_sessions(id) ON DELETE CASCADE, sequence INTEGER NOT NULL,"
                        + " payload TEXT NOT NULL, PRIMARY KEY(session_id,sequence))");
        // V7_SCHEMA_END
    }

    private static void migrateSevenToEight(SQLiteDatabase db) {
        // V8_SCHEMA_BEGIN
        db.execSQL(
                "CREATE TABLE coach_support (kind TEXT NOT NULL CHECK(kind IN"
                    + " ('execution','dream','routine')), id TEXT NOT NULL, payload TEXT NOT NULL,"
                    + " PRIMARY KEY(kind,id))");
        // V8_SCHEMA_END
    }

    private static void migrateEightToNine(SQLiteDatabase db) {
        // V9_SCHEMA_BEGIN
        db.execSQL(
                "CREATE TABLE release08 (kind TEXT NOT NULL CHECK(kind IN"
                    + " ('custom','config','origin','association','checklist')), id TEXT NOT NULL,"
                    + " payload TEXT NOT NULL, PRIMARY KEY(kind,id))");
        // V9_SCHEMA_END
    }

    private static void migrateNineToTen(SQLiteDatabase db) {
        // V10_SCHEMA_BEGIN
        db.execSQL(
                "CREATE INDEX IF NOT EXISTS activities_history_order ON activities(start_millis"
                        + " DESC,id)");
        db.execSQL(
                "CREATE INDEX IF NOT EXISTS strength_history_order ON"
                    + " strength_sessions(CAST(ROUND((julianday(started_at)-2440587.5)*86400000) AS"
                    + " INTEGER) DESC,id)");
        // V10_SCHEMA_END
    }

    /** Typed gym durability; later Strength features must use explicit subsequent migrations. */
    private static void migrateTenToEleven(SQLiteDatabase db) {
        // V11_SCHEMA_BEGIN
        db.execSQL(
                "CREATE TABLE strength_workout_versions (workout_id TEXT NOT NULL, revision INTEGER"
                    + " NOT NULL CHECK(revision > 0), source_kind TEXT CHECK(source_kind IN"
                    + " ('PROGRAMME','ACTUAL_SESSION')), source_id TEXT, payload TEXT NOT NULL"
                    + " CHECK(length(CAST(payload AS BLOB)) <= 262144), CHECK((source_kind IS NULL)"
                    + " = (source_id IS NULL)), PRIMARY KEY(workout_id,revision))");
        db.execSQL(
                "CREATE INDEX strength_workout_sources ON"
                        + " strength_workout_versions(source_kind,source_id)");
        db.execSQL(
                "CREATE TABLE strength_workout_preferences (workout_id TEXT PRIMARY KEY NOT NULL,"
                    + " current_revision INTEGER NOT NULL CHECK(current_revision > 0), favourite"
                    + " INTEGER NOT NULL CHECK(favourite IN (0,1)), FOREIGN"
                    + " KEY(workout_id,current_revision) REFERENCES"
                    + " strength_workout_versions(workout_id,revision))");
        db.execSQL(
                "CREATE TABLE strength_executions (id TEXT PRIMARY KEY NOT NULL, revision INTEGER"
                    + " NOT NULL CHECK(revision > 0), origin TEXT NOT NULL CHECK(origin IN"
                    + " ('PLANNED','QUICK','CUSTOM','REPEATED','FAVOURITE','GENERATED','FREE')),"
                    + " state TEXT NOT NULL CHECK(state IN"
                    + " ('ACTIVE','PAUSED','RECOVERY_REQUIRED','FINISHED','DISCARDED')), started_at"
                    + " TEXT NOT NULL, title TEXT NOT NULL, recorded_elapsed INTEGER NOT NULL"
                    + " CHECK(recorded_elapsed BETWEEN 0 AND 604800000), active_millis INTEGER NOT"
                    + " NULL CHECK(active_millis BETWEEN 0 AND 43200000 AND active_millis <="
                    + " recorded_elapsed), set_count INTEGER NOT NULL CHECK(set_count BETWEEN 0 AND"
                    + " 10000), event_count INTEGER NOT NULL CHECK(event_count BETWEEN 1 AND"
                    + " 50000), workout_id TEXT, workout_revision INTEGER, header TEXT NOT NULL"
                    + " CHECK(length(CAST(header AS BLOB)) <= 262144), accepted_actual TEXT"
                    + " CHECK(accepted_actual IS NULL OR length(CAST(accepted_actual AS BLOB)) <="
                    + " 262144), actual_edited_at TEXT, CHECK((state = 'FINISHED') ="
                    + " (accepted_actual IS NOT NULL)), CHECK(actual_edited_at IS NULL OR state ="
                    + " 'FINISHED'), CHECK((workout_id IS NULL) = (workout_revision IS NULL)),"
                    + " FOREIGN KEY(workout_id,workout_revision) REFERENCES"
                    + " strength_workout_versions(workout_id,revision))");
        db.execSQL(
                "CREATE UNIQUE INDEX one_unfinished_gym_execution ON strength_executions((1)) WHERE"
                        + " state IN ('ACTIVE','PAUSED','RECOVERY_REQUIRED')");
        db.execSQL(
                "CREATE INDEX strength_executions_history ON strength_executions(started_at"
                        + " DESC,id)");
        db.execSQL(
                "CREATE TABLE strength_execution_sets (execution_id TEXT NOT NULL REFERENCES"
                    + " strength_executions(id) ON DELETE CASCADE, sequence INTEGER NOT NULL"
                    + " CHECK(sequence BETWEEN 0 AND 9999), actual_set_id TEXT NOT NULL, payload"
                    + " TEXT NOT NULL CHECK(length(CAST(payload AS BLOB)) <= 262144), PRIMARY"
                    + " KEY(execution_id,sequence), UNIQUE(execution_id,actual_set_id))");
        db.execSQL(
                "CREATE TABLE strength_execution_events (execution_id TEXT NOT NULL REFERENCES"
                        + " strength_executions(id) ON DELETE CASCADE, sequence INTEGER NOT NULL"
                        + " CHECK(sequence BETWEEN 0 AND 49999), payload TEXT NOT NULL"
                        + " CHECK(length(CAST(payload AS BLOB)) <= 262144), PRIMARY"
                        + " KEY(execution_id,sequence))");
        // V11_SCHEMA_END
    }

    private static void migrateElevenToTwelve(SQLiteDatabase db) {
        // V12_SCHEMA_BEGIN
        db.execSQL(
                "CREATE TABLE strength_association_decisions (id TEXT PRIMARY KEY NOT NULL,"
                    + " actual_id TEXT NOT NULL, decided_at TEXT NOT NULL, payload TEXT NOT NULL"
                    + " CHECK(length(CAST(payload AS BLOB)) <= 524288))");
        db.execSQL(
                "CREATE INDEX strength_association_history ON"
                        + " strength_association_decisions(actual_id,id)");
        db.execSQL(
                "CREATE TABLE strength_association_targets (actual_id TEXT PRIMARY KEY NOT NULL,"
                    + " programme_key TEXT, session_id TEXT, planned_date TEXT, decision_id TEXT"
                    + " REFERENCES strength_association_decisions(id), CHECK((programme_key IS"
                    + " NULL) = (session_id IS NULL)), CHECK(programme_key IS NULL OR planned_date"
                    + " IS NOT NULL), CHECK(planned_date IS NOT NULL OR decision_id IS NOT NULL))");
        db.execSQL(
                "CREATE INDEX strength_association_target ON"
                        + " strength_association_targets(programme_key,session_id)");
        // V12_SCHEMA_END
        rebuildAssociationTargets(db);
    }

    /** Links saved before version 12 keep the session they were made for. */
    private static void rebuildAssociationTargets(SQLiteDatabase db) {
        try (var rows =
                db.rawQuery(
                        "SELECT id,payload FROM coach_evidence WHERE kind='STRENGTH_LINK'", null)) {
            while (rows.moveToNext()) {
                var link = new org.json.JSONObject(rows.getString(1));
                var target = new android.content.ContentValues();
                target.put("actual_id", rows.getString(0));
                target.put("programme_key", savedText(link, "gymVersion"));
                target.put("session_id", savedText(link, "gymSession"));
                target.put("planned_date", savedText(link, "plannedDate"));
                target.putNull("decision_id");
                db.insertWithOnConflict(
                        "strength_association_targets",
                        null,
                        target,
                        SQLiteDatabase.CONFLICT_REPLACE);
            }
        } catch (org.json.JSONException unreadable) {
            throw new IllegalArgumentException("Saved data is invalid.", unreadable);
        }
    }

    private static String savedText(org.json.JSONObject row, String key)
            throws org.json.JSONException {
        return !row.has(key) || row.isNull(key) ? null : row.getString(key);
    }

    private static void migrateTwelveToThirteen(SQLiteDatabase db) {
        // V13_SCHEMA_BEGIN
        db.execSQL(
                "CREATE TABLE strength_exclusions (exercise_id TEXT PRIMARY KEY NOT NULL"
                        + " CHECK(length(exercise_id) BETWEEN 1 AND 200), reason TEXT NOT NULL"
                        + " CHECK(reason IN"
                        + " ('PREFERENCE','EQUIPMENT_UNAVAILABLE','UNCOMFORTABLE','OTHER')),"
                        + " excluded_at TEXT NOT NULL)");
        // V13_SCHEMA_END
    }

    private static void migrateThirteenToFourteen(SQLiteDatabase db) {
        // V14_SCHEMA_BEGIN
        db.execSQL(
                "CREATE TABLE strength_programme_revisions (programme_id TEXT NOT NULL, revision"
                    + " INTEGER NOT NULL CHECK(revision > 0), parent_revision INTEGER NOT NULL"
                    + " CHECK(parent_revision = revision - 1), name TEXT NOT NULL, start_date TEXT"
                    + " NOT NULL, end_date TEXT NOT NULL, header TEXT NOT NULL"
                    + " CHECK(length(CAST(header AS BLOB)) <= 262144), PRIMARY"
                    + " KEY(programme_id,revision))");
        db.execSQL(
                "CREATE INDEX strength_programme_history ON strength_programme_revisions(start_date"
                        + " DESC,programme_id,revision DESC)");
        db.execSQL(
                "CREATE TABLE strength_programme_blocks (programme_id TEXT NOT NULL, revision"
                    + " INTEGER NOT NULL, position INTEGER NOT NULL CHECK(position BETWEEN 0 AND"
                    + " 11), block_id TEXT NOT NULL, header TEXT NOT NULL CHECK(length(CAST(header"
                    + " AS BLOB)) <= 262144), PRIMARY KEY(programme_id,revision,position),"
                    + " UNIQUE(programme_id,revision,block_id), FOREIGN KEY(programme_id,revision)"
                    + " REFERENCES strength_programme_revisions(programme_id,revision) ON DELETE"
                    + " CASCADE)");
        db.execSQL(
                "CREATE TABLE strength_programme_sessions (programme_id TEXT NOT NULL, revision"
                    + " INTEGER NOT NULL, block_id TEXT NOT NULL, position INTEGER NOT NULL"
                    + " CHECK(position BETWEEN 0 AND 155), session_id TEXT NOT NULL, session_date"
                    + " TEXT NOT NULL, payload TEXT NOT NULL CHECK(length(CAST(payload AS BLOB)) <="
                    + " 262144), PRIMARY KEY(programme_id,revision,block_id,position),"
                    + " UNIQUE(programme_id,revision,session_id),"
                    + " UNIQUE(programme_id,revision,session_date), FOREIGN"
                    + " KEY(programme_id,revision,block_id) REFERENCES"
                    + " strength_programme_blocks(programme_id,revision,block_id) ON DELETE"
                    + " CASCADE)");
        db.execSQL(
                "CREATE TABLE strength_programme_current (id INTEGER PRIMARY KEY CHECK(id=1),"
                        + " programme_id TEXT NOT NULL, revision INTEGER NOT NULL, FOREIGN"
                        + " KEY(programme_id,revision) REFERENCES"
                        + " strength_programme_revisions(programme_id,revision))");
        db.execSQL(
                "CREATE TABLE strength_programme_decisions (id TEXT PRIMARY KEY NOT NULL, position"
                        + " INTEGER NOT NULL UNIQUE CHECK(position > 0), payload TEXT NOT NULL"
                        + " CHECK(length(CAST(payload AS BLOB)) <= 524288))");
        db.execSQL(
                "CREATE TABLE strength_programme_drafts (id TEXT PRIMARY KEY NOT NULL, revision"
                        + " INTEGER NOT NULL CHECK(revision > 0), programme_id TEXT NOT NULL,"
                        + " base_revision INTEGER NOT NULL CHECK(base_revision >= 0), name TEXT NOT"
                        + " NULL, start_date TEXT NOT NULL, header TEXT NOT NULL"
                        + " CHECK(length(CAST(header AS BLOB)) <= 262144))");
        db.execSQL(
                "CREATE TABLE strength_programme_draft_blocks (draft_id TEXT NOT NULL REFERENCES"
                    + " strength_programme_drafts(id) ON DELETE CASCADE, position INTEGER NOT NULL"
                    + " CHECK(position BETWEEN 0 AND 11), payload TEXT NOT NULL"
                    + " CHECK(length(CAST(payload AS BLOB)) <= 262144), PRIMARY"
                    + " KEY(draft_id,position))");
        db.execSQL(
                "CREATE TABLE strength_custom_exercises (id TEXT PRIMARY KEY NOT NULL, payload TEXT"
                        + " NOT NULL CHECK(length(CAST(payload AS BLOB)) <= 65536))");
        // V14_SCHEMA_END
    }

    private static void migrateFourteenToFifteen(SQLiteDatabase db) {
        // V15_SCHEMA_BEGIN - concrete previews are separate from activated history and actual sets.
        db.execSQL(
                "CREATE TABLE strength_concrete_drafts (id TEXT PRIMARY KEY NOT NULL, revision"
                    + " INTEGER NOT NULL CHECK(revision>0), programme_id TEXT NOT NULL,"
                    + " programme_revision INTEGER NOT NULL CHECK(programme_revision>0), name TEXT"
                    + " NOT NULL, start_date TEXT NOT NULL, end_date TEXT NOT NULL, header TEXT NOT"
                    + " NULL CHECK(length(CAST(header AS BLOB)) <= 262144))");
        db.execSQL(
                "CREATE INDEX strength_concrete_draft_order ON strength_concrete_drafts(start_date"
                        + " DESC,id)");
        db.execSQL(
                "CREATE TABLE strength_concrete_draft_blocks (draft_id TEXT NOT NULL REFERENCES"
                    + " strength_concrete_drafts(id) ON DELETE CASCADE, block_id TEXT NOT NULL,"
                    + " position INTEGER NOT NULL CHECK(position BETWEEN 0 AND 11), header TEXT NOT"
                    + " NULL CHECK(length(CAST(header AS BLOB)) <= 262144), PRIMARY"
                    + " KEY(draft_id,block_id), UNIQUE(draft_id,position))");
        db.execSQL(
                "CREATE TABLE strength_concrete_draft_workouts (draft_id TEXT NOT NULL, block_id"
                    + " TEXT NOT NULL, position INTEGER NOT NULL CHECK(position BETWEEN 0 AND 155),"
                    + " workout_id TEXT NOT NULL, workout_date TEXT NOT NULL, payload TEXT NOT NULL"
                    + " CHECK(length(CAST(payload AS BLOB)) <= 262144), PRIMARY"
                    + " KEY(draft_id,workout_id), UNIQUE(draft_id,block_id,position),"
                    + " UNIQUE(draft_id,workout_date), FOREIGN KEY(draft_id,block_id) REFERENCES"
                    + " strength_concrete_draft_blocks(draft_id,block_id) ON DELETE CASCADE)");
        // V15_SCHEMA_END
    }

    private static void migrateFifteenToSixteen(SQLiteDatabase db) {
        // V16_SCHEMA_BEGIN - advisory gym tools never replace actual training evidence.
        db.execSQL(
                "CREATE TABLE gym_rest_preferences (id INTEGER PRIMARY KEY CHECK(id=1),"
                    + " default_seconds INTEGER NOT NULL CHECK(default_seconds BETWEEN 0 AND 1800),"
                    + " suggest_after_set INTEGER NOT NULL CHECK(suggest_after_set IN (0,1)),"
                    + " notifications INTEGER NOT NULL CHECK(notifications IN (0,1)), vibration"
                    + " INTEGER NOT NULL CHECK(vibration IN (0,1)), audio INTEGER NOT NULL"
                    + " CHECK(audio IN (0,1)))");
        db.execSQL(
                "CREATE TABLE gym_rest_timers (execution_id TEXT PRIMARY KEY NOT NULL REFERENCES"
                    + " strength_executions(id) ON DELETE CASCADE, trigger_id TEXT NOT NULL, phase"
                    + " TEXT NOT NULL CHECK(phase IN"
                    + " ('RUNNING','PAUSED','COMPLETE','SKIPPED','INTERRUPTED')), epoch TEXT NOT"
                    + " NULL, observed_millis INTEGER NOT NULL CHECK(observed_millis>=0),"
                    + " remaining_millis INTEGER NOT NULL CHECK(remaining_millis>=0),"
                    + " duration_millis INTEGER NOT NULL CHECK(duration_millis BETWEEN 0 AND"
                    + " 3600000), CHECK(remaining_millis<=duration_millis), CHECK(phase NOT IN"
                    + " ('COMPLETE','SKIPPED') OR remaining_millis=0))");
        // V16_SCHEMA_END
    }

    private static void migrateSixteenToSeventeen(SQLiteDatabase db) {
        // V17_SCHEMA_BEGIN - stable local recognition; never replaces source actuals.
        db.execSQL(
                "CREATE TABLE training_milestones (kind TEXT PRIMARY KEY NOT NULL CHECK(kind IN"
                    + " ('FIRST_GYM','FIVE_GYM','FIFTY_GYM','FIRST_RUN','TEN_RUNS','FIRST_FIVE_KM_RUN','TWELVE_TRAINING_WEEKS')),"
                    + " earned_at TEXT NOT NULL, recognized_at TEXT NOT NULL)");
        db.execSQL(
                "CREATE TABLE training_milestone_sources (award_kind TEXT NOT NULL REFERENCES"
                    + " training_milestones(kind) ON DELETE CASCADE, position INTEGER NOT NULL"
                    + " CHECK(position BETWEEN 0 AND 49), source_type TEXT NOT NULL"
                    + " CHECK(source_type IN ('RUN','GYM')), record_id TEXT NOT NULL, occurred_at"
                    + " TEXT NOT NULL, offset_seconds INTEGER CHECK(offset_seconds BETWEEN -64800"
                    + " AND 64800), distance_metres REAL CHECK(distance_metres>=0), PRIMARY"
                    + " KEY(award_kind,position), UNIQUE(award_kind,source_type,record_id),"
                    + " CHECK(source_type='RUN' OR distance_metres IS NULL))");
        db.execSQL(
                "CREATE TABLE training_milestone_preferences (id INTEGER PRIMARY KEY CHECK(id=1),"
                        + " celebrations INTEGER NOT NULL CHECK(celebrations IN (0,1)))");
        // V17_SCHEMA_END
    }

    private static void migrateSeventeenToEighteen(SQLiteDatabase db) {
        // V18_SCHEMA_BEGIN - optional observations and explicitly selected nutrition basis.
        db.execSQL(
                "CREATE TABLE body_heights (id TEXT PRIMARY KEY NOT NULL, metres REAL NOT NULL"
                    + " CHECK(metres>0 AND metres<=3), observed_at TEXT NOT NULL, observed_seconds"
                    + " INTEGER NOT NULL, observed_nanos INTEGER NOT NULL CHECK(observed_nanos"
                    + " BETWEEN 0 AND 999999999), offset_seconds INTEGER CHECK(offset_seconds"
                    + " BETWEEN -64800 AND 64800), provider TEXT NOT NULL, source_id TEXT NOT NULL,"
                    + " origin TEXT, imported_at TEXT, UNIQUE(provider,source_id))");
        db.execSQL(
                "CREATE INDEX body_heights_by_time ON body_heights(observed_seconds"
                        + " DESC,observed_nanos DESC,id)");
        db.execSQL(
                "CREATE TABLE body_guidance_preferences (id INTEGER PRIMARY KEY CHECK(id=1),"
                    + " protein_enabled INTEGER NOT NULL CHECK(protein_enabled IN (0,1)),"
                    + " height_unit TEXT NOT NULL CHECK(height_unit IN ('CENTIMETRES','INCHES')),"
                    + " basis_id TEXT, basis_at TEXT, basis_kg REAL CHECK(basis_kg>0 AND"
                    + " basis_kg<=1000), CHECK((basis_id IS NULL AND basis_at IS NULL AND basis_kg"
                    + " IS NULL) OR (basis_id IS NOT NULL AND basis_at IS NOT NULL AND basis_kg IS"
                    + " NOT NULL)))");
        // V18_SCHEMA_END
    }

    private static void migrateEighteenToNineteen(SQLiteDatabase db) {
        // V19_SCHEMA_BEGIN - consent and current raw-detail availability, never workout history.
        db.execSQL(
                "CREATE TABLE detail_retention_preferences (id INTEGER PRIMARY KEY CHECK(id=1),"
                    + " policy TEXT NOT NULL CHECK(policy IN"
                    + " ('LAST_24_MONTHS','LAST_5_YEARS','KEEP_FOREVER')), choice TEXT NOT NULL"
                    + " CHECK(choice IN"
                    + " ('NEW_INSTALL_DEFAULT','EXISTING_UNREVIEWED','ACKNOWLEDGED')), chosen_at"
                    + " TEXT,choice_id TEXT, CHECK((choice='EXISTING_UNREVIEWED' AND"
                    + " policy='KEEP_FOREVER' AND chosen_at IS NULL AND choice_id IS NULL) OR"
                    + " (choice!='EXISTING_UNREVIEWED' AND chosen_at IS NOT NULL AND choice_id IS"
                    + " NOT NULL)))");
        db.execSQL(
                "INSERT INTO detail_retention_preferences"
                        + " VALUES(1,'KEEP_FOREVER','EXISTING_UNREVIEWED',NULL,NULL)");
        db.execSQL(
                "CREATE TABLE detail_retention_state (id INTEGER PRIMARY KEY CHECK(id=1),epoch TEXT"
                        + " NOT NULL)");
        db.execSQL("INSERT INTO detail_retention_state VALUES(1,lower(hex(randomblob(16))))");
        db.execSQL(
                "CREATE TABLE recording_detail_removals (session_id TEXT PRIMARY KEY NOT NULL,"
                    + " activity_id TEXT NOT NULL UNIQUE REFERENCES activities(id) ON DELETE"
                    + " CASCADE, provider TEXT NOT NULL CHECK(provider IN ('rdd','gpx')),record_id"
                    + " TEXT NOT NULL, ended_at TEXT NOT NULL,removed_at TEXT NOT NULL,policy TEXT"
                    + " NOT NULL CHECK(policy IN ('LAST_24_MONTHS','LAST_5_YEARS')), started_at"
                    + " TEXT NOT NULL,started_mono INTEGER NOT NULL"
                    + " CHECK(started_mono>=0),last_mono INTEGER NOT NULL"
                    + " CHECK(last_mono>=started_mono), point_count INTEGER NOT NULL"
                    + " CHECK(point_count>=0),event_count INTEGER NOT NULL CHECK(event_count>=0),"
                    + " points_hash TEXT NOT NULL,events_hash TEXT NOT"
                    + " NULL,CHECK(session_id=record_id),CHECK(point_count>0 OR event_count>0))");
        // V19_SCHEMA_END
    }

    private static void migrateNineteenToTwenty(SQLiteDatabase db) {
        // V20_SCHEMA_BEGIN - bouldering is separate from weightlifting sets, records and workload.
        db.execSQL(
                "CREATE TABLE climbing_sessions (id TEXT PRIMARY KEY NOT NULL, started_seconds"
                    + " INTEGER NOT NULL, payload TEXT NOT NULL CHECK(length(CAST(payload AS BLOB))"
                    + " <= 262144))");
        db.execSQL(
                "CREATE INDEX climbing_sessions_by_start ON climbing_sessions(started_seconds"
                        + " DESC,id)");
        db.execSQL(
                "CREATE TABLE climbing_session_draft (id INTEGER PRIMARY KEY CHECK(id=1), payload"
                        + " TEXT NOT NULL CHECK(length(CAST(payload AS BLOB)) <= 262144))");
        db.execSQL(
                "CREATE TABLE climbing_preferences (id INTEGER PRIMARY KEY CHECK(id=1),"
                        + " grade_system TEXT NOT NULL CHECK(grade_system IN"
                        + " ('V_SCALE','FONTAINEBLEAU')))");
        // V20_SCHEMA_END
    }

    private static void migrateTwentyToTwentyOne(SQLiteDatabase db) {
        // V21_SCHEMA_BEGIN - race season, climbing projects and plans, check-ins; the one saved
        // race
        // is copied as the season's main goal and race_goal itself is unchanged.
        db.execSQL(
                "CREATE TABLE season_races (id TEXT PRIMARY KEY NOT NULL, distance TEXT NOT NULL"
                    + " CHECK(distance IN ('FIVE_K','TEN_K','HALF_MARATHON','MARATHON')), race_name"
                    + " TEXT NOT NULL CHECK(length(race_name) <= 200), race_date TEXT NOT NULL,"
                    + " goal_mode TEXT NOT NULL, target_seconds INTEGER, priority TEXT NOT NULL"
                    + " CHECK(priority IN ('A','B','C')), state TEXT NOT NULL CHECK(state IN"
                    + " ('UPCOMING','COMPLETED','CANCELLED','MISSED')), activity_id TEXT, effort"
                    + " TEXT NOT NULL CHECK(effort IN ('UNKNOWN','EASY','HARD','VERY_HARD')))");
        db.execSQL(
                "CREATE UNIQUE INDEX season_races_one_a_day ON season_races(race_date) WHERE state"
                        + " <> 'CANCELLED'");
        db.execSQL(
                "INSERT INTO season_races SELECT"
                    + " 'first-race',distance,race_name,race_date,goal_mode,target_seconds,'A','UPCOMING',NULL,'UNKNOWN'"
                    + " FROM race_goal WHERE user_id=1 AND race_date IS NOT NULL AND distance <>"
                    + " 'GENERAL_FITNESS'");
        db.execSQL(
                "CREATE TABLE climbing_projects (id TEXT PRIMARY KEY NOT NULL, payload TEXT NOT"
                        + " NULL CHECK(length(CAST(payload AS BLOB)) <= 1048576))");
        db.execSQL(
                "CREATE TABLE planned_climbs (id TEXT PRIMARY KEY NOT NULL, climb_date TEXT NOT"
                        + " NULL, payload TEXT NOT NULL CHECK(length(CAST(payload AS BLOB)) <="
                        + " 8192))");
        db.execSQL(
                "CREATE TABLE wellbeing_check_ins (id TEXT PRIMARY KEY NOT NULL, at_seconds"
                        + " INTEGER NOT NULL, payload TEXT NOT NULL CHECK(length(CAST(payload AS"
                        + " BLOB)) <= 8192))");
        db.execSQL(
                "CREATE TABLE wellbeing_adjustments (id TEXT PRIMARY KEY NOT NULL, check_in_id"
                        + " TEXT NOT NULL REFERENCES wellbeing_check_ins(id) ON DELETE CASCADE,"
                        + " payload TEXT NOT NULL CHECK(length(CAST(payload AS BLOB)) <= 8192))");
        // V21_SCHEMA_END
    }

    private static void migrateTwentyOneToTwentyTwo(SQLiteDatabase db) {
        // V22_SCHEMA_BEGIN - where a health reading came from, how far each measure is imported,
        // and what this app has written to the phone's health store. Existing readings are kept.
        db.execSQL(
                "CREATE TABLE health_observation_details (id TEXT PRIMARY KEY NOT NULL REFERENCES"
                    + " health_observations(id) ON DELETE CASCADE, offset_seconds INTEGER, device"
                    + " TEXT, stages TEXT)");
        db.execSQL(
                "CREATE TABLE health_import_state (measure TEXT PRIMARY KEY NOT NULL, outcome TEXT"
                        + " NOT NULL, last_attempt TEXT NOT NULL, last_success TEXT, cursor TEXT,"
                        + " covered_from TEXT, imported INTEGER NOT NULL, removed INTEGER NOT NULL,"
                        + " skipped INTEGER NOT NULL, recovered INTEGER NOT NULL, failure TEXT)");
        db.execSQL(
                "CREATE TABLE health_exports (id TEXT PRIMARY KEY NOT NULL, kind TEXT NOT NULL"
                        + " CHECK(kind IN ('RUN','STRENGTH','CLIMB')), version INTEGER NOT NULL"
                        + " CHECK(version > 0), fingerprint TEXT NOT NULL, state TEXT NOT NULL"
                        + " CHECK(state IN ('WRITTEN','DELETING','REMOVED')), updated_at TEXT NOT"
                        + " NULL)");
        // V22_SCHEMA_END
    }

    private static void migrateTwentyTwoToTwentyThree(SQLiteDatabase db) {
        // V23_SCHEMA_BEGIN - strength goals. No earlier programme or workout is turned into one.
        db.execSQL(
                "CREATE TABLE strength_goals (id TEXT PRIMARY KEY NOT NULL, status TEXT NOT NULL"
                        + " CHECK(status IN ('ACTIVE','PAUSED','COMPLETED','ARCHIVED')), payload"
                        + " TEXT NOT NULL CHECK(length(CAST(payload AS BLOB)) <= 524288))");
        // V23_SCHEMA_END
    }

    private static void migrateTwentyThreeToTwentyFour(SQLiteDatabase db) {
        // V24_SCHEMA_BEGIN - saved session structures. Earlier workouts stay as they are.
        db.execSQL(
                "CREATE TABLE workout_structures (id TEXT PRIMARY KEY NOT NULL, payload"
                        + " TEXT NOT NULL CHECK(length(CAST(payload AS BLOB)) <= 262144))");
        // V24_SCHEMA_END
    }

    private static void migrateTwentyFourToTwentyFive(SQLiteDatabase db) {
        // V25_SCHEMA_BEGIN - HYROX races in the season. Every earlier race is copied unchanged.
        db.execSQL(
                "CREATE TABLE season_races_next (id TEXT PRIMARY KEY NOT NULL, distance"
                        + " TEXT NOT NULL CHECK(distance IN"
                        + " ('FIVE_K','TEN_K','HALF_MARATHON','MARATHON','HYROX')), race_name TEXT"
                        + " NOT NULL CHECK(length(race_name) <= 200), race_date TEXT NOT NULL,"
                        + " goal_mode TEXT NOT NULL, target_seconds INTEGER, priority TEXT NOT NULL"
                        + " CHECK(priority IN ('A','B','C')), state TEXT NOT NULL CHECK(state IN"
                        + " ('UPCOMING','COMPLETED','CANCELLED','MISSED')), activity_id TEXT,"
                        + " effort TEXT NOT NULL CHECK(effort IN"
                        + " ('UNKNOWN','EASY','HARD','VERY_HARD')), hyrox TEXT CHECK(hyrox IS NULL"
                        + " OR length(CAST(hyrox AS BLOB)) <= 65536), CHECK((distance='HYROX') ="
                        + " (hyrox IS NOT NULL)))");
        db.execSQL(
                "INSERT INTO season_races_next SELECT"
                    + " id,distance,race_name,race_date,goal_mode,target_seconds,priority,state,activity_id,effort,NULL"
                    + " FROM season_races");
        db.execSQL("DROP TABLE season_races");
        db.execSQL("ALTER TABLE season_races_next RENAME TO season_races");
        db.execSQL(
                "CREATE UNIQUE INDEX season_races_one_a_day ON season_races(race_date)"
                        + " WHERE state <> 'CANCELLED'");
        // V25_SCHEMA_END
    }

    private static void migrateTwentyFiveToTwentySix(SQLiteDatabase db) {
        // V26_SCHEMA_BEGIN - a change may follow a note about the week, not only a check-in.
        db.execSQL(
                "CREATE TABLE wellbeing_adjustments_next (id TEXT PRIMARY KEY NOT NULL,"
                        + " check_in_id TEXT REFERENCES wellbeing_check_ins(id) ON DELETE CASCADE,"
                        + " payload TEXT NOT NULL CHECK(length(CAST(payload AS BLOB)) <= 8192))");
        db.execSQL(
                "INSERT INTO wellbeing_adjustments_next SELECT id,check_in_id,payload FROM"
                        + " wellbeing_adjustments");
        db.execSQL("DROP TABLE wellbeing_adjustments");
        db.execSQL("ALTER TABLE wellbeing_adjustments_next RENAME TO wellbeing_adjustments");
        // V26_SCHEMA_END
    }

    private static void migrateTwentySixToTwentySeven(SQLiteDatabase db) {
        // V27_SCHEMA_BEGIN - places, and what a gym timer is for; empty means as before.
        db.execSQL(
                "CREATE TABLE training_places (id TEXT PRIMARY KEY NOT NULL,"
                        + " payload TEXT NOT NULL CHECK(length(CAST(payload AS BLOB)) <= 65536))");
        db.execSQL(
                "CREATE TABLE exercise_names (exercise_id TEXT NOT NULL,"
                        + " name TEXT NOT NULL CHECK(length(name) BETWEEN 1 AND 60),"
                        + " PRIMARY KEY(exercise_id, name))");
        db.execSQL("ALTER TABLE gym_rest_preferences ADD COLUMN starts_itself INTEGER");
        db.execSQL("ALTER TABLE gym_rest_preferences ADD COLUMN ready_seconds INTEGER");
        db.execSQL("ALTER TABLE gym_rest_preferences ADD COLUMN own_rest INTEGER");
        db.execSQL("ALTER TABLE gym_rest_timers ADD COLUMN purpose TEXT");
        db.execSQL("ALTER TABLE gym_rest_timers ADD COLUMN slot_id TEXT");
        // V27_SCHEMA_END
    }

    private static void migrateTwentySevenToTwentyEight(SQLiteDatabase db) {
        // V28_SCHEMA_BEGIN - gym workouts from a health app; measurements stay out of backups.
        db.execSQL(
                "CREATE TABLE imported_workouts (id TEXT PRIMARY KEY NOT NULL, provider TEXT NOT"
                    + " NULL, record_id TEXT NOT NULL, start_seconds INTEGER NOT NULL, payload TEXT"
                    + " NOT NULL CHECK(length(CAST(payload AS BLOB)) <= 16384), answers TEXT"
                    + " CHECK(answers IS NULL OR length(CAST(answers AS BLOB)) <= 65536),"
                    + " UNIQUE(provider, record_id))");
        db.execSQL(
                "CREATE TABLE imported_workout_measures (id TEXT PRIMARY KEY NOT NULL REFERENCES"
                        + " imported_workouts(id) ON DELETE CASCADE, payload TEXT NOT NULL"
                        + " CHECK(length(CAST(payload AS BLOB)) <= 262144))");
        // V28_SCHEMA_END
    }

    private static void migrateTwentyEightToTwentyNine(SQLiteDatabase db) {
        // V29_SCHEMA_BEGIN - virtual journeys: only the athlete's choices, never a distance.
        db.execSQL(
                "CREATE TABLE dream_journeys (id TEXT PRIMARY KEY NOT NULL, payload TEXT NOT NULL"
                        + " CHECK(length(CAST(payload AS BLOB)) <= 4194304))");
        // V29_SCHEMA_END
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Reject unsupported paths before executing any DDL or touching existing rows.
        if (newVersion != VERSION || (oldVersion < 1 || oldVersion > 28)) {
            throw new SQLiteException(
                    "An explicit migration is required from schema "
                            + oldVersion
                            + " to "
                            + newVersion
                            + ". Existing data was retained.");
        }
        if (oldVersion == 1) migrateOneToTwo(db);
        if (oldVersion <= 2) migrateTwoToThree(db);
        if (oldVersion <= 3) migrateThreeToFour(db);
        if (oldVersion <= 4) migrateFourToFive(db);
        if (oldVersion <= 5) migrateFiveToSix(db);
        if (oldVersion <= 6) migrateSixToSeven(db);
        if (oldVersion <= 7) migrateSevenToEight(db);
        if (oldVersion <= 8) migrateEightToNine(db);
        if (oldVersion <= 9) migrateNineToTen(db);
        if (oldVersion <= 10) migrateTenToEleven(db);
        if (oldVersion <= 11) migrateElevenToTwelve(db);
        if (oldVersion <= 12) migrateTwelveToThirteen(db);
        if (oldVersion <= 13) migrateThirteenToFourteen(db);
        if (oldVersion <= 14) migrateFourteenToFifteen(db);
        if (oldVersion <= 15) migrateFifteenToSixteen(db);
        if (oldVersion <= 16) migrateSixteenToSeventeen(db);
        if (oldVersion <= 17) migrateSeventeenToEighteen(db);
        if (oldVersion <= 18) migrateEighteenToNineteen(db);
        if (oldVersion <= 19) migrateNineteenToTwenty(db);
        if (oldVersion <= 20) migrateTwentyToTwentyOne(db);
        if (oldVersion <= 21) migrateTwentyOneToTwentyTwo(db);
        if (oldVersion <= 22) migrateTwentyTwoToTwentyThree(db);
        if (oldVersion <= 23) migrateTwentyThreeToTwentyFour(db);
        if (oldVersion <= 24) migrateTwentyFourToTwentyFive(db);
        if (oldVersion <= 25) migrateTwentyFiveToTwentySix(db);
        if (oldVersion <= 26) migrateTwentySixToTwentySeven(db);
        if (oldVersion <= 27) migrateTwentySevenToTwentyEight(db);
        migrateTwentyEightToTwentyNine(db);
    }
}
