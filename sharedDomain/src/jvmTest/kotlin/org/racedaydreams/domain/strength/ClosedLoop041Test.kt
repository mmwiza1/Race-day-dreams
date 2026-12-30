package org.racedaydreams.domain.strength

import java.io.File
import java.util.Locale
import kotlin.math.floor
import kotlin.test.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.strength.GymProgramme.*
import org.racedaydreams.domain.strength.StrengthProgressionAdvisor.Action
import org.racedaydreams.domain.time.*

/**
 * 0.41 L: a year in which the athlete's results reach the coach. An invented athlete does the
 * planned sets with a strength of their own that grows with training and falls without it, follows
 * the app's advice for each exercise, misses sessions, gets tired, and plans again every twelve
 * weeks from what was recorded. The athlete is a simple model: it shows how the app reacts, not
 * what a person would gain. The same file runs on published 0.40, with an empty Wishes041.
 * CLOSED_LOOP_OUT writes the results.
 */
class ClosedLoop041Test {
    private enum class Life {
        ALWAYS,
        ONE_IN_FOUR_MISSED,
        /** Weeks 10 and 11 without training. */
        TWO_WEEKS_AWAY,
        /** Weeks 6 and 7, and 30 and 31, feel much harder. */
        TIRED_WEEKS,
    }

    private class Who(
        val name: String,
        val level: Experience,
        val goal: Goal,
        val kit: Set<Equipment>,
        val days: Int = 3,
        val minutes: Int = 45,
        val life: Life = Life.ALWAYS,
        val conditioning: ConditioningCoach.Objective? = null,
        val wish: String? = null,
        val priority: Priority = Priority.STRENGTH_FIRST,
        /** From this week the athlete has two days and thirty minutes. */
        val lessFrom: Int? = null,
    )

    private val gym = GymNowWorkouts.capabilities(setOf("full gym"))
    private val band = setOf(Equipment.RESISTANCE_BAND)
    private val people =
        listOf(
            Who("Beginner, gym", Experience.BEGINNER, Goal.GENERAL, gym),
            Who("Strength, gym", Experience.INTERMEDIATE, Goal.STRENGTH, gym, 4, 60),
            Who("Muscle, experienced", Experience.EXPERIENCED, Goal.MUSCLE, gym, 4, 75),
            Who(
                "Muscle, chest and arms",
                Experience.INTERMEDIATE,
                Goal.MUSCLE,
                gym,
                wish = "chest and arms",
            ),
            Who(
                "Calisthenics",
                Experience.INTERMEDIATE,
                Goal.STRENGTH,
                setOf(Equipment.PULL_UP_BAR, Equipment.PARALLEL_BARS),
            ),
            Who(
                "Weighted calisthenics",
                Experience.EXPERIENCED,
                Goal.STRENGTH,
                setOf(
                    Equipment.PULL_UP_BAR,
                    Equipment.PARALLEL_BARS,
                    Equipment.DIP_BELT,
                    Equipment.WEIGHTED_VEST,
                    Equipment.WEIGHT_PLATE,
                ),
                4,
                60,
            ),
            Who("Bands at home", Experience.BEGINNER, Goal.GENERAL, band, minutes = 30),
            Who(
                "Park: bands and bar",
                Experience.INTERMEDIATE,
                Goal.GENERAL,
                band + Equipment.PULL_UP_BAR,
            ),
            Who("No equipment", Experience.BEGINNER, Goal.GENERAL, emptySet(), minutes = 30),
            Who(
                "Gym, and a park on Saturday",
                Experience.INTERMEDIATE,
                Goal.GENERAL,
                gym,
                wish = "places",
            ),
            Who(
                "Twenty minutes on Wednesday",
                Experience.INTERMEDIATE,
                Goal.GENERAL,
                gym,
                wish = "minutes",
            ),
            Who(
                "AMRAP and EMOM",
                Experience.INTERMEDIATE,
                Goal.GENERAL,
                setOf(Equipment.KETTLEBELLS),
                conditioning = ConditioningCoach.Objective.GENERAL,
                wish = "formats",
            ),
            Who(
                "Maintenance",
                Experience.INTERMEDIATE,
                Goal.entries.firstOrNull { it.name == "MAINTAIN" } ?: Goal.GENERAL,
                gym,
                2,
            ),
            Who(
                "Gym beside running",
                Experience.INTERMEDIATE,
                Goal.SUPPORT_RUNNING,
                gym,
                2,
                priority = Priority.RUNNING_FIRST,
            ),
            Who("Boulderer", Experience.INTERMEDIATE, Goal.STRENGTH, gym, 2),
            Who(
                "Misses one in four",
                Experience.INTERMEDIATE,
                Goal.GENERAL,
                gym,
                life = Life.ONE_IN_FOUR_MISSED,
            ),
            Who(
                "Two weeks away",
                Experience.INTERMEDIATE,
                Goal.STRENGTH,
                gym,
                life = Life.TWO_WEEKS_AWAY,
            ),
            Who(
                "Tired weeks",
                Experience.INTERMEDIATE,
                Goal.STRENGTH,
                gym,
                life = Life.TIRED_WEEKS,
            ),
            Who("Less time from week 13", Experience.INTERMEDIATE, Goal.GENERAL, gym, lessFrom = 12),
        )

