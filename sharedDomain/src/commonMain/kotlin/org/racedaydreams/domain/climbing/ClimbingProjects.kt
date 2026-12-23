package org.racedaydreams.domain.climbing

import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate

/** One recorded problem inside one saved session. */
data class ClimbingProblemRef(val sessionId: String, val problemId: String)

/**
 * 0.30 (PA26-010): a problem the climber returns to, with its own identity. Records join a project
 * only when the climber says so; equal names or grades never merge anything. The project refers to
 * recorded problems and never copies them, so nothing is counted twice and removing a link or the
 * project leaves every session as it was.
 */
data class ClimbingProject(
    val id: String,
    val name: String,
    val grade: ClimbingGrade?,
    val venue: String,
    val notes: String,
    val createdAt: Instant,
    val archived: Boolean,
    val problems: List<ClimbingProblemRef>,
    val gym: GymGradeRef? = null,
) {
    init {
        require(id.isNotBlank()) { "A project needs an identity." }
        require(grade == null || gym == null) { "Choose one grade for a project." }
        require(name.length <= ClimbingProblem.MAX_NAME) {
            "Keep the project name to ${ClimbingProblem.MAX_NAME} characters."
        }
        require(venue.length <= ClimbingSession.MAX_LOCATION) {
            "Keep the venue to ${ClimbingSession.MAX_LOCATION} characters."
        }
        require(notes.length <= ClimbingSession.MAX_NOTES) {
            "Keep notes to ${ClimbingSession.MAX_NOTES} characters."
        }
        require(problems.size <= MAX_LINKS && problems.toSet().size == problems.size) {
            "Each climb belongs to a project once."
        }
    }

    val title: String
        get() =
            name.ifBlank {
                (grade?.label ?: gym?.grade?.name)?.let { "$it project" } ?: "Unnamed project"
            }

    companion object {
        const val MAX_LINKS = 2000
    }
}

/** What was recorded for a project. Attempts made before logging began are not known. */
object ClimbingProjectHistory {
    class Entry(val session: ClimbingSession, val problem: ClimbingProblem)

    class Summary(
        /** Newest first. */
        val entries: List<Entry>,
        val attempts: Int,
        val sessions: Int,
        val firstTried: LocalDate?,
        val lastTried: LocalDate?,
        val sentOn: LocalDate?,
        /** Recorded attempts up to and including the first send; null while unsent. */
        val attemptsToSend: Int?,
    )

    fun summary(project: ClimbingProject, sessions: List<ClimbingSession>): Summary {
        val byId = sessions.associateBy { it.id }
        // Oldest first; problems of one session keep the order they were recorded in.
        val entries =
            project.problems
                .mapNotNull { ref ->
                    val session = byId[ref.sessionId] ?: return@mapNotNull null
                    session.problems
                        .firstOrNull { it.id == ref.problemId }
                        ?.let { Entry(session, it) }
                }
                .sortedWith(
                    compareBy<Entry> { it.session.startedAt }
                        .thenBy { it.session.id }
                        .thenBy { it.session.problems.indexOf(it.problem) }
                )
        val send = entries.indexOfFirst { it.problem.sent() }
        return Summary(
            entries.asReversed(),
            entries.sumOf { it.problem.attempts },
            entries.map { it.session.id }.distinct().size,
            entries.firstOrNull()?.session?.date(),
            entries.lastOrNull()?.session?.date(),
            if (send < 0) null else entries[send].session.date(),
            if (send < 0) null else entries.take(send + 1).sumOf { it.problem.attempts },
        )
    }

    /** Whether [project] has any attempt recorded before the session that starts at [before]. */
    fun triedBefore(
        project: ClimbingProject,
        sessions: List<ClimbingSession>,
        before: Instant,
        excludingSession: String,
    ): Boolean =
        summary(project, sessions).entries.any {
            it.session.id != excludingSession && it.session.startedAt <= before
        }
}

/** A climb the runner intends to do on a day. It has no programme and prescribes nothing. */
data class PlannedClimb(
    val id: String,
    val date: LocalDate,
    val note: String = "",
    val state: State = State.PLANNED,
    /** The saved session that completed it, chosen by the climber. */
    val sessionId: String? = null,
) {
    enum class State {
        PLANNED,
        COMPLETED,
        CANCELLED,
    }

    init {
        require(id.isNotBlank()) { "A planned climb needs an identity." }
        require(note.length <= MAX_NOTE) { "Keep the note to $MAX_NOTE characters." }
        require((state == State.COMPLETED) == (sessionId != null)) {
            "A completed climb needs its session."
        }
    }

    companion object {
        const val MAX_NOTE = 200
    }
}
