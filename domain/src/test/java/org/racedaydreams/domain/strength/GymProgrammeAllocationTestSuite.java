package org.racedaydreams.domain.strength;

import org.racedaydreams.domain.PlannedWorkout;
import org.racedaydreams.domain.WorkoutCategory;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Regressions for six start-anchored weeks and exercise-backed scheduling context. */
public final class GymProgrammeAllocationTestSuite {
    private static final LocalDate MONDAY = LocalDate.of(2026, 10, 26);
    private static final Instant NOW = Instant.parse("2026-10-22T12:00:00Z");
    private static final List<Set<String>> EQUIPMENT =
            List.of(
                    Set.of(),
                    Set.of("bodyweight"),
                    Set.of("dumbbells"),
                    Set.of("barbell"),
                    Set.of("squat rack"),
                    Set.of("bench"),
                    Set.of("machines"),
                    Set.of("cables"),
                    Set.of("kettlebells"),
                    Set.of("pull-up bar"),
                    Set.of("trap bar"),
                    Set.of("sled"),
                    Set.of("full gym"),
                    Set.of("barbell", "squat rack", "bench"),
                    Set.of("dumbbells", "bench"));
    private static int checks;

    public static void main(String[] args) {
        allocationAcrossEveryStartAndFrequency();
        equipmentRemainsAvailable();
        lowerSessionsHaveDistinctEmphases();
        classificationUsesRetainedExercises();
        demandingRunContextIsDirectional();
        schedulingPrefersSeparationAndSofterContext();
        fullBodyAdjacencyCountsAsLowerWork();
        lowerAdjacencyCrossesProgrammeWeekBoundaries();
        unavoidablePlannedAdjacencyRemainsExplicit();
        forcedConflictsKeepTheRequestedProgramme();
        missingPullingIsExplained();
        existingImmutableProgrammeIsPreserved();
        System.out.println("GymProgrammeAllocationTestSuite: " + checks + " checks passed.");
    }

    private static void allocationAcrossEveryStartAndFrequency() {
        for (int startOffset = 0; startOffset < 7; startOffset++) {
            var start = MONDAY.plusDays(startOffset);
            for (int frequency = 1; frequency <= 6; frequency++) {
                for (boolean allDays : List.of(false, true)) {
                    var days =
                            allDays
                                    ? EnumSet.allOf(DayOfWeek.class)
                                    : availableDays(start, frequency);
                    var equipment = EQUIPMENT.get((startOffset * 6 + frequency) % EQUIPMENT.size());
                    var settings =
                            settings(
                                    days,
                                    frequency,
                                    equipment,
                                    30,
                                    GymProgramme.Priority.RUNNING_FIRST);
                    var plan = generate(settings, start, List.of());
                    verifyAllocation(plan, settings, start);
                }
            }
        }
        var settings =
                settings(
                        EnumSet.allOf(DayOfWeek.class),
                        2,
                        Set.of("full gym"),
                        45,
                        GymProgramme.Priority.BALANCED);
        var start = MONDAY.plusDays(1);
        ok(
                generate(settings, start, List.of()).equals(generate(settings, start, List.of())),
                "Tuesday allocation remains deterministic");
    }

    private static void equipmentRemainsAvailable() {
        for (var equipment : EQUIPMENT) {
            for (int frequency = 1; frequency <= 6; frequency++) {
                var start = MONDAY.plusDays(frequency % 7);
                var settings =
                        settings(
                                availableDays(start, frequency),
                                frequency,
                                equipment,
                                45,
                                GymProgramme.Priority.BALANCED);
                var plan = generate(settings, start, List.of());
                verifyAllocation(plan, settings, start);
                for (var session : plan.sessions()) {
                    for (var exercise : session.exercises()) {
                        ok(
                                SixWeeks.available(exercise.exerciseId(), equipment),
                                "Every retained exercise respects selected equipment: "
                                        + equipment);
                    }
                }
            }
        }
    }

