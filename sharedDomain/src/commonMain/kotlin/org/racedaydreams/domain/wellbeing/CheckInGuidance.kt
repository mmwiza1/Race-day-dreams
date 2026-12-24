package org.racedaydreams.domain.wellbeing

import org.racedaydreams.domain.*
import org.racedaydreams.domain.coaching.Immutable
import org.racedaydreams.domain.health.RecoveryCoaching
import org.racedaydreams.domain.recovery.HybridCoordination.Demand
import org.racedaydreams.domain.recovery.HybridCoordination.Session
import org.racedaydreams.domain.recovery.HybridCoordination.Sport
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment.Option

/**
 * UX26-031: what someone may choose after saying how they feel. It covers today, and tomorrow for
 * anything more than mild tiredness, never the wider plan. It diagnoses nothing, suggests no
 * catch-up training and changes nothing until a choice is accepted. Product policy, deliberately
 * cautious; self-report is a useful signal, and the exact steps are coaching convention.
 */
object CheckInGuidance {
    data class Proposal(val session: Session, val options: List<Option>)

    data class Guidance(
        val headline: String,
        val message: String,
        /** Shown whenever rest or medical help matters more than training. */
        val medical: String?,
        val proposals: List<Proposal>,
    )

    /** [lasting]: health readings agree, so someone a bit tired may also ease tomorrow (0.32). */
    fun review(
        checkIn: CheckIn,
        planned: List<Session>,
        today: LocalDate,
        lasting: Boolean = false,
    ): Guidance {
        val days = if (checkIn.feeling == Feeling.MILD && !lasting) 0L else 1L
        val near =
            planned
                .filter {
                    !it.done && !it.race && it.date.toEpochDay() - today.toEpochDay() in 0..days
                }
                .sortedBy { it.date.toEpochDay() }
        val proposals =
            when (checkIn.feeling) {
                Feeling.GOOD -> emptyList()
                Feeling.MILD ->
                    near
                        .filter { s -> s.demanding && affected(s, checkIn.factors) }
                        .map { Proposal(it, lighter(it)) }
                Feeling.SIGNIFICANT -> near.map { Proposal(it, lighter(it) + Option.REST) }
                Feeling.UNWELL,
                Feeling.PAIN -> near.map { Proposal(it, listOf(Option.REST)) }
            }
        val race = planned.any { it.race && it.date.toEpochDay() - today.toEpochDay() in 0..days }
        val base =
            when (checkIn.feeling) {
                Feeling.GOOD -> "Good to hear" to "Carry on as planned."
                Feeling.MILD ->
                    "Normal training tiredness" to
                        if (proposals.isEmpty())
                            "Nothing planned ${if (lasting) "today or tomorrow" else "today"} needs changing. Go by feel and stop early if you need to."
                        else if (lasting)
                            "You can carry on as planned or make the next two days easier. Both are fine."
                        else "You can carry on as planned or make today easier. Both are fine."
                Feeling.SIGNIFICANT ->
                    "Take it easier for a day or two" to
                        "Easier training or rest now will not undo your progress. Nothing needs to be made up later."
                Feeling.UNWELL ->
                    "Rest until you feel better" to
                        "Leave out training while you are unwell. Start again gently, and do not make up what you missed."
                Feeling.PAIN ->
                    "Do not train through pain" to
                        "Leave out anything that hurts. This app cannot tell you what is wrong."
            }
        return Guidance(
            base.first,
            base.second +
                if (race && checkIn.feeling != Feeling.GOOD)
                    " Your race is close: the app will not change it. Decide on the day, and it is fine not to start."
                else "",
            when (checkIn.feeling) {
                Feeling.UNWELL ->
                    "Get medical advice if you have a fever, chest pain, trouble breathing or an irregular heartbeat, or if you are not improving. For severe symptoms, get urgent help."
                Feeling.PAIN ->
                    "See a doctor or physiotherapist if the pain is sharp, swollen, getting worse, changes how you walk, or lasts more than a few days."
                Feeling.SIGNIFICANT ->
                    "If you stay this tired for two weeks or more, talk to a doctor."
                else -> null
            },
            proposals,
        )
    }

