package org.racedaydreams.data;

// 0.38 storage code, kept unchanged as an independent witness for old backups. Never used by the app.

import static org.racedaydreams.data.GymJsonSupport.*;

import org.json.JSONArray;
import org.json.JSONObject;
import org.racedaydreams.domain.strength.GymWorkoutDefinition;
import org.racedaydreams.domain.strength.StrengthExercise;
import org.racedaydreams.storage.WorkoutStructureJson;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Explicit v1 frozen workout payload, independent of the current canonical exercise catalogue. */
public final class GymWorkoutJson {
    private GymWorkoutJson() {}

    public static String write(GymWorkoutDefinition workout) {
        return GymJsonSupport.write(encode(workout));
    }

    public static GymWorkoutDefinition read(String payload) {
        return decode(GymJsonSupport.read(payload));
    }

    public static JSONObject encode(GymWorkoutDefinition workout) {
        if (workout == null) throw invalid("workout");
        JSONObject result =
                object(
                        "version",
                        GymWorkoutDefinition.FORMAT_VERSION,
                        "id",
                        workout.id(),
                        "revision",
                        workout.revision(),
                        "createdAt",
                        workout.createdAt().toString(),
                        "title",
                        workout.title(),
                        "slots",
                        slots(workout.slots()));
        return workout.structure() == null
                ? result
                : with(
                        result,
                        "structure",
                        WorkoutStructureJson.writeStructure(workout.structure()));
    }

    public static GymWorkoutDefinition decode(JSONObject json) {
        fieldsWith(
                json,
                Set.of("structure"),
                "version",
                "id",
                "revision",
                "createdAt",
                "title",
                "slots");
        version(json, GymWorkoutDefinition.FORMAT_VERSION);
        return new GymWorkoutDefinition(
                text(json, "id", 256),
                integer(json, "revision"),
                instant(json, "createdAt"),
                text(json, "title", 120),
                slots(array(json, "slots", 100)),
                json.has("structure")
                        ? WorkoutStructureJson.readStructure(child(json, "structure").toString())
                        : null);
    }

    static JSONArray slots(List<GymWorkoutDefinition.Slot> slots) {
        JSONArray values = new JSONArray();
        for (var slot : slots)
            values.put(
                    object(
                            "id",
                            slot.id(),
                            "exercise",
                            exercise(slot.exercise()),
                            "target",
                            slot.target() == null ? null : target(slot.target()),
                            "supersetGroup",
                            slot.supersetGroup()));
        return values;
    }

    static List<GymWorkoutDefinition.Slot> slots(JSONArray values) {
        if (values.length() > 100) throw invalid("slot limit");
        List<GymWorkoutDefinition.Slot> result = new ArrayList<>();
        for (int i = 0; i < values.length(); i++) {
            JSONObject slot = row(values, i);
            fields(slot, "id", "exercise", "target", "supersetGroup");
            result.add(
                    new GymWorkoutDefinition.Slot(
                            text(slot, "id", 256),
                            exercise(child(slot, "exercise")),
                            isNull(slot, "target") ? null : target(child(slot, "target")),
                            nullableText(slot, "supersetGroup", 256)));
        }
        return result;
    }

    static JSONObject exercise(StrengthExercise exercise) {
        if (exercise.id().length() > 256) throw invalid("exercise ID limit");
        return object(
                "id",
                exercise.id(),
                "name",
                exercise.name(),
                "region",
                exercise.region().name(),
                "mode",
                exercise.mode().name(),
                "estimateOneRepMax",
                exercise.estimateOneRepMax(),
                "measurement",
                exercise.measurement().name());
    }

    static StrengthExercise exercise(JSONObject json) {
        fields(json, "id", "name", "region", "mode", "estimateOneRepMax", "measurement");
        return new StrengthExercise(
                text(json, "id", 256),
                text(json, "name", 120),
                choice(json, "region", StrengthExercise.Region.class),
                choice(json, "mode", StrengthExercise.Mode.class),
                bool(json, "estimateOneRepMax"),
                choice(json, "measurement", StrengthExercise.MeasurementProfile.class));
    }

    private static JSONObject target(GymWorkoutDefinition.Target target) {
        var effort = target.effort();
        JSONObject result =
                object(
                        "sets",
                        target.sets(),
                        "minimumReps",
                        target.minimumReps(),
                        "maximumReps",
                        target.maximumReps(),
                        "seconds",
                        target.seconds(),
                        "metres",
                        target.metres(),
                        "effort",
                        effort == null
                                ? null
                                : object(
                                        "scale",
                                        effort.scale().name(),
                                        "minimum",
                                        effort.minimum(),
                                        "maximum",
                                        effort.maximum()),
                        "restSeconds",
                        target.restSeconds(),
                        "referenceLoadKg",
                        target.referenceLoadKg());
        if (target.calories() != null) with(result, "calories", target.calories().toString());
        if (!target.ladder().isEmpty())
            with(result, "ladder", WorkoutStructureJson.writeLadder(target.ladder()));
        return result;
    }

    private static GymWorkoutDefinition.Target target(JSONObject json) {
        fieldsWith(
                json,
                Set.of("calories", "ladder"),
                "sets",
                "minimumReps",
                "maximumReps",
                "seconds",
                "metres",
                "effort",
                "restSeconds",
                "referenceLoadKg");
        GymWorkoutDefinition.EffortRange effort = null;
        if (!isNull(json, "effort")) {
            var value = child(json, "effort");
            fields(value, "scale", "minimum", "maximum");
            effort =
                    new GymWorkoutDefinition.EffortRange(
                            choice(value, "scale", GymWorkoutDefinition.EffortScale.class),
                            number(value, "minimum"),
                            number(value, "maximum"));
        }
        return new GymWorkoutDefinition.Target(
                integer(json, "sets"),
                nullableInteger(json, "minimumReps"),
                nullableInteger(json, "maximumReps"),
                nullableLong(json, "seconds"),
                nullableNumber(json, "metres"),
                effort,
                nullableInteger(json, "restSeconds"),
                nullableNumber(json, "referenceLoadKg"),
                json.has("calories") ? (Integer) integer(json, "calories") : null,
                json.has("ladder")
                        ? WorkoutStructureJson.readLadder(array(json, "ladder", 30).toString())
                        : List.of());
    }
}
