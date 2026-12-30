package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.time.DayOfWeek

/** What 0.40 could not be asked for. Kept apart, so ClosedLoop041 itself also runs on 0.40. */
internal object Wishes041 {
    val bands = setOf(Equipment.LONG_BAND)

    fun apply(s: StrengthProgramme.Settings, wish: String?): StrengthProgramme.Settings =
        when (wish) {
            "minutes" ->
                with(s, TrainingWeek(mapOf(DayOfWeek.WEDNESDAY to TrainingDay(minutes = 20))))
            "places" ->
                with(
                    s,
                    TrainingWeek(
                        mapOf(
                            DayOfWeek.SATURDAY to
                                TrainingDay(equipment = setOf(Equipment.PULL_UP_BAR) + bands)
                        )
                    ),
                )
            "chest and arms" ->
                with(
                    s,
                    TrainingWeek(favour = setOf(BodyArea.CHEST, BodyArea.BICEPS, BodyArea.TRICEPS)),
                )
            "formats" ->
                with(s, TrainingWeek(formats = setOf(WorkoutFormat.AMRAP, WorkoutFormat.EMOM)))
            else -> s
        }

    fun finish(p: StrengthProgramme, inputs: ConditioningProgramme.Inputs): StrengthProgramme =
        if (p.settings().week() == null) p else ConditioningProgramme.formats(p, inputs).programme

    private fun with(s: StrengthProgramme.Settings, week: TrainingWeek) = s.copy(week = week)
}
