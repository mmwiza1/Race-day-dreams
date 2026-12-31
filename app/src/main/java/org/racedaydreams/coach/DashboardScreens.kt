@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.UnitSystem

@Composable fun StrengthDashboard(
    state:CoachUiState,
    bouldering:org.racedaydreams.coach.climbing.BoulderingViewModel?,
    unfinished:List<org.racedaydreams.domain.presentation.UnfinishedWork> = emptyList(),
    open:(String)->Unit,
):Unit {
    val climbing = bouldering?.coordinator?.state?.collectAsState()?.value
    StrengthDashboardContent(state, climbing, unfinished, open)
}

@Composable private fun StrengthDashboardContent(
    state:CoachUiState,
    climbing:org.racedaydreams.coach.climbing.BoulderingState?,
    unfinished:List<org.racedaydreams.domain.presentation.UnfinishedWork>,
    open:(String)->Unit,
)=SharedStrengthDashboard(
    state,
    java.time.LocalDate.now(),
    java.time.Instant.now(),
    ::shortDate,
    ::friendlyDate,
    ::decimal,
    StrengthLink.entries.toList(),
    open = { link ->
    open(
        when (link) {
            StrengthLink.GYM_NOW -> "gym-now"
            StrengthLink.LOG -> "strength/log"
            StrengthLink.PROGRAMME -> "gym"
            StrengthLink.CREATE -> "gym-programme-templates"
            StrengthLink.ANALYTICS -> "strength/analytics"
            StrengthLink.PBS -> "strength/pbs"
            StrengthLink.MILESTONES -> "achievements"
            StrengthLink.HISTORY -> "history?kind=STRENGTH"
            StrengthLink.EXERCISES -> "exercises"
            StrengthLink.GOALS -> "strength/goals"
            StrengthLink.RECOVERY -> "strength/recovery"
            StrengthLink.BOULDERING -> "bouldering"
        }
    )
    },
    openWorkout = { open("strength/source/${android.net.Uri.encode(it)}") },
    openSession = { open("gym/session/${android.net.Uri.encode(it)}") },
    unfinished = unfinished,
    openUnfinished = { open(unfinishedRoute(it)) },
    climbing = climbing?.sessions.orEmpty(),
    climbingDraft = climbing?.draft != null,
    openExercise = { open(exerciseProgressRoute(it)) },
    openGoal = { open("strength/goal/${android.net.Uri.encode(it)}") },
    openRace = { open("race?id=${android.net.Uri.encode(it)}") },
    gradeSystem = climbing?.gradeSystem ?: org.racedaydreams.domain.climbing.GradeSystem.V_SCALE,
    climbingScales = climbing?.scales ?: org.racedaydreams.domain.climbing.GymScales(),
)
@Composable fun ProgressDashboard(
    state:CoachUiState,
    bouldering:org.racedaydreams.coach.climbing.BoulderingViewModel?=null,
    open:(String)->Unit,
) {
    val climbing = bouldering?.coordinator?.state?.collectAsState()?.value
    ProgressDashboardContent(state, climbing, open)
}

@Composable internal fun ProgressDashboardContent(
    state:CoachUiState,
    climbing:org.racedaydreams.coach.climbing.BoulderingState?,
    open:(String)->Unit,
)=SharedProgressDashboard(
    state,
    androidHomePresentation(state),
    { it.atZone(java.time.ZoneId.systemDefault()).toLocalDate() },
    ProgressLink.entries.toList(),
    { open("activity/${android.net.Uri.encode(it)}") },
    java.time.Instant.now(),
    { open("strength/source/${android.net.Uri.encode(it)}") },
    climbing = climbing?.sessions.orEmpty(),
    climbingGradeSystem = climbing?.gradeSystem ?: org.racedaydreams.domain.climbing.GradeSystem.V_SCALE,
    climbingScales = climbing?.scales ?: org.racedaydreams.domain.climbing.GymScales(),
    openBouldering = { open("bouldering") },
    openExercise = { open(exerciseProgressRoute(it)) },
    openRace = { open("race?id=${android.net.Uri.encode(it)}") },
) { link ->
    open(
        when (link) {
            ProgressLink.HISTORY -> "history?kind=RUNNING"
            ProgressLink.TRENDS -> "progress/trends"
            ProgressLink.PBS -> "progress/pbs"
            ProgressLink.WEEKLY_REVIEW -> "weekly"
            ProgressLink.JOURNEYS -> "journeys"
            ProgressLink.MILESTONES -> "achievements"
            ProgressLink.HEALTH -> "progress/health"
            ProgressLink.BODY_WEIGHT -> "progress/weight"
            ProgressLink.BODY_GUIDANCE -> "progress/body"
            ProgressLink.STRENGTH_GOALS -> "strength/goals"
            ProgressLink.STRENGTH_ANALYTICS -> "strength/analytics"
        }
    )
}
@Composable
fun ExerciseBrowser(
    state: CoachUiState,
    model: CoachViewModel,
    createClassifiedCustom: (() -> Unit)? = null,
    customMetadata: Map<String, org.racedaydreams.domain.strength.CustomStrengthExercise> = emptyMap(),
    open: (String) -> Unit,
) {
    org.racedaydreams.coach.strength.ExerciseBrowseScreen(
        state, { model.strength.saveExercise(it) }, open,
        { model.exerciseExclusion(it, null) }, createClassifiedCustom, customMetadata,
    )
}
@Composable
fun ExerciseDetail(
    state: CoachUiState,
    model: CoachViewModel,
    id: String?,
    customMetadata: CustomStrengthExercise? = null,
    section: String = "Overview",
    openExercise: ((String) -> Unit)? = null,
    source: (String) -> Unit = {},
) = SharedExerciseDetail(
    state = state,
    id = id,
    onExerciseChoice = { exercise, favourite, archived ->
        model.strength.exerciseChoice(exercise, favourite, archived)
    },
    onExclusion = { exercise, reason -> model.exerciseExclusion(exercise, reason) },
    onSaveExercise = { model.strength.saveExercise(it) },
    onDeleteHistorical = { model.strength.deleteHistorical(it) },
    source = source,
    formatDate = ::friendlyDate,
    formatNumber = ::decimal,
    displaySet = StrengthMeasurements::display,
    technique = { TechniqueSection(it) },
    illustration = { exercise -> exerciseArtwork(exercise)?.let { art -> { IllustratedMovement(art) } } },
    customMetadata = customMetadata,
    initialSection = section,
    today = java.time.LocalDate.now(),
    asOf = java.time.Instant.now(),
    shortDate = ::shortDate,
    onAddName = model.strength::addExerciseName,
    onRemoveName = model.strength::removeExerciseName,
    openExercise = openExercise,
)

/** The exercise page opened on its Progress tab (0.25 Part 8F.4). */
fun exerciseProgressRoute(id: String) = "exercise/${android.net.Uri.encode(id)}?section=Progress"

/** From a workout: the short guide, which leads on to the whole article. */
fun exerciseGuideRoute(id: String) =
    "exercise/${android.net.Uri.encode(id)}?section=${android.net.Uri.encode("How to do it")}"
