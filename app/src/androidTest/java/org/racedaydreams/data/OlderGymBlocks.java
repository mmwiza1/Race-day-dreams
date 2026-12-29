package org.racedaydreams.data;

import org.racedaydreams.storage.SqliteLegacyGymProgrammes;
import android.content.ContentValues;
import android.content.Context;

import org.racedaydreams.domain.strength.GymProgramme;
import org.racedaydreams.domain.strength.StrengthProgramme;
import org.racedaydreams.storage.SqliteStrengthProgrammingKt;

import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Leaves the rows that versions before 0.36 saved, so that tests can start from older data. */
public final class OlderGymBlocks {
    private OlderGymBlocks() {}

    /** Saves a block, or its next revision, and makes it the active one. */
    public static void save(Context context, GymProgramme programme) {
        var db = ProfileDatabase.get(context).getWritableDatabase();
        db.beginTransaction();
        try {
            GymProgrammeStoreV038.insert(db, programme);
            db.delete("gym_current", null, null);
            var row = new ContentValues();
            row.put("id", 1);
            row.put("version_id", GymProgrammeStoreV038.key(programme));
            db.insertOrThrow("gym_current", null, row);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /** An athlete with this active block after updating to 0.36: it is the current programme. */
    public static StrengthProgramme upgraded(Context context, GymProgramme programme) {
        save(context, programme);
        SqliteStrengthProgrammingKt.convertOlderBlock(AndroidSqlConnection.Companion.forApplication(context));
        return current(context);
    }

    /** The current programme, or null. */
    public static StrengthProgramme current(Context context) {
        var programmes = new SqliteStrengthProgrammingRepository(context);
        var reference = programmes.currentReference();
        return reference == null
                ? null
                : programmes.programme(reference.id(), reference.revision());
    }

    /** A small block with a bench session today and a squat session three days later. */
    public static GymProgramme block(String id, int version, Double benchKg) {
        var today = LocalDate.now();
        var settings =
                new GymProgramme.Settings(
                        GymProgramme.Goal.STRENGTH,
                        GymProgramme.Priority.BALANCED,
                        GymProgramme.Experience.INTERMEDIATE,
                        EnumSet.of(today.getDayOfWeek(), today.plusDays(3).getDayOfWeek()),
                        2,
                        Set.of("full gym"),
                        45,
                        GymProgramme.Effort.RPE);
        return new GymProgramme(
                id,
                version,
                Instant.now(),
                "Accepted before the update",
                settings,
                today,
                today.plusDays(41),
                List.of(
                        session(id + "/bench", today, "Upper body", "bench-press", benchKg),
                        session(
                                id + "/squat",
                                today.plusDays(3),
                                "Lower body strength",
                                "back-squat",
                                null)),
                List.of());
    }

    /** Six weeks on fixed dates, with a timed exercise: the same whatever the clock says. */
    public static GymProgramme sixWeeks(String id, LocalDate start) {
        var settings =
                new GymProgramme.Settings(
                        GymProgramme.Goal.STRENGTH,
                        GymProgramme.Priority.BALANCED,
                        GymProgramme.Experience.INTERMEDIATE,
                        EnumSet.of(start.plusDays(2).getDayOfWeek(), start.plusDays(6).getDayOfWeek()),
                        2,
                        Set.of("full gym"),
                        45,
                        GymProgramme.Effort.RPE);
        var sessions = new java.util.ArrayList<GymProgramme.Session>();
        for (int week = 0; week < 6; week++) {
            var upper = start.plusDays(week * 7L + 2);
            var lower = start.plusDays(week * 7L + 6);
            sessions.add(session(id + "-" + upper, upper, "Upper body", "bench-press", 60.0));
            var squat = session(id + "-" + lower, lower, "Lower body strength", "back-squat", null);
            sessions.add(
                    new GymProgramme.Session(
                            squat.id(),
                            lower,
                            squat.title(),
                            List.of(
                                    squat.exercises().get(0),
                                    new GymProgramme.Prescription(
                                            "plank", 2, 0, 0, 30, null, 6, 7, 60, "Hold steady", null)),
                            squat.explanation()));
        }
        return new GymProgramme(
                id,
                1,
                start.atTime(12, 0).toInstant(java.time.ZoneOffset.UTC),
                "Accepted before the update",
                settings,
                start,
                start.plusDays(41),
                sessions,
                List.of());
    }

    private static GymProgramme.Session session(
            String id, LocalDate date, String title, String exercise, Double kg) {
        return new GymProgramme.Session(
                id,
                date,
                title,
                List.of(
                        new GymProgramme.Prescription(
                                exercise, 3, 5, 8, null, null, 6, 8, 120, "Controlled sets", kg)),
                "Original prescription");
    }

    /** What stopping a block did: its versions stay. */
    public static void stop(Context context) {
        ProfileDatabase.get(context).getWritableDatabase().delete("gym_current", null, null);
    }

    /** The answer to an older suggestion to add weight; {@code next} is null when it was kept. */
    public static void decide(
            Context context,
            GymProgramme reviewed,
            GymProgramme next,
            String session,
            String exercise,
            String evidence) {
        if (next != null) save(context, next);
        var decision =
                new GymProgrammeStoreV038.Decision(
                        UUID.randomUUID().toString(),
                        GymProgrammeStoreV038.key(reviewed),
                        GymProgrammeStoreV038.key(next == null ? reviewed : next),
                        session,
                        exercise,
                        next == null ? "KEEP" : "INCREASE",
                        evidence,
                        Instant.now());
        var row = new ContentValues();
        row.put("id", decision.id());
        row.put("payload", GymProgrammeStoreV038.json(decision).toString());
        ProfileDatabase.get(context)
                .getWritableDatabase()
                .insertOrThrow("gym_progression_decisions", null, row);
    }
}