    private val start = LocalDate.of(2027, 1, 4)

    private fun instant(d: LocalDate) = d.atTime(18, 0).toInstant(ZoneOffset.UTC)

    /** What was planned and done in one week. */
    private class Week {
        val planned = mutableListOf<StrengthProgramme.Workout>()
        var done = 0
        var ups = 0
        var reduces = 0
        var level = 0
        var stands = 0
    }

    private inner class Run(val who: Who) {
        val weeks = List(52) { Week() }
        val history = mutableListOf<StrengthSession>()
        val refused = mutableListOf<String>()
        val notes = linkedSetOf<String>()
        val blocks = mutableListOf<StrengthProgramme.Block>()
        /** Best estimated result of the leading lift of each day, by exercise and week. */
        val results = mutableMapOf<String, MutableMap<Int, Double>>()
        private val ability = mutableMapOf<String, Double>()
        private var last: LocalDate? = null
        private val target = mutableMapOf<String, GymWorkoutDefinition.Target>()
        private val load = mutableMapOf<String, Double>()
        private val range = mutableMapOf<String, Int>()
        val effort = List(52) { mutableListOf<Double>() }

        /** The most effort the plan asks for, as repetitions left. */
        private fun reserve(asked: GymWorkoutDefinition.Target) =
            asked.effort()?.let {
                if (it.scale() == GymWorkoutDefinition.EffortScale.RIR) it.minimum()
                else 10 - it.maximum()
            } ?: 2.0

        private fun stop(possible: Double, asked: GymWorkoutDefinition.Target): Int {
            val easy = floor(possible - reserve(asked)).toInt()
            val able = floor(possible).toInt()
            return minOf(asked.maximumReps()!!, maxOf(easy, minOf(able, asked.minimumReps()!!)))
                .coerceAtLeast(1)
        }

        private val rate =
            when (who.level) {
                Experience.BEGINNER -> .008
                Experience.INTERMEDIATE -> .005
                Experience.EXPERIENCED -> .0025
            }
        private val base = 1.0 + who.level.ordinal * .5

        private fun plan(week: Int): StrengthProgramme? {
            val day = start.plusWeeks(week.toLong())
            val less = who.lessFrom != null && week >= who.lessFrom
            val n = if (less) 2 else who.days
            val days =
                when (n) {
                    2 -> setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)
                    3 -> setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY)
                    else ->
                        setOf(
                            DayOfWeek.MONDAY,
                            DayOfWeek.TUESDAY,
                            DayOfWeek.THURSDAY,
                            DayOfWeek.SATURDAY,
                        )
                }
            val settings =
                Wishes041.apply(
                    StrengthProgramme.Settings(
                        who.goal,
                        who.priority,
                        who.level,
                        days,
                        n,
                        if (less) 30 else who.minutes,
                        who.kit,
                    ),
                    who.wish,
                )
            val at = day.atTime(6, 0).toInstant(ZoneOffset.UTC)
            val inputs =
                ConditioningProgramme.Inputs(
                    at,
                    day,
                    ConditioningCoach.Context(history.toList(), at),
                )
            return runCatching {
                    val made =
                        StrengthProgrammeGenerator()
                            .generate(
                                StrengthProgrammeGenerator.Request(
                                    "p$week",
                                    at,
                                    "Year",
                                    settings,
                                    day,
                                    if (week == 48) 4 else 12,
                                    null,
                                    PrimaryFocus.STRENGTH,
                                    emptySet(),
                                    null,
                                    emptySet(),
                                    emptySet(),
                                    false,
                                    history = history.toList(),
                                )
                            )
                    val finished = Wishes041.finish(made, inputs)
                    if (who.conditioning != null && finished === made)
                        ConditioningProgramme.weekly(made, who.conditioning, inputs).programme
                    else finished
                }
                .onFailure { refused += "week ${week + 1}: ${it.message}" }
                .getOrNull()
        }

        private fun missed(week: Int, count: Int) =
            when (who.life) {
                Life.ONE_IN_FOUR_MISSED -> count % 4 == 3
                Life.TWO_WEEKS_AWAY -> week in 9..10
                else -> false
            }

        private fun ability(id: String, first: Double) = ability.getOrPut(id) { first }

        /** Strength falls when training stops, not when one exercise is swapped for another. */
        private fun rested(day: LocalDate) {
            val away = last?.let { day.toEpochDay() - it.toEpochDay() } ?: 0
            if (away > 14)
                ability.keys.toList().forEach {
                    ability[it] = ability.getValue(it) * (1 - minOf(.25, (away - 14) / 7.0 * .02))
                }
            last = day
        }

        /** The sets of one exercise; the athlete does what the plan and the accepted advice ask. */
        private fun perform(
            slot: GymWorkoutDefinition.Slot,
            week: Int,
            id: String,
        ): List<StrengthSession.SetEntry> {
            val e = slot.exercise()
            val key = e.id()!!
            val asked =
                target[key]?.takeIf {
                    it.minimumReps() != null == (slot.target()!!.minimumReps() != null) &&
                        (it.minimumReps() ?: 0) >= (slot.target()!!.minimumReps() ?: 0)
                } ?: slot.target()!!
            val tired =
                if (who.life == Life.TIRED_WEEKS && week in setOf(5, 6, 29, 30)) 2.0 else 0.0
            val sets = slot.target()!!.sets()
            val top = asked.maximumReps()
            val measured = e.measurement()
            val out = mutableListOf<StrengthSession.SetEntry>()
            var result = 0.0
            repeat(sets) { n ->
                val worn = tired + n * .2
                if (measured.usesReps() && top != null) {
                    val reps: Int
                    val left: Double
                    var kg = 0.0
                    if (measured.usesLoad() && e.mode() != StrengthExercise.Mode.BODYWEIGHT) {
                        val able = ability(key, 60 * base)
                        // Fewer repetitions asked: a person picks a weight for them, by feel.
                        if (range[key] != slot.target()!!.maximumReps()) load.remove(key)
                        range[key] = slot.target()!!.maximumReps()!!
                        kg =
                            load.getOrPut(key) {
                                floor(able / (1 + (top + reserve(asked) + 1) / 30.0) / 2.5) * 2.5
                            }
                        val possible = 30 * (able / kg - 1) - worn
                        // Stops at the effort asked, but does the least asked if that is possible
                        // at all.
                        reps = stop(possible, asked)
                        left = possible - reps
                        result = maxOf(result, kg * (1 + reps / 30.0))
                    } else {
                        val possible = ability(key, 14 * base) - worn
                        reps = stop(possible, asked)
                        left = possible - reps
                        result = maxOf(result, reps.toDouble())
                    }
                    out +=
                        StrengthSession.SetEntry(
                            "$id-$n",
                            reps,
                            kg,
                            (10 - left).coerceIn(5.0, 10.0),
                            false,
                        )
                } else {
                    val metres = asked.metres()
                    val seconds = asked.seconds()
                    val possible =
                        ability(key, (if (metres != null) 60.0 else 40.0) * base) * (1 - worn * .05)
                    val wanted = metres ?: seconds?.toDouble() ?: 0.0
                    val did = minOf(wanted, possible)
                    val rpe =
                        (10 - (possible / did.coerceAtLeast(1.0) - 1) * 10).coerceIn(5.0, 10.0)
                    val kg = if (measured.usesLoad()) 20.0 else 0.0
                    result = maxOf(result, did)
                    out +=
                        StrengthSession.SetEntry(
                            "$id-$n",
                            0,
                            kg,
                            rpe,
                            false,
                            if (metres == null) floor(did).toLong().coerceAtLeast(1) else null,
                            metres?.let { floor(did).coerceAtLeast(1.0) },
                            null,
                        )
                }
            }
            out.forEach { effort[week] += it.rpe()!! }
            results
                .getOrPut("$key ${slot.target()!!.maximumReps()}") { mutableMapOf() }
                .merge(week, result, ::maxOf)
            // Trained: a little more is possible next time.
            ability[key] = ability.getValue(key) * (1 + rate / (1 + week / 26.0))
            return out
        }

        private fun advise(slot: GymWorkoutDefinition.Slot, day: LocalDate, week: Week) {
            val key = slot.exercise().id()!!
            val asked =
                target[key]?.takeIf {
                    (it.minimumReps() ?: 0) >= (slot.target()!!.minimumReps() ?: 0) &&
                        it.sets() == slot.target()!!.sets()
                } ?: slot.target()!!
            val advice =
                StrengthTargetProgression.review(
                    GymWorkoutDefinition.Slot(
                        slot.id(),
                        slot.exercise(),
                        asked,
                        slot.supersetGroup(),
                    ),
                    history.takeLast(20),
                    instant(day),
                )
            when (advice.action()) {
                Action.CONSIDER_INCREASE -> {
                    week.ups++
                    val next = advice.proposedTarget()!!
                    val kg = next.referenceLoadKg()
                    if (kg != null && kg > (load[key] ?: 0.0)) load[key] = kg
                    else target[key] = next.copy(referenceLoadKg = null)
                }
                Action.REDUCE_OR_SIMPLIFY -> {
                    week.reduces++
                    load[key]?.let { load[key] = floor(it * .95 / 2.5) * 2.5 }
                    target.remove(key)
                }
                else -> if ("level for at least" in advice.reason()) week.level++ else week.stands++
            }
        }

        init {
            var programme: StrengthProgramme? = null
            var count = 0
            for (week in 0 until 52) {
                if (week % 12 == 0) {
                    programme = plan(week)
                    programme?.let {
                        notes += it.tradeoffs()
                        blocks += it.blocks()
                    }
                }
                val monday = start.plusWeeks(week.toLong())
                val w = weeks[week]
                w.planned +=
                    programme?.workouts().orEmpty().filter {
                        it.date().toEpochDay() - monday.toEpochDay() in 0..6
                    }
                for (workout in w.planned) {
                    if (missed(week, count++)) continue
                    w.done++
                    rested(workout.date())
                    val d = workout.definition()
                    val sets =
                        d.slots().map { it to perform(it, week, "${workout.id()}-${it.id()}") }
                    val grouped = sets.groupBy({ it.first.exercise() }, { it.second })
                    history +=
                        StrengthSession(
                            workout.id(),
                            instant(workout.date()),
                            ZoneOffset.UTC,
                            Durations.ofMinutes(workout.estimatedMinutes().toLong()),
                            7.0,
                            null,
                            grouped.map { (e, s) -> StrengthSession.ExerciseSets(e, s.flatten()) },
                            d.structure()?.blocks.orEmpty().map { b ->
                                BlockRecord(
                                    b,
                                    d.slots().filter { it.id() in b.slotIds },
                                    BlockOutcome.COMPLETED,
                                    900.0,
                                    b.rounds,
                                    setIds =
                                        sets
                                            .filter { it.first.id() in b.slotIds }
                                            .flatMap { x -> x.second.map { it.id()!! } },
                                )
                            },
                        )
                    if (d.structure() == null) d.slots().forEach { advise(it, workout.date(), w) }
                }
            }
        }
    }

    private fun f(v: Double) = "%.1f".format(Locale.ROOT, v)

    private fun ids(b: StrengthProgramme.Block) =
        b.workouts().flatMap { w -> w.definition().slots().map { it.exercise().id()!! } }.toSet()

    private fun impossible(w: StrengthProgramme.Workout, kit: Set<Equipment>) =
        w.definition().slots().filter {
            ExerciseMetadataCatalog.find(it.exercise().id())?.equipment()?.availableWith(kit) ==
                false
        }

    private fun hard(w: StrengthProgramme.Workout) =
        w.definition()
            .slots()
            .filter {
                (it.target()?.sets() ?: 0) >= 3 &&
                    TrainingClassification.find(it.exercise().id())?.demand() == RecoveryDemand.HIGH
            }
            .flatMap { ExerciseMetadataCatalog.find(it.exercise().id())?.primaryAreas().orEmpty() }
            .toSet()

    private fun shown(w: StrengthProgramme.Workout) =
        w.definition().slots().joinToString("; ") {
            val t = it.target()!!
            val each =
                t.metres()?.let { m -> "${m.toInt()} m" }
                    ?: t.seconds()?.let { s -> "$s s" }
                    ?: t.calories()?.let { c -> "$c cal" }
                    ?: "${t.minimumReps()}-${t.maximumReps()}"
            "${it.exercise().name()} ${t.sets()} x $each"
        }

    @Test
    fun aYearForEveryAthlete() {
        val table =
            StringBuilder(
                "athlete\tweeks\tplanned\tdone\tasked min\tlongest min\tover time\tsets first week\tsets last week\tsteps up\tsteps down\tlevel notes\tlongest time without a step up, weeks\tresult gain, same repetitions %\teffort first 4 weeks\teffort last 4 weeks\texercises\tkept between blocks %\tlighter weeks\ttimed workouts\tdifferent timed workouts\tnot possible with this kit\tsame muscle hard next day\tchest and arms sets a week\n"
            )
        val examples =
            StringBuilder(
                "# Weeks from the year\n\nMade by the app's own planner for invented athletes. Not advice.\n"
            )
        val runs = people.map(::Run)
        val wishKit =
            runs.associate { r ->
                r.who.name to
                    (if (r.who.wish == "places")
                        r.who.kit + Equipment.PULL_UP_BAR + Equipment.RESISTANCE_BAND
                    else r.who.kit)
            }
        for (r in runs) {
            for (n in listOf(4, 8, 12, 24, 52)) {
                val part = r.weeks.take(n)
                val planned = part.flatMap { it.planned }
                var still = 0
                val longest =
                    part.maxOf { w ->
                        still = if (w.ups > 0 || w.done == 0) 0 else still + 1
                        still
                    }
                fun sets(w: Week) =
                    w.planned.sumOf { x -> x.definition().slots().sumOf { it.target()!!.sets() } }
                val gains =
                    r.results.values.mapNotNull { byWeek ->
                        val seen = byWeek.filterKeys { it < n }
                        if (seen.size < 2) null
                        else (seen[seen.keys.max()]!! / seen[seen.keys.min()]!! - 1) * 100
                    }
                val blocks =
                    r.blocks.filter {
                        it.phase() == StrengthProgramme.Phase.DEVELOPMENT &&
                            it.start().toEpochDay() < start.toEpochDay() + n * 7
                    }
                val kept =
                    blocks.zipWithNext().map { (a, b) ->
                        ids(a).intersect(ids(b)).size * 100.0 / ids(a).size
                    }
                val timed = planned.filter { it.definition().structure() != null }
                val lighter =
                    part.zipWithNext().count { (a, b) ->
                        a.planned.size == b.planned.size && sets(b) < sets(a) * .85
                    }
                val chest =
                    planned.sumOf { x ->
                        x.definition()
                            .slots()
                            .filter { s ->
                                ExerciseMetadataCatalog.find(s.exercise().id())
                                    ?.primaryAreas()
                                    .orEmpty()
                                    .any { it.name in setOf("CHEST", "BICEPS", "TRICEPS") }
                            }
                            .sumOf { it.target()!!.sets() }
                    } / n.toDouble()
                table.append(
                    listOf(
                            r.who.name,
                            n,
                            planned.size,
                            part.sumOf { it.done },
                            r.who.minutes,
                            planned.maxOfOrNull { it.estimatedMinutes() } ?: "REFUSED",
                            planned.count { it.estimatedMinutes() > r.who.minutes },
                            sets(part.first()),
                            sets(part.last()),
                            part.sumOf { it.ups },
                            part.sumOf { it.reduces },
                            part.sumOf { it.level },
                            longest,
                            if (gains.isEmpty()) "" else f(gains.sorted()[gains.size / 2]),
                            f(r.effort.take(4).flatten().average()),
                            f(r.effort.subList(n - 4, n).flatten().average()),
                            planned
                                .flatMap { it.definition().slots().map { s -> s.exercise().id() } }
                                .distinct()
                                .size,
                            if (kept.isEmpty()) "" else f(kept.average()),
                            lighter,
                            timed.size,
                            timed.map(::shown).distinct().size,
                            planned
                                .flatMap { impossible(it, wishKit.getValue(r.who.name)) }
                                .map { it.exercise().name() }
                                .distinct()
                                .joinToString(),
                            planned
                                .sortedBy { it.date().toEpochDay() }
                                .zipWithNext()
                                .count { (a, b) ->
                                    b.date().toEpochDay() - a.date().toEpochDay() == 1L &&
                                        hard(a).intersect(hard(b)).isNotEmpty()
                                },
                            f(chest),
                        )
                        .joinToString("\t") + "\n"
                )
            }
            examples.append("\n## ${r.who.name}\n")
            r.refused.forEach { examples.append("\nRefused, $it\n") }
            for (n in listOf(0, 11, 25, 51)) {
                examples.append("\n**Week ${n + 1}**\n\n")
                r.weeks[n].planned.forEach {
                    examples.append(
                        "- ${it.date().getDayOfWeek().name.take(3)}, ${it.estimatedMinutes()} min: ${shown(it)}\n"
                    )
                }
            }
            examples.append("\nWhat the app says: ${r.notes.joinToString(" / ")}\n")
        }
        System.getenv("CLOSED_LOOP_OUT")?.let {
            File(it).mkdirs()
            File(it, "closed-loop.tsv").writeText(table.toString())
            File(it, "closed-loop-weeks.md").writeText(examples.toString())
        }
        for (r in runs) {
            assertEquals(emptyList(), r.refused, r.who.name)
            for (w in r.weeks) for (x in w.planned) {
                assertTrue(x.estimatedMinutes() <= r.who.minutes, "${r.who.name} ${x.date()}")
                assertEquals(
                    emptyList(),
                    impossible(x, wishKit.getValue(r.who.name)).map { it.exercise().name() },
                    r.who.name,
                )
            }
        }
        // Results decide: a tired athlete is told to do less, a rested one is not held back for it.
        val byName = runs.associateBy { it.who.name }
        val tired = byName.getValue("Tired weeks")
        val fresh = byName.getValue("Two weeks away")
        assertTrue(
            (5..7).sumOf { tired.weeks[it].reduces } > (5..7).sumOf { fresh.weeks[it].reduces }
        )
        assertEquals(0, tired.weeks[6].ups, "no step up in the second tired week")
        // Everyone who trains moves on during the year.
        for (r in runs) assertTrue(r.weeks.sumOf { it.ups } > 0, r.who.name)
    }
}
