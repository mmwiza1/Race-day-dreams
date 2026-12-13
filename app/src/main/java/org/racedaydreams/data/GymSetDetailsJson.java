package org.racedaydreams.data;

import org.json.JSONException;
import org.json.JSONObject;
import org.racedaydreams.domain.strength.ExerciseConventions;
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
                            "setting", "dropSet", "countBasis", "loadBasis", "configuration"));

    private GymSetDetailsJson() {}

    static JSONObject write(JSONObject row, StrengthSession.SetEntry set) {
        try {
            if (set.setting() != null) row.put("setting", set.setting());
            if (set.dropSet()) row.put("dropSet", true);
            if (set.countBasis() != null) row.put("countBasis", set.countBasis().name());
            if (set.loadBasis() != null) row.put("loadBasis", set.loadBasis().name());
            if (set.configuration() != null) row.put("configuration", set.configuration());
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
