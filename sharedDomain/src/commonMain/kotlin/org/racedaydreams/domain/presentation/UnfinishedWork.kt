package org.racedaydreams.domain.presentation

import org.racedaydreams.domain.time.Instant

/** 0.29 UX26-005: training that was started and neither saved nor discarded. */
data class UnfinishedWork(
    val kind: Kind,
    val startedAt: Instant,
    /** Time retained so far; null when it isn't known (a bouldering timer still running). */
    val retainedSeconds: Long?,
    val title: String? = null,
    /** Recorded sets or problems. Not used for a run. */
    val items: Int = 0,
    /** The recorder is running now, so nothing was interrupted. */
    val live: Boolean = false,
) {
    enum class Kind(val label: String) {
        RUN("run"),
        STRENGTH("workout"),
        BOULDERING("bouldering session"),
    }

    fun heading(): String = if (live) "Run in progress" else "Unfinished ${kind.label}"

    /** What is retained, in plain words; the platform supplies the started-on date. */
    fun detail(started: String): String =
        listOfNotNull(
                title,
                "Started $started",
                when (kind) {
                    Kind.RUN -> null
                    Kind.STRENGTH -> count(items, "set")
                    Kind.BOULDERING -> count(items, "problem")
                },
                retainedSeconds?.takeIf { it >= 60 && !live }?.let { "${it / 60} min kept" },
            )
            .joinToString(" · ")

    fun action(): String =
        when {
            live -> "Return to run"
            kind == Kind.RUN -> "Review run"
            kind == Kind.STRENGTH -> "Review workout"
            else -> "Review session"
        }

    private fun count(n: Int, noun: String) = "$n $noun${if (n == 1) "" else "s"} saved"

    companion object {
        /** Shown once under the list: nothing here is saved, resumed or deleted automatically. */
        const val NOTE = "Your progress is kept until you finish or discard it."
    }
}
