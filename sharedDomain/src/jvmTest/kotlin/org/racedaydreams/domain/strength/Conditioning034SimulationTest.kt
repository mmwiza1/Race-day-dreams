package org.racedaydreams.domain.strength

import java.io.File
import kotlin.test.*
import org.racedaydreams.domain.presentation.WorkoutBlockText
import org.racedaydreams.domain.strength.ConditioningCoach.Context
import org.racedaydreams.domain.strength.ConditioningCoach.Objective
import org.racedaydreams.domain.strength.ConditioningCoach.Request
import org.racedaydreams.domain.strength.ConditioningCoach.Style
import org.racedaydreams.domain.strength.GymProgramme.Experience
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.wellbeing.Feeling

/**
 * 0.34 conditioning simulation: every rule of the policy over every athlete, kit, time, objective
 * and style. It shows how the rules behave, not what training achieves. Representative workouts are
 * written to build/conditioning034/.
 */
class Conditioning034SimulationTest {
    private val now = Instant.parse("2026-12-24T09:00:00Z")

    private val kits =
        linkedMapOf(
            "bodyweight" to setOf("bodyweight"),
            "dumbbells" to setOf("dumbbells"),
            "one kettlebell and a chair" to setOf("kettlebells", "stable chair"),
            "dumbbells and bench" to setOf("dumbbells", "bench"),
            "bands" to setOf("resistance bands", "band anchor"),
            "rower and dumbbells" to setOf("dumbbells", "bench", "rowing machine"),
            "full gym" to setOf("full gym", "rowing machine"),
        )
    private val minutes = listOf(20, 30, 45, 60, 75, 90)

    private fun suggest(request: Request, context: Context = Context(asOf = now)) =
        ConditioningCoach.suggest("w", now, request, context)

    private fun blocks(suggestion: GymNowWorkouts.Suggestion) =
        suggestion.definition().structure()!!.blocks.map { block ->
            block to suggestion.definition().slots().filter { it.id() in block.slotIds }
        }

    private fun problems(request: Request, suggestion: GymNowWorkouts.Suggestion): List<String> {
        val out = mutableListOf<String>()
        val definition = suggestion.definition()
        val all = blocks(suggestion)
        val clocked = all.filter { it.first.kind != WorkoutBlock.Kind.SETS }
        if (WorkoutDuration.estimatedSeconds(definition) > request.minutes * 60) out += "too long"
        if (
            clocked.sumOf { (b, s) -> ConditioningCoach.workSeconds(b, s) } >
                ConditioningCoach.workLimit(request.experience)
        )
            out += "over the work limit"
        val ids = definition.slots().map { it.exercise().id() }
        if (
            request.experience != Experience.BEGINNER &&
                request.minutes >= 60 &&
                request.objective == Objective.STRENGTH_AND_FITNESS &&
                request.blocks == null &&
                all.first().first.kind != WorkoutBlock.Kind.SETS
        )
            out += "strength missing"
        if (ids.toSet().size != ids.size) out += "repeated exercise"
        if (all.indexOfFirst { it.first.kind == WorkoutBlock.Kind.SETS } > 0) out += "strength late"
        if (request.blocks != null && clocked.size > request.blocks + 1) out += "too many blocks"
        for ((block, slots) in clocked) {
            val stations = slots.map { it.exercise().id() }
            // Since 0.41 only when asked for, and never for someone new to training.
            if (
                block.kind == WorkoutBlock.Kind.FOR_TIME &&
                    (request.style != ConditioningCoach.Style.FOR_TIME ||
                        request.experience == Experience.BEGINNER ||
                        block.seconds == null)
            )
                out += "for time"
            if (stations.size > 5) out += "too many stations"
            val pairs = stations.indices.map { stations[it] to stations[(it + 1) % stations.size] }
            if (
                stations.size > 1 &&
                    pairs.any {
                        ConditioningCoach.grip(it.first) && ConditioningCoach.grip(it.second)
                    }
            )
                out += "grip twice: $stations"
            if (stations.count { it in ConditioningCoach.impact } > 1) out += "impact twice"
            if (stations.count(ExerciseMeasurements::isMachine) > 1) out += "two machines"
            for (slot in slots) {
                val metadata = ExerciseMetadataCatalog.require(slot.exercise().id())
                if (!metadata.suitability().appropriateFor(request.experience))
                    out += "too hard: ${slot.exercise().id()}"
                if (
                    metadata.equipment().alternatives()!!.all {
                        ExerciseMetadata.Equipment.BARBELL in it
                    }
                )
                    out += "barbell in a circuit"
                val effort = slot.target()!!.effort()!!
                if (effort.maximum() > 8) out += "maximal"
                if (request.experience == Experience.BEGINNER && effort.maximum() > 6)
                    out += "beginner too hard"
                if (slot.id() !in suggestion.reasons) out += "no reason for ${slot.id()}"
                if (block.kind == WorkoutBlock.Kind.EMOM) {
                    val seconds =
                        WorkoutDuration.blockSeconds(
                            block.copy(
                                kind = WorkoutBlock.Kind.ROUNDS,
                                rounds = 1,
                                alternating = false,
                                slotIds = listOf(slot.id()),
                            ),
                            listOf(slot),
                        )
                    if (seconds > 42) out += "EMOM too full: ${slot.exercise().id()} $seconds"
                }
            }
        }
        return out
    }