    private static void verifyAllocation(
            SixWeeks.Plan plan, GymProgramme.Settings settings, LocalDate start) {
        ok(plan.start().equals(start), "Programme retains its chosen start date");
        ok(plan.end().equals(start.plusDays(41)), "Programme lasts exactly six complete weeks");
        ok(
                plan.programme().settings().days().equals(settings.days())
                        && plan.programme().settings().frequency() == settings.frequency()
                        && plan.programme().settings().sessionMinutes() == settings.minutes(),
                "Allocation does not change preferences or availability");
        ok(
                plan.sessions().size() == settings.frequency() * 6,
                "Exactly six times requested frequency");
        var dates = new HashSet<LocalDate>();
        int[] weeks = new int[6];
        for (var session : plan.sessions()) {
            ok(dates.add(session.date()), "Session dates are unique");
            ok(
                    !session.date().isBefore(start) && !session.date().isAfter(plan.end()),
                    "Session date stays inside the chosen block");
            ok(
                    settings.days().contains(session.date().getDayOfWeek()),
                    "Only chosen weekdays are used");
            int week = (int) ChronoUnit.DAYS.between(start, session.date()) / 7;
            weeks[week]++;
        }
        for (int count : weeks) {
            ok(
                    count == settings.frequency(),
                    "Each start-anchored week has the requested frequency");
        }
    }

    private static void lowerSessionsHaveDistinctEmphases() {
        for (int frequency : List.of(4, 5, 6)) {
            var settings =
                    settings(
                            availableDays(MONDAY, frequency),
                            frequency,
                            Set.of("full gym"),
                            45,
                            GymProgramme.Priority.BALANCED);
            var plan = generate(settings, MONDAY, List.of());
            for (int week = 0; week < 6; week++) {
                var weekStart = MONDAY.plusWeeks(week);
                var lower =
                        plan.sessions().stream()
                                .filter(
                                        session ->
                                                !session.date().isBefore(weekStart)
                                                        && session.date()
                                                                .isBefore(weekStart.plusWeeks(1)))
                                .filter(
                                        session ->
                                                session.title().startsWith("Lower")
                                                        || session.title().startsWith("Legs"))
                                .toList();
                ok(lower.size() == 2, "Split contains two lower sessions each week");
                var firstPatterns = new HashSet<String>();
                for (var session : lower) {
                    var guide = TechniqueGuide.forExercise(session.exercises().get(0).exerciseId());
                    firstPatterns.add(guide.pattern());
                }
                ok(
                        firstPatterns.equals(Set.of("squat", "hinge")),
                        "Lower-session ordinal provides both squat and hinge emphases");
            }
        }
    }

    private static void classificationUsesRetainedExercises() {
        ok(
                SixWeeks.hasLegWork(List.of(prescription("back-squat"))),
                "Retained squat is lower work");
        ok(
                SixWeeks.hasLegWork(List.of(prescription("kettlebell-swing"))),
                "A meaningful full-region movement is lower work");
        ok(
                SixWeeks.hasLegWork(List.of(prescription("single-leg-calf-raise-bodyweight"))),
                "Retained calf work is lower work");
        ok(
                !SixWeeks.hasLegWork(List.of(prescription("push-up"), prescription("barbell-row"))),
                "Upper exercises alone are not lower work");
        ok(
                !SixWeeks.hasLegWork(
                        List.of(
                                prescription("plank"),
                                prescription("bird-dog"),
                                prescription("dead-bug"))),
                "Core-only exercises are not meaningful lower work");
        ok(
                !SixWeeks.hasLegWork(List.of(prescription("retained-custom-exercise"))),
                "Unknown retained IDs do not invent lower classification");
        ok(!SixWeeks.hasLegWork(List.of()), "Empty retained list has no lower work");
        var settings =
                settings(
                        Set.of(DayOfWeek.MONDAY),
                        1,
                        Set.of("bodyweight"),
                        30,
                        GymProgramme.Priority.RUNNING_FIRST);
        for (var session : generate(settings, MONDAY, List.of()).sessions()) {
            ok(
                    session.title().startsWith("Running support"),
                    "Low-frequency template is full body");
            ok(
                    SixWeeks.hasLegWork(session.exercises()),
                    "Retained full-body lower movements drive classification");
        }
    }

