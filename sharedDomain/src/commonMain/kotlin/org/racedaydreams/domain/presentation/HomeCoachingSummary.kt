package org.racedaydreams.domain.presentation

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.coaching.*

/** Reuses weekly evidence; no competing readiness score. Raw constructor aliases are retained. */
data class HomeCoachingSummary(
    private val title: String?,
    private val observations: List<String>?,
    private val recommendation: String?,
) {
    fun title(): String? = title

    fun observations(): List<String>? = observations

    fun recommendation(): String? = recommendation

    override fun toString(): String =
        "HomeCoachingSummary[title=$title, observations=$observations, recommendation=$recommendation]"

    companion object {
        @JvmStatic
        @kotlin.jvm.JvmOverloads
        fun from(
            review: WeeklyCoaching.Review?,
            decided: Boolean = false,
            /** UX-02: last week's recorded training in words, or null when there was none. */
            lastWeek: String? = null,
        ): HomeCoachingSummary {
            if (review == null && lastWeek != null)
                return HomeCoachingSummary(
                    "Training without a running plan",
                    Immutable.list("Last week: $lastWeek."),
                    null,
                )
            if (review == null)
                return HomeCoachingSummary(
                    "Still learning your training",
                    Immutable.list("Record training and review your running baseline."),
                    "Keep recording your training",
                )
            val attention =
                review.channels().any { it.state() == WeeklyCoaching.State.NEEDS_ATTENTION }
            val known =
                review.channels().any { it.state() != WeeklyCoaching.State.INSUFFICIENT_EVIDENCE }
            val notes =
                mutableListOf(
                    if (review.planned() > 0)
                        "${review.completed()} / ${review.planned()} planned runs completed"
                    else if (lastWeek != null) "You did $lastWeek."
                    else "Nothing was recorded last week."
                )
            for (c in review.channels()) if (
                c.state() != WeeklyCoaching.State.INSUFFICIENT_EVIDENCE && notes.size < 4
            )
                notes.add("${c.name()}: ${c.state()!!.name.lowercase().replace('_', ' ')}")
            return HomeCoachingSummary(
                if (review.recommendation()?.startsWith("No adjustment required") == false)
                    if (decided) "Review completed" else "An adjustment is suggested"
                else if (attention) "Worth a look"
                else if (review.planned() == 0) "No runs were planned last week"
                else if (known) "Training is on track" else "Still learning your training",
                Immutable.copyList(notes),
                review.recommendation(),
            )
        }
    }
}
