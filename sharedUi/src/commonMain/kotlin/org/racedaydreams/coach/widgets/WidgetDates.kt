package org.racedaydreams.coach.widgets

import org.racedaydreams.domain.time.CalendarDates

/** Short dates without the year, in the form the rest of the app uses. */
object WidgetDates {
    private val MONTHS = "Jan Feb Mar Apr May Jun Jul Aug Sep Oct Nov Dec".split(' ')

    fun weekday(day: Long): String =
        CalendarDates.ofEpochDay(day).getDayOfWeek().name.lowercase().take(3).replaceFirstChar {
            it.uppercase()
        }

    fun dayMonth(day: Long): String =
        CalendarDates.ofEpochDay(day).let {
            "${it.getDayOfMonth()} ${MONTHS[it.getMonthValue() - 1]}"
        }

    /** "Fri 25 Dec". */
    fun text(day: Long): String = "${weekday(day)} ${dayMonth(day)}"
}
