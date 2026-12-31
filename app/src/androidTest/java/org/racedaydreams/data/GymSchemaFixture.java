package org.racedaydreams.data;

import android.database.sqlite.SQLiteDatabase;

/**
 * Removes v11 and subsequent additive tables when constructing an authentic older-schema fixture.
 */
final class GymSchemaFixture {
    private GymSchemaFixture() {}

    static void removeVersionElevenTables(SQLiteDatabase db) {
        removeVersionFourteenTables(db);
        // Children must disappear before parents when the fixture connection enforces FKs.
        for (String table :
                new String[] {
                    "strength_exclusions",
                    "strength_association_targets",
                    "strength_association_decisions",
                    "strength_execution_events",
                    "strength_execution_sets",
                    "strength_executions",
                    "strength_workout_preferences",
                    "strength_workout_versions"
                }) {
            db.execSQL("DROP TABLE " + table);
        }
    }

    /** The two timer tables get their earlier shape back; Android 9 cannot drop a column. */
    static void removeVersionTwentySevenChanges(SQLiteDatabase db) {
        db.execSQL("DROP TABLE dream_journeys");
        db.execSQL("DROP TABLE imported_workout_measures");
        db.execSQL("DROP TABLE imported_workouts");
        db.execSQL("DROP TABLE training_places");
        db.execSQL("DROP TABLE exercise_names");
        db.execSQL(
                "CREATE TABLE rest_preferences_before (id INTEGER PRIMARY KEY CHECK(id=1),"
                    + " default_seconds INTEGER NOT NULL CHECK(default_seconds BETWEEN 0 AND 1800),"
                    + " suggest_after_set INTEGER NOT NULL CHECK(suggest_after_set IN (0,1)),"
                    + " notifications INTEGER NOT NULL CHECK(notifications IN (0,1)), vibration"
                    + " INTEGER NOT NULL CHECK(vibration IN (0,1)), audio INTEGER NOT NULL"
                    + " CHECK(audio IN (0,1)))");
        db.execSQL(
                "INSERT INTO rest_preferences_before SELECT"
                        + " id,default_seconds,suggest_after_set,notifications,vibration,audio FROM"
                        + " gym_rest_preferences");
        db.execSQL("DROP TABLE gym_rest_preferences");
        db.execSQL("ALTER TABLE rest_preferences_before RENAME TO gym_rest_preferences");
        db.execSQL(
                "CREATE TABLE rest_timers_before (execution_id TEXT PRIMARY KEY NOT NULL REFERENCES"
                    + " strength_executions(id) ON DELETE CASCADE, trigger_id TEXT NOT NULL, phase"
                    + " TEXT NOT NULL CHECK(phase IN"
                    + " ('RUNNING','PAUSED','COMPLETE','SKIPPED','INTERRUPTED')), epoch TEXT NOT"
                    + " NULL, observed_millis INTEGER NOT NULL CHECK(observed_millis>=0),"
                    + " remaining_millis INTEGER NOT NULL CHECK(remaining_millis>=0),"
                    + " duration_millis INTEGER NOT NULL CHECK(duration_millis BETWEEN 0 AND"
                    + " 3600000), CHECK(remaining_millis<=duration_millis), CHECK(phase NOT IN"
                    + " ('COMPLETE','SKIPPED') OR remaining_millis=0))");
        db.execSQL(
                "INSERT INTO rest_timers_before SELECT"
                    + " execution_id,trigger_id,phase,epoch,observed_millis,remaining_millis,duration_millis"
                    + " FROM gym_rest_timers");
        db.execSQL("DROP TABLE gym_rest_timers");
        db.execSQL("ALTER TABLE rest_timers_before RENAME TO gym_rest_timers");
    }

    static void removeVersionTwentyFourTables(SQLiteDatabase db) {
        removeVersionTwentySevenChanges(db);
        db.execSQL("DROP TABLE workout_structures");
    }

    static void removeVersionTwentyThreeTables(SQLiteDatabase db) {
        removeVersionTwentyFourTables(db);
        db.execSQL("DROP TABLE strength_goals");
    }

    static void removeVersionTwentyTwoTables(SQLiteDatabase db) {
        removeVersionTwentyThreeTables(db);
        for (String table :
                new String[] {
                    "health_exports", "health_import_state", "health_observation_details"
                }) db.execSQL("DROP TABLE " + table);
    }

    static void removeVersionTwentyOneTables(SQLiteDatabase db) {
        removeVersionTwentyTwoTables(db);
        for (String table :
                new String[] {
                    "wellbeing_adjustments",
                    "wellbeing_check_ins",
                    "planned_climbs",
                    "climbing_projects",
                    "season_races"
                }) db.execSQL("DROP TABLE " + table);
    }

    static void removeVersionTwentyTables(SQLiteDatabase db) {
        removeVersionTwentyOneTables(db);
        db.execSQL("DROP TABLE climbing_preferences");
        db.execSQL("DROP TABLE climbing_session_draft");
        db.execSQL("DROP TABLE climbing_sessions");
    }

    static void removeVersionNineteenTables(SQLiteDatabase db) {
        removeVersionTwentyTables(db);
        db.execSQL("DROP TABLE recording_detail_removals");
        db.execSQL("DROP TABLE detail_retention_preferences");
        db.execSQL("DROP TABLE detail_retention_state");
    }

    static void removeVersionEighteenTables(SQLiteDatabase db) {
        removeVersionNineteenTables(db);
        db.execSQL("DROP TABLE body_heights");
        db.execSQL("DROP TABLE body_guidance_preferences");
    }

    static void removeVersionSeventeenTables(SQLiteDatabase db) {
        removeVersionEighteenTables(db);
        db.execSQL("DROP TABLE training_milestone_sources");
        db.execSQL("DROP TABLE training_milestones");
        db.execSQL("DROP TABLE training_milestone_preferences");
    }

    static void removeVersionSixteenTables(SQLiteDatabase db) {
        removeVersionSeventeenTables(db);
        db.execSQL("DROP TABLE gym_rest_timers");
        db.execSQL("DROP TABLE gym_rest_preferences");
    }

    static void removeVersionFifteenTables(SQLiteDatabase db) {
        removeVersionSixteenTables(db);
        for (String table :
                new String[] {
                    "strength_concrete_draft_workouts",
                    "strength_concrete_draft_blocks",
                    "strength_concrete_drafts"
                }) db.execSQL("DROP TABLE " + table);
    }

    static void removeVersionFourteenTables(SQLiteDatabase db) {
        removeVersionFifteenTables(db);
        for (String table :
                new String[] {
                    "strength_programme_current",
                    "strength_programme_decisions",
                    "strength_programme_sessions",
                    "strength_programme_blocks",
                    "strength_programme_revisions",
                    "strength_programme_draft_blocks",
                    "strength_programme_drafts",
                    "strength_custom_exercises"
                }) db.execSQL("DROP TABLE " + table);
    }
}
