package org.racedaydreams.domain.coaching

import org.racedaydreams.domain.strength.StrengthAnalytics
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.DayOfWeek
import org.racedaydreams.domain.time.LocalDate

/**
 * Part 3: what the runner's own recent strength logs say about their gym weekdays.
 *
 * Gym attendance is not the same as demanding lower-body training. Only logged sessions are
 * evidence (`StrengthAnalytics.context`: three or more hard lower-body working sets). Over the four
 * weeks before the plan starts:
 * - a weekday with two or more hard lower-body sessions is a **lower-body day**: future weeks treat
 *   it like a logged one (long runs and sessions are kept off it and the day after where possible,
 *   and a session the day after is a shorter threshold session);
 * - a chosen gym weekday with logs but none of them hard lower-body work is a **light day**
 *   (upper-body, core or moderate legs): it carries no placement cost at all;
 * - a chosen gym weekday without logs stays unknown: a small placement preference only.
 *
 * No fatigue score is calculated, and gym training is never counted as running conditioning.
 */
internal class GymPattern(val lowerBodyDays: Set<DayOfWeek>, val lightDays: Set<DayOfWeek>) {
    companion object {
        fun from(
            sessions: List<StrengthSession>,
            start: LocalDate,
            gymDays: Set<DayOfWeek>,
        ): GymPattern {
            val from = start.minusDays(28).toEpochDay()
            val recent =
                // 0.42: without exercises a day cannot be called heavy or light.
                sessions
                    .filter { it.exercises().isNotEmpty() }
                    .filter {
                        val day = CalendarDates.atOffset(it.startedAt(), it.offset()).toEpochDay()
                        day >= from && day < start.toEpochDay()
                    }
            val byDay =
                recent.groupBy {
                    CalendarDates.atOffset(it.startedAt(), it.offset()).getDayOfWeek()
                }
            val lower = mutableSetOf<DayOfWeek>()
            val light = mutableSetOf<DayOfWeek>()
            for ((day, logs) in byDay) {
                val hard =
                    logs.count {
                        StrengthAnalytics.context(it).lowerBody() ==
                            StrengthAnalytics.Involvement.HIGH
                    }
                if (hard >= 2) lower += day else if (hard == 0 && day in gymDays) light += day
            }
            return GymPattern(lower, light)
        }
    }
}
