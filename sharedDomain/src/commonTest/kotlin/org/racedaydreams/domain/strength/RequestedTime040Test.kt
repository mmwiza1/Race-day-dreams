package org.racedaydreams.domain.strength

import kotlin.test.Test
import kotlin.test.assertTrue
import org.racedaydreams.domain.time.Instants

/** 0.40: the time asked for is the most a generated workout may take, whoever makes it. */
class RequestedTime040Test {
    private val at = Instants.ofEpochSecond(1_800_000_000)
    private val kits =
        listOf(
            setOf("bodyweight"),
            setOf("resistance bands"),
            setOf("resistance bands", "pull-up bar"),
            setOf("dumbbells"),
            setOf("kettlebells"),
            setOf("full gym"),
        )
    private val levels = GymProgramme.Experience.entries

    @Test
    fun strengthWorkoutsNeverPassTheTimeAsked() {
        val over = mutableListOf<String>()
        for (kit in kits) for (level in levels) for (goal in
            GymProgramme.Goal.entries) for (focus in GymNowWorkouts.Focus.entries) for (minutes in
            20..120 step 10) {
            val made =
                runCatching {
                        GymNowWorkouts.generate(
                            "w",
                            at,
                            GymNowWorkouts.Request(
                                minutes,
                                kit,
                                focus,
                                goal,
                                level,
                                GymProgramme.Priority.STRENGTH_FIRST,
                                GymProgramme.Effort.RPE,
                            ),
                        )
                    }
                    .getOrNull() ?: continue
            check("$kit $level $goal $focus", minutes, made, over)
        }
        assertTrue(over.isEmpty(), over.take(20).joinToString("\n") + "\n${over.size}")
    }

    @Test
    fun chosenMusclesNeverPassTheTimeAsked() {
        val over = mutableListOf<String>()
        for (kit in kits) for (level in levels) for (group in
            GymNowWorkouts.MuscleGroup.entries) for (minutes in 20..90 step 5) {
            val made =
                runCatching {
                        GymNowWorkouts.generate(
                            "w",
                            at,
                            GymNowWorkouts.Request(
                                minutes,
                                kit,
                                GymNowWorkouts.Focus.FULL_BODY,
                                GymProgramme.Goal.MUSCLE,
                                level,
                                GymProgramme.Priority.STRENGTH_FIRST,
                                GymProgramme.Effort.RPE,
                                setOf(group),
                            ),
                        )
                    }
                    .getOrNull() ?: continue
            check("$kit $level $group", minutes, made, over)
        }
        assertTrue(over.isEmpty(), over.take(20).joinToString("\n") + "\n${over.size}")
    }

    @Test
    fun conditioningNeverPassesTheTimeAndMoreTimeIsNeverMuchLess() {
        val over = mutableListOf<String>()
        for (kit in kits) for (level in levels) for (style in
            listOf(
                ConditioningCoach.Style.RECOMMENDED,
                ConditioningCoach.Style.AMRAP,
                ConditioningCoach.Style.EMOM,
            )) {
            var longest = 0
            for (minutes in 15..120 step 5) {
                val made =
                    runCatching {
                            ConditioningCoach.suggest(
                                "w",
                                at,
                                ConditioningCoach.Request(minutes, kit, level, style = style),
                            )
                        }
                        .getOrNull() ?: continue
                val name = "$kit $level $style"
                check(name, minutes, made, over)
                val planned = WorkoutDuration.estimatedMinutes(made.definition())
                // Three minutes: a longer strength part may leave a slightly smaller circuit.
                if (planned + 3 < longest)
                    over += "$name $minutes min asked: $planned after $longest"
                longest = maxOf(longest, planned)
            }
        }
        assertTrue(over.isEmpty(), over.take(40).joinToString("\n") + "\n${over.size}")
    }

    private fun check(
        name: String,
        minutes: Int,
        made: GymNowWorkouts.Suggestion,
        over: MutableList<String>,
    ) {
        // As a saved workout shows it, which no longer knows the time asked, and as it was made.
        val saved = WorkoutDuration.estimatedSeconds(made.definition())
        val fresh = WorkoutDuration.estimatedSeconds(made.definition(), minutes)
        if (maxOf(saved, fresh) > minutes * 60)
            over += "$name $minutes min: $fresh s, saved $saved s"
        // A workout that is clearly shorter says so.
        if (
            WorkoutDuration.estimatedMinutes(made.definition(), minutes) * 100 <
                minutes * SessionLength.TARGET_PERCENT && made.limitations().isEmpty()
        )
            over += "$name $minutes min: short without a reason"
    }

    @Test
    fun aPullUpBarIsNotALowBar() {
        for (level in levels) for (minutes in 15..90 step 5) for (variant in 0..2) {
            val made =
                ConditioningCoach.suggest(
                    "w",
                    at,
                    ConditioningCoach.Request(
                        minutes,
                        setOf("resistance bands", "pull-up bar"),
                        level,
                        variant = variant,
                    ),
                )
            assertTrue(made.definition().slots().none { it.exercise().id() == "inverted-row" })
        }
        val row = ExerciseMetadataCatalog.find("inverted-row")!!.equipment()
        val bar = ExerciseMetadata.Equipment.PULL_UP_BAR
        assertTrue(!row.availableWith(setOf(bar)))
        assertTrue(row.availableWith(GymNowWorkouts.capabilities(setOf("low bar"))))
        assertTrue(
            row.availableWith(
                setOf(ExerciseMetadata.Equipment.SQUAT_RACK, ExerciseMetadata.Equipment.BARBELL)
            )
        )
    }
}