    @Test
    fun everyRuleHoldsForEveryAthlete() {
        val found = linkedMapOf<String, Int>()
        val example = mutableMapOf<String, Request>()
        var built = 0
        val refused = mutableMapOf<String, Int>()
        val used = mutableListOf<Pair<Int, Int>>()
        for (experience in Experience.entries) for (kit in kits.values) for (time in
            minutes) for (objective in Objective.entries) for (style in
            Style.entries) for (blocks in listOf(null, 3)) for (variant in 0..1) {
            val request =
                Request(time, kit, experience, objective, style, blocks, blocks == 3, variant)
            val suggestion =
                try {
                    suggest(request)
                } catch (refusal: IllegalArgumentException) {
                    refused.merge("${refusal.message} [$time min, blocks=$blocks]", 1, Int::plus)
                    continue
                }
            built++
            used += time to WorkoutDuration.estimatedMinutes(suggestion.definition())
            for (problem in problems(request, suggestion)) {
                found.merge(problem, 1, Int::plus)
                example.putIfAbsent(problem, request)
            }
            assertEquals(suggestion, suggest(request))
        }
        println("built $built, refused $refused")
        for (time in minutes) used
            .filter { it.first == time }
            .map { it.second }
            .let { println("$time min: ${it.min()}–${it.max()}, mean ${it.average()}") }
        assertTrue(
            found.isEmpty(),
            found.map { "${it.key} x${it.value} ${example[it.key]}" }.joinToString("\n"),
        )
    }

    /** 0.34.1: every pattern of timed blocks for every athlete, by the same rules. */
    @Test
    fun timedPatternsKeepTheirLengthAndTheRules() {
        val expected = setOf("repeated exercise", "over the work limit")
        val patterns = SessionPlan.Preset.entries.filter { it.minutes.isNotEmpty() }
        for (experience in Experience.entries) for (kit in kits.values) for (time in
            minutes) for (objective in Objective.entries) for (pattern in patterns) for (variant in
            0..2) {
            val request =
                Request(
                    time,
                    kit,
                    experience,
                    objective,
                    finisher = true,
                    variant = variant,
                    pattern = pattern,
                )
            val made = suggest(request)
            val problems = problems(request.copy(objective = Objective.GENERAL), made) - expected
            assertTrue(problems.isEmpty(), "$request $problems")
            if (objective == Objective.EASY) continue
            val main =
                made.definition().structure()!!.blocks.filter {
                    it.purpose != WorkoutBlock.Purpose.FINISHER
                }
            val longest = if (experience == Experience.BEGINNER) 600 else 840
            assertEquals(
                pattern.minutes.take(main.size).map { minOf(it * 60, longest) },
                main.map { it.seconds },
                "$request",
            )
            assertTrue(main.all { it.kind == WorkoutBlock.Kind.TIMED && it.rounds == null })
            assertTrue(
                made.definition().structure()!!.blocks.sumOf { it.seconds!! } <=
                    ConditioningCoach.clockLimit(experience)
            )
            // Everything asked for fits an hour once the athlete is past the beginner limit.
            if (time >= 60 && experience != Experience.BEGINNER) {
                assertEquals(pattern.minutes.size, main.size, "$request")
                assertEquals(
                    main.size + 1,
                    made.definition().structure()!!.blocks.size,
                    "$request finisher",
                )
            }
        }
    }

