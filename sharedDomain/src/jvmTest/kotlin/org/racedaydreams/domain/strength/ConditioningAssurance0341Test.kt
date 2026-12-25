package org.racedaydreams.domain.strength

import java.io.File
import kotlin.test.*
import org.racedaydreams.domain.presentation.WorkoutBlockText
import org.racedaydreams.domain.strength.ConditioningCoach.Context
import org.racedaydreams.domain.strength.ConditioningCoach.Objective
import org.racedaydreams.domain.strength.ConditioningCoach.Request
import org.racedaydreams.domain.strength.GymProgramme.Experience
import org.racedaydreams.domain.time.*

/**
 * 0.34.1: twelve weeks of three suggested workouts, each made with everything recorded before it.
 * It reads how the rules behave over time; it cannot show what training achieves. The sequences are
 * written to build/conditioning034/ to be read by a person.
 */
class ConditioningAssurance0341Test {
    private val start = Instant.parse("2027-01-04T09:00:00Z")

    private class Athlete(
        val name: String,
        val request: (Int) -> Request,
        val context: (Int) -> Context = { Context() },
    )

    private class Session(
        val index: Int,
        val suggestion: GymNowWorkouts.Suggestion,
        val outcome: String,
    ) {
        val definition = suggestion.definition()
        val structure = definition.structure()!!
        val conditioning =
            structure.blocks
                .filter { it.kind != WorkoutBlock.Kind.SETS }
                .map { b -> b to definition.slots().filter { it.id() in b.slotIds } }
        val stations = conditioning.flatMap { it.second }.map { it.exercise().id() }
        val work = conditioning.sumOf { ConditioningCoach.workSeconds(it.first, it.second) }
        val minutes = WorkoutDuration.estimatedMinutes(definition)
    }

    private val gym = setOf("full gym", "rowing machine")

    /** 45, 60 and 45 minutes on Monday, Wednesday and Friday. */
    private fun time(index: Int) = if (index % 3 == 1) 60 else 45

    private val goal =
        StrengthGoalPolicy.of(
            StrengthGoals(
                listOf(
                    StrengthGoal(
                        "bench",
                        StrengthGoalKind.MAXIMUM_STRENGTH,
                        StrengthGoalTarget.Performance(
                            "bench-press",
                            80.0,
                            ExerciseConventions.Load.TOTAL,
                            repetitions = 1,
                        ),
                        StrengthGoal.Priority.PRIMARY,
                        start,
                        ZoneOffset.UTC,
                    )
                )
            ),
            emptyList(),
            start,
            LocalDate.of(2027, 1, 4),
        )

    private val athletes =
        listOf(
            Athlete(
                "General strength and conditioning",
                {
                    Request(
                        time(it),
                        gym,
                        Experience.INTERMEDIATE,
                        if (it % 3 == 1) Objective.STRENGTH_AND_FITNESS else Objective.GENERAL,
                    )
                },
            ),
            Athlete(
                "Muscular endurance",
                {
                    Request(
                        time(it),
                        setOf("dumbbells", "bench", "kettlebells"),
                        Experience.INTERMEDIATE,
                        Objective.ENDURANCE,
                    )
                },
            ),
            Athlete(
                "Running first",
                { Request(time(it), gym, Experience.INTERMEDIATE, Objective.RUNNING) },
                // A long run on Sunday and quality on Tuesday, so only Friday is clear.
                { if (it % 3 == 2) Context() else Context(spareLegs = "A demanding run is close") },
            ),
            Athlete(
                "Active bench press goal",
                { Request(time(it), gym, Experience.INTERMEDIATE, Objective.STRENGTH_AND_FITNESS) },
                { Context(goals = goal) },
            ),
            Athlete(
                "Beginner with dumbbells only",
                { Request(time(it), setOf("dumbbells"), Experience.BEGINNER) },
            ),
        )

