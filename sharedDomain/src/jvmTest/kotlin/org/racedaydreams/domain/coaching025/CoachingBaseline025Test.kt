package org.racedaydreams.domain.coaching025

import java.io.File
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.recovery.TrainingRecovery
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseConventions
import org.racedaydreams.domain.strength.ExerciseMetadata
import org.racedaydreams.domain.strength.ExerciseMetadataCatalog
import org.racedaydreams.domain.strength.GymNowWorkouts
import org.racedaydreams.domain.strength.GymProgramme
import org.racedaydreams.domain.strength.GymProgrammeGenerator
import org.racedaydreams.domain.strength.MuscleRegion
import org.racedaydreams.domain.strength.MuscleTargetCatalog
import org.racedaydreams.domain.strength.ProgrammeTime
import org.racedaydreams.domain.strength.RecoveryDemand
import org.racedaydreams.domain.strength.StrengthAnalytics
import org.racedaydreams.domain.strength.StrengthRecords
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.strength.StrengthVolume
import org.racedaydreams.domain.strength.TrainingClassification

/**
 * 0.25 Part 8A coaching simulation baseline. Test-only and deterministic: it records what the
 * current engines produce for synthetic athletes so Parts 8B–8D can show before/after differences.
 * It asserts nothing about what the behaviour *should* be. Run with REGENERATE_COACHING_BASELINE=1
 * after an intentional coaching change, and explain the diff in the part's documentation.
 */
class CoachingBaseline025Test {
    private val dir =
        listOf("../docs", "docs")
            .map { File(it, "strength-coaching-0.25") }
            .first { it.parentFile.isDirectory }
    private val start: LocalDate = LocalDate.of(2027, 1, 4) // Monday
    private val utc: ZoneOffset = ZoneOffset.UTC
    private val fullGym = setOf("full gym")

    private fun settings(
        goal: GymProgramme.Goal,
        priority: GymProgramme.Priority,
        experience: GymProgramme.Experience,
        days: Set<DayOfWeek>,
        frequency: Int,
        equipment: Set<String>,
        minutes: Int,
    ) =
        GymProgramme.Settings(
            goal,
            priority,
            experience,
            days,
            frequency,
            equipment,
            minutes,
            GymProgramme.Effort.RPE,
        )

    private fun run(id: String, offsetDays: Long, category: WorkoutCategory) =
        PlannedWorkout(
            id,
            start.plusDays(offsetDays),
            category,
            null,
            Duration.ofMinutes(50),
            emptyList(),
            null,
        )

    /** Runs repeating every week for six weeks at the given weekday offsets. */
    private fun weeklyRuns(vararg pattern: Pair<Long, WorkoutCategory>): List<PlannedWorkout> =
        (0 until 6).flatMap { week ->
            pattern.map { (day, category) -> run("r$week-$day", week * 7L + day, category) }
        }

    private fun set(
        id: String,
        reps: Int,
        kg: Double,
        rpe: Double? = null,
        warm: Boolean = false,
        seconds: Long? = null,
        load: ExerciseConventions.Load? = null,
        drop: Boolean = false,
        setting: String? = null,
    ) =
        StrengthSession.SetEntry(
            id,
            reps,
            kg,
            rpe,
            warm,
            seconds,
            null,
            null,
            setting,
            drop,
            null,
            load,
        )

    private fun exercise(id: String) = ExerciseCatalog.definition(id)!!.exercise()

    private fun session(
        id: String,
        day: LocalDate,
        rpe: Double?,
        vararg blocks: Pair<String, List<StrengthSession.SetEntry>>,
    ) =
        StrengthSession(
            id,
            day.atTime(18, 0).toInstant(utc),
            utc,
            Duration.ofMinutes(60),
            rpe,
            null,
            blocks.map { (exerciseId, sets) ->
                StrengthSession.ExerciseSets(exercise(exerciseId), sets)
            },
        )

