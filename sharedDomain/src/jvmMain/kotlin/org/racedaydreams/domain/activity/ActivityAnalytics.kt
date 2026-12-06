package org.racedaydreams.domain.activity

import java.time.LocalDate
import java.time.ZoneId

/**
 * Original Java-callable API. Only platform timezone projection remains outside the common core.
 */
object ActivityAnalytics {
    @JvmStatic
    fun weekly(
        activities: List<ActivityRecord>,
        today: LocalDate,
        displayZone: ZoneId?,
        weeks: Int,
    ): List<RecordedWeek> =
        RecordedWeekAggregation.weeklyCounted(
            PhysicalRunSessions.counted(activities),
            today,
            weeks,
        ) {
            it.start().atZone(displayZone).toLocalDate()
        }
}