    /** Week 6 is missed, week 8 is cut short, and every fourth workout has no recorded effort. */
    private fun follow(athlete: Athlete): List<Session> {
        val history = mutableListOf<StrengthSession>()
        val out = mutableListOf<Session>()
        for (index in 0 until 36) {
            val week = index / 3
            val at = start.plusSeconds((week * 7 + listOf(0, 2, 4)[index % 3]) * 86400L)
            if (week == 5) continue
            val made =
                ConditioningCoach.suggest(
                    "w$index",
                    at,
                    athlete.request(index),
                    athlete.context(index).copy(history = history.toList(), asOf = at),
                )
            val short = week == 7
            out += Session(index, made, if (short) "cut short" else "done")
            history += done(made, at, "s$index", if (index % 4 == 3) null else 6.0, short)
        }
        return out
    }

    private fun done(
        s: GymNowWorkouts.Suggestion,
        at: Instant,
        id: String,
        rpe: Double?,
        short: Boolean,
    ): StrengthSession {
        val sets = mutableListOf<StrengthSession.ExerciseSets>()
        val records = mutableListOf<BlockRecord>()
        for (block in s.definition().structure()!!.blocks) {
            val slots = s.definition().slots().filter { it.id() in block.slotIds }
            val ids =
                slots.map { slot ->
                    val t = slot.target()!!
                    val set =
                        StrengthSession.SetEntry(
                            "$id-${slot.id()}",
                            t.maximumReps() ?: 0,
                            if (slot.exercise().measurement().usesLoad()) 12.0 else 0.0,
                            null,
                            false,
                            t.seconds(),
                            t.metres(),
                            null,
                        )
                    sets += StrengthSession.ExerciseSets(slot.exercise(), listOf(set))
                    set.id()!!
                }
            val outcome = if (short) BlockOutcome.PARTIAL else BlockOutcome.COMPLETED
            records +=
                BlockRecord(
                    block,
                    slots,
                    outcome,
                    600.0,
                    block.rounds?.let { if (short) it - 1 else it },
                    setIds = ids,
                )
        }
        return StrengthSession(
            id,
            at,
            ZoneOffset.UTC,
            Durations.ofMinutes(45),
            rpe,
            null,
            sets,
            records,
        )
    }

    private fun line(slot: GymWorkoutDefinition.Slot): String {
        val t = slot.target()!!
        val sets = if (t.sets() > 1) "${t.sets()} × " else ""
        val task =
            t.minimumReps()?.let { "$it–${t.maximumReps()}" }
                ?: t.seconds()?.let { "$it s" }
                ?: "${t.metres()} m"
        return "${slot.exercise().name()} $sets$task"
    }

    @Test
    fun twelveWeeks() {
        val out = StringBuilder()
        for (athlete in athletes) {
            val sessions = follow(athlete)
            out.append("## ${athlete.name}\n\n")
            // No two workouts in a row are the same, and each version returns to progress.
            assertTrue(
                sessions.zipWithNext().none { (a, b) -> a.stations == b.stations },
                athlete.name,
            )
            assertTrue(sessions.all { it.minutes <= athlete.request(it.index).minutes })
            fun repetitions(s: Session) =
                s.conditioning.flatMap { it.second }.sumOf { it.target()!!.minimumReps() ?: 0 }
            val families = sessions.groupBy { it.stations }.values
            assertTrue(families.any { repetitions(it.last()) > repetitions(it.first()) })
            // A bad week eases the next workout; by the end the usual rounds are back.
            fun rounds(s: Session) = s.conditioning.sumOf { it.first.rounds ?: 0 }
            for (family in families.filter { it.size >= 6 }) assertTrue(
                rounds(family.last()) >= rounds(family.first()) - 1,
                "${athlete.name} ${family.map(::rounds)}",
            )
            val same = sessions.zipWithNext().count { (a, b) -> a.stations == b.stations }
            val common =
                sessions.zipWithNext().map { (a, b) ->
                    a.stations.count { it in b.stations }.toDouble() / a.stations.size
                }
            out.append(
                "${sessions.size} workouts; ${sessions.map { it.stations }.distinct().size} different station lists; " +
                    "$same follow an identical one; ${(common.average() * 100).toInt()}% of stations return next time; " +
                    "${sessions.flatMap { it.stations }.distinct().size} conditioning exercises used; " +
                    "work ${sessions.minOf { it.work } / 60}–${sessions.maxOf { it.work } / 60} min; " +
                    "length ${sessions.minOf { it.minutes }}–${sessions.maxOf { it.minutes }} min\n\n"
            )
            if (athlete.name.contains("goal"))
                out.append(
                    "Goal lift in ${sessions.count { s -> s.definition.slots().any { it.exercise().id() == "bench-press" } }} workouts\n\n"
                )
            for (s in sessions) {
                out.append(
                    "- **Week ${s.index / 3 + 1}.${s.index % 3 + 1}** (${athlete.request(s.index).minutes} min asked, about ${s.minutes}; ${s.outcome}): "
                )
                out.append(
                    s.structure.blocks.joinToString(" | ") { b ->
                        "${b.title}, ${WorkoutBlockText.summary(b)}: " +
                            s.definition
                                .slots()
                                .filter { it.id() in b.slotIds }
                                .joinToString("; ", transform = ::line)
                    }
                )
                s.suggestion.limitations().forEach { out.append(" _${it}_") }
                out.append("\n")
            }
            out.append("\n")
        }
        File("build/conditioning034")
            .apply { mkdirs() }
            .resolve("twelve-weeks.md")
            .writeText(out.toString())
    }

