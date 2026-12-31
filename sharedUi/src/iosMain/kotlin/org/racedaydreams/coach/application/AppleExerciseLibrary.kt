package org.racedaydreams.coach.application

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.roundToLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import org.racedaydreams.coach.*
import org.racedaydreams.coach.strength.SharedCustomStrengthExerciseScreen
import org.racedaydreams.coach.strength.SharedExerciseBrowseScreen
import org.racedaydreams.domain.UnitSystem
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.workouts.WorkoutMeasures
import platform.Foundation.NSUUID

@Composable
internal fun AppleExerciseLibrary(
    session: AppleCoachSession<*>,
    initialExercise: String? = null,
    initialSection: String = "Overview",
    /** Opens an exercise as its own page, whose Back returns to the list as it was left. */
    openExercise: ((String) -> Unit)? = null,
    /** Opens a recorded workout as its own page. */
    openRecord: ((String) -> Unit)? = null,
    back: () -> Unit,
) {
    val state by session.services.operations.state.collectAsState()
    val author by session.authoring.state.collectAsState()
    val metadata by
        produceState<Map<String, CustomStrengthExercise>?>(null, state.exercises) {
            try {
                value =
                    withContext(applicationIoDispatcher()) {
                        session.programming.customExercises().associateBy { it.exercise().id() }
                    }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                value = null
            }
        }
    var exerciseId by remember { mutableStateOf(initialExercise) }
    var sourceId by remember { mutableStateOf<String?>(null) }
    var custom by remember { mutableStateOf(false) }
    val open: (String) -> Unit = openExercise ?: { exerciseId = it }
    val id = exerciseId
    val source = sourceId
    val strength = session.services.strength
    when {
        source != null -> AppleStrengthRecord(state, source, session = session) { sourceId = null }
        custom -> {
            LaunchedEffect(session.authoring) { session.authoring.reload() }
            SharedCustomStrengthExerciseScreen(
                session.authoring,
                author,
                onBack = { custom = false },
                onSaved = { newId ->
                    session.services.operations.refresh()
                    custom = false
                    open(newId)
                },
            )
        }
        id != null -> {
            androidx.compose.foundation.layout.Column {
                // An exercise with its own page has the page's Back (UI-07).
                if (id != initialExercise)
                    androidx.compose.material3.TextButton(onClick = { exerciseId = null }) {
                        Text("Back to the Exercise Wiki")
                    }
                Box(Modifier.weight(1f)) {
                    if (state.exercises.none { it.id() == id }) Text("Exercise unavailable")
                    else
                    // Each article starts at its top, also when one leads to another.
                    key(id) {
                            SharedExerciseDetail(
                                state,
                                id,
                                strength::exerciseChoice,
                                strength::exerciseExclusion,
                                strength::saveExercise,
                                strength::deleteHistorical,
                                openRecord ?: { sourceId = it },
                                AppleCalendarDates::label,
                                ::number,
                                ::displaySet,
                                initialSection =
                                    if (id == initialExercise) initialSection else "Overview",
                                today = AppleCalendarDates.today(),
                                asOf = org.racedaydreams.recording.AppleRecordingClock.now(),
                                shortDate = AppleCalendarDates::label,
                                technique = { exercise ->
                                    if (
                                        !org.racedaydreams.coach.ConfigurableExerciseTechnique(
                                            exercise,
                                            false,
                                        )
                                    ) {
                                        val art = TechniqueIllustrations.forExercise(exercise)
                                        SharedTechniqueContent(
                                            TechniqueGuide.forExercise(exercise),
                                            art?.phases(),
                                            false,
                                            exercise,
                                        ) {
                                            AppleGuidanceArtwork(art)
                                        }
                                    }
                                },
                                customMetadata = metadata?.get(id),
                                onAddName = strength::addExerciseName,
                                onRemoveName = strength::removeExerciseName,
                                openExercise = open,
                                illustration = { exercise ->
                                    TechniqueIllustrations.forExercise(exercise)?.let { art ->
                                        { AppleGuidanceArtwork(art) }
                                    }
                                },
                            )
                        }
                }
            }
        }
        else ->
            androidx.compose.foundation.layout.Column {
                if (!org.racedaydreams.coach.LocalHostProvidesNavigation.current)
                    androidx.compose.material3.TextButton(onClick = back) { Text("Back to Gym") }
                Box(Modifier.weight(1f)) {
                    SharedExerciseBrowseScreen(
                        state,
                        onCreateCustom = strength::saveExercise,
                        open = open,
                        thumbnail = { exercise ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                                    AppleGuidanceImage(
                                        TechniqueIllustrations.forExercise(exercise),
                                        Modifier.size(44.dp),
                                        decorative = true,
                                    ) {
                                        Text(
                                            state.exercises
                                                .firstOrNull { it.id() == exercise }
                                                ?.name()
                                                ?.take(1)
                                                .orEmpty()
                                        )
                                    }
                                }
                            }
                        },
                        nextExerciseId = { NSUUID().UUIDString },
                        onRestore = { strength.exerciseExclusion(it, null) },
                        onCreateClassifiedCustom = { custom = true },
                        customMetadata = metadata.orEmpty(),
                    )
                }
            }
    }
}