    @Test
    fun representativeWorkouts() {
        val out = StringBuilder()
        fun show(name: String, request: Request, context: Context = Context(asOf = now)) {
            val s = suggest(request, context)
            out.append(
                "### $name\n\n${s.definition().title()}, about ${WorkoutDuration.estimatedMinutes(s.definition())} of ${request.minutes} min\n\n"
            )
            for ((block, slots) in blocks(s)) {
                out.append("- **${block.title}** · ${WorkoutBlockText.summary(block)}: ")
                out.append(
                    slots.joinToString("; ") {
                        val t = it.target()!!
                        it.exercise().name() +
                            " " +
                            (t.minimumReps()?.let { m ->
                                if (m == t.maximumReps()) "$m" else "$m–${t.maximumReps()}"
                            } ?: t.seconds()?.let { x -> "$x s" } ?: "${t.metres()} m")
                    }
                )
                out.append("\n")
            }
            s.limitations().forEach { out.append("- _${it}_\n") }
            out.append("\n")
        }
        val b = Experience.BEGINNER
        val i = Experience.INTERMEDIATE
        val e = Experience.EXPERIENCED
        fun kit(name: String) = kits.getValue(name)
        show("Beginner, bodyweight, 20 min", Request(20, kit("bodyweight"), b))
        show("Beginner, dumbbells only, 30 min", Request(30, kit("dumbbells"), b))
        show(
            "Beginner, one kettlebell and a chair, 45 min",
            Request(45, kit("one kettlebell and a chair"), b),
        )
        show(
            "Beginner, low impact, 30 min",
            Request(30, kit("bodyweight"), b, Objective.LOW_IMPACT),
        )
        show(
            "Beginner, aerobic, rower, 30 min",
            Request(30, kit("rower and dumbbells"), b, Objective.AEROBIC),
        )
        show(
            "Intermediate, 60 min, three blocks and a finisher",
            Request(60, kit("full gym"), i, blocks = 3, finisher = true),
        )
        show(
            "Intermediate, 45 min, strength and fitness",
            Request(45, kit("full gym"), i, Objective.STRENGTH_AND_FITNESS),
        )
        show(
            "Intermediate, 60 min, strength and fitness",
            Request(60, kit("rower and dumbbells"), i, Objective.STRENGTH_AND_FITNESS),
        )
        show(
            "Intermediate, endurance, 45 min",
            Request(45, kit("dumbbells and bench"), i, Objective.ENDURANCE),
        )
        show("Runner, 30 min", Request(30, kit("bodyweight"), i, Objective.RUNNING))
        show(
            "Climber, climbing tomorrow, 45 min",
            Request(45, kit("full gym"), i, Objective.CLIMBING),
            Context(asOf = now, spareGrip = "Climbing is close"),
        )
        show(
            "Runner with a hard run tomorrow, 45 min",
            Request(45, kit("full gym"), i),
            Context(asOf = now, spareLegs = "A demanding run is close"),
        )
        show(
            "Experienced, five blocks, 45 min",
            Request(45, kit("full gym"), e, blocks = 5, style = Style.TIMED),
        )
        for (time in listOf(45, 60)) for (pattern in
            SessionPlan.Preset.entries.filter { it.minutes.isNotEmpty() }) show(
            "Intermediate, $time min, ${pattern.label} and a finisher",
            Request(time, kit("full gym"), i, finisher = true, pattern = pattern),
        )
        show(
            "Beginner, bodyweight, 45 min, five 5-minute blocks",
            Request(45, kit("bodyweight"), b, pattern = SessionPlan.Preset.FIVE_BY_FIVE),
        )
        show(
            "Intermediate, dumbbells, 20 min, three blocks and a finisher",
            Request(20, kit("dumbbells"), i, blocks = 3, finisher = true),
        )
        show(
            "Experienced, EMOM, 30 min",
            Request(30, kit("dumbbells and bench"), e, style = Style.EMOM),
        )
        show("Experienced, aerobic, 60 min", Request(60, kit("full gym"), e, Objective.AEROBIC))
        show("Experienced, 75 min", Request(75, kit("full gym"), e))
        show(
            "Experienced, 90 min, strength and fitness with a finisher",
            Request(90, kit("full gym"), e, Objective.STRENGTH_AND_FITNESS, finisher = true),
        )
        show(
            "Very tired, 45 min",
            Request(45, kit("full gym"), i),
            Context(asOf = now, feeling = Feeling.SIGNIFICANT),
        )
        show(
            "Race in five days, 45 min",
            Request(45, kit("full gym"), i),
            Context(asOf = now, race = "Your race is on 29 December, and fresh legs matter more."),
        )
        File("build/conditioning034")
            .apply { mkdirs() }
            .resolve("workouts.md")
            .writeText(out.toString())
    }

