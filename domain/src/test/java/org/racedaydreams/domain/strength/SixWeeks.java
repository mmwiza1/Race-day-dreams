package org.racedaydreams.domain.strength;

import org.racedaydreams.domain.PlannedWorkout;
import org.racedaydreams.domain.WorkoutCategory;
import org.racedaydreams.domain.settings.PrimaryFocus;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Six weeks from the one programme generator, asked for with gym labels and planned runs. Suites
 * first written for the older six-week generator run through this, so what they protect still holds
 * now that 0.36 has removed it.
 */
public final class SixWeeks {
    /** The accepted programme, with its sessions in the form the older suites read. */
    public record Plan(StrengthProgramme programme) {
        public List<GymProgramme.Session> sessions() {
            return programme.workouts().stream().map(SixWeeks::session).toList();
        }

        public LocalDate start() {
            return programme.start();
        }

        public LocalDate end() {
            return programme.end();
        }

        public List<String> tradeoffs() {
            return programme.tradeoffs();
        }
    }

    private SixWeeks() {}

    public static Plan generate(
            String id,
            Instant at,
            GymProgramme.Settings settings,
            LocalDate start,
            List<PlannedWorkout> runs) {
        return generate(id, at, settings, start, runs, Set.of(), Set.of());
    }

    public static Plan generate(
            String id,
            Instant at,
            GymProgramme.Settings settings,
            LocalDate start,
            List<PlannedWorkout> runs,
            Set<String> favourites,
            Set<String> excluded) {
        var demanding =
                runs.stream()
                        .filter(run -> RunConflicts.demanding(run.category()))
                        .map(PlannedWorkout::date)
                        .collect(Collectors.toSet());
        var races = new HashMap<LocalDate, Long>();
        for (var run : runs)
            if (run.category() == WorkoutCategory.RACE) races.put(run.date(), 6L);
        return new Plan(
                new StrengthProgrammeGenerator()
                        .generate(
                                new StrengthProgrammeGenerator.Request(
                                        id,
                                        at,
                                        "Six weeks",
                                        new StrengthProgramme.Settings(
                                                settings.goal(),
                                                settings.priority(),
                                                settings.experience(),
                                                settings.days(),
                                                settings.frequency(),
                                                settings.minutes(),
                                                GymNowWorkouts.INSTANCE.capabilities(
                                                        settings.equipment())),
                                        start,
                                        6,
                                        null,
                                        runs.isEmpty()
                                                ? PrimaryFocus.STRENGTH
                                                : PrimaryFocus.HYBRID,
                                        demanding,
                                        null,
                                        excluded,
                                        favourites,
                                        false,
                                        races)));
    }

    public static boolean available(String exercise, Set<String> labels) {
        return ExerciseMetadataCatalog.require(exercise)
                .equipment()
                .availableWith(GymNowWorkouts.INSTANCE.capabilities(labels));
    }

    /** Whether any planned exercise trains the legs, however lightly. */
    public static boolean hasLegWork(List<GymProgramme.Prescription> work) {
        return work.stream()
                .map(prescribed -> ExerciseCatalog.definition(prescribed.exerciseId()))
                .anyMatch(
                        known ->
                                known != null
                                        && !known.category().equals("Core")
                                        && TrainingExposure.lowerBody(known.exercise()));
    }

    /** Whether planned leg work is enough to compete with a hard run. */
    public static boolean lowerBody(List<GymProgramme.Prescription> work) {
        var slots = new ArrayList<GymWorkoutDefinition.Slot>();
        for (var prescribed : work) {
            var known = ExerciseCatalog.definition(prescribed.exerciseId());
            if (known == null) continue;
            // Only the sets matter here, so timed exercises are left as they are.
            if (!known.exercise().measurement().usesReps()) continue;
            slots.add(
                    new GymWorkoutDefinition.Slot(
                            "slot-" + slots.size(),
                            known.exercise(),
                            new GymWorkoutDefinition.Target(
                                    prescribed.sets(), 5, 8, null, null, null, null, null),
                            null));
        }
        return RunConflicts.lowerBody(slots);
    }

    /** The most working sets in one session of this length (0.36 programming policy). */
    public static int mostSets(
            GymProgramme.Priority priority, GymProgramme.Experience experience, int minutes) {
        int length = minutes <= 45 ? 0 : minutes <= 60 ? 1 : 2;
        if (priority == GymProgramme.Priority.RUNNING_FIRST)
            return new int[] {14, 16, 18}[length];
        return switch (experience) {
            case BEGINNER -> new int[] {16, 20, 20}[length];
            case INTERMEDIATE -> new int[] {20, 24, 28}[length];
            case EXPERIENCED -> new int[] {22, 26, 32}[length];
        };
    }

    /** The most exercises in one session of this length (0.36 programming policy). */
    public static int mostExercises(int minutes) {
        return minutes <= 30 ? 6 : minutes <= 45 ? 8 : 10;
    }

    private static GymProgramme.Session session(StrengthProgramme.Workout workout) {
        return new GymProgramme.Session(
                workout.id(),
                workout.date(),
                workout.definition().title(),
                workout.definition().slots().stream().map(SixWeeks::prescription).toList(),
                Objects.requireNonNullElse(workout.notes(), ""));
    }

    private static GymProgramme.Prescription prescription(GymWorkoutDefinition.Slot slot) {
        var target = slot.target();
        return new GymProgramme.Prescription(
                slot.exercise().id(),
                target.sets(),
                Objects.requireNonNullElse(target.minimumReps(), 0),
                Objects.requireNonNullElse(target.maximumReps(), 0),
                target.seconds() == null ? null : target.seconds().intValue(),
                target.metres(),
                (int) target.effort().minimum(),
                (int) target.effort().maximum(),
                Objects.requireNonNullElse(target.restSeconds(), 0),
                "Planned",
                target.referenceLoadKg());
    }
}
