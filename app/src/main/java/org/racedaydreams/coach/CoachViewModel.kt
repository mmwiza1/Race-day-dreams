package org.racedaydreams.coach

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.racedaydreams.coach.application.CoachApplicationServices
import org.racedaydreams.domain.UserProfile
import org.racedaydreams.domain.activity.RecordedResult
import org.racedaydreams.domain.activity.Shoe
import org.racedaydreams.domain.baseline.ManualBaselineInput
import org.racedaydreams.domain.coaching.AdjustmentProposal
import org.racedaydreams.domain.strength.HistoricalStrengthRecord
import org.racedaydreams.domain.strength.StrengthExercise
import org.racedaydreams.domain.strength.StrengthSession

/**
 * Lifecycle owner for the coherent application read model and retained goal draft. Feature
 * coordinators own commands, repositories and application rules. Compatibility delegates preserve
 * established screens while new features use the coordinator APIs.
 */
class CoachViewModel(application: Application, private val savedState: SavedStateHandle) :
    AndroidViewModel(application) {
    /** The last opened Settings section for this session; display state only, never stored. */
    val settingsSection = androidx.compose.runtime.mutableStateOf<String?>(null)

    private val services =
        CoachApplicationServices(application, viewModelScope) {
            savedState.get<String>("goalDraft")
        }
    private val operations = services.operations
    val state = operations.state
    val runningPlan = services.runningPlan
    val checkIns = services.checkIns
    val strengthGoals = services.strengthGoals
    val runningEvidence = services.runningEvidence
    val preparation = services.preparation
    val trainingPlaces = services.trainingPlaces
    val journeys = services.journeys
    val strength = services.strength
    val progress = services.progress
    val baseline = services.baseline
    val settings = services.settings
    val healthOperations = services.health
    val health = services.healthGateway
    /** Optional sleep, heart, fitness, activity and body readings (0.32). */
    val healthSignals =
        org.racedaydreams.coach.health.SharedHealthSignalsCoordinator(
            org.racedaydreams.storage.SqliteHealthSignals(
                org.racedaydreams.data.AndroidSqlConnection.forApplication(application)
            ),
            { store ->
                org.racedaydreams.health.signals.HealthSignalImport(
                    org.racedaydreams.health.signals.HealthConnectSignalSource({
                        androidx.health.connect.client.HealthConnectClient.getOrCreate(application)
                    }),
                    store,
                    java.time.Instant::now,
                    androidZone,
                )
            },
            { health.availability() == org.racedaydreams.health.HealthAvailability.AVAILABLE },
            viewModelScope,
            java.time.Instant::now,
            androidZone,
            imported = ::refresh,
            automatic = { !org.racedaydreams.data.LocalDataDeletion.healthPaused(application) },
            asked = { org.racedaydreams.data.LocalDataDeletion.resumeHealth(application) },
        )
    /** Opt-in: gym workouts recorded by a watch or another app (0.42). */
    val gymImport =
        org.racedaydreams.storage
            .SqliteImportedWorkouts(
                org.racedaydreams.data.AndroidSqlConnection.forApplication(application)
            )
            .let { store ->
                org.racedaydreams.coach.health.SharedGymImportCoordinator(
                    store,
                    org.racedaydreams.health.workouts.GymWorkoutImport(
                        org.racedaydreams.health.workouts.HealthConnectGymSource({
                            androidx.health.connect.client.HealthConnectClient.getOrCreate(
                                application
                            )
                        }),
                        store,
                        java.time.Instant::now,
                        androidZone,
                    ),
                    { gymChoice.getBoolean("on", false) },
                    { gymChoice.edit().putBoolean("on", it).commit() },
                    {
                        health.availability() ==
                            org.racedaydreams.health.HealthAvailability.AVAILABLE
                    },
                    viewModelScope,
                    java.time.Instant::now,
                    changed = ::refresh,
                    automatic = {
                        !org.racedaydreams.data.LocalDataDeletion.healthPaused(application)
                    },
                    asked = { org.racedaydreams.data.LocalDataDeletion.resumeHealth(application) },
                )
            }
    private val gymChoice
        get() =
            getApplication<Application>()
                .getSharedPreferences("health_gym", android.content.Context.MODE_PRIVATE)

    /** Opt-in: finished workouts added to Health Connect, corrected and removed with this app. */
    val healthExport =
        org.racedaydreams.coach.health.SharedHealthExportCoordinator(
            org.racedaydreams.storage.SqliteHealthExports(
                org.racedaydreams.data.AndroidSqlConnection.forApplication(application),
                java.time.Instant::now,
            ),
            org.racedaydreams.health.signals.HealthConnectExportTarget {
                androidx.health.connect.client.HealthConnectClient.getOrCreate(application)
            },
            { exportChoice.getString("choice", null) },
            { exportChoice.edit().putString("choice", it).commit() },
            { health.availability() == org.racedaydreams.health.HealthAvailability.AVAILABLE },
            viewModelScope,
            java.time.Instant::now,
        )
    private val exportChoice
        get() =
            getApplication<Application>()
                .getSharedPreferences("health_export", android.content.Context.MODE_PRIVATE)

    private var draftJob: Job? = null
    private var draftWritesSuspended = false

    init {
        viewModelScope.launch {
            org.racedaydreams.widgets.TrainingWidgets.observe(application, state)
        }
        healthExport.follow(state)
        refresh()
    }

    fun refresh() = operations.refresh(merge = true)

    fun saveProfile(
        profile: UserProfile,
        createPlan: Boolean = false,
        onFailed: (String) -> Unit = {},
    ) {
        suspendDraftWrites()
        operations.submit(
            "Your goal and routine are saved on this device.",
            onSuccess = {
                clearRetainedDraft()
                operations.update { it.copy(savedProfileRevision = it.savedProfileRevision + 1) }
                if (createPlan) runningPlan.generatePlan()
            },
            onFailure = { message ->
                draftWritesSuspended = false
                onFailed(message)
            },
        ) {
            services.profile.save(profile, operations.current.performanceEligible)
        }
    }

    fun saveDraft(json: String) {
        if (draftWritesSuspended) return
        savedState["goalDraft"] = json
        operations.update { it.copy(draft = json) }
        draftJob?.cancel()
        draftJob =
            viewModelScope.launch {
                delay(350)
                try {
                    operations.serialiseDraftWrite { services.profile.saveDraft(json) }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    operations.update {
                        it.copy(
                            error =
                                "The latest draft could not be saved. Keep this form open and try again."
                        )
                    }
                }
            }
    }

    fun flushDraft() {
        if (draftWritesSuspended) return
        val draft = savedState.get<String>("goalDraft") ?: return
        draftJob?.cancel()
        draftJob =
            viewModelScope.launch {
                try {
                    operations.serialiseDraftWrite { services.profile.saveDraft(draft) }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    operations.update { it.copy(error = "The latest draft could not be saved.") }
                }
            }
    }

    fun cancelGoalEditing() {
        draftJob?.cancel()
        savedState.remove<String>("goalDraft")
        operations.submit { services.profile.clearDraft() }
    }

    /** UX26-022: the restore outcome stays until the person closes it. */
    val restoreOutcome =
        kotlinx.coroutines.flow.MutableStateFlow<
            org.racedaydreams.domain.presentation.BackupText.Outcome?
        >(
            null
        )

    fun restoreBackup(uri: Uri) {
        suspendDraftWrites()
        settings.restoreBackup(
            uri,
            onSuccess = {
                clearRetainedDraft()
                viewModelScope.launch {
                    restoreOutcome.value =
                        org.racedaydreams.domain.presentation.BackupText.restored(
                            runCatching { services.historyCounts() }.getOrNull()
                        )
                }
            },
            onFailure = { draftWritesSuspended = false },
            onFailureReason = {
                restoreOutcome.value =
                    org.racedaydreams.domain.presentation.BackupText.restoreFailed(it)
            },
        )
    }

    /**
     * A refused backup left the data alone, so its message must not stay behind as if that data
     * could not be loaded, with an offer to delete it. A real loading problem reappears here.
     */
    fun dismissRestoreOutcome() {
        restoreOutcome.value = null
        refresh()
    }

    /** Unfinished runs, workouts and climbs, read from the existing recovery stores. */
    suspend fun unfinishedWork() = services.unfinishedWork()

    /** UX26-034: starts first-time setup again; recorded training is untouched. */
    fun restartSetup(onDone: () -> Unit) {
        draftJob?.cancel()
        savedState.remove<String>("goalDraft")
        settings.restartSetup({ services.profile.clearDraft() }, onDone)
    }

    /** PRIV-02: set once everything is gone, so the activity can start again from nothing. */
    val dataDeleted = kotlinx.coroutines.flow.MutableStateFlow(false)

    fun reset() {
        if (!settings.canReset()) return
        suspendDraftWrites()
        settings.reset(
            onSuccess = {
                clearRetainedDraft()
                operations.update { it.copy(savedProfileRevision = 0) }
                dataDeleted.value = true
            },
            onFailure = {
                draftWritesSuspended = false
                restoreOutcome.value = org.racedaydreams.domain.presentation.DeletionText.FAILED
            },
        )
    }

    fun acknowledgeProfileSaved(revision: Int) {
        operations.update {
            if (it.savedProfileRevision == revision) it.copy(savedProfileRevision = 0) else it
        }
    }

    fun dismissMessage() {
        operations.update { it.copy(message = null) }
    }

    private fun suspendDraftWrites() {
        draftWritesSuspended = true
        draftJob?.cancel()
    }

    private fun clearRetainedDraft() {
        savedState.remove<String>("goalDraft")
        draftWritesSuspended = false
        operations.update { it.copy(draft = null) }
    }

    // Established entry points delegate to feature-owned operations; no rules are duplicated here.
    fun reviewBaseline(onSuccess: () -> Unit = {}) = baseline.reviewBaseline(onSuccess)

    fun saveManualBaseline(input: ManualBaselineInput, onSuccess: () -> Unit = {}) =
        baseline.saveManualBaseline(input, onSuccess)

    fun saveAssessment(
        distanceKm: Int,
        duration: Duration,
        date: LocalDate,
        time: LocalTime,
        bestEffort: Boolean,
        rpe: Double?,
        notes: String,
        onSuccess: () -> Unit = {},
    ) = baseline.saveAssessment(distanceKm, duration, date, time, bestEffort, rpe, notes, onSuccess)

    fun syncHealth() = healthOperations.syncHealth()

    fun permissionResult(granted: Set<String>) = healthOperations.permissionResult(granted)

    fun generatePlan() = runningPlan.generatePlan()

    fun decide(proposal: AdjustmentProposal, optionId: String) =
        runningPlan.decide(proposal, optionId)

    fun weeklyDecision(choice: String) = runningPlan.weeklyDecision(choice)

    fun reportInterruption(from: LocalDate, returned: LocalDate, reason: String) =
        runningPlan.reportInterruption(from, returned, reason)

    fun chooseEasy(workoutId: String, reason: String) = runningPlan.chooseEasy(workoutId, reason)

    fun changeWorkout(workoutId: String, movedTo: LocalDate? = null) =
        runningPlan.changeWorkout(workoutId, movedTo)

    fun saveResult(result: RecordedResult, onSuccess: () -> Unit = {}) =
        runningEvidence.saveResult(result, onSuccess)

    fun deleteResult(id: String) = runningEvidence.deleteResult(id)

    fun saveShoe(shoe: Shoe, onSuccess: () -> Unit = {}) = runningEvidence.saveShoe(shoe, onSuccess)

    fun assignShoe(activityId: String, shoeId: String?) =
        runningEvidence.assignShoe(activityId, shoeId)

    fun saveNotes(id: String, notes: String, rpe: Double?) =
        runningEvidence.saveNotes(id, notes, rpe)

    fun shoeDiscomfort(activityId: String, noted: Boolean) =
        runningEvidence.shoeDiscomfort(activityId, noted)

    fun linkRun(activityId: String, versionId: String, workoutId: String, reps: Int? = null) =
        runningEvidence.linkRun(activityId, versionId, workoutId, reps)

    fun completeRun(
        versionId: String,
        workoutId: String,
        distanceKm: Double,
        duration: Duration,
        date: LocalDate,
        time: LocalTime,
        rpe: Double?,
        notes: String,
        onSuccess: (String) -> Unit,
    ) =
        runningEvidence.completeRun(
            versionId,
            workoutId,
            distanceKm,
            duration,
            date,
            time.toString(),
            rpe,
            notes,
            onSuccess,
        )

    fun exerciseExclusion(
        id: String,
        reason: org.racedaydreams.domain.strength.ExerciseExclusionRepository.Reason?,
    ) = strength.exerciseExclusion(id, reason)

    fun exerciseChoice(id: String, favourite: Boolean, archived: Boolean) =
        strength.exerciseChoice(id, favourite, archived)

    fun acknowledgePb(id: String) = strength.acknowledgePb(id)

    fun saveStrength(
        session: StrengthSession,
        onSuccess: () -> Unit = {},
        plannedDate: LocalDate? = null,
    ) = strength.saveStrength(session, onSuccess, plannedDate)

    fun deleteStrength(id: String) = strength.deleteStrength(id)

    fun saveExercise(exercise: StrengthExercise) = strength.saveExercise(exercise)

    fun saveHistorical(record: HistoricalStrengthRecord, done: () -> Unit = {}) =
        strength.saveHistorical(record, done)

    fun deleteHistorical(id: String) = strength.deleteHistorical(id)

    fun saveWeight(value: Double, date: LocalDate, id: String? = null) =
        progress.saveWeight(value, date, id)

    fun deleteWeight(id: String) = progress.deleteWeight(id)

    fun startingPath(path: String) = settings.startingPath(path)

    fun setting(key: String, value: String) = settings.setting(key, value)

    fun exportBackup(uri: Uri) = settings.exportBackup(uri)

    fun exportCompleteBackup(uri: Uri) = settings.exportCompleteBackup(uri)

    fun setMilestonesEnabled(enabled: Boolean) = settings.setMilestonesEnabled(enabled)
}

/** The phone's current time zone, asked each time so travel is followed. */
internal val androidZone =
    org.racedaydreams.domain.time.LocalZone { java.time.ZoneId.systemDefault().rules.getOffset(it) }