    // ---- Repeating the same request over weeks ----

    /** The suggestion done exactly as asked, at [rpe]. */
    private fun done(
        s: GymNowWorkouts.Suggestion,
        day: Int,
        rpe: Double?,
        outcome: BlockOutcome = BlockOutcome.COMPLETED,
    ): StrengthSession {
        val sets = mutableListOf<StrengthSession.ExerciseSets>()
        val records =
            blocks(s)
                .filter { it.first.kind != WorkoutBlock.Kind.SETS }
                .map { (block, slots) ->
                    val made =
                        slots.map { slot ->
                            val t = slot.target()!!
                            val load = if (slot.exercise().measurement().usesLoad()) 12.0 else 0.0
                            val set =
                                StrengthSession.SetEntry(
                                    "$day-${slot.id()}",
                                    t.maximumReps() ?: 0,
                                    load,
                                    null,
                                    false,
                                    t.seconds(),
                                    t.metres(),
                                    null,
                                )
                            sets += StrengthSession.ExerciseSets(slot.exercise(), listOf(set))
                            set.id()!!
                        }
                    BlockRecord(block, slots, outcome, 600.0, block.rounds, setIds = made)
                }
        return StrengthSession(
            "d$day",
            now.plusSeconds(day * 86400L),
            ZoneOffset.UTC,
            Durations.ofMinutes(40),
            rpe,
            null,
            sets,
            records,
        )
    }

    private fun after(
        request: Request,
        vararg sessions: StrengthSession,
        caution: Boolean = false,
    ) =
        ConditioningCoach.suggest(
            "w",
            now,
            // 0.34.1: with this version just done, the other two come first.
            if (request.objective == Objective.AEROBIC) request else request.copy(variant = 2),
            Context(sessions.toList(), now.plusSeconds(12 * 86400L), caution = caution),
        )

    private val request = Request(45, setOf("dumbbells", "bench"), Experience.INTERMEDIATE)

    private fun reps(s: GymNowWorkouts.Suggestion) =
        s.definition().slots().map { it.target()!!.minimumReps() }