    /** Every short request, and why it is refused or how it is met. */
    @Test
    fun shortRequests() {
        val kits =
            linkedMapOf(
                "bodyweight" to setOf("bodyweight"),
                "dumbbells" to setOf("dumbbells"),
                "one kettlebell and a chair" to setOf("kettlebells", "stable chair"),
                "dumbbells and bench" to setOf("dumbbells", "bench"),
                "bands" to setOf("resistance bands", "band anchor"),
                "rower and dumbbells" to setOf("dumbbells", "bench", "rowing machine"),
                "full gym" to gym,
            )
        val refused = java.util.concurrent.ConcurrentSkipListMap<String, Int>()
        val made = java.util.concurrent.atomic.AtomicInteger()
        val cases = Experience.entries.flatMap { e -> kits.entries.map { e to it } }
        cases.parallelStream().forEach { (experience, entry) ->
            val (kit, equipment) = entry
            for (time in listOf(20, 30, 45, 60, 75, 90)) for (objective in
                Objective.entries) for (style in ConditioningCoach.Style.entries) for (blocks in
                listOf(null, 3)) for (variant in 0..1) try {
                ConditioningCoach.suggest(
                    "w",
                    start,
                    Request(
                        time,
                        equipment,
                        experience,
                        objective,
                        style,
                        blocks,
                        blocks == 3,
                        variant,
                    ),
                    Context(asOf = start),
                )
                made.incrementAndGet()
            } catch (refusal: IllegalArgumentException) {
                refused.merge(
                    "$time min, ${if (blocks == null) "recommended" else "3 blocks"}: ${refusal.message}" +
                        if ("suitable" in refusal.message!!) " $kit $objective $style $experience"
                        else "",
                    1,
                    Int::plus,
                )
            }
        }
        assertTrue(refused.isEmpty(), "$refused")
        File("build/conditioning034")
            .apply { mkdirs() }
            .resolve("refusals.md")
            .writeText(
                "$made made\n\n" + refused.map { "- ${it.value} × ${it.key}" }.joinToString("\n")
            )
    }

    /** With other choices in the gym, one workout does not use the same lift under two names. */
    @Test
    fun oneWorkoutDoesNotRepeatALiftWithAnotherWeight() {
        for (variant in 0..2) {
            val made =
                ConditioningCoach.suggest(
                    "w",
                    start,
                    Request(
                        60,
                        setOf("full gym"),
                        Experience.INTERMEDIATE,
                        variant = variant,
                        pattern = SessionPlan.Preset.FIVE_BY_FIVE,
                    ),
                    Context(asOf = start),
                )
            val ids = made.definition()!!.slots().map { it.exercise().id() }
            for (pair in
                listOf(
                    listOf("goblet-squat", "kettlebell-goblet-squat"),
                    listOf("dumbbell-floor-press", "kettlebell-floor-press"),
                )) assertFalse(ids.containsAll(pair), "$variant: $ids")
        }
    }
}
