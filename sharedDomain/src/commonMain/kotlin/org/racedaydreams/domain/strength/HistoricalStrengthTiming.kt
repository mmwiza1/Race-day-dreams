package org.racedaydreams.domain.strength

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.Duration
import org.racedaydreams.domain.time.Durations
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.Instants
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.time.LocalZone
import org.racedaydreams.domain.time.ZoneOffset

/**
 * When a past strength workout entered after the fact took place (0.24 Part 7D, shared so iOS logs
 * and edits past workouts with the same rules as Android's form).
 * - A blank duration is stored as unrecorded; an unchanged duration keeps its exact value.
 * - Editing without changing the day keeps the original start.
 * - Today starts no later than now minus the duration; an earlier day starts at local noon.
 */
object HistoricalStrengthTiming {
    data class Timing(val start: Instant, val offset: ZoneOffset, val duration: Duration)

    @JvmStatic
    fun resolve(
        date: LocalDate,
        minutes: String,
        editing: StrengthSession?,
        now: Instant,
        zone: LocalZone,
    ): Timing {
        val today = CalendarDates.atOffset(now, zone.offsetAt(now))
        require(date.toEpochDay() <= today.toEpochDay()) {
            "Choose today or an earlier session date."
        }
        val previous = editing?.duration()?.takeIf { editing.hasRecordedDuration() }
        val duration =
            when {
                minutes.isBlank() -> StrengthSession.UNRECORDED_DURATION
                previous != null && (previous.getSeconds() / 60).toString() == minutes.trim() ->
                    previous
                else -> {
                    val value =
                        minutes.trim().toLongOrNull()
                            ?: throw IllegalArgumentException(
                                "Enter the duration in whole minutes."
                            )
                    require(value in 1..720) { "Enter 1–720 minutes or leave duration blank." }
                    Durations.ofMinutes(value)
                }
            }
        val durationSeconds = duration.getSeconds()
        if (
            editing != null &&
                CalendarDates.atOffset(editing.startedAt(), editing.offset()).toEpochDay() ==
                    date.toEpochDay()
        ) {
            require(
                editing.startedAt().getEpochSecond() + durationSeconds <= now.getEpochSecond()
            ) {
                "The session duration must fit before now on the selected day."
            }
            return Timing(editing.startedAt(), editing.offset(), duration)
        }
        val start =
            if (date.toEpochDay() == today.toEpochDay())
                maxOf(localTime(date, 0, zone), now.getEpochSecond() - durationSeconds)
            else localTime(date, 12 * 3600L, zone)
        require(start + durationSeconds <= now.getEpochSecond()) {
            "The session duration must fit before now on the selected day."
        }
        val instant = Instants.ofEpochSecond(start)
        return Timing(instant, zone.offsetAt(instant), duration)
    }

    /** Epoch second of [secondOfDay] local time on [date] in [zone]. */
    private fun localTime(date: LocalDate, secondOfDay: Long, zone: LocalZone): Long {
        val local = date.toEpochDay() * 86_400 + secondOfDay
        val first = zone.offsetAt(Instants.ofEpochSecond(local)).getTotalSeconds()
        val second = zone.offsetAt(Instants.ofEpochSecond(local - first)).getTotalSeconds()
        return local - second
    }
}