    private fun affected(s: Session, factors: Set<FeelingFactor>): Boolean {
        if (factors.isEmpty()) return true
        return factors.any {
            when (it) {
                FeelingFactor.HEAVY_LEGS -> Demand.LOWER_BODY in s.demands
                FeelingFactor.UPPER_BODY -> Demand.UPPER_BODY in s.demands
                FeelingFactor.GRIP -> Demand.GRIP in s.demands
                FeelingFactor.SLEEP,
                FeelingFactor.GENERAL,
                FeelingFactor.OTHER -> true
            }
        }
    }

    private fun lighter(s: Session): List<Option> =
        when (s.sport) {
            // A structured run becomes easy; easy and long runs are already easy, so shorten them.
            Sport.RUN ->
                if (Demand.HIGH_INTENSITY in s.demands) listOf(Option.EASY_INSTEAD)
                else listOf(Option.SHORTER)
            Sport.STRENGTH -> listOf(Option.FEWER_SETS)
            Sport.CLIMB -> listOf(Option.LIGHTER)
        }

    /** What a lighter choice could look like, before anyone has answered (0.32). Races never. */
    fun preview(planned: List<Session>, today: LocalDate): List<Proposal> =
        planned
            .filter {
                !it.done &&
                    !it.race &&
                    it.demanding &&
                    it.date.toEpochDay() - today.toEpochDay() in 0..1L
            }
            .sortedBy { it.date.toEpochDay() }
            .map { Proposal(it, lighter(it)) }

    const val NOTE = "Changed after your check-in."

    /** The run with [option] applied; null means it is left out. Goal races are never changed. */
    fun apply(run: PlannedWorkout, option: Option): PlannedWorkout? {
        require(run.category() != WorkoutCategory.RACE) { "Your race is not changed here." }
        return when (option) {
            Option.EASY_INSTEAD -> RecoveryCoaching.easyAlternative(run, NOTE)
            Option.SHORTER -> {
                // About two thirds, rounded down to half a kilometre or five minutes.
                val km = run.distanceKm()?.let { maxOf(1.0, kotlin.math.floor(it * 2 / 3 * 2) / 2) }
                val time =
                    run.duration()?.let {
                        Durations.ofSeconds(maxOf(600L, it.getSeconds() * 2 / 3 / 300 * 300))
                    }
                PlannedWorkout(
                    run.id(),
                    run.date(),
                    run.category(),
                    km,
                    time,
                    Immutable.list(
                        WorkoutSegment(
                            WorkoutSegment.Kind.RUN,
                            km,
                            time,
                            null,
                            null,
                            null,
                            3.0,
                            "Easy effort. Stop sooner if you need to. Nothing to make up later.",
                        )
                    ),
                    "$NOTE Shorter version.",
                )
            }
            Option.REST -> null
            Option.LIGHTER,
            Option.FEWER_SETS -> throw IllegalArgumentException("Choose an option for a run.")
        }
    }

    /** The newest answer while it still counts; an expired one does not mean "recovered". */
    fun current(checkIns: List<CheckIn>, today: LocalDate): CheckIn? =
        checkIns.maxByOrNull { it.at }?.takeIf { it.isCurrent(today) }

    /**
     * The runner's last word was that they are unwell or in pain. Time alone never ends this; a new
     * answer, a reported return on a later day or a run recorded since does.
     */
    fun stillUnwell(
        checkIns: List<CheckIn>,
        today: LocalDate,
        returned: LocalDate?,
        lastRun: LocalDate?,
    ): Boolean {
        val last = checkIns.maxByOrNull { it.at } ?: return false
        if (last.feeling != Feeling.UNWELL && last.feeling != Feeling.PAIN) return false
        if (last.isCurrent(today)) return true
        return listOfNotNull(returned, lastRun).none {
            it.toEpochDay() > last.date.toEpochDay() && it.toEpochDay() <= today.toEpochDay()
        }
    }

    /** A low answer that ran out in the last week: worth asking again, once, quietly. */
    fun worthAsking(checkIns: List<CheckIn>, today: LocalDate): CheckIn? =
        checkIns
            .maxByOrNull { it.at }
            ?.takeIf {
                it.feeling in setOf(Feeling.SIGNIFICANT, Feeling.UNWELL, Feeling.PAIN) &&
                    !it.isCurrent(today) &&
                    today.toEpochDay() - it.date.toEpochDay() in 0..7
            }
}