    @Test
    fun oneThingProgressesAfterTwoGoodWorkouts() {
        val first = suggest(request)
        val one = after(request, done(first, 0, 6.0))
        assertEquals(reps(first), reps(one))
        val two = after(request, done(first, 0, 6.0), done(first, 4, 6.0))
        assertNotEquals(reps(first), reps(two))
        assertEquals(
            first.definition().structure()!!.blocks.map { it.rounds },
            two.definition().structure()!!.blocks.map { it.rounds },
        )
        // Without recorded effort, three are needed.
        val silent = listOf(0, 3, 6).map { done(first, it, null) }
        assertEquals(reps(first), reps(after(request, silent[0], silent[1])))
        assertNotEquals(reps(first), reps(after(request, *silent.toTypedArray())))
        // Health readings, hard effort or an unfinished block never lead to more.
        assertEquals(
            reps(first),
            reps(after(request, done(first, 0, 6.0), done(first, 4, 6.0), caution = true)),
        )
    }

    @Test
    fun hardOrUnfinishedWorkoutsEase() {
        val first = suggest(request)
        fun rounds(s: GymNowWorkouts.Suggestion) =
            s.definition().structure()!!.blocks.sumOf { it.rounds ?: 0 }
        val hard = after(request, done(first, 0, 9.0), done(first, 4, 9.0))
        assertTrue(rounds(hard) <= rounds(first))
        assertEquals(reps(first), reps(hard))
        val stopped = BlockOutcome.PARTIAL
        val unfinished = after(request, done(first, 0, 6.0, stopped), done(first, 4, 6.0, stopped))
        assertTrue(rounds(unfinished) < rounds(first) || rounds(first) == 4)
        assertEquals(reps(first), reps(unfinished))
    }

    @Test
    fun intervalsAddOneThenGrowLongerWithinTwentyMinutes() {
        val rower = Request(60, setOf("rowing machine"), Experience.EXPERIENCED, Objective.AEROBIC)
        var current = suggest(rower)
        val seen = mutableListOf<Pair<Int, Int>>()
        repeat(8) {
            val block = current.definition().structure()!!.blocks.single()
            seen += block.rounds!! to block.workSeconds!!
            current = after(rower, done(current, 0, 7.0), done(current, 4, 7.0))
        }
        println("intervals $seen")
        assertTrue(seen.all { it.first * it.second <= 1200 })
        assertTrue(seen.zipWithNext().all { (a, b) -> !(b.first > a.first && b.second > a.second) })
        assertTrue(seen.last() != seen.first())
    }

    @Test
    fun hardDaysPainAndRacesAreRespected() {
        for (feeling in listOf(Feeling.PAIN, Feeling.UNWELL)) assertFailsWith<
            IllegalArgumentException
        > {
            suggest(request, Context(asOf = now, feeling = feeling))
        }
        val recent = done(suggest(request), -1, 8.0)
        val kept = suggest(request, Context(listOf(recent), now))
        assertTrue(kept.definition().slots().all { it.target()!!.effort()!!.maximum() <= 6 })
        val legs = suggest(request, Context(asOf = now, spareLegs = "A demanding run is close"))
        assertTrue(
            TrainingExposure.plannedLower(legs.definition()) <
                TrainingExposure.plannedLower(suggest(request).definition())
        )
        val climb = suggest(request, Context(asOf = now, spareGrip = "Climbing is close"))
        assertTrue(climb.definition().slots().none { ConditioningCoach.grip(it.exercise().id()) })
    }

    @Test
    fun aStationCanBeChangedForOneThatDoesTheSameJob() {
        for (kit in kits.values) for (objective in Objective.entries) {
            val request = Request(45, kit, Experience.INTERMEDIATE, objective)
            val made = suggest(request)
            for (slot in made.definition().slots()) for ((exercise, target) in
                ConditioningCoach.alternatives(
                    request,
                    Context(asOf = now),
                    made,
                    slot.id(),
                    emptySet(),
                )) {
                val swapped =
                    made.copy(
                        definition =
                            made
                                .definition()
                                .copy(
                                    slots =
                                        made.definition().slots().map {
                                            if (it.id() == slot.id())
                                                it.copy(exercise = exercise, target = target)
                                            else it
                                        }
                                )
                    )
                val left = problems(request, swapped) - setOf("too long", "over the work limit")
                assertTrue(
                    left.isEmpty(),
                    "$request ${slot.exercise().id()} -> ${exercise.id()} $left",
                )
            }
        }
    }

