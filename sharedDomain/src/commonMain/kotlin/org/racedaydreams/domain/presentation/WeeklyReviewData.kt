package org.racedaydreams.domain.presentation

import kotlin.jvm.JvmStatic
import org.racedaydreams.domain.coaching.*

/** Existing groups for disclosure; never changes coaching outcomes. Raw record aliases retained. */
data class WeeklyReviewData(
    private val positives: List<String>?,
    private val attention: List<String>?,
    private val recommendation: String?,
    private val noChange: Boolean,
) {
    fun positives(): List<String>? = positives

    fun attention(): List<String>? = attention

    fun recommendation(): String? = recommendation

    fun noChange(): Boolean = noChange

    /**
     * PA26-029: one interpretation for the headline and the recommendation. An adjustment is named
     * only when one is actually recommended; items worth noticing without a change say so.
     */
    fun headline(completed: Int, decided: Boolean = false, planned: Int = completed): String =
        when {
            decided && !noChange() -> "Review completed"
            !noChange() -> "An adjustment is suggested"
            attention().orEmpty().isNotEmpty() -> "Worth a look"
            planned == 0 -> NOTHING_PLANNED
            completed < 2 -> "Still learning your training"
            else -> "Training is on track"
        }

    fun recommendationTitle(decided: Boolean = false): String =
        when {
            noChange() -> "No adjustment required"
            decided -> "You have made your choice"
            else -> "Review the next step"
        }

    override fun toString(): String =
        "WeeklyReviewData[positives=$positives, attention=$attention, recommendation=$recommendation, noChange=$noChange]"

    companion object {
        /** UX-02: a week the plan asked nothing of is not a lack of training. */
        const val NOTHING_PLANNED = "No runs were planned that week"

        @JvmStatic
        fun of(review: WeeklyCoaching.Review): WeeklyReviewData {
            val positive = mutableListOf<String>()
            val attention = mutableListOf<String>()
            for (c in review.channels()) if (
                c.state() == WeeklyCoaching.State.IMPROVING ||
                    c.state() == WeeklyCoaching.State.STABLE
            )
                positive.add("${c.name()}: ${c.state()!!.name.lowercase().replace('_', ' ')}")
            for (c in review.channels()) if (c.state() == WeeklyCoaching.State.NEEDS_ATTENTION)
                attention.add("${c.name()}: worth reviewing")
            return WeeklyReviewData(
                coachingReadOnlyList(positive),
                coachingReadOnlyList(attention),
                review.recommendation(),
                requireNotNull(review.recommendation()).startsWith("No adjustment required"),
            )
        }
    }
}
