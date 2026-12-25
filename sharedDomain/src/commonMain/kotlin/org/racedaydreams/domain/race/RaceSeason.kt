package org.racedaydreams.domain.race

import org.racedaydreams.domain.RaceDistance
import org.racedaydreams.domain.RaceGoal
import org.racedaydreams.domain.hyrox.HyroxRace
import org.racedaydreams.domain.time.LocalDate

/**
 * 0.30 (PA26-007): how much a race matters to the runner. It decides what the training protects,
 * never whether the runner may race. Coaching convention.
 */
enum class RacePriority(val label: String, val explanation: String) {
    A("A · Main goal", "Your programme builds towards it, with a full taper when there is time."),
    B(
        "B · Important",
        "A few easier days before it. Your main goal's training continues around it.",
    ),
    C("C · Training race", "Run as part of training, with only a light easing beforehand."),
}

/** A race never completes itself: a passed date without a result stays [UPCOMING] (unresolved). */
enum class RaceState(val label: String) {
    UPCOMING("Upcoming"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
    MISSED("Not run"),
}

/** How hard the runner says the race was. [UNKNOWN] keeps the standard recovery. */
enum class RaceEffort(val label: String) {
    UNKNOWN("Not sure"),
    EASY("Easy, like training"),
    HARD("Hard, close to my best"),
    VERY_HARD("Harder than expected"),
}

/** One race in the season, identified by [id] and never by its name, date or distance. */
data class SeasonRace(
    val id: String,
    val goal: RaceGoal,
    val priority: RacePriority = RacePriority.A,
    val state: RaceState = RaceState.UPCOMING,
    val activityId: String? = null,
    val effort: RaceEffort = RaceEffort.UNKNOWN,
    /** 0.35: division, rules, preparation and result of a HYROX race; null for a running race. */
    val hyrox: HyroxRace? = null,
) {
    init {
        require((goal.distance() == RaceDistance.HYROX) == (hyrox != null)) {
            "Only a HYROX race has a division, and it always needs one."
        }
        require(id.isNotBlank() && id.length <= 200) { "Check the race." }
        require(goal.raceDate() != null && goal.distance() != RaceDistance.GENERAL_FITNESS) {
            "Choose a race distance and date."
        }
        require(
            state == RaceState.COMPLETED || activityId == null && effort == RaceEffort.UNKNOWN
        ) {
            "Only a completed race has a result."
        }
        require(state == RaceState.COMPLETED || hyrox?.result == null) {
            "Only a completed race has a result."
        }
    }

    val date: LocalDate
        get() = goal.raceDate()!!

    val distance: RaceDistance
        get() = goal.distance()

    /** Changes the goal; HYROX details stay only while it is still a HYROX race. */
    fun withGoal(goal: RaceGoal): SeasonRace =
        copy(goal = goal, hyrox = hyrox.takeIf { goal.distance() == RaceDistance.HYROX })

    /** The runner's name for it, or the distance. */
    val title: String
        get() = goal.raceName().ifEmpty { distance.label() }

    fun isAhead(today: LocalDate): Boolean =
        state == RaceState.UPCOMING && date.toEpochDay() >= today.toEpochDay()

    /** The date has passed and the runner has not said what happened. */
    fun isUnresolved(today: LocalDate): Boolean =
        state == RaceState.UPCOMING && date.toEpochDay() < today.toEpochDay()
}

/** All of the runner's races, oldest first. Changing one never changes another. */
class RaceSeason(races: List<SeasonRace>) {
    val races: List<SeasonRace> = races.sortedWith(compareBy({ it.date.toEpochDay() }, { it.id }))

    fun ahead(today: LocalDate): List<SeasonRace> = races.filter { it.isAhead(today) }

    fun unresolved(today: LocalDate): List<SeasonRace> = races.filter { it.isUnresolved(today) }

    fun next(today: LocalDate): SeasonRace? = ahead(today).firstOrNull()

    /** The runner's main goal: the earliest race of the highest priority still ahead. */
    fun primary(today: LocalDate): SeasonRace? =
        ahead(today).minWithOrNull(compareBy({ it.priority.ordinal }, { it.date.toEpochDay() }))

    fun on(date: LocalDate): SeasonRace? =
        races.firstOrNull { it.date == date && it.state != RaceState.CANCELLED }

    /** One race a day; cancelled races do not hold their date. */
    fun requireFreeDate(race: SeasonRace) =
        require(
            race.state == RaceState.CANCELLED ||
                races.none {
                    it.id != race.id && it.date == race.date && it.state != RaceState.CANCELLED
                }
        ) {
            "You already have a race on this date."
        }

    companion object {
        val EMPTY = RaceSeason(emptyList())
    }
}
