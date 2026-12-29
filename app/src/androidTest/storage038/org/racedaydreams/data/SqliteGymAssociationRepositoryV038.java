package org.racedaydreams.data;

// 0.38 storage code, kept unchanged as an independent witness for old backups. Never used by the app.

import static org.racedaydreams.data.GymJsonSupport.*;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.racedaydreams.domain.strength.*;
import org.racedaydreams.storage.SqliteGymAssociations;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/**
 * One shared SQLite transaction owns choice history, indexed targets and the coaching projection.
 * Choices are read and made by the shared {@code SqliteGymAssociations} (0.31 14A); Android's
 * backup handling remains here.
 */
public final class SqliteGymAssociationRepositoryV038 extends SqliteStoreAccessV038
        implements GymAssociationRepository {
    static final int ROW_BYTES = 524288;

    /** The athlete's choices are proposed, checked and saved by shared code (PA26-018). */
    private final SqliteGymAssociations shared =
            new SqliteGymAssociations(new AndroidSqlConnection(this::write), Instant::now);

    public SqliteGymAssociationRepositoryV038(Context context) {
        super(context);
    }

    @Override
    public List<GymWorkoutAssociation.Proposal> proposals(String actualId, Instant at) {
        return shared.proposals(actualId, at);
    }

    @Override
    public GymWorkoutAssociation.Decision current(String actualId) {
        return shared.current(actualId);
    }

    @Override
    public GymWorkoutAssociation.Proposal reviewCurrent(String actualId, Instant at) {
        return shared.reviewCurrent(actualId, at);
    }

    @Override
    public GymWorkoutAssociation.Decision decide(GymWorkoutAssociation.Decision decision) {
        return shared.decide(decision);
    }

    private static String key(GymWorkoutAssociation.Proposal p) {
        return p.programmeId() + ":v" + p.programmeRevision();
    }

    private static IllegalArgumentException conflict() {
        return new IllegalArgumentException(
                "The workout or association changed. Review the saved evidence again.");
    }

    private static String bounded(GymWorkoutAssociation.Decision d) {
        String value = GymAssociationJson.write(d);
        if (value.getBytes(StandardCharsets.UTF_8).length > ROW_BYTES)
            throw new IllegalArgumentException(
                    "This association snapshot exceeds the supported size. Actual training was"
                            + " preserved.");
        return value;
    }

    private static void setCurrent(SQLiteDatabase db, GymWorkoutAssociation.Decision d) {
        var p = d.proposal();
        var row = new ContentValues();
        row.put("actual_id", p.actual().id());
        row.put("decision_id", d.id());
        if (d.choice() == GymWorkoutAssociation.Choice.COUNT_TOWARD_SESSION) {
            row.put("programme_key", key(p));
            row.put("session_id", p.sessionId());
            row.put("planned_date", p.date().toString());
        } else {
            row.putNull("programme_key");
            row.putNull("session_id");
            row.putNull("planned_date");
        }
        db.insertWithOnConflict(
                "strength_association_targets", null, row, SQLiteDatabase.CONFLICT_REPLACE);
    }

    /** Legacy links remain legacy; a migration never invents an athlete decision. */
    static void project(SQLiteDatabase db, String id, JSONObject link) {
        String version, session, date;
        try {
            version = FeatureJson.text(link, "gymVersion");
            session = FeatureJson.text(link, "gymSession");
            date = FeatureJson.text(link, "plannedDate");
        } catch (JSONException invalid) {
            throw FeatureJson.invalid(invalid);
        }
        try (var c =
                db.rawQuery(
                        "SELECT programme_key,session_id,planned_date,decision_id FROM"
                                + " strength_association_targets WHERE actual_id=?",
                        new String[] {id})) {
            if (c.moveToFirst() && !c.isNull(3)) {
                if (!Objects.equals(version, c.getString(0))
                        || !Objects.equals(session, c.getString(1))
                        || !Objects.equals(date, c.getString(2))) throw conflict();
                return;
            }
        }
        var row = new ContentValues();
        row.put("actual_id", id);
        row.put("programme_key", version);
        row.put("session_id", session);
        row.put("planned_date", date);
        row.putNull("decision_id");
        db.insertWithOnConflict(
                "strength_association_targets", null, row, SQLiteDatabase.CONFLICT_REPLACE);
    }

    static void rebuildProjection(SQLiteDatabase db) {
        try (var c =
                db.rawQuery(
                        "SELECT id,payload FROM coach_evidence WHERE kind='STRENGTH_LINK'", null)) {
            while (c.moveToNext()) project(db, c.getString(0), FeatureJson.object(c.getString(1)));
        }
    }

    static void clear(SQLiteDatabase db) {
        db.delete("strength_association_targets", null, null);
        db.delete("strength_association_decisions", null, null);
    }

    static JSONObject exportData(SQLiteDatabase db) {
        var decisions = new JSONArray();
        var current = new JSONArray();
        try (var c =
                db.rawQuery(
                        "SELECT payload FROM strength_association_decisions ORDER BY id", null)) {
            while (c.moveToNext()) decisions.put(GymJsonSupport.read(c.getString(0)));
        }
        try (var c =
                db.rawQuery(
                        "SELECT actual_id,decision_id FROM strength_association_targets WHERE"
                                + " decision_id IS NOT NULL ORDER BY actual_id",
                        null)) {
            while (c.moveToNext())
                current.put(object("actualId", c.getString(0), "decisionId", c.getString(1)));
        }
        return object("version", 1, "decisions", decisions, "current", current);
    }

    /**
     * Graph validation occurs before replacement; historical choices do not rewrite current
     * actuals.
     */
    private record TargetKey(String programme, String session) {}

    static void validate(
            JSONObject data,
            java.util.Map<String, GymExecution> executions,
            java.util.Map<String, StrengthSession> actuals,
            java.util.Map<String, GymProgramme> programmes,
            java.util.Map<String, JSONObject> links) {
        validate(data, executions, actuals, programmes, links, java.util.Collections.emptyMap());
    }

    static void validate(
            JSONObject data,
            java.util.Map<String, GymExecution> executions,
            java.util.Map<String, StrengthSession> actuals,
            java.util.Map<String, GymProgramme> programmes,
            java.util.Map<String, JSONObject> links,
            java.util.Map<String, StrengthProgramme> authored) {
        fields(data, "version", "decisions", "current");
        version(data, 1);
        var decisions = new java.util.HashMap<String, GymWorkoutAssociation.Decision>();
        var actualIds = new HashSet<String>();
        var activeIds = new HashSet<String>();
        var rows = array(data, "decisions", 100000);
        for (int i = 0; i < rows.length(); i++) {
            var d = GymAssociationJson.read(row(rows, i).toString());
            bounded(d);
            var p = d.proposal();
            var execution = executions.get(p.actual().id());
            var plan = programmes.get(key(p));
            var authoredPlan = authored.get(key(p));
            if (decisions.put(d.id(), d) != null
                    || !actuals.containsKey(p.actual().id())
                    || execution == null
                    || execution.status() != GymExecution.Status.FINISHED
                    || execution.origin() != p.origin()
                    || (p.authored() ? authoredPlan == null : plan == null))
                throw new IllegalArgumentException(
                        "Association history has a missing or inconsistent source.");
            if (p.authored()) {
                GymWorkoutAssociation.validateAuthoredRetainedEvidence(
                        p, p.actual(), execution.origin(), authoredPlan);
                if (d.choice() == GymWorkoutAssociation.Choice.COUNT_TOWARD_SESSION
                        && !GymWorkoutAssociation.authoredProposals(
                                        p.actual(),
                                        p.origin(),
                                        authoredPlan,
                                        java.util.Collections.emptySet(),
                                        p.reviewedAt())
                                .contains(p)) throw conflict();
            } else {
                GymWorkoutAssociation.validateRetainedEvidence(
                        p, p.actual(), execution.origin(), plan);
                if (d.choice() == GymWorkoutAssociation.Choice.COUNT_TOWARD_SESSION
                        && !GymWorkoutAssociation.proposals(
                                        p.actual(),
                                        p.origin(),
                                        plan,
                                        java.util.Collections.emptySet(),
                                        p.reviewedAt())
                                .contains(p)) throw conflict();
            }
            actualIds.add(p.actual().id());
        }
        var occupied = new HashSet<TargetKey>();
        rows = array(data, "current", 100000);
        for (int i = 0; i < rows.length(); i++) {
            var row = row(rows, i);
            fields(row, "actualId", "decisionId");
            String id = text(row, "actualId", 256);
            var d = decisions.get(text(row, "decisionId", 256));
            if (d == null || !id.equals(d.proposal().actual().id()) || !activeIds.add(id))
                throw conflict();
            var link = links.get(id);
            if (d.choice() == GymWorkoutAssociation.Choice.KEEP_EXTRA) {
                if (link != null)
                    throw new IllegalArgumentException(
                            "An extra-workout choice cannot claim a programme link.");
            } else {
                var p = d.proposal();
                if (!occupied.add(new TargetKey(key(p), p.sessionId())) || link == null)
                    throw conflict();
                try {
                    if (!id.equals(FeatureJson.required(link, "id"))
                            || !key(p).equals(FeatureJson.text(link, "gymVersion"))
                            || !p.sessionId().equals(FeatureJson.text(link, "gymSession"))
                            || !p.date().toString().equals(FeatureJson.text(link, "plannedDate")))
                        throw conflict();
                } catch (JSONException invalid) {
                    throw FeatureJson.invalid(invalid);
                }
            }
        }
        if (!activeIds.equals(actualIds))
            throw new IllegalArgumentException(
                    "Association history needs its current explicit choice.");
    }

    static void restore(SQLiteDatabase db, JSONObject data) {
        var decisions = new java.util.HashMap<String, GymWorkoutAssociation.Decision>();
        var rows = array(data, "decisions", 100000);
        for (int i = 0; i < rows.length(); i++) {
            var d = GymAssociationJson.read(row(rows, i).toString());
            decisions.put(d.id(), d);
            var v = new ContentValues();
            v.put("id", d.id());
            v.put("actual_id", d.proposal().actual().id());
            v.put("decided_at", d.decidedAt().toString());
            v.put("payload", bounded(d));
            db.insertOrThrow("strength_association_decisions", null, v);
        }
        rows = array(data, "current", 100000);
        for (int i = 0; i < rows.length(); i++)
            setCurrent(db, decisions.get(text(row(rows, i), "decisionId", 256)));
    }
}
