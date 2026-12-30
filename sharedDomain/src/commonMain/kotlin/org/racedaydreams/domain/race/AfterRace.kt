package org.racedaydreams.domain.race

import org.racedaydreams.domain.RaceDistance
import org.racedaydreams.domain.coaching.PostRaceRecovery
import org.racedaydreams.domain.time.LocalDate

/**
 * 0.40 (C1-04): the programme ends with the last race, so what comes next is the athlete's to
 * choose. This only says when to ask; nothing here plans or changes training.
 */
data class AfterRace(
    val race: SeasonRace,
    /** Last day of the easy-only days after it; null when they are over. */
    val easyUntil: LocalDate?,
) {
    enum class Choice(val label: String, val detail: String) {
        RECOVER("Recover first", "Nothing is planned. Come back to this when you feel ready."),
        MAINTAIN(
            "Keep my running where it is",
            "Easy running on your usual days, at about your current weekly distance.",
        ),
        FITNESS(
            "Keep getting fitter",
            "Easy running that grows gently, without a race to aim for.",
        ),
        NEW_RACE("Choose a new race or goal", "A programme that builds up to it."),
    }

    companion object {
        /**
         * Null while a race is still ahead, before any race, and once another goal is chosen
         * ([goal] is the saved goal's distance).
         */
        fun of(season: RaceSeason, goal: RaceDistance?, today: LocalDate): AfterRace? {
            if (goal == null || goal == RaceDistance.GENERAL_FITNESS) return null
            if (season.next(today) != null) return null
            val last =
                season.races.lastOrNull {
                    (it.state == RaceState.COMPLETED || it.isUnresolved(today)) &&
                        it.date.toEpochDay() < today.toEpochDay()
                } ?: return null
            val window =
                PostRaceRecovery.window(
                    PostRaceRecovery.CompletedRace(last.date, last.distance, last.effort)
                )
            val until = window?.let { last.date.plusDays(it.easyOnlyDays.toLong()) }
            return AfterRace(last, until?.takeIf { it.toEpochDay() >= today.toEpochDay() })
        }
    }
}