private fun displaySet(
    set: StrengthSession.SetEntry,
    mass: MassUnit,
    units: UnitSystem,
    exerciseId: String? = null,
): String {
    val prefix =
        if (set.kilograms() > 0)
            "${number(mass.fromKilograms(set.kilograms()))} ${mass.name.lowercase()}" +
                SetDetailsPolicy.loadSuffix(set, exerciseId) +
                " × "
        else ""
    val duration = set.durationSeconds()
    if (duration != null)
        return prefix + StrengthMeasurementPolicy.duration(duration) + setExtras(set)
    val distance = set.distanceMetres()
    if (distance != null) {
        val imperial = units == UnitSystem.IMPERIAL
        return prefix +
            number(if (imperial) distance / 0.9144 else distance) +
            (if (imperial) " yd" else " m") +
            setExtras(set)
    }
    set.mainCalories()?.let {
        return "$prefix$it cal" + setExtras(set)
    }
    return "$prefix${set.reps()} reps${SetDetailsPolicy.countSuffix(set)}" + setExtras(set)
}

/** 0.24 Part 7D drop-set and setting labels; empty for older sets. */
private fun setExtras(set: StrengthSession.SetEntry): String =
    SetDetailsPolicy.extras(set)?.takeIf { it.isNotEmpty() }?.let { " · $it" }.orEmpty()

private fun number(value: Double): String {
    val tenths = (value * 10).roundToLong()
    return (tenths / 10).toString() + "." + kotlin.math.abs(tenths % 10)
}

@Composable
internal fun AppleStrengthRecord(
    state: CoachUiState,
    source: String,
    edit: (() -> Unit)? = null,
    openExercise: ((String) -> Unit)? = null,
    session: AppleCoachSession<*>? = null,
    back: () -> Unit,
) = CoachPage {
    if (!org.racedaydreams.coach.LocalHostProvidesNavigation.current) CoachButton("Back", back)
    CoachHeading("Recorded strength workout")
    val workout = state.strengthSessions.firstOrNull { it.id() == source }
    val newPbs = org.racedaydreams.coach.strength.rememberWorkoutPbs(state.strengthSessions)[source]
    val badges = org.racedaydreams.coach.strength.pastSetBadges(newPbs)
    if (workout == null)
        Text(
            "This workout is not in your training now. If you took it out, you can bring it back under Health and recovery."
        )
    else {
        val import = state.imports[source]
        val measures = session?.let { appleMeasures(it, source) } ?: WorkoutMeasures.NONE
        if (import != null && session != null && edit != null)
            AppleImportedWorkout(session, state, import.copy(measures = measures), workout, edit)
        // 0.24 Part 7D: edit or delete, as on Android.
        else if (edit != null) CoachButton("Edit or delete workout", edit)
        org.racedaydreams.coach.strength.GymAnalysis(workout, measures, state.massUnit)
        org.racedaydreams.coach.strength.WorkoutPbBadge(newPbs)
        CoachCard {
            org.racedaydreams.coach.strength.RecordedWorkout(
                workout,
                state.massUnit,
                state.profile?.preferences()?.units() == UnitSystem.IMPERIAL,
                badges,
                state.exercises.map { it.id() }.toSet(),
                openExercise,
            )
            if (workout.notes().isNotBlank()) Text(workout.notes())
        }
    }
}
