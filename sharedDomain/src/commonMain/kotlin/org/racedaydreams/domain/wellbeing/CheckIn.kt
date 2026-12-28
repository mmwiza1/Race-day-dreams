package org.racedaydreams.domain.wellbeing

import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate

/** How the runner says they feel. Self-report only: never a diagnosis or a readiness score. */
enum class Feeling(val label: String) {
    GOOD("Feeling good"),
    MILD("A bit tired or sore"),
    SIGNIFICANT("Very tired"),
    UNWELL("Unwell"),
    PAIN("Pain or a possible injury"),
}

enum class FeelingFactor(val label: String) {
    HEAVY_LEGS("Heavy legs"),
    UPPER_BODY("Sore upper body"),
    GRIP("Tired grip or forearms"),
    SLEEP("Poor sleep"),
    GENERAL("Tired all over"),
    OTHER("Something else"),
}

/** UX26-031: a dated answer. It stops guiding training after [VALID_DAYS]; that is not recovery. */
data class CheckIn(
    val id: String,
    val at: Instant,
    val date: LocalDate,
    val feeling: Feeling,
    val factors: Set<FeelingFactor> = emptySet(),
) {
    init {
        require(id.isNotBlank()) { "Check this answer." }
        require(feeling != Feeling.GOOD || factors.isEmpty()) { "Check this answer." }
    }

    fun isCurrent(today: LocalDate): Boolean =
        today.toEpochDay() - date.toEpochDay() in 0 until VALID_DAYS

    companion object {
        const val VALID_DAYS = 3L
    }
}

/**
 * A change the runner accepted for one session, after a check-in or (0.37) a note about how their
 * sessions fit together. The original prescription stays available.
 */
data class AcceptedAdjustment(
    val id: String,
    /** The answer it followed, or null when [advice] led to it. */
    val checkInId: String?,
    val acceptedAt: Instant,
    val target: Target,
    /** The workout, programme session or planned climb it applies to. */
    val targetId: String,
    val targetDate: LocalDate,
    val option: Option,
    /** The saved version holding the original session; null when nothing was rewritten. */
    val originalVersionId: String? = null,
    val reversed: Boolean = false,
    val status: Status = Status.AS_CHOSEN,
    /** The kind of coordination note it followed, or null after a check-in. */
    val advice: HybridCoordination.Kind? = null,
) {
    /** What became of the choice when the programme around it changed. */
    enum class Status(
        /** Nothing is changed in the programme for it now, but the runner is told why. */
        val dormant: Boolean = false
    ) {
        AS_CHOSEN,
        /** The rebuilt session was different, so the choice was applied again to the new one. */
        REAPPLIED,
        /** A rebuild placed harder training inside the easier days; it was eased too. */
        ADDED,
        /** The programme now plans something at least as easy. */
        ALREADY_EASIER(true),
        NOT_PLANNED(true),
        /** The day is now a race, which the app never changes. */
        RACE_DAY(true),
    }

    enum class Target {
        RUN,
        STRENGTH,
        CLIMB,
    }

    enum class Option(val label: String) {
        EASY_INSTEAD("Swap for an easy run"),
        SHORTER("Do a shorter version"),
        LIGHTER("Keep it light"),
        FEWER_SETS("Do fewer sets"),
        REST("Rest instead"),
    }

    init {
        require(id.isNotBlank() && checkInId?.isBlank() != true && targetId.isNotBlank()) {
            "Check this change."
        }
        require((checkInId == null) != (advice == null)) { "Check this change." }
    }

    /** Shown to the runner up to its own day, unless reversed. */
    fun isCurrent(today: LocalDate): Boolean =
        !reversed && today.toEpochDay() <= targetDate.toEpochDay()

    /** It changes a session now, and can be undone. */
    fun isActive(today: LocalDate): Boolean = isCurrent(today) && !status.dormant
}
