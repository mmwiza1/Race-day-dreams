package org.racedaydreams.domain.hyrox

import org.racedaydreams.domain.coaching.PostRaceRecovery
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.time.*

/** 0.35: the taper in words, and the way back after a race. Windows are product judgement. */
object HyroxTaper {
    /** Easier days before the race: by priority, preparation and experience (19A §7). */
    fun days(weeks: Long, beginner: Boolean, priority: RacePriority): Long =
        when (priority) {
            RacePriority.A -> if (weeks >= 12 && !beginner) 14 else 7
            RacePriority.B -> 4
            RacePriority.C -> 2
        }

    /** What a taper keeps and drops, for someone with this [race] and recent training. */
    fun advice(
        race: SeasonRace,
        days: Long,
        /** HYROX workouts in the last four weeks. */
        recentStations: Int,
        weeklyKm: Double?,
        strengthGoal: Boolean,
        nextRace: SeasonRace? = null,
    ): List<String> = buildList {
        add(
            when (race.priority) {
                RacePriority.A ->
                    "The last $days days have about half the station and strength work. Some short race effort stays, so nothing feels strange on the day."
                RacePriority.B ->
                    "Only the last $days days are easier, so your main goal keeps its training."
                RacePriority.C ->
                    "Only the last $days days are easier. This race is part of training."
            }
        )
        if (recentStations < 3 && (weeklyKm ?: 0.0) < 10)
            add(
                "You trained little lately, so there is not much tiredness to lose. Stay active and get used to the stations; do not catch up now."
            )
        add("No hard station work in the last 4 days. Easy running and movement are fine.")
        add(
            if (strengthGoal)
                "Your goal lifts stay at their weight with at most two sets each. A week or two like this costs no strength; new bests wait until after the race."
            else "Strength stays in the plan with at most two sets of each exercise."
        )
        if (nextRace != null)
            add("${nextRace.title} follows on ${nextRace.date}, so freshness now helps both races.")
    }
}

object HyroxRecovery {
    enum class Stage(val label: String) {
        EASY("Easy days"),
        RETURN("Coming back"),
        DONE("Back to normal training"),
    }

    data class Guide(
        val race: SeasonRace,
        val stage: Stage,
        val daysSince: Long,
        val easyUntil: LocalDate,
        val noHardUntil: LocalDate,
        val steps: List<String>,
    )

    fun window(race: SeasonRace): PostRaceRecovery.Window =
        PostRaceRecovery.window(
            PostRaceRecovery.CompletedRace(race.date, race.distance, race.effort)
        ) ?: PostRaceRecovery.Window(0, 0, 0.0, 0.0)

    /** The way back after the latest finished HYROX race, for three weeks; otherwise null. */
    fun after(
        season: RaceSeason,
        today: LocalDate,
        tired: Boolean,
        strengthGoals: List<String> = emptyList(),
    ): Guide? {
        val race =
            season.races.lastOrNull {
                it.isHyrox &&
                    it.state == RaceState.COMPLETED &&
                    today.toEpochDay() - it.date.toEpochDay() in 0..21
            } ?: return null
        val since = today.toEpochDay() - race.date.toEpochDay()
        val window = window(race)
        val stage =
            when {
                since <= window.easyOnlyDays -> Stage.EASY
                since <= window.noHardDays || tired -> Stage.RETURN
                else -> Stage.DONE
            }
        val steps = buildList {
            when (stage) {
                Stage.EASY -> {
                    add("Rest, walk or run easily if you feel like it. No station work yet.")
                    add("Light strength is fine when nothing hurts: at most two sets each.")
                }
                Stage.RETURN -> {
                    add("Start with easy runs and one short station practice.")
                    add("Bring back one thing at a time: distance, then stations, then hard work.")
                    if (tired && since > window.noHardDays)
                        add(
                            "The usual days are over, but you say you are not fresh. Take the time you need."
                        )
                }
                Stage.DONE ->
                    add(
                        "Start a little below where you were. Hard training is possible again, not required."
                    )
            }
            if (race.effort == RaceEffort.VERY_HARD && stage != Stage.DONE)
                add("You said the race was harder than expected, so these days are longer.")
            if (race.effort == RaceEffort.UNKNOWN && stage != Stage.DONE)
                add("Tell the app how hard the race was, so these days fit you better.")
            if (stage != Stage.DONE)
                add(
                    "No study has established how long recovery from a HYROX takes. Pain, or tiredness that does not ease, is a reason to wait or to ask a professional."
                )
            if (strengthGoals.isNotEmpty())
                add(
                    if (stage == Stage.EASY)
                        "${HyroxFeasibility.list(strengthGoals)} waits a few days."
                    else
                        "${HyroxFeasibility.list(strengthGoals)} can go on. Begin with a weight that feels easy."
                )
            season.next(today)?.let {
                val days = it.date.toEpochDay() - today.toEpochDay()
                add("${it.title} is in $days ${if (days == 1L) "day" else "days"}.")
            }
        }
        return Guide(
            race,
            stage,
            since,
            race.date.plusDays(window.easyOnlyDays.toLong()),
            race.date.plusDays(window.noHardDays.toLong()),
            steps,
        )
    }
}
