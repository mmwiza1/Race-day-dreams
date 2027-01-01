package org.racedaydreams.coach.journeys

import kotlin.math.roundToLong
import org.racedaydreams.domain.journeys.*
import org.racedaydreams.domain.support.DreamCourses

/** The words and numbers of journeys, apart from the screens so that they can be tested. */
object JourneyText {
    private const val MILE = 1609.344

    /** Two decimals, and never "0.00" for a distance that is still there. */
    fun distance(metres: Double, imperial: Boolean): String {
        val unit = if (imperial) MILE else 1000.0
        val hundredths = (metres / unit * 100).roundToLong()
        val name = if (imperial) "mi" else "km"
        if (hundredths == 0L && metres > 0) return "less than 0.01 $name"
        return "${hundredths / 100}.${(hundredths % 100).toString().padStart(2, '0')} $name"
    }

    /** One decimal, for places on the map that are approximate anyway. */
    fun about(metres: Double, imperial: Boolean): String {
        val tenths = (metres / (if (imperial) MILE else 1000.0) * 10).roundToLong()
        return "${tenths / 10}.${tenths % 10} ${if (imperial) "mi" else "km"}"
    }

    fun course(imperial: Boolean): String = if (imperial) "26.22 mi" else "42.195 km"

    fun progress(value: JourneyProgress, imperial: Boolean): String =
        if (value.covered) "${course(imperial)} · 100%"
        else "${distance(value.metres, imperial)} of ${course(imperial)} · ${value.percent}%"

    fun next(value: JourneyProgress, imperial: Boolean): String? =
        when {
            value.covered -> null
            value.next == null -> "Next: the finish, in ${distance(value.remaining, imperial)}"
            else ->
                "Next: ${value.next!!.label}, in ${distance(value.next!!.metres - value.metres, imperial)}"
        }

    /** The whole map in words, for a screen reader and for anyone who cannot use the picture. */
    fun map(course: DreamCourses.Course, from: Double, to: Double, imperial: Boolean): String {
        val drawn =
            "Map of the ${course.name}, north at the top. It runs from S, ${course.start}, to F, ${course.finish}. "
        val done =
            when {
                to <= 0 -> "Nothing is covered yet; the whole course is a dashed line. "
                to >= DreamCourses.METRES && from <= 0 ->
                    "The whole course is covered, a thick solid line. "
                from <= 0 ->
                    "The thick solid line is covered, up to ${distance(to, imperial)}, where the ring is. The dashed line remains. "
                else ->
                    "This run is the thick solid line, from ${distance(from, imperial)} to ${distance(to, imperial)}. "
            }
        return drawn + done + "This is a virtual position, not where you ran."
    }

    fun share(share: JourneyShare, imperial: Boolean): String =
        if (share.rest < 1) distance(share.metres, imperial)
        else "${distance(share.metres, imperial)} of ${distance(share.run.metres, imperial)}"

    fun rest(share: JourneyShare, course: String, imperial: Boolean): String? =
        if (share.rest < 1) null
        else
            "Your run was ${distance(share.run.metres, imperial)}, and its distance stays as it is. ${distance(share.rest, imperial)} did not count for $course."

    fun offered(run: org.racedaydreams.storage.SqliteDreamJourneys.Available, imperial: Boolean) =
        when {
            run.usedBy.isEmpty() -> distance(run.run.metres, imperial)
            run.left < 1 ->
                "${distance(run.run.metres, imperial)}, all used by ${run.usedBy.joinToString(" and ")}"
            else ->
                "${distance(run.left, imperial)} left of ${distance(run.run.metres, imperial)}; the rest is used by ${run.usedBy.joinToString(" and ")}"
        }
}
