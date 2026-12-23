package org.racedaydreams.coach.climbing

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.racedaydreams.coach.application.applicationIoDispatcher
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.Instants
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.time.ZoneOffset
import org.racedaydreams.storage.GymScaleSettings
import org.racedaydreams.storage.SqlDatabase
import org.racedaydreams.storage.SqliteClimbing
import org.racedaydreams.storage.SqliteSeason
import org.racedaydreams.storage.SqliteSettings

data class BoulderingState(
    val loading: Boolean = true,
    val sessions: List<ClimbingSession> = emptyList(),
    /** The single unsaved session kept on the device (live or a past-session log). */
    val draft: ClimbingDraft? = null,
    val gradeSystem: GradeSystem = GradeSystem.V_SCALE,
    /** 0.31: the gyms' own grades, and which of them the charts use, if any. */
    val scales: GymScales = GymScales(),
    /** A saved session being corrected; kept in memory until saved or cancelled. */
    val editing: ClimbingDraft? = null,
    /** 0.30: problems followed across sessions, and climbing days planned ahead. */
    val projects: List<ClimbingProject> = emptyList(),
    val planned: List<PlannedClimb> = emptyList(),
    /** Project choices made while correcting a saved session; written only when it is saved. */
    val pendingLinks: Map<String, String?> = emptyMap(),
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
) {
    /** What the session and review screens edit. */
    fun target(): ClimbingDraft? = editing ?: draft

    fun projectOf(sessionId: String, problemId: String): ClimbingProject? =
        if (sessionId == editing?.id && problemId in pendingLinks)
            projects.firstOrNull { it.id == pendingLinks[problemId] }
        else {
            val ref = ClimbingProblemRef(sessionId, problemId)
            projects.firstOrNull { ref in it.problems }
        }

    /** Whether [projectId] has a recorded try before this problem, so it cannot be a flash. */
    fun triedBefore(projectId: String, problemId: String?): Boolean {
        val target = target() ?: return false
        val project = projects.firstOrNull { it.id == projectId } ?: return false
        return target.problems
            .takeWhile { it.id != problemId }
            .any { projectOf(target.id, it.id)?.id == projectId } ||
            ClimbingProjectHistory.triedBefore(project, sessions, target.startedAt, target.id)
    }
}

/**
 * Shared bouldering operations for Android and iOS. Climbing is stored separately from strength
 * training and never creates working sets, estimated 1RM, lifting records or muscle workload.
 */
/** A stopped live timer's duration: at least one minute and at most the 24-hour limit (B-R6). */
internal fun stoppedClimbingSeconds(elapsedSeconds: Long): Long =
    elapsedSeconds.coerceIn(ClimbingSession.MIN_DURATION, ClimbingSession.MAX_DURATION)

internal const val OVERRAN_TIMER =
    "The timer ran for more than 24 hours, so it stopped at 24 hours. Correct the climbing time before saving."