    // ---- Programmes ----

    private val monday = CalendarDates.of(2026, 12, 28)

    private fun programme(days: Int, goal: GymProgramme.Goal = GymProgramme.Goal.GENERAL) =
        StrengthProgrammeGenerator()
            .generate(
                StrengthProgrammeGenerator.Request(
                    "p",
                    now,
                    "Test",
                    StrengthProgramme.Settings(
                        goal,
                        GymProgramme.Priority.STRENGTH_FIRST,
                        Experience.INTERMEDIATE,
                        listOf(
                                DayOfWeek.MONDAY,
                                DayOfWeek.WEDNESDAY,
                                DayOfWeek.FRIDAY,
                                DayOfWeek.SATURDAY,
                            )
                            .take(days)
                            .toSet(),
                        days,
                        45,
                        GymNowWorkouts.capabilities(setOf("full gym")),
                    ),
                    monday,
                    8,
                    null,
                    org.racedaydreams.domain.settings.PrimaryFocus.STRENGTH,
                    emptySet(),
                    null,
                    emptySet(),
                    emptySet(),
                    false,
                )
            )

    @Test
    fun aProgrammeChangesOnlyWhenAskedAndOnlyOnceAWeek() {
        val before = programme(3)
        val run = monday.plusDays(5)
        val result =
            ConditioningProgramme.weekly(
                before,
                Objective.GENERAL,
                ConditioningProgramme.Inputs(now, monday, demandingRuns = setOf(run)),
            )
        val old = before.workouts().associateBy { it.id() }
        val changed = result.programme.workouts().filter { it != old.getValue(it.id()) }
        assertEquals(result.changed, changed.size)
        assertTrue(changed.isNotEmpty())
        assertTrue(before.workouts().none { it.definition().structure() != null })
        for (workout in changed) {
            assertEquals(old.getValue(workout.id()).date(), workout.date())
            assertTrue(workout.estimatedMinutes() <= 45)
            assertTrue(
                workout.definition().structure()!!.blocks.none { it.kind == WorkoutBlock.Kind.SETS }
            )
            assertNotEquals(run.toEpochDay() - 1, workout.date().toEpochDay())
        }
        val weeks = changed.groupBy { (it.date().toEpochDay() - monday.toEpochDay()) / 7 }
        assertTrue(weeks.values.all { it.size == 1 })
        val easy =
            before.blocks().filter { it.phase() == StrengthProgramme.Phase.RECOVERY_ASSESSMENT }
        assertTrue(easy.all { it in result.programme.blocks() })
        // Race weeks stay as planned.
        val race =
            ConditioningProgramme.weekly(
                before,
                Objective.RUNNING,
                ConditioningProgramme.Inputs(now, monday, races = setOf(monday.plusDays(20))),
            )
        assertTrue(
            race.programme
                .workouts()
                .filter { it.definition().structure() != null }
                .none { it.date().toEpochDay() - monday.toEpochDay() in 13..27 }
        )
    }

    @Test
    fun strengthDaysAreKept() {
        val inputs = ConditioningProgramme.Inputs(now, monday)
        assertFailsWith<IllegalArgumentException> {
            ConditioningProgramme.weekly(
                programme(2, GymProgramme.Goal.STRENGTH),
                Objective.GENERAL,
                inputs,
            )
        }
        assertTrue(
            ConditioningProgramme.weekly(programme(2), Objective.GENERAL, inputs).changed > 0
        )
    }
}
