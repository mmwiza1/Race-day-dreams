package org.racedaydreams.data;

import android.test.AndroidTestCase;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.json.JSONObject;
import org.racedaydreams.domain.strength.ExerciseConventions;
import org.racedaydreams.domain.strength.StrengthExercise;
import org.racedaydreams.domain.strength.StrengthSession;

/** 0.24 Part 7D: the Android codecs keep set details and leave older payloads unchanged. */
@SuppressWarnings("deprecation")
public final class GymSetDetailsJsonTest extends AndroidTestCase {
    private static StrengthSession session(StrengthSession.SetEntry... sets) {
        var exercise =
                new StrengthExercise(
                        "lat-pulldown",
                        "Lat Pulldown",
                        StrengthExercise.Region.UPPER,
                        StrengthExercise.Mode.WEIGHTED,
                        true,
                        StrengthExercise.MeasurementProfile.LOAD_REPS);
        return new StrengthSession(
                "s",
                Instant.parse("2026-12-05T18:00:00Z"),
                ZoneOffset.UTC,
                Duration.ofMinutes(45),
                null,
                null,
                List.of(new StrengthSession.ExerciseSets(exercise, List.of(sets))));
    }

    public void testOlderSetsEncodeWithoutDetailKeysAndDetailsRoundTrip() throws Exception {
        var plain = new StrengthSession.SetEntry("a", 10, 50.0, null, false, null, null, 2.0);
        var drop =
                new StrengthSession.SetEntry("b", 8, 40.0, null, false, null, null, 1.0)
                        .withDetails(
                                "Pin 7",
                                true,
                                ExerciseConventions.Count.STANDARD,
                                ExerciseConventions.Load.TOTAL);
        JSONObject legacy = CoachingJson.strength(session(plain));
        JSONObject legacySet =
                legacy.getJSONArray("exercises").getJSONObject(0).getJSONArray("sets").getJSONObject(0);
        assertEquals(8, legacySet.length());
        assertEquals(session(plain), CoachingJson.strength(legacy));
        var detailed = session(plain, drop);
        assertEquals(detailed, CoachingJson.strength(CoachingJson.strength(detailed)));
        assertEquals(
                detailed,
                GymAcceptedActualJson.read(CoachingJson.strength(detailed)));
    }

    /** 0.34: several measurements of one effort, including calories as the main one. */
    public void testOtherMeasurementsMatchTheSharedFormat() throws Exception {
        var ski = org.racedaydreams.domain.strength.ExerciseCatalog.definition("ski-erg").exercise();
        var byCalories =
                org.racedaydreams.domain.strength.ExerciseMeasurements.recordedBy(
                        ski, StrengthExercise.MeasurementProfile.CALORIES);
        var timed =
                StrengthSession.SetEntry.measured(
                        "a", 0, 0.0, null, false, 30L, null, null,
                        new org.racedaydreams.domain.strength.SetMeasures(
                                null, 141.5, null, 0, null, 2.7,
                                org.racedaydreams.domain.strength.DistanceSource.TRACK));
        var counted =
                StrengthSession.SetEntry.measured(
                        "b", 0, 0.0, null, false, null, null, null,
                        new org.racedaydreams.domain.strength.SetMeasures(
                                65L, null, null, 20, null, null, null));
        var saved =
                new StrengthSession(
                        "s",
                        Instant.parse("2026-12-05T18:00:00Z"),
                        ZoneOffset.UTC,
                        Duration.ofMinutes(45),
                        null,
                        null,
                        List.of(
                                new StrengthSession.ExerciseSets(ski, List.of(timed)),
                                new StrengthSession.ExerciseSets(byCalories, List.of(counted))));
        String text = CoachingJson.strength(saved).toString();
        assertEquals(saved, CoachingJson.strength(new JSONObject(text)));
        assertEquals(saved, GymAcceptedActualJson.read(new JSONObject(text)));
        assertEquals(
                saved, org.racedaydreams.storage.StrengthEvidenceJson.INSTANCE.decodeSession(text));
    }
}
