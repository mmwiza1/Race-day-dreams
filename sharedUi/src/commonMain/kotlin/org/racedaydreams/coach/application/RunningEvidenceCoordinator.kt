package org.racedaydreams.coach.application

import org.racedaydreams.domain.activity.ActivityDates
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.ActivityRepository
import org.racedaydreams.domain.activity.DuplicateRunChoice
import org.racedaydreams.domain.activity.PhysicalRunSessions
import org.racedaydreams.domain.activity.RecordedResult
import org.racedaydreams.domain.activity.ResultRepository
import org.racedaydreams.domain.activity.RunEnvironment
import org.racedaydreams.domain.activity.Shoe
import org.racedaydreams.domain.activity.ShoeRepository
import org.racedaydreams.domain.activity.SourceIdentity
import org.racedaydreams.domain.coaching.CoachingRepository
import org.racedaydreams.domain.coaching.CoachingTransaction
import org.racedaydreams.domain.coaching.RunExecution
import org.racedaydreams.domain.coaching.RunScoreEngine
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.SqliteRunningSupportArchives

/** Actual running evidence and its explicit preserved-prescription associations. */
class RunningEvidenceCoordinator(
    private val release: SqliteRunningSupportArchives,
    private val operations: CoachOperationRunner,
    private val activities: ActivityRepository,
    private val results: ResultRepository,
    private val shoes: ShoeRepository,
    private val coaching: CoachingRepository,
    private val now: () -> Instant,
    private val today: () -> LocalDate,
    private val newId: () -> String,
    private val localTiming: (LocalDate, String, Duration) -> Timing,
) {
    /** Resolved by the real platform timezone, including an offset change during the run. */
    data class Timing(
        val start: Instant,
        val end: Instant,
        val startOffset: ZoneOffset,
        val endOffset: ZoneOffset,
    )

    fun saveResult(result: RecordedResult, onSuccess: () -> Unit = {}) =
        operations.submit("Result saved with its stated source.", onSuccess) {
            results.saveResult(result)
        }

    fun deleteResult(id: String) = operations.submit("Result removed.") { results.deleteResult(id) }

    fun saveShoe(shoe: Shoe, onSuccess: () -> Unit = {}) =
        operations.submit("Shoe saved.", onSuccess) { shoes.saveShoe(shoe) }

    fun assignShoe(activityId: String, shoeId: String?) =
        operations.submit("Shoe assignment updated.") { activities.assignShoe(activityId, shoeId) }

    fun saveNotes(id: String, notes: String, rpe: Double?) =
        operations.submit("Run notes saved.") { activities.saveActivityNotes(id, notes, rpe) }

    fun reviewDuplicate(activityId: String, otherId: String, choice: DuplicateRunChoice?) =
        operations.submit("Run counting choice saved.") {
            activities.reviewDuplicateRun(activityId, otherId, choice)
        }

    /** UX26-002: deletes a saved run; an imported run is never re-imported. */
    fun deleteRun(activityId: String, onSuccess: () -> Unit = {}) =
        operations.submit(
            "Run deleted. Weekly totals and personal bests were updated.",
            onSuccess,
        ) {
            val op =
                org.racedaydreams.domain.diagnostics.Diagnostics.begin(
                    org.racedaydreams.domain.diagnostics.DiagnosticSubsystem.PERSISTENCE,
                    "run_delete",
                    trigger = "user",
                )
            val provider = activities.activityDetail(activityId)?.source()?.provider()
            try {
                activities.deleteRun(activityId)
                op.event(
                    org.racedaydreams.domain.diagnostics.DiagnosticOutcome.COMPLETED,
                    context = mapOf("provider" to provider),
                )
            } catch (error: Exception) {
                op.fail(error, context = mapOf("provider" to provider), errorCategory = "storage")
                throw error
            }
        }

    /** UX26-002: corrects distance and/or moving time of a run entered or recorded in the app. */
    fun correctRun(activityId: String, distanceMetres: Double?, movingTime: Duration?) =
        operations.submit("Run corrected. Weekly totals and personal bests were updated.") {
            val op =
                org.racedaydreams.domain.diagnostics.Diagnostics.begin(
                    org.racedaydreams.domain.diagnostics.DiagnosticSubsystem.PERSISTENCE,
                    "run_correct",
                    trigger = "user",
                )
            val context =
                mapOf("distance" to (distanceMetres != null), "time" to (movingTime != null))
            try {
                activities.correctRun(activityId, distanceMetres, movingTime)
                op.event(
                    org.racedaydreams.domain.diagnostics.DiagnosticOutcome.COMPLETED,
                    context = context,
                )
            } catch (error: Exception) {
                op.fail(error, context = context, errorCategory = "validation")
                throw error
            }
        }

    fun removeLocalDuplicate(activityId: String, otherId: String) =
        operations.submit("Local duplicate removed.") {
            activities.deleteReviewedLocalDuplicate(activityId, otherId)
        }

    fun shoeDiscomfort(activityId: String, noted: Boolean) =
        operations.submit("Shoe observation saved. No cause is inferred.") {
            require(
                activities.activitySummaries().any { it.id() == activityId && it.shoeId() != null }
            ) {
                "Assign a shoe before adding an observation."
            }
            val ids = operations.current.shoeDiscomfort.toMutableSet()
            if (noted) ids.add(activityId) else ids.remove(activityId)
            release.saveShoeDiscomfort(ids)
        }

    fun linkRun(activityId: String, versionId: String, workoutId: String, reps: Int? = null) =
        operations.submit("Run linked to its preserved prescription.") {
            require(coaching.responses().none { it.activityId() == activityId }) {
                "This run is already linked; review its source before changing it."
            }
            val retained = activities.activities()
            val activity =
                PhysicalRunSessions.reviewedEvidence(retained).firstOrNull { it.id() == activityId }
                    ?: throw IllegalArgumentException("Choose a counted run from your history.")
            require(activity.plannedWorkoutId() == null) {
                "This physical run already counts towards a scheduled workout."
            }
            val version =
                coaching.versions().firstOrNull { it.id() == versionId }
                    ?: throw IllegalArgumentException("Plan version no longer available.")
            val workout =
                version.plan().workouts().firstOrNull { it.id() == workoutId }
                    ?: throw IllegalArgumentException("Workout not found.")
            require(workout.date().toEpochDay() <= today().toEpochDay()) {
                "A future workout cannot be marked completed."
            }
            require(retained.none { it.id() != activityId && it.plannedWorkoutId() == workoutId }) {
                "Another run is linked to this workout. Review it before changing this link."
            }
            val response =
                RunExecution(
                    activity.id(),
                    workout.id(),
                    version.id(),
                    reps,
                    null,
                    "Runner explicitly linked activity to prescription",
                )
            coaching.transaction(
                object : CoachingTransaction {
                    override fun run() {
                        coaching.saveResponse(response)
                        release.saveRunAssociation(activityId, versionId, workoutId, now())
                        coaching.saveFeedback(
                            activity.id(),
                            version.id(),
                            RunScoreEngine.analyse(workout, activity, response),
                        )
                    }
                }
            )
        }

    fun completeRun(
        versionId: String,
        workoutId: String,
        distanceKm: Double,
        duration: Duration,
        date: LocalDate,
        time: String,
        rpe: Double?,
        notes: String,
        onSuccess: (String) -> Unit,
    ) =
        completeRun(
            versionId,
            workoutId,
            distanceKm,
            duration,
            date,
            time,
            rpe,
            notes,
            onSuccess,
            treadmill = false,
        )

    internal fun newCompletionAttempt(): String = newId()

    internal fun completeRun(
        versionId: String?,
        workoutId: String?,
        distanceKm: Double,
        duration: Duration,
        date: LocalDate?,
        time: String?,
        rpe: Double?,
        notes: String,
        onSuccess: (String) -> Unit,
        treadmill: Boolean,
        attemptId: String? = null,
        onFailure: (String) -> Unit = {},
    ) {
        val id = attemptId ?: newId()
        var committed = false
        operations.submit(
            onSuccess = { onSuccess(id) },
            onFailure = {
                onFailure(
                    if (committed) "Your run was saved. Select Save again to open it." else it
                )
            },
        ) {
            // Recover a commit whose snapshot or result did not reach this form. Check the
            // attempt before regenerating its time or checking for a prior planned completion.
            if (attemptId != null) {
                val prior = activities.activityDetail(id)
                if (prior != null) {
                    check(prior.source() == SourceIdentity("manual", id, null))
                    committed = true
                    return@submit
                }
            }
            require(distanceKm.isFinite() && distanceKm > 0 && distanceKm <= 300) {
                "Enter an actual distance between 0 and 300 km."
            }
            require(
                !duration.isZero() && !duration.isNegative() && duration <= Durations.ofHours(48)
            ) {
                "Enter a positive actual duration of up to 48 hours."
            }
            require((versionId == null) == (workoutId == null) && (treadmill || workoutId != null))
            val current = now()
            val timing =
                if (treadmill && date == null && time == null) {
                    val start =
                        Instants.ofEpochSecond(
                            current.getEpochSecond() - duration.getSeconds(),
                            current.getNano().toLong() - duration.getNano(),
                        )
                    Timing(
                        start,
                        current,
                        ActivityDates.offsetAt(start, null),
                        ActivityDates.offsetAt(current, null),
                    )
                } else localTiming(requireNotNull(date), requireNotNull(time), duration)
            require(!timing.end.isAfter(current)) {
                "A completed run must end before the current time."
            }
            val workout =
                if (workoutId == null) null
                else {
                    val version =
                        coaching.versions().firstOrNull { it.id() == versionId }
                            ?: throw IllegalArgumentException("Plan version not found.")
                    val planned =
                        version.plan().workouts().firstOrNull { it.id() == workoutId }
                            ?: throw IllegalArgumentException("Workout not found.")
                    require(planned.date().toEpochDay() <= today().toEpochDay()) {
                        "A future prescription cannot be marked completed."
                    }
                    require(
                        activities.activitySummaries().none { it.plannedWorkoutId() == workoutId }
                    ) {
                        "This workout already has a recorded run."
                    }
                    planned
                }
            val activity =
                ActivityRecord(
                    id,
                    SourceIdentity("manual", id, null),
                    timing.start,
                    timing.end,
                    timing.startOffset,
                    timing.endOffset,
                    distanceKm * 1000,
                    null,
                    null,
                    null,
                    null,
                    null,
                    rpe,
                    notes,
                    emptyList(),
                    emptyList(),
                    workoutId,
                    shoes.shoes().firstOrNull { it.defaultShoe() }?.id(),
                    environment = RunEnvironment.TREADMILL.takeIf { treadmill },
                )
            if (workout == null) {
                activities.upsertManualActivity(activity)
                committed = true
                return@submit
            }
            val response =
                RunExecution(
                    id,
                    workoutId,
                    versionId,
                    null,
                    null,
                    if (treadmill) "Manually recorded treadmill run; no splits or reps invented"
                    else "Manually recorded actual run; no splits or reps invented",
                )
            coaching.transaction(
                object : CoachingTransaction {
                    override fun run() {
                        activities.upsertManualActivity(activity)
                        coaching.saveResponse(response)
                        coaching.saveFeedback(
                            id,
                            requireNotNull(versionId),
                            RunScoreEngine.analyse(workout, activity, response),
                        )
                    }
                }
            )
            committed = true
        }
    }
}
