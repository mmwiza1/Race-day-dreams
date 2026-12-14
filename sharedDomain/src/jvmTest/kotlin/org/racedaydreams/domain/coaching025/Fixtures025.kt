package org.racedaydreams.domain.coaching025

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseConventions
import org.racedaydreams.domain.strength.GymWorkoutDefinition
import org.racedaydreams.domain.strength.StrengthExercise
import org.racedaydreams.domain.strength.StrengthSession

/** Small deterministic builders shared by the 0.25 regression tests. */
internal object Fixtures025 {
    val start: LocalDate = LocalDate.of(2027, 1, 4)
    val utc: ZoneOffset = ZoneOffset.UTC

    fun set(
        id: String,
        reps: Int,
        kg: Double,
        rpe: Double? = null,
        warm: Boolean = false,
        seconds: Long? = null,
        load: ExerciseConventions.Load? = null,
        drop: Boolean = false,
        setting: String? = null,
        count: ExerciseConventions.Count? = null,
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
            count,
            load,
        )

    fun exercise(id: String): StrengthExercise = ExerciseCatalog.definition(id)!!.exercise()

    fun session(
        id: String,
        day: LocalDate,
        rpe: Double?,
        vararg blocks: Pair<StrengthExercise, List<StrengthSession.SetEntry>>,
    ) =
        StrengthSession(
            id,
            day.atTime(18, 0).toInstant(utc),
            utc,
            Duration.ofMinutes(60),
            rpe,
            null,
            blocks.map { (exercise, sets) -> StrengthSession.ExerciseSets(exercise, sets) },
        )

    /** [count] working sets of [reps] at [kg] for a catalogue exercise. */
    fun sets(
        exerciseId: String,
        count: Int,
        reps: Int,
        kg: Double,
        rpe: Double? = null,
        load: ExerciseConventions.Load? = null,
    ): Pair<StrengthExercise, List<StrengthSession.SetEntry>> =
        exercise(exerciseId) to
            (1..count).map { set("$exerciseId-$it", reps, kg, rpe, load = load) }

    /** [count] timed working sets of [seconds] for a duration exercise. */
    fun timed(exerciseId: String, count: Int, seconds: Long, kg: Double = 0.0) =
        exercise(exerciseId) to (1..count).map { set("$exerciseId-$it", 0, kg, seconds = seconds) }

    fun planned(vararg slots: Pair<String, Int>) =
        GymWorkoutDefinition(
            "planned",
            1,
            Instant.ofEpochSecond(0),
            "Planned",
            slots.mapIndexed { index, (id, sets) ->
                GymWorkoutDefinition.Slot(
                    "slot-$index",
                    exercise(id),
                    GymWorkoutDefinition.Target(sets, 8, 10, null, null, null, 90, null),
                    null,
                )
            },
        )
}