class SharedBoulderingCoordinator(
    database: SqlDatabase,
    private val scope: CoroutineScope,
    private val now: () -> Instant,
    private val offsetAt: (Instant) -> ZoneOffset,
    private val newId: () -> String,
    private val io: CoroutineDispatcher = applicationIoDispatcher(),
) {
    private val repository = SqliteClimbing(database)
    private val season = SqliteSeason(database)
    private val settings = SqliteSettings(database)

    /** Told after saved climbing changes, so Home and Calendar show them. */
    var onChanged: () -> Unit = {}
    private val mutable = MutableStateFlow(BoulderingState())
    val state: StateFlow<BoulderingState> = mutable.asStateFlow()
    private var persistJob: Job? = null
    private val scaleSaves = Mutex()
    /**
     * Counts local changes. A refresh that read the database while a change was made must not
     * replace the newer in-memory session with what it read.
     */
    private var generation = 0L

    fun refresh() {
        scope.launch {
            try {
                // A debounced draft write still pending would otherwise be read back as stale data.
                persistJob?.join()
                val started = generation
                val loaded =
                    withContext(io) {
                        Triple(repository.sessions(), repository.draft(), repository.gradeSystem())
                    }
                val (projects, planned) = withContext(io) { season.projects() to season.climbs() }
                val scales = withContext(io) { GymScaleSettings.read(settings) }
                if (generation != started) {
                    // Something changed while reading: read again rather than overwrite it.
                    refresh()
                    return@launch
                }
                mutable.update {
                    it.copy(
                        loading = false,
                        sessions = loaded.first,
                        draft = loaded.second,
                        gradeSystem = loaded.third,
                        scales = scales,
                        projects = projects,
                        planned = planned,
                        error = null,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                mutable.update {
                    it.copy(
                        loading = false,
                        error = "Bouldering records could not be read. Nothing was changed.",
                    )
                }
            }
        }
    }

    fun clearMessage() = mutable.update { it.copy(message = null, error = null) }

    /** Starts a live session timed from now, unless an unsaved session already exists. */
    fun startLive() = startDraft { at ->
        ClimbingDraft(newId(), at, offsetAt(at), null, "", "", emptyList())
    }

    /** Starts logging a past session on [date]; its duration is entered rather than timed. */
    fun startPast(date: LocalDate) = startDraft { at ->
        val offset = offsetAt(at)
        val noon =
            Instants.ofEpochSecond(
                date.toEpochDay() * 86_400 + 12 * 3600 - offset.getTotalSeconds()
            )
        ClimbingDraft(newId(), noon, offset, 3600, "", "", emptyList())
    }

    private fun startDraft(create: (Instant) -> ClimbingDraft) {
        // Until the device has been read, an interrupted session may exist that a new one would
        // replace.
        if (mutable.value.loading) return
        if (mutable.value.draft != null) {
            mutable.update {
                it.copy(error = "Finish or discard the current bouldering session first.")
            }
            return
        }
        val draft = create(now())
        generation++
        mutable.update { it.copy(draft = draft, editing = null, error = null) }
        persist(draft, immediately = true)
    }

    /** Opens a saved session for correction without touching any unsaved draft. */
    fun edit(sessionId: String) {
        val session = mutable.value.sessions.firstOrNull { it.id == sessionId } ?: return
        mutable.update {
            it.copy(editing = ClimbingDraft.from(session), pendingLinks = emptyMap(), error = null)
        }
    }

    fun cancelEdit() =
        mutable.update { it.copy(editing = null, pendingLinks = emptyMap(), error = null) }

    fun setLocation(value: String) = change(debounce = true) { it.copy(location = value) }

    fun setNotes(value: String) = change(debounce = true) { it.copy(notes = value) }

    fun saveProblem(problem: ClimbingProblem) = change { draft ->
        val replaced = draft.problems.map { if (it.id == problem.id) problem else it }
        draft.copy(
            problems =
                if (replaced.any { it.id == problem.id }) replaced else draft.problems + problem
        )
    }

    /** Saves the problem and which project it belongs to; null means none. */
    fun saveProblem(problem: ClimbingProblem, projectId: String?) {
        saveProblem(problem)
        val current = mutable.value
        val target = current.target()?.takeIf { t -> t.problems.any { it.id == problem.id } }
        if (target == null || current.projectOf(target.id, problem.id)?.id == projectId) return
        if (current.editing != null)
            mutable.update { it.copy(pendingLinks = it.pendingLinks + (problem.id to projectId)) }
        else store("link") { link(target.id, problem.id, projectId) }
    }

    private fun link(sessionId: String, problemId: String, projectId: String?) {
        val ref = ClimbingProblemRef(sessionId, problemId)
        val projects = season.projects()
        // Saving into one project takes the climb out of any other.
        val to = projects.firstOrNull { it.id == projectId }
        if (to != null) {
            if (ref !in to.problems) season.saveProject(to.copy(problems = to.problems + ref))
        } else
            projects
                .firstOrNull { ref in it.problems }
                ?.let { season.saveProject(it.copy(problems = it.problems - ref)) }
    }

    /** The session keeps the climb; only the project lets go of it. */
    fun unlink(projectId: String, sessionId: String, problemId: String) =
        store("unlink") {
            season
                .projects()
                .firstOrNull { it.id == projectId }
                ?.let {
                    season.saveProject(
                        it.copy(problems = it.problems - ClimbingProblemRef(sessionId, problemId))
                    )
                }
        }

    fun createProject(
        name: String,
        grade: ClimbingGrade?,
        venue: String,
        notes: String,
        gym: GymGradeRef? = null,
    ): String {
        val id = newId()
        val at = now()
        saveProject(ClimbingProject(id, name, grade, venue, notes, at, false, emptyList(), gym))
        return id
    }

    fun saveProject(project: ClimbingProject) =
        store("save_project") {
            // The stored links win: they may have changed since this copy was read.
            val links = season.projects().firstOrNull { it.id == project.id }?.problems
            season.saveProject(project.copy(problems = links ?: project.problems))
        }

    fun deleteProject(id: String) = store("delete_project") { season.deleteProject(id) }

    fun planClimb(date: LocalDate, note: String) =
        store("plan_climb") { season.saveClimb(PlannedClimb(newId(), date, note)) }

    fun saveClimb(climb: PlannedClimb) = store("plan_climb") { season.saveClimb(climb) }

    fun removeClimb(id: String) = store("plan_climb") { season.deleteClimb(id) }

    /** Writes one project or plan change, then shows what is stored. */
    private fun store(action: String, work: () -> Unit) {
        generation++
        mutable.update { it.copy(busy = true, error = null) }
        scope.launch {
            try {
                withContext(io) {
                    Diagnostics.measure(
                        DiagnosticSubsystem.PERSISTENCE,
                        "climbing_project",
                        trigger = "user",
                        context = mapOf("action" to action),
                    ) {
                        work()
                    }
                }
                showSeason()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                mutable.update {
                    it.copy(
                        busy = false,
                        error =
                            (error as? IllegalArgumentException)?.message
                                ?: "This was not saved. Try again.",
                    )
                }
            }
        }
    }

    private suspend fun showSeason() {
        val (projects, planned) = withContext(io) { season.projects() to season.climbs() }
        mutable.update { it.copy(busy = false, projects = projects, planned = planned) }
        onChanged()
    }

    /** After a new session: a single climb planned for that day is done. */
    private fun completePlanned(session: ClimbingSession) {
        season
            .climbs()
            .filter { it.date == session.date() && it.state == PlannedClimb.State.PLANNED }
            .singleOrNull()
            ?.let {
                season.saveClimb(
                    it.copy(state = PlannedClimb.State.COMPLETED, sessionId = session.id)
                )
            }
    }

    fun removeProblem(id: String) = change { draft ->
        draft.copy(problems = draft.problems.filterNot { it.id == id })
    }

    /**
     * Stops the live timer; the measured time can still be corrected before saving. A timer left
     * running past the 24-hour limit stops at the limit and asks for the real time (audit B-R6),
     * instead of failing validation and leaving the session stuck live.
     */
    fun stopTimer() {
        var overran = false
        change { draft ->
            if (draft.live()) {
                val elapsed = draft.elapsedSeconds(now())
                overran = elapsed > ClimbingSession.MAX_DURATION
                draft.copy(durationSeconds = stoppedClimbingSeconds(elapsed))
            } else draft
        }
        if (overran) mutable.update { it.copy(message = OVERRAN_TIMER) }
    }

    fun setDurationMinutes(minutes: Long) = change { it.copy(durationSeconds = minutes * 60) }

    /** Moves a past-session log or correction by whole days; never into the future. */
    fun shiftDate(days: Long) = change { draft ->
        val moved = Instants.ofEpochSecond(draft.startedAt.getEpochSecond() + days * 86_400)
        if (moved.isAfter(now())) draft else draft.copy(startedAt = moved)
    }

    fun newProblemId(): String = newId()

    private fun change(debounce: Boolean = false, transform: (ClimbingDraft) -> ClimbingDraft) {
        val current = mutable.value
        val target = current.target() ?: return
        val updated =
            try {
                transform(target)
            } catch (invalid: IllegalArgumentException) {
                mutable.update { it.copy(error = invalid.message) }
                return
            }
        if (current.editing != null) mutable.update { it.copy(editing = updated, error = null) }
        else {
            generation++
            mutable.update { it.copy(draft = updated, error = null) }
            persist(updated, immediately = !debounce)
        }
    }

    /** The unsaved draft is written to the device so an interrupted session can be resumed. */
    private fun persist(draft: ClimbingDraft, immediately: Boolean) {
        persistJob?.cancel()
        persistJob =
            scope.launch {
                if (!immediately) delay(400)
                try {
                    withContext(io) { repository.saveDraft(draft) }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    mutable.update {
                        it.copy(
                            error =
                                "The session could not be kept on this device. Keep the app open and try again."
                        )
                    }
                }
            }
    }

    /** Validates and saves the reviewed session; [saved] receives its identity. */
    fun save(saved: (String) -> Unit = {}) {
        val current = mutable.value
        val target = current.target() ?: return
        val session =
            try {
                target.toSession(target.durationSeconds ?: target.elapsedSeconds(now()))
            } catch (invalid: IllegalArgumentException) {
                mutable.update { it.copy(error = invalid.message) }
                return
            }
        generation++
        mutable.update { it.copy(busy = true, error = null) }
        scope.launch {
            try {
                persistJob?.cancelAndJoin()
                withContext(io) {
                    if (current.editing != null) repository.update(session)
                    else repository.finish(session)
                    if (current.editing != null)
                        current.pendingLinks.forEach { (problem, project) ->
                            if (session.problems.any { it.id == problem })
                                link(session.id, problem, project)
                        }
                    else completePlanned(session)
                    season.reconcileClimbing(repository.sessions(), repository.draft())
                }
                val sessions = withContext(io) { repository.sessions() }
                mutable.update {
                    it.copy(
                        busy = false,
                        sessions = sessions,
                        draft = if (current.editing != null) it.draft else null,
                        editing = null,
                        pendingLinks = emptyMap(),
                        message =
                            if (current.editing != null) "Session corrected."
                            else "Bouldering session saved.",
                    )
                }
                showSeason()
                saved(session.id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                mutable.update {
                    it.copy(
                        busy = false,
                        error = error.message ?: "The session was not saved. Nothing was lost.",
                    )
                }
            }
        }
    }

    fun discardDraft() {
        generation++
        scope.launch {
            try {
                persistJob?.cancelAndJoin()
                withContext(io) {
                    repository.clearDraft()
                    season.reconcileClimbing(repository.sessions(), null)
                }
                mutable.update { it.copy(draft = null, message = "Unsaved session discarded.") }
                showSeason()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutable.update {
                    it.copy(error = "The session could not be discarded. It is still saved.")
                }
            }
        }
    }

    fun delete(sessionId: String) {
        generation++
        scope.launch {
            try {
                withContext(io) {
                    repository.delete(sessionId)
                    season.reconcileClimbing(repository.sessions(), repository.draft())
                }
                val sessions = withContext(io) { repository.sessions() }
                mutable.update {
                    it.copy(sessions = sessions, editing = null, message = "Session deleted.")
                }
                showSeason()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutable.update {
                    it.copy(error = "The session could not be deleted. It is still saved.")
                }
            }
        }
    }

    fun setGradeSystem(system: GradeSystem) {
        generation++
        mutable.update { it.copy(gradeSystem = system) }
        scope.launch {
            try {
                withContext(io) { repository.gradeSystem(system) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutable.update { it.copy(error = "Your choice of grades was not saved.") }
            }
        }
        preferScale(null)
    }

    /** Uses a gym's own grades first in charts and new climbs; null goes back to the system. */
    fun preferScale(id: String?) {
        if (id != mutable.value.scales.preferredId)
            saveScales(mutable.value.scales.copy(preferredId = id))
    }

    fun saveScale(scale: GymScale) = saveScales(mutable.value.scales.with(scale))

    /** Climbs and projects keep the grade they were given. */
    fun deleteScale(id: String) = saveScales(mutable.value.scales.without(id))

    private fun saveScales(scales: GymScales) {
        // Until the device has been read, saving would drop the scales already kept there.
        if (mutable.value.loading) return
        generation++
        mutable.update { it.copy(scales = scales) }
        scope.launch {
            try {
                // One at a time and always the newest, so quick changes cannot save out of order.
                scaleSaves.withLock {
                    withContext(io) {
                        val newest = mutable.value.scales
                        GymScaleSettings.save(settings, newest)
                        // An unnamed project is titled by its grade, so it follows a new name.
                        season.projects().forEach { project ->
                            val gym = project.gym?.let(newest::current)
                            if (gym != project.gym) season.saveProject(project.copy(gym = gym))
                        }
                    }
                }
                showSeason()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutable.update { it.copy(error = "The gym grades could not be saved.") }
            }
        }
    }
}