    private static void demandingRunContextIsDirectional() {
        var demanding =
                EnumSet.of(
                        WorkoutCategory.LONG_RUN,
                        WorkoutCategory.INTERVALS,
                        WorkoutCategory.TEMPO_THRESHOLD_RUN,
                        WorkoutCategory.RACE_PACE_RUN,
                        WorkoutCategory.PROGRESSION_RUN,
                        WorkoutCategory.RACE,
                        WorkoutCategory.TIME_TRIAL);
        for (var category : WorkoutCategory.values()) {
            ok(
                    RunConflicts.demanding(category) == demanding.contains(category),
                    "Demanding categories retain their established classification");
            var runs = List.of(run("key", MONDAY.plusDays(2), category));
            for (int offset = -1; offset <= 1; offset++) {
                var day = MONDAY.plusDays(2 + offset);
                var context = RunConflicts.INSTANCE.moveNote(slots("back-squat"), day, runs);
                if (demanding.contains(category)) {
                    var expected =
                            offset < 0 ? "the day after" : offset == 0 ? "that day" : "day before";
                    ok(
                            context != null && context.contains(expected),
                            "Context distinguishes " + expected);
                } else {
                    ok(context == null, "Ordinary runs do not generate demanding-run warnings");
                }
                ok(
                        RunConflicts.INSTANCE.moveNote(slots("bench-press"), day, runs) == null,
                        "Sessions without retained lower work have no lower conflict");
            }
            ok(
                    RunConflicts.INSTANCE.moveNote(slots("back-squat"), MONDAY, runs) == null,
                    "Two-day separation has no neighbouring-run context");
        }
    }

    private static List<GymWorkoutDefinition.Slot> slots(String exercise) {
        return List.of(
                new GymWorkoutDefinition.Slot(
                        "slot",
                        ExerciseCatalog.definition(exercise).exercise(),
                        new GymWorkoutDefinition.Target(4, 5, 8, null, null, null, 120, null),
                        null));
    }

    private static void schedulingPrefersSeparationAndSofterContext() {
        var runs = new ArrayList<PlannedWorkout>();
        for (int week = 0; week < 6; week++) {
            runs.add(
                    run(
                            "weekly-key-" + week,
                            MONDAY.plusWeeks(week).plusDays(1),
                            WorkoutCategory.INTERVALS));
        }
        for (var priority : GymProgramme.Priority.values()) {
            assertSelectedDay(
                    Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
                    DayOfWeek.WEDNESDAY,
                    priority,
                    runs,
                    "Day after is softer than day before");
            assertSelectedDay(
                    Set.of(DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY),
                    DayOfWeek.WEDNESDAY,
                    priority,
                    runs,
                    "Day after is softer than same day");
            assertSelectedDay(
                    Set.of(DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY),
                    DayOfWeek.THURSDAY,
                    priority,
                    runs,
                    "Separated day is preferable to day after");
        }
    }

    private static void assertSelectedDay(
            Set<DayOfWeek> available,
            DayOfWeek expected,
            GymProgramme.Priority priority,
            List<PlannedWorkout> runs,
            String why) {
        var settings = settings(available, 1, Set.of("full gym"), 30, priority);
        var plan = generate(settings, MONDAY, runs);
        verifyAllocation(plan, settings, MONDAY);
        for (var session : plan.sessions()) {
            ok(session.date().getDayOfWeek() == expected, why + " with " + priority);
        }
    }

    private static void fullBodyAdjacencyCountsAsLowerWork() {
        var settings =
                settings(
                        Set.of(
                                DayOfWeek.TUESDAY,
                                DayOfWeek.WEDNESDAY,
                                DayOfWeek.THURSDAY,
                                DayOfWeek.SATURDAY),
                        3,
                        Set.of("full gym"),
                        45,
                        GymProgramme.Priority.RUNNING_FIRST);
        var plan = generate(settings, MONDAY, List.of());
        verifyAllocation(plan, settings, MONDAY);
        for (int i = 1; i < plan.sessions().size(); i++) {
            ok(
                    ChronoUnit.DAYS.between(
                                    plan.sessions().get(i - 1).date(),
                                    plan.sessions().get(i).date())
                            > 1,
                    "Meaningful full-body lower sessions avoid adjacent dates when separation is"
                            + " available");
        }
    }

