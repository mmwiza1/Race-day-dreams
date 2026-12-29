package org.racedaydreams.data;

// 0.38 storage code, kept unchanged as an independent witness for old backups. Never used by the app.

import org.json.JSONException;
import org.json.JSONObject;
import org.racedaydreams.domain.strength.ExerciseConventions;
import org.racedaydreams.domain.strength.SetMeasures;
import org.racedaydreams.domain.strength.StrengthSession;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

/**
 * 0.24 Part 7D optional set details, matching the shared {@code SetDetailsJson}. Keys are written
 * only when present, so sets without details encode exactly as before and older payloads read
 * unchanged.
 */
final class GymSetDetailsJson {
    static final Set<String> KEYS =
            new HashSet<>(
                    Arrays.asList(
                            "setting",
                            "dropSet",
                            "countBasis",
                            "loadBasis",
                            "configuration",
                            "measures"));
    private static final Set<String> MEASURE_KEYS =
            new HashSet<>(
                    Arrays.asList(
                            "seconds",
                            "metres",
                            "reps",
                            "calories",
                            "sledIncluded",
                            "targetMetres",
                            "distanceSource"));

    private GymSetDetailsJson() {}

    static JSONObject write(JSONObject row, StrengthSession.SetEntry set) {
        try {
            if (set.setting() != null) row.put("setting", set.setting());
            if (set.dropSet()) row.put("dropSet", true);
            if (set.countBasis() != null) row.put("countBasis", set.countBasis().name());
            if (set.loadBasis() != null) row.put("loadBasis", set.loadBasis().name());
            if (set.configuration() != null) row.put("configuration", set.configuration());
            SetMeasures also = set.measures();
            if (also != null) {
                JSONObject value = new JSONObject();
                if (also.getSeconds() != null) value.put("seconds", also.getSeconds());
                if (also.getMetres() != null) value.put("metres", also.getMetres());
                if (also.getRepetitions() != null) value.put("reps", also.getRepetitions());
                if (also.getCalories() != null) value.put("calories", also.getCalories());
                if (also.getSledIncluded() != null)
                    value.put("sledIncluded", also.getSledIncluded());
                if (also.getTargetMetres() != null)
                    value.put("targetMetres", also.getTargetMetres());
                if (also.getDistanceSource() != null)
                    value.put("distanceSource", also.getDistanceSource().name());
                row.put("measures", value);
            }
            return row;
        } catch (JSONException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    /** Exactly the base fields plus any subset of the optional detail keys. */
    static void fields(JSONObject row, String... base) {
        Set<String> required = new HashSet<>(Arrays.asList(base));
        for (String name : required)
            if (!row.has(name))
                throw new IllegalArgumentException("Invalid gym JSON: missing " + name + ".");
        for (Iterator<String> keys = row.keys(); keys.hasNext(); ) {
            String key = keys.next();
            if (!required.contains(key) && !KEYS.contains(key))
                throw new IllegalArgumentException("Invalid gym JSON: unknown field.");
        }
    }

    /** 0.34: other measurements of the same effort; null when the set has none. */
    static SetMeasures measures(JSONObject row) {
        if (!row.has("measures")) return null;
        try {
            Object value = row.get("measures");
            if (!(value instanceof JSONObject))
                throw new IllegalArgumentException("Invalid gym JSON: measures.");
            JSONObject also = (JSONObject) value;
            if (also.length() == 0)
                throw new IllegalArgumentException("Invalid gym JSON: measures.");
            for (Iterator<String> keys = also.keys(); keys.hasNext(); )
                if (!MEASURE_KEYS.contains(keys.next()))
                    throw new IllegalArgumentException("Invalid gym JSON: measures.");
            return new SetMeasures(
                    also.has("seconds") ? (Long) whole(also, "seconds") : null,
                    also.has("metres") ? (Double) decimal(also, "metres") : null,
                    also.has("reps") ? (Integer) Math.toIntExact(whole(also, "reps")) : null,
                    also.has("calories")
                            ? (Integer) Math.toIntExact(whole(also, "calories"))
                            : null,
                    also.has("sledIncluded") ? (Boolean) bool(also, "sledIncluded") : null,
                    also.has("targetMetres") ? (Double) decimal(also, "targetMetres") : null,
                    source(also));
        } catch (JSONException | ArithmeticException invalid) {
            throw new IllegalArgumentException("Invalid gym JSON: measures.", invalid);
        }
    }

    private static org.racedaydreams.domain.strength.DistanceSource source(JSONObject row)
            throws JSONException {
        if (!row.has("distanceSource")) return null;
        Object value = row.get("distanceSource");
        if (!(value instanceof String))
            throw new IllegalArgumentException("Invalid gym JSON: distanceSource.");
        return org.racedaydreams.domain.strength.DistanceSource.valueOf((String) value);
    }

    private static long whole(JSONObject row, String key) throws JSONException {
        Object value = row.get(key);
        if (!(value instanceof Integer) && !(value instanceof Long))
            throw new IllegalArgumentException("Invalid gym JSON: " + key + ".");
        return ((Number) value).longValue();
    }

    private static double decimal(JSONObject row, String key) throws JSONException {
        Object value = row.get(key);
        if (!(value instanceof Number))
            throw new IllegalArgumentException("Invalid gym JSON: " + key + ".");
        return ((Number) value).doubleValue();
    }

    /** {@code set} must already carry its measures: calories may be its main measurement. */
    static StrengthSession.SetEntry read(JSONObject row, StrengthSession.SetEntry set) {
        boolean any = false;
        for (String key : KEYS) any |= row.has(key);
        if (!any) return set;
        try {
            String setting = row.has("setting") ? text(row, "setting") : null;
            boolean drop = row.has("dropSet") && bool(row, "dropSet");
            ExerciseConventions.Count count =
                    row.has("countBasis")
                            ? ExerciseConventions.Count.valueOf(text(row, "countBasis"))
                            : null;
            ExerciseConventions.Load load =
                    row.has("loadBasis")
                            ? ExerciseConventions.Load.valueOf(text(row, "loadBasis"))
                            : null;
            String configuration = row.has("configuration") ? text(row, "configuration") : null;
            return set.withDetails(setting, drop, count, load).withConfiguration(configuration);
        } catch (JSONException invalid) {
            throw new IllegalArgumentException("Invalid gym JSON: set details.", invalid);
        }
    }

    private static String text(JSONObject row, String key) throws JSONException {
        Object value = row.get(key);
        if (!(value instanceof String))
            throw new IllegalArgumentException("Invalid gym JSON: " + key + ".");
        return (String) value;
    }

    private static boolean bool(JSONObject row, String key) throws JSONException {
        Object value = row.get(key);
        if (!(value instanceof Boolean))
            throw new IllegalArgumentException("Invalid gym JSON: " + key + ".");
        return (Boolean) value;
    }
}
