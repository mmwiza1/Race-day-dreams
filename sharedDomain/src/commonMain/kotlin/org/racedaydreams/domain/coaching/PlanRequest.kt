package org.racedaydreams.domain.coaching

import kotlin.jvm.JvmOverloads
import org.racedaydreams.domain.*
import org.racedaydreams.domain.baseline.RunnerBaseline
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.time.*

/**
 * Retained prescription/response snapshot; actual activity and explicit choices remain separate.
 */
data class PlanRequest
@JvmOverloads
constructor(
    private val profile: UserProfile?,
    private val baseline: RunnerBaseline?,
    private val startDate: LocalDate?,
    private var unavailableDates: Set<LocalDate>?,
    private var strengthSessions: List<StrengthSession>?,
    private val maximumMinutes: Int? = null,
    private val distribution: String? = "BALANCED",
    /**
     * Part 3: the longest recorded run (known distance) in the 30 days before the plan starts, or
     * null when none is known. Long runs grow from this rather than an older longest run.
     */
    private val recentLongestKm: Double? = null,
    /** PA26-025: a race completed shortly before the plan starts; recovery comes first. */
    private val completedRace: PostRaceRecovery.CompletedRace? = null,
    /**
     * 0.30: whole weeks of the same season's programme before this block, or null for a programme
     * that starts from the runner's own evidence. The baseline is then a cautious projection.
     */
    private val seasonWeeks: Int? = null,
    /** 0.42: missed runs now and then, or null when nothing special is known about them. */
    private val followThrough: RunFollowThrough? = null,
) {

    init {
        require(
            (maximumMinutes == null || maximumMinutes in 15..360) &&
                distribution in listOf("FEWER_LONGER", "BALANCED", "MORE_SHORTER")
        ) {
            "Check session time and distribution preference"
        }
        if (profile == null || baseline == null || startDate == null) throw NullPointerException()
        unavailableDates = Immutable.copySet(unavailableDates ?: throw NullPointerException())
        strengthSessions = Immutable.copyList(strengthSessions ?: throw NullPointerException())
    }

    fun profile(): UserProfile = profile!!

    fun baseline(): RunnerBaseline = baseline!!

    fun startDate(): LocalDate = startDate!!

    fun unavailableDates(): Set<LocalDate> = unavailableDates!!

    fun strengthSessions(): List<StrengthSession> = strengthSessions!!

    fun maximumMinutes(): Int? = maximumMinutes

    fun distribution(): String = distribution!!

    fun recentLongestKm(): Double? = recentLongestKm

    fun completedRace(): PostRaceRecovery.CompletedRace? = completedRace

    fun seasonWeeks(): Int? = seasonWeeks

    fun followThrough(): RunFollowThrough? = followThrough

    companion object {
        /**
         * The longest counted run with a known distance in the 30 days before [start] (reconciled
         * duplicates once; partial and time-only recordings have no distance), or null.
         */
        @kotlin.jvm.JvmStatic
        fun recentLongestKm(
            activities: List<org.racedaydreams.domain.activity.ActivityRecord>,
            start: LocalDate,
        ): Double? {
            val from = start.minusDays(30).toEpochDay()
            return org.racedaydreams.domain.activity.PhysicalRunSessions.counted(activities)
                .filter {
                    val day =
                        CalendarDates.atOffset(
                                it.start(),
                                it.startOffset() ?: Offsets.ofTotalSeconds(0),
                            )
                            .toEpochDay()
                    day >= from &&
                        day < start.toEpochDay() &&
                        org.racedaydreams.domain.activity.RecordingEvidence.countsDistance(it)
                }
                .mapNotNull { it.distanceMetres()?.div(1000) }
                .maxOrNull()
        }
    }

    override fun toString(): String =
        "PlanRequest[profile=$profile, baseline=$baseline, startDate=$startDate, unavailableDates=$unavailableDates, strengthSessions=$strengthSessions, maximumMinutes=$maximumMinutes, distribution=$distribution, recentLongestKm=$recentLongestKm]"
}
