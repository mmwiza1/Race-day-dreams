package org.racedaydreams.domain.journeys

import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.PhysicalRunSessions
import org.racedaydreams.domain.support.DreamCourses
import org.racedaydreams.domain.time.Instant

/**
 * One marathon course covered over many runs (0.44). It holds what the athlete decided, never how
 * far they are: that is worked out from the runs themselves every time, so an edited, deleted or
 * restored run is always counted correctly. It changes no run, record, load or plan.
 */
data class DreamJourney(
    val id: String,
    /** One route version. A newer line never moves an existing journey. */
    val routeId: String,
    val createdAt: Instant,
    val status: Status,
    /** The one journey that new runs go to. */
    val primary: Boolean = false,
    /** Whether new runs count by themselves while this is the primary journey. */
    val automatic: Boolean = true,
    /** When new runs counted by themselves. Only a run that started inside one counts unasked. */
    val open: List<Window> = emptyList(),
    /** Runs the athlete added, and those they left out. */
    val added: List<Added> = emptyList(),
    val left: Set<String> = emptySet(),
    /** What was true when the course was first covered; kept whatever happens to the runs later. */
    val completion: Completion? = null,
) {
    enum class Status(val label: String) {
        PLANNED("Not started"),
        ACTIVE("In progress"),
        PAUSED("Paused"),
        COMPLETED("Completed"),
        ARCHIVED("Archived"),
    }

    /** From [from] up to and including [to]; null while it is still open. */
    data class Window(val from: Instant, val to: Instant?) {
        init {
            require(to == null || !to.isBefore(from)) { "A journey period cannot end first." }
        }

        fun holds(at: Instant): Boolean = !at.isBefore(from) && (to == null || !at.isAfter(to))
    }

    /** [runAt] finds the run and its duplicates again without reading the whole history. */
    data class Added(val activityId: String, val runAt: Instant, val at: Instant)

    data class Completion(val firstRun: Instant, val lastRun: Instant, val runs: Int) {
        init {
            require(runs > 0 && !lastRun.isBefore(firstRun)) { "Invalid journey completion." }
        }
    }

    init {
        require(id.isNotBlank() && id.length <= 256) { "Invalid journey." }
        require(DreamCourses.of(routeId) != null) { "Unknown journey course." }
        require(open.zipWithNext().all { (a, b) -> a.to != null && !b.from.isBefore(a.to) }) {
            "Journey periods overlap."
        }
        require(added.map { it.activityId }.toSet().size == added.size) { "Repeated journey run." }
        require(added.none { it.activityId in left }) { "A run is both added and left out." }
        require(added.size <= MOST_RUNS && left.size <= MOST_RUNS && open.size <= MOST_RUNS) {
            "Too many journey choices."
        }
        require(status != Status.COMPLETED || completion != null) { "Missing completion." }
        require(!primary || status == Status.ACTIVE || status == Status.PAUSED) {
            "Only a journey under way can be the main one."
        }
    }

    internal val receiving: Boolean
        get() = primary && automatic && status == Status.ACTIVE

    companion object {
        const val MOST_RUNS = 10_000
        const val MOST = 200
    }
}

/** A run that can count: one physical run, with every record of it. */
data class JourneyRun(
    val activity: ActivityRecord,
    val metres: Double,
    /** Every record of the same run, so that a choice made on one still holds for the others. */
    val ids: Set<String>,
) {
    val id: String
        get() = activity.id()

    val at: Instant
        get() = activity.start()
}

/** Which runs count, by the app's existing rules. Walks and rides are never stored as runs. */
object JourneyEligibility {
    const val EXPLANATION =
        "Every run in this app that has a measured distance can count: recorded outdoors, on a treadmill, entered by hand or imported. A run from two sources counts once. A run with time only cannot count, because its distance is not known."

    fun runs(activities: List<ActivityRecord>): List<JourneyRun> =
        PhysicalRunSessions.sessions(activities).mapNotNull { session ->
            session.counted
                .distanceMetres()
                ?.takeIf { it.isFinite() && it > 0 }
                ?.let {
                    JourneyRun(session.counted, it, session.records().map { r -> r.id() }.toSet())
                }
        }
}

/** What one run gave to one journey. */
data class JourneyShare(val run: JourneyRun, val metres: Double, val before: Double) {
    val after: Double
        get() = before + metres

    /** The rest of the run: past the finish, or given to another journey. */
    val rest: Double
        get() = (run.metres - metres).coerceAtLeast(0.0)
}

data class JourneyProgress(val journey: DreamJourney, val shares: List<JourneyShare>) {
    val course: DreamCourses.Course = checkNotNull(DreamCourses.of(journey.routeId))
    val metres: Double = shares.lastOrNull()?.after ?: 0.0
    val remaining: Double = (DreamCourses.METRES - metres).coerceAtLeast(0.0)
    /** A hair under the finish is rounding in the sums, not an unfinished course. */
    val covered: Boolean = remaining < 0.01
    /** Never 100 before the finish. */
    val percent: Int = if (covered) 100 else (metres / DreamCourses.METRES * 100).toInt()
    val next: DreamCourses.Landmark? = course.landmarks.firstOrNull { it.metres > metres }

    /** A later correction, deletion or choice means a completed course is no longer covered. */
    val changedSinceCompletion: Boolean =
        journey.completion != null && journey.status != DreamJourney.Status.ACTIVE && !covered

    companion object {
        /** Restrained: quarters, landmarks and the finish, only when this run passed them. */
        fun reached(course: DreamCourses.Course, share: JourneyShare): List<String> {
            fun passed(metres: Double) = share.before < metres && share.after >= metres
            val marks =
                listOf(
                    DreamCourses.METRES / 4 to "A quarter of the course",
                    DreamCourses.METRES / 2 to "Halfway",
                    DreamCourses.METRES * 3 / 4 to "Three quarters of the course",
                ) + course.landmarks.map { it.metres to it.label }
            val passed = marks.filter { passed(it.first) }.sortedBy { it.first }.map { it.second }
            return if (share.after > DreamCourses.METRES - 0.01) passed + "The finish" else passed
        }
    }
}