    private fun heavyLowerSession(id: String, day: LocalDate, setRpe: Double?) =
        session(
            id,
            day,
            null,
            "back-squat" to (1..5).map { set("$id-s$it", 5, 120.0, setRpe) },
            "deadlift" to (1..4).map { set("$id-d$it", 5, 150.0, setRpe) },
        )

    private fun roles(id: String): Set<ExerciseMetadata.Role> =
        ExerciseMetadataCatalog.find(id)?.roles() ?: emptySet()

    /** One line per session for every week: total sets, demanding lower-body sets, effort cap. */
    private fun describeWeeks(
        out: StringBuilder,
        programme: GymProgramme,
        runs: List<PlannedWorkout>,
    ) {
        for (session in programme.sessions()) {
            val week = (session.date().toEpochDay() - start.toEpochDay()) / 7 + 1
            val lower =
                session
                    .exercises()
                    .filter { p ->
                        TrainingClassification.find(p.exerciseId())?.let {
                            it.lowerBody() && it.demand() >= RecoveryDemand.MODERATE
                        } == true
                    }
                    .sumOf { it.sets() }
            val race =
                runs
                    .filter { it.category() == WorkoutCategory.RACE }
                    .map { it.date().toEpochDay() - session.date().toEpochDay() }
                    .filter { it in -1L..6L }
                    .minOrNull()
                    ?.let { " | race in $it day(s)" } ?: ""
            out.appendLine(
                "  week $week ${session.date().dayOfWeek} ${session.title()}: " +
                    "${session.exercises().sumOf { it.sets() }} sets, " +
                    "$lower moderate-or-high lower-body sets, max RPE " +
                    "${session.exercises().maxOf { it.maximumRpe() }}$race"
            )
        }
    }