    private static void lowerAdjacencyCrossesProgrammeWeekBoundaries() {
        var start = MONDAY.plusDays(1);
        for (var priority : GymProgramme.Priority.values()) {
            var settings =
                    new GymProgramme.Settings(
                            GymProgramme.Goal.GENERAL,
                            priority,
                            GymProgramme.Experience.INTERMEDIATE,
                            Set.of(
                                    DayOfWeek.TUESDAY,
                                    DayOfWeek.WEDNESDAY,
                                    DayOfWeek.FRIDAY,
                                    DayOfWeek.MONDAY),
                            3,
                            Set.of("full gym"),
                            45,
                            GymProgramme.Effort.RPE);
            var plan = generate(settings, start, List.of());
            verifyAllocation(plan, settings, start);
            for (int i = 1; i < plan.sessions().size(); i++) {
                ok(
                        ChronoUnit.DAYS.between(
                                        plan.sessions().get(i - 1).date(),
                                        plan.sessions().get(i).date())
                                > 1,
                        "An available Wednesday avoids Monday-to-Tuesday lower work across block"
                                + " weeks");
            }
            ok(
                    plan.tradeoffs().stream().noneMatch(text -> text.contains("consecutive days")),
                    "A separated block does not claim consecutive lower sessions");
            ok(
                    plan.equals(generate(settings, start, List.of())),
                    "Cross-week allocation remains deterministic");
        }
    }

    private static void unavoidablePlannedAdjacencyRemainsExplicit() {
        var start = MONDAY.plusDays(1);
        var settings =
                new GymProgramme.Settings(
                        GymProgramme.Goal.GENERAL,
                        GymProgramme.Priority.BALANCED,
                        GymProgramme.Experience.INTERMEDIATE,
                        Set.of(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY, DayOfWeek.MONDAY),
                        3,
                        Set.of("full gym"),
                        45,
                        GymProgramme.Effort.RPE);
        var plan = generate(settings, start, List.of());
        verifyAllocation(plan, settings, start);
        // 0.25 Part 8D (F25-14): a repeating weekly pattern is explained once, naming the days
        // and the affected weeks, instead of once per occurrence.
        var adjacency =
                plan.tradeoffs().stream()
                        .filter(text -> text.contains("Planned lower-body"))
                        .toList();
        ok(adjacency.size() == 1, "The repeating block-week boundary is explained once");
        ok(
                adjacency.get(0).contains("Monday and Tuesday")
                        && adjacency.get(0).contains("weeks 2, 3, 4, 5 and 6")
                        && adjacency.get(0).contains("nothing has been removed"),
                "Unavoidable planned adjacency names the days, the weeks and an explicit choice");
        ok(
                plan.tradeoffs().stream().noneMatch(text -> text.contains("actually recorded")),
                "Planned adjacency is never represented as completed evidence");
    }

    private static void forcedConflictsKeepTheRequestedProgramme() {
        var runs = new ArrayList<PlannedWorkout>();
        for (int day = 0; day < 42; day++) {
            runs.add(run("forced-" + day, MONDAY.plusDays(day), WorkoutCategory.LONG_RUN));
        }
        for (int frequency : List.of(1, 3, 4, 6)) {
            var settings =
                    settings(
                            availableDays(MONDAY, frequency),
                            frequency,
                            Set.of("bodyweight"),
                            30,
                            GymProgramme.Priority.RUNNING_FIRST);
            var plan = generate(settings, MONDAY, runs);
            verifyAllocation(plan, settings, MONDAY);
            // 0.25 Part 8D (F25-14): conflicts are summarised once per weekly pattern, so each
            // retained lower-body session is covered by a note naming its weekday.
            for (var session : plan.sessions()) {
                if (!SixWeeks.lowerBody(session.exercises())) continue;
                var weekday =
                        session.date()
                                .getDayOfWeek()
                                .getDisplayName(java.time.format.TextStyle.FULL, Locale.UK);
                ok(
                        plan.tradeoffs().stream()
                                .anyMatch(
                                        text ->
                                                text.startsWith("Lower-body strength on " + weekday)
                                                        && text.contains(
                                                                "nothing has been removed")),
                        "Unavoidable lower conflict is explained without removing a session");
            }
        }
    }

    private static void missingPullingIsExplained() {
        for (var equipment : List.of(Set.of("bodyweight"), Set.of("full gym"))) {
            var plan =
                    generate(
                            settings(
                                    Set.of(DayOfWeek.MONDAY),
                                    1,
                                    equipment,
                                    45,
                                    GymProgramme.Priority.RUNNING_FIRST),
                            MONDAY,
                            List.of());
            boolean explained =
                    plan.tradeoffs().stream()
                            .anyMatch(note -> note.contains("No row or pull-up fits"));
            ok(
                    explained == equipment.contains("bodyweight"),
                    "Missing pulling is explained only when the equipment has none");
        }
    }

