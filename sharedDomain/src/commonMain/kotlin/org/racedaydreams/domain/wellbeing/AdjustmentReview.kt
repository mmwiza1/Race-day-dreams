package org.racedaydreams.domain.wellbeing

import org.racedaydreams.domain.*
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.recovery.HybridCoordination.Demand
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment.Option
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment.Status

/**
 * An accepted change belongs to a day the runner wanted easier, not to one saved plan. When the
 * plan changes, this compares the choice with the session now on that day. It never moves the
 * choice to another day, never makes a session harder and never changes a race.
 */
object AdjustmentReview {
    sealed interface Outcome {
        data object Keep : Outcome

        /** Nothing to change now; [status] says why. */
        data class Rest(val status: Status) : Outcome

        /** Change [session] with [option], keeping it as the new original. */
        data class Apply(val session: PlannedWorkout, val option: Option, val status: Status) :
            Outcome
    }

    /**
     * [original] is the session the choice was made for and [planned] the one now on its day.
     * [rebuilt] is true when the whole programme was just made again.
     */
    fun run(
        choice: AcceptedAdjustment,
        original: PlannedWorkout?,
        planned: PlannedWorkout?,
        rebuilt: Boolean,
    ): Outcome {
        if (planned == null)
            return if (choice.option == Option.REST && !choice.status.dormant && !rebuilt)
                Outcome.Keep
            else Outcome.Rest(Status.NOT_PLANNED)
        if (planned.category() == WorkoutCategory.RACE) return Outcome.Rest(Status.RACE_DAY)
        val accepted =
            original
                ?.takeIf { it.category() != WorkoutCategory.RACE }
                ?.let { CheckInGuidance.apply(it, choice.option) }
        if (choice.option != Option.REST && planned == accepted && !choice.status.dormant)
            return Outcome.Keep
        val session = HybridCoordination.run(planned)
        val option =
            when {
                choice.option == Option.REST -> Option.REST
                Demand.HIGH_INTENSITY in session.demands -> Option.EASY_INSTEAD
                accepted != null && noLonger(planned, accepted) ->
                    return Outcome.Rest(Status.ALREADY_EASIER)
                choice.option == Option.SHORTER || session.demanding -> Option.SHORTER
                else -> return Outcome.Rest(Status.ALREADY_EASIER)
            }
        val same =
            original != null &&
                option == choice.option &&
                prescription(original) == prescription(planned)
        return Outcome.Apply(
            planned,
            option,
            if (same && !choice.status.dormant) choice.status else Status.REAPPLIED,
        )
    }

    /**
     * Harder training a rebuild placed on a day inside the easier days, where there was none
     * before. A session the runner already saw and left alone is not touched.
     */
    fun added(before: PlannedWorkout?, planned: PlannedWorkout, feeling: Feeling): Option? {
        if (planned.category() == WorkoutCategory.RACE) return null
        if (feeling == Feeling.UNWELL || feeling == Feeling.PAIN)
            return if (before == null) Option.REST else null
        val now = HybridCoordination.run(planned)
        if (!now.demanding || before != null && HybridCoordination.run(before).demanding)
            return null
        return if (Demand.HIGH_INTENSITY in now.demands) Option.EASY_INSTEAD else Option.SHORTER
    }

    /** The last of the days the runner is taking easier; null when nothing is being eased. */
    fun easierUntil(
        choices: List<AcceptedAdjustment>,
        checkIn: CheckIn?,
        today: LocalDate,
    ): LocalDate? {
        val last =
            choices.filter { it.isCurrent(today) }.maxByOrNull { it.targetDate.toEpochDay() }
                ?: return null
        val tomorrow = today.plusDays(1)
        val low =
            checkIn != null && checkIn.feeling != Feeling.GOOD && checkIn.feeling != Feeling.MILD
        return if (low && last.targetDate.toEpochDay() < tomorrow.toEpochDay()) tomorrow
        else last.targetDate
    }

    private fun prescription(w: PlannedWorkout) =
        listOf(w.category(), w.distanceKm(), w.duration(), w.segments())

    private fun noLonger(planned: PlannedWorkout, accepted: PlannedWorkout): Boolean {
        val km = planned.distanceKm()
        val limit = accepted.distanceKm()
        if (km != null && limit != null) return km <= limit
        val time = planned.duration()?.getSeconds()
        val longest = accepted.duration()?.getSeconds()
        return time != null && longest != null && time <= longest
    }
}