    private fun describeProgramme(
        out: StringBuilder,
        name: String,
        settings: GymProgramme.Settings,
        runs: List<PlannedWorkout> = emptyList(),
        actual: List<StrengthSession> = emptyList(),
        weeks: Boolean = false,
    ): GymProgramme {
        val programme =
            GymProgrammeGenerator()
                .generate(
                    "p",
                    1,
                    start.atStartOfDay().toInstant(utc),
                    "baseline",
                    settings,
                    start,
                    runs,
                    actual,
                )
        out.appendLine("## $name")
        out.appendLine(
            "settings: goal=${settings.goal()} priority=${settings.priority()} experience=${settings.experience()} frequency=${settings.frequency()} minutes=${settings.minutes()} equipment=${settings.equipment().sorted()}"
        )
        if (runs.isNotEmpty())
            out.appendLine(
                "planned runs (week 1): " +
                    runs
                        .filter { it.date() < start.plusDays(7) }
                        .joinToString { "${it.date().dayOfWeek} ${it.category()}" }
            )
        for (session in programme.sessions().filter { it.date() < start.plusDays(7) }) {
            val minutes = session.exercises().sumOf { it.sets() * (it.restSeconds() + 60) } / 60.0
            out.appendLine(
                "  ${session.date().dayOfWeek} ${session.title()}: " +
                    session.exercises().joinToString { p ->
                        val count =
                            if (p.minimumReps() > 0) "${p.minimumReps()}-${p.maximumReps()}"
                            else if (p.seconds() != null) "${p.seconds()}s"
                            else "${p.metres()?.toInt()}m"
                        "${p.exerciseId()} ${p.sets()}x$count"
                    } +
                    " | est. ${"%.0f".format(minutes)} min of ${settings.minutes()}" +
                    " | model ${ProgrammeTime.sessionMinutes(settings.minutes(), session.exercises())} min"
            )
        }
        val ids = programme.sessions().flatMap { s -> s.exercises().map { it.exerciseId() } }
        val allRoles = ids.flatMap { roles(it) }.toSet()
        val movement =
            listOf(
                    ExerciseMetadata.Role.SQUAT,
                    ExerciseMetadata.Role.HINGE,
                    ExerciseMetadata.Role.UNILATERAL,
                    ExerciseMetadata.Role.HORIZONTAL_PUSH,
                    ExerciseMetadata.Role.VERTICAL_PUSH,
                    ExerciseMetadata.Role.HORIZONTAL_PULL,
                    ExerciseMetadata.Role.VERTICAL_PULL,
                    ExerciseMetadata.Role.CORE,
                )
                .joinToString(" ") { "${it.name}=${if (it in allRoles) "yes" else "NO"}" }
        out.appendLine("  six-week movement roles: $movement")
        out.appendLine(
            "  six-week distinct exercises: ${ids.toSet().size} (${ids.toSet().sorted().joinToString()}); weekly sessions identical across weeks: ${
                (0 until 6).map { w -> programme.sessions().filter { it.date() >= start.plusWeeks(w.toLong()) && it.date() < start.plusWeeks(w + 1L) }.map { s -> s.exercises().map { it.exerciseId() } } }.toSet().size == 1
            }"
        )
        if (weeks) describeWeeks(out, programme, runs)
        for (t in programme.tradeoffs()) out.appendLine("  tradeoff: $t")
        out.appendLine()
        return programme
    }

    private fun programmes(out: StringBuilder) {
        val monThu = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)
        val mwf = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        val week =
            setOf(
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY,
                DayOfWeek.SATURDAY,
            )
        out.appendLine("# Part 1 — programme generator profiles")
        out.appendLine()
        describeProgramme(
            out,
            "P1 beginner, twice a week",
            settings(
                GymProgramme.Goal.GENERAL,
                GymProgramme.Priority.BALANCED,
                GymProgramme.Experience.BEGINNER,
                monThu,
                2,
                fullGym,
                45,
            ),
        )
        describeProgramme(
            out,
            "P2 intermediate, three full-body sessions",
            settings(
                GymProgramme.Goal.MUSCLE,
                GymProgramme.Priority.STRENGTH_FIRST,
                GymProgramme.Experience.INTERMEDIATE,
                mwf,
                3,
                fullGym,
                60,
            ),
        )
        describeProgramme(
            out,
            "P3 strength-focused, four sessions",
            settings(
                GymProgramme.Goal.STRENGTH,
                GymProgramme.Priority.STRENGTH_FIRST,
                GymProgramme.Experience.EXPERIENCED,
                setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY),
                4,
                fullGym,
                75,
            ),
        )
        val hybridRuns =
            weeklyRuns(
                1L to WorkoutCategory.INTERVALS,
                3L to WorkoutCategory.TEMPO_THRESHOLD_RUN,
                6L to WorkoutCategory.LONG_RUN,
            )
        describeProgramme(
            out,
            "P4 hybrid, three runs and three gym sessions (S1 heavy lower before demanding runs, S4 intervals before lower)",
            settings(
                GymProgramme.Goal.GENERAL,
                GymProgramme.Priority.BALANCED,
                GymProgramme.Experience.INTERMEDIATE,
                week,
                3,
                fullGym,
                60,
            ),
            hybridRuns,
        )
        val halfRuns =
            weeklyRuns(
                1L to WorkoutCategory.EASY_RUN,
                3L to WorkoutCategory.TEMPO_THRESHOLD_RUN,
                5L to WorkoutCategory.LONG_RUN,
            ) + run("race", 41, WorkoutCategory.RACE)
        describeProgramme(
            out,
            "P5 half-marathon runner keeping strength, race on day 42 (S8 upcoming race, S3 upper before easy run)",
            settings(
                GymProgramme.Goal.SUPPORT_RUNNING,
                GymProgramme.Priority.RUNNING_FIRST,
                GymProgramme.Experience.INTERMEDIATE,
                mwf,
                2,
                fullGym,
                45,
            ),
            halfRuns,
            weeks = true,
        )
        describeProgramme(
            out,
            "P6 home gym with dumbbells, bench and bands (S7 equipment restriction)",
            settings(
                GymProgramme.Goal.GENERAL,
                GymProgramme.Priority.BALANCED,
                GymProgramme.Experience.INTERMEDIATE,
                mwf,
                3,
                setOf("dumbbells", "bench", "resistance bands"),
                45,
            ),
        )
        describeProgramme(
            out,
            "P6b bodyweight only (S7 equipment restriction)",
            settings(
                GymProgramme.Goal.GENERAL,
                GymProgramme.Priority.BALANCED,
                GymProgramme.Experience.INTERMEDIATE,
                mwf,
                3,
                setOf("bodyweight"),
                45,
            ),
        )
        val returning =
            settings(
                GymProgramme.Goal.STRENGTH,
                GymProgramme.Priority.BALANCED,
                GymProgramme.Experience.INTERMEDIATE,
                mwf,
                3,
                fullGym,
                60,
            )
        val old =
            (0 until 12).map {
                heavyLowerSession("old$it", start.minusWeeks(20).plusDays(it * 3L), 8.0)
            }
        val withHistory =
            describeProgramme(
                out,
                "P7 returning after a 10-week break (S6 missed sessions)",
                returning,
                emptyList(),
                old,
                weeks = true,
            )
        val withoutHistory =
            GymProgrammeGenerator()
                .generate(
                    "p",
                    1,
                    start.atStartOfDay().toInstant(utc),
                    "baseline",
                    returning,
                    start,
                    emptyList(),
                    emptyList(),
                )
        out.appendLine(
            "  P7 check: programme with 12 old heavy sessions equals programme with no history: ${withHistory.sessions().map { it.exercises() } == withoutHistory.sessions().map { it.exercises() }}"
        )
        out.appendLine()
        describeProgramme(
            out,
            "P8 time-constrained, 30 minutes (shortest supported)",
            settings(
                GymProgramme.Goal.GENERAL,
                GymProgramme.Priority.BALANCED,
                GymProgramme.Experience.INTERMEDIATE,
                mwf,
                3,
                fullGym,
                30,
            ),
        )
        // Before 0.25 Part 8D a 20-minute request was rejected (F25-12); decision 3.2 adds it.
        describeProgramme(
            out,
            "P8b time-constrained, 20 minutes",
            settings(
                GymProgramme.Goal.GENERAL,
                GymProgramme.Priority.BALANCED,
                GymProgramme.Experience.INTERMEDIATE,
                mwf,
                3,
                fullGym,
                20,
            ),
        )
        out.appendLine()
        describeProgramme(
            out,
            "P9 gym-only, five sessions, no running",
            settings(
                GymProgramme.Goal.MUSCLE,
                GymProgramme.Priority.STRENGTH_FIRST,
                GymProgramme.Experience.INTERMEDIATE,
                week,
                5,
                fullGym,
                60,
            ),
        )
        out.appendLine()
        // 0.25 Part 8D additions: two half marathons two weeks apart, and adaptive lighter weeks.
        describeProgramme(
            out,
            "P10 two half marathons two weeks apart (races on Sundays of weeks 2 and 4)",
            settings(
                GymProgramme.Goal.SUPPORT_RUNNING,
                GymProgramme.Priority.BALANCED,
                GymProgramme.Experience.INTERMEDIATE,
                mwf,
                3,
                fullGym,
                45,
            ),
            weeklyRuns(1L to WorkoutCategory.EASY_RUN, 3L to WorkoutCategory.TEMPO_THRESHOLD_RUN) +
                run("race1", 13, WorkoutCategory.RACE) +
                run("race2", 27, WorkoutCategory.RACE),
            weeks = true,
        )
        val strength =
            settings(
                GymProgramme.Goal.STRENGTH,
                GymProgramme.Priority.STRENGTH_FIRST,
                GymProgramme.Experience.EXPERIENCED,
                mwf,
                3,
                fullGym,
                60,
            )
        describeProgramme(
            out,
            "P11a eight continuous weeks of logged training, effort not recorded (lighter week expected late in the block)",
            strength,
            emptyList(),
            (1..24).map { heavyLowerSession("c$it", start.minusDays(it * 7L / 3 + 1), null) },
            weeks = true,
        )
        describeProgramme(
            out,
            "P11b no logged history (no lighter week expected)",
            strength,
            weeks = true,
        )
    }

    private fun gymNow(out: StringBuilder) {
        out.appendLine("# Part 2 — Gym Now one-off workouts")
        out.appendLine()
        fun request(
            name: String,
            minutes: Int,
            equipment: Set<String>,
            focus: GymNowWorkouts.Focus,
            experience: GymProgramme.Experience,
            groups: Set<GymNowWorkouts.MuscleGroup> = emptySet(),
        ) {
            val text =
                runCatching {
                        val request =
                            GymNowWorkouts.Request(
                                minutes,
                                equipment,
                                focus,
                                GymProgramme.Goal.GENERAL,
                                experience,
                                GymProgramme.Priority.BALANCED,
                                GymProgramme.Effort.RPE,
                                groups,
                            )
                        val suggestion =
                            GymNowWorkouts.generate(
                                "w",
                                start.atStartOfDay().toInstant(utc),
                                request,
                            )
                        suggestion.definition().slots().joinToString { slot ->
                            val target = slot.target()
                            "${slot.exercise().id()} ${target?.sets()}x"
                        } + suggestion.limitations().joinToString("") { "\n    limitation: $it" }
                    }
                    .getOrElse { "REJECTED: ${it.message}" }
            out.appendLine("- $name: $text")
        }
        request(
            "G1 full body, 30 min, full gym, beginner",
            30,
            fullGym,
            GymNowWorkouts.Focus.FULL_BODY,
            GymProgramme.Experience.BEGINNER,
        )
        request(
            "G2 upper, 45 min, full gym, intermediate",
            45,
            fullGym,
            GymNowWorkouts.Focus.UPPER,
            GymProgramme.Experience.INTERMEDIATE,
        )
        request(
            "G3 lower, 45 min, dumbbells and bench",
            45,
            setOf("dumbbells", "bench"),
            GymNowWorkouts.Focus.LOWER,
            GymProgramme.Experience.INTERMEDIATE,
        )
        request(
            "G4 full body, 30 min, bodyweight only",
            30,
            setOf("bodyweight"),
            GymNowWorkouts.Focus.FULL_BODY,
            GymProgramme.Experience.INTERMEDIATE,
        )
        request(
            "G5 focused legs + back, 45 min, full gym, experienced",
            45,
            fullGym,
            GymNowWorkouts.Focus.FULL_BODY,
            GymProgramme.Experience.EXPERIENCED,
            setOf(GymNowWorkouts.MuscleGroup.LEGS, GymNowWorkouts.MuscleGroup.BACK),
        )
        request(
            "G6 focused arms, 30 min, full gym + endless rope machine",
            30,
            fullGym + "endless rope machine",
            GymNowWorkouts.Focus.UPPER,
            GymProgramme.Experience.INTERMEDIATE,
            setOf(GymNowWorkouts.MuscleGroup.ARMS),
        )
        out.appendLine()
    }

    private fun recovery(out: StringBuilder) {
        out.appendLine("# Part 3 — recovery and run/strength interaction")
        out.appendLine()
        val now = start.plusDays(1).atTime(7, 0).toInstant(utc)
        fun review(name: String, sessions: List<StrengthSession>) {
            val r = TrainingRecovery.review(sessions, emptyList(), emptyList(), now, utc)
            out.appendLine(
                "- $name: \"${r.heading()}\" lighterWeek=${r.lighterWeek()} reviewToday=${r.reviewToday()} evidence=${r.evidence().size}"
            )
        }
        val yesterday = start
        review(
            "S2a high-volume squat+deadlift yesterday, set RPE 9 recorded",
            listOf(heavyLowerSession("h", yesterday, 9.0)),
        )
        review(
            "S2b the same session with no effort recorded",
            listOf(heavyLowerSession("h", yesterday, null)),
        )
        review(
            "S5 three hard sessions across seven days (set RPE 9)",
            listOf(0L, 3L, 6L).map {
                heavyLowerSession("c$it", start.minusDays(6).plusDays(it), 9.0)
            },
        )
        review(
            "S5b the same three sessions without effort",
            listOf(0L, 3L, 6L).map {
                heavyLowerSession("c$it", start.minusDays(6).plusDays(it), null)
            },
        )
        val hard =
            StrengthAnalytics.hardLowerBodyDates(listOf(heavyLowerSession("h", yesterday, null)))
        out.appendLine(
            "- hardLowerBodyDates for the unlogged-effort heavy session: $hard (empty means the run planner is not warned)"
        )
        out.appendLine(
            "- demanding-run definitions differ: generator counts PROGRESSION_RUN=${GymProgrammeGenerator.demanding(WorkoutCategory.PROGRESSION_RUN)}, TrainingRecovery counts PROGRESSION_RUN=${TrainingRecovery.demanding(run("x", 0, WorkoutCategory.PROGRESSION_RUN))}"
        )
        out.appendLine()
    }

    private fun records(out: StringBuilder) {
        out.appendLine("# Part 4 — personal bests and volume (F24-32 and related)")
        out.appendLine()
        val day = start.minusDays(14)
        val mixed =
            listOf(
                session(
                    "bar",
                    day,
                    null,
                    "split-squat" to
                        listOf(set("b1", 8, 60.0, load = ExerciseConventions.Load.TOTAL)),
                ),
                session(
                    "db",
                    day.plusDays(3),
                    null,
                    "split-squat" to
                        listOf(set("d1", 8, 27.0, load = ExerciseConventions.Load.EACH_IMPLEMENT)),
                ),
                session(
                    "bench",
                    day.plusDays(5),
                    null,
                    "dumbbell-bench-press" to
                        (1..3).map {
                            set("p$it", 10, 27.0, load = ExerciseConventions.Load.EACH_IMPLEMENT)
                        },
                    "dumbbell-row" to
                        (1..3).map {
                            set("r$it", 10, 27.0, load = ExerciseConventions.Load.EACH_IMPLEMENT)
                        },
                ),
                session(
                    "drop",
                    day.plusDays(7),
                    null,
                    "dumbbell-bench-press" to
                        listOf(set("x1", 8, 30.0), set("x2", 12, 20.0, drop = true)),
                    "seated-cable-row" to listOf(set("m1", 10, 0.0, setting = "stack 9")),
                ),
            )
        val asOf = start.atStartOfDay().toInstant(utc)
        val best = StrengthRecords.best(StrengthRecords.progression(mixed, asOf))
        for (p in
            best.sortedWith(
                compareBy(
                    { it.key()!!.exerciseId() },
                    { it.key()!!.kind() },
                    { it.key()!!.repetitions() ?: 0 },
                    { it.key()!!.load() ?: 0.0 },
                )
            )) out.appendLine(
            "- record ${p.key()!!.exerciseId()} ${p.key()!!.kind()} reps=${p.key()!!.repetitions()} load=${p.key()!!.load()} value=${"%.2f".format(p.value())} from set ${p.actual()!!.id()} loadBasis=${p.actual()!!.loadBasis()} dropSet=${p.actual()!!.dropSet()}"
        )
        val week = StrengthVolume.weekly(mixed, day, 2, asOf)
        for (w in week) for (e in w.exercises()) out.appendLine(
            "- volume week ${w.monday()} ${e.exercise()!!.id()}: sets=${e.workingSets()} load×reps=${e.loadRepetitions()}"
        )
        val legacy =
            StrengthAnalytics.progression(
                mixed +
                    session(
                        "mob",
                        day.plusDays(8),
                        null,
                        "standing-quad-stretch" to listOf(set("q1", 0, 0.0, seconds = 45)),
                    )
            )
        out.appendLine(
            "- legacy StrengthAnalytics.progression awards a record for a mobility stretch: ${legacy.any { it.exerciseId() == "standing-quad-stretch" }}; StrengthRecords.progression does: ${StrengthRecords.progression(listOf(session("mob", day.plusDays(8), null, "standing-quad-stretch" to listOf(set("q1", 0, 0.0, seconds = 45)))), asOf).isNotEmpty()}"
        )
        out.appendLine()
    }

    private fun catalogue(): String {
        val lowerRegions =
            setOf(
                MuscleRegion.QUADRICEPS,
                MuscleRegion.GLUTE_MAX,
                MuscleRegion.HAMSTRINGS,
                MuscleRegion.CALVES,
                MuscleRegion.GLUTE_MED,
                MuscleRegion.ADDUCTORS,
                MuscleRegion.TIBIALIS_ANTERIOR,
            )
        val lowerAreas =
            setOf(
                ExerciseMetadata.BodyArea.QUADS,
                ExerciseMetadata.BodyArea.HAMSTRINGS,
                ExerciseMetadata.BodyArea.GLUTES,
                ExerciseMetadata.BodyArea.CALVES,
                ExerciseMetadata.BodyArea.LOWER_LEG,
            )
        val rows =
            ExerciseCatalog.definitions().map { d ->
                val id = d.exercise().id()
                val m = ExerciseMetadataCatalog.find(id)
                val t = MuscleTargetCatalog.find(id)
                val anatomicalLower = t?.primary()?.any { it in lowerRegions } == true
                val coachingLower = m?.primaryAreas()?.any { it in lowerAreas } == true
                listOf(
                        id,
                        d.category(),
                        d.exercise().measurement().name,
                        m?.suitability()?.name ?: "",
                        m?.roles()?.map { it.name }?.sorted()?.joinToString("+") ?: "",
                        ExerciseCatalog.excludedFromAutomaticGeneration(id).toString(),
                        ExerciseCatalog.countsTowardsStrengthAnalytics(id).toString(),
                        (ExerciseCatalog.legacyDuplicateOf(id) != null).toString(),
                        ExerciseConventions.count(id)?.name ?: "",
                        ExerciseConventions.load(id)?.name ?: "",
                        (anatomicalLower && !coachingLower).toString(),
                    )
                    .joinToString(",") { "\"$it\"" }
            }
        return (listOf(
                "id,category,measurement,suitability,roles,excluded_from_generation,counts_in_strength_analytics,hidden_legacy_duplicate,count_convention,load_convention,anatomical_lower_primary_but_no_coaching_lower_primary"
            ) + rows.sorted())
            .joinToString("\n", postfix = "\n")
    }

    @Test
    fun baselineMatchesRecordedOutput() {
        val out = StringBuilder()
        out.appendLine(
            "Race Day Dreams 0.25 Part 8A coaching simulation baseline (generated by CoachingBaseline025Test; do not edit by hand)"
        )
        out.appendLine(
            "Programme start: $start (Monday). Week-1 sessions shown; six-week facts summarised."
        )
        out.appendLine()
        programmes(out)
        gymNow(out)
        recovery(out)
        records(out)
        check("coaching-simulation-baseline.txt", out.toString())
        check("catalogue-coaching-audit.csv", catalogue())
    }

    private fun check(name: String, text: String) {
        val file = File(dir, name)
        if (System.getenv("REGENERATE_COACHING_BASELINE") == "1") {
            dir.mkdirs()
            file.writeText(text)
        }
        assertEquals(text, file.takeIf { it.exists() }?.readText(), "Regenerate ${file.path}")
    }
}