    private static void existingImmutableProgrammeIsPreserved() {
        var days = EnumSet.of(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY);
        var equipment = new HashSet<>(Set.of("full gym"));
        var settings = settings(days, 2, equipment, 45, GymProgramme.Priority.BALANCED);
        var loadReference =
                new GymProgramme.Prescription(
                        "back-squat",
                        3,
                        4,
                        6,
                        null,
                        null,
                        6,
                        8,
                        150,
                        "Retained original intent",
                        55.0);
        var exercises = new ArrayList<>(List.of(loadReference));
        var oldSession =
                new GymProgramme.Session(
                        "retained-old-session",
                        MONDAY.plusDays(1),
                        "My existing title",
                        exercises,
                        "Original saved explanation");
        var sessions = new ArrayList<>(List.of(oldSession));
        var tradeoffs = new ArrayList<>(List.of("Original saved trade-off"));
        var old =
                new GymProgramme(
                        "existing",
                        3,
                        NOW,
                        "Existing immutable programme",
                        settings,
                        MONDAY,
                        MONDAY.plusDays(41),
                        sessions,
                        tradeoffs);
        var expected =
                new GymProgramme(
                        "existing",
                        3,
                        NOW,
                        "Existing immutable programme",
                        settings,
                        MONDAY,
                        MONDAY.plusDays(41),
                        List.of(oldSession),
                        List.of("Original saved trade-off"));
        exercises.clear();
        sessions.clear();
        tradeoffs.clear();
        days.clear();
        equipment.clear();
        var next =
                SixWeeks.generate(
                        old.id(),
                        NOW.plusSeconds(60),
                        old.settings(),
                        MONDAY.plusDays(1),
                        List.of());
        ok(
                old.equals(expected),
                "Generating a newer block does not rewrite old immutable programme data");
        ok(
                old.sessions().get(0).exercises().get(0).referenceLoadKg().equals(55.0),
                "Old exact-exercise load reference remains unchanged");
        ok(
                old.sessions().get(0).title().equals("My existing title"),
                "Old session title is retained");
        ok(
                old.sessions().get(0).explanation().equals("Original saved explanation"),
                "Old explanation is retained rather than regenerated");
        ok(
                SixWeeks.hasLegWork(old.sessions().get(0).exercises()),
                "Old custom session titles do not hide actual retained lower work");
        ok(next.sessions().size() == 12, "Explicit new version uses corrected allocation");
        ok(
                next.sessions().stream()
                        .flatMap(s -> s.exercises().stream())
                        .allMatch(p -> p.referenceLoadKg() == null),
                "Generation does not invent or copy load references from an old programme");
    }

    private static GymProgramme.Settings settings(
            Set<DayOfWeek> days,
            int frequency,
            Set<String> equipment,
            int minutes,
            GymProgramme.Priority priority) {
        return new GymProgramme.Settings(
                GymProgramme.Goal.SUPPORT_RUNNING,
                priority,
                GymProgramme.Experience.BEGINNER,
                days,
                frequency,
                equipment,
                minutes,
                GymProgramme.Effort.RPE);
    }

    private static Set<DayOfWeek> availableDays(LocalDate start, int frequency) {
        var days = EnumSet.noneOf(DayOfWeek.class);
        for (int i = 0; i < frequency; i++) {
            days.add(start.plusDays(i).getDayOfWeek());
        }
        return days;
    }

    private static SixWeeks.Plan generate(
            GymProgramme.Settings settings, LocalDate start, List<PlannedWorkout> runs) {
        return SixWeeks.generate("allocation", NOW, settings, start, runs);
    }

    private static PlannedWorkout run(String id, LocalDate date, WorkoutCategory category) {
        return new PlannedWorkout(id, date, category, 7.0, null, List.of(), "Fixture run");
    }

    private static GymProgramme.Prescription prescription(String exerciseId) {
        var definition = ExerciseCatalog.definition(exerciseId);
        boolean duration = definition != null && definition.exercise().measurement().usesDuration();
        return new GymProgramme.Prescription(
                exerciseId,
                2,
                duration ? 0 : 6,
                duration ? 0 : 10,
                duration ? 30 : null,
                null,
                5,
                7,
                90,
                "Fixture prescription");
    }

    private static void ok(boolean condition, String why) {
        checks++;
        if (!condition) {
            throw new AssertionError(why);
        }
    }
}
