package org.racedaydreams.coach.application

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import org.racedaydreams.coach.gymExerciseContext
import org.racedaydreams.coach.strength.*
import org.racedaydreams.domain.PaceCalculator
import org.racedaydreams.domain.presentation.StrengthPrescriptionText
import org.racedaydreams.domain.strength.GymWorkoutDefinition
import org.racedaydreams.domain.strength.SetDetailsPolicy
import org.racedaydreams.domain.strength.StrengthExercise
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.strength.TechniqueIllustrations
import org.racedaydreams.domain.time.Durations
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.reminders.KotlinxReminderCalendar

private enum class GymPage {
    ENTRY,
    BUILDER,
    WORKOUT,
}

@Composable
internal fun AppleGymScreen(
    session: AppleCoachSession<*>,
    plannedDate: LocalDate? = null,
    openExercise: ((String) -> Unit)? = null,
    openRoutine: ((String) -> Unit)? = null,
    openLibrary: (() -> Unit)? = null,
    recoveryCaution: Boolean = false,
    /** 0.35: a prepared workout is waiting in the builder. */
    builder: Boolean = false,
    back: () -> Unit,
) {
    val model = session.gym
    val state by model.state.collectAsState()
    val scope = rememberCoroutineScope()
    var alertError by remember { mutableStateOf<String?>(null) }
    var page by rememberSaveable { mutableStateOf(if (builder) GymPage.BUILDER else GymPage.ENTRY) }
    val workout = { page = GymPage.WORKOUT }
    val entry = {
        page = GymPage.ENTRY
        session.services.operations.refresh()
    }
    when (page) {
        GymPage.ENTRY ->
            SharedGymNowScreen(
                model,
                workout,
                { page = GymPage.BUILDER },
                back,
                state,
                AppleCalendarDates.today(),
                AppleCalendarDates::label,
                {
                    AppleCalendarDates.label(
                        KotlinxReminderCalendar.at(it, TimeZone.currentSystemDefault().id).date
                    )
                },
                { slot -> appleGymTarget(slot, state.massUnit) },
                // Native navigation (iOS 0.23) supplies Back from the overview; sub-sections keep
                // their in-content "Back to Gym now".
                plannedDate = plannedDate,
                appBarBack = org.racedaydreams.coach.LocalHostProvidesNavigation.current,
                backHandler = { _, _ -> },
                openLibrary = openLibrary,
                recoveryCaution = recoveryCaution,
            )
        GymPage.BUILDER ->
            SharedGymWorkoutBuilderScreen(
                model,
                state,
                workout,
                entry,
                ::gymExerciseContext,
                { slot -> appleGymTarget(slot, state.massUnit) },
                ::number,
            )
        GymPage.WORKOUT -> {
            // As on Android: the shared coordinator ticks the clock while the workout is visible,
            // and checkpoints the workout and stops ticking when the app goes to the background.
            DisposableEffect(model) {
                model.setWorkoutVisible(true)
                val visibility = AppleAppVisibility { visible -> model.setWorkoutVisible(visible) }
                onDispose {
                    visibility.close()
                    model.setWorkoutVisible(false)
                }
            }
            SharedGymWorkoutScreen(
                model,
                state,
                entry,
                { PaceCalculator.formatTime(Durations.ofMillis(it)) },
                { set, exercise -> actual(set, exercise, state.massUnit) },
                ::gymExerciseContext,
                { slot -> appleGymTarget(slot, state.massUnit) },
                AppleCalendarDates::label,
                exerciseThumbnail = { exerciseId ->
                    AppleGuidanceImage(
                        TechniqueIllustrations.forExercise(exerciseId),
                        Modifier.size(56.dp),
                        decorative = true,
                    ) {}
                },
                restControls = { slot, enabled ->
                    GymRestControls(
                        prefs = state.restPreferences,
                        timer = state.restTimer,
                        prescribedRestSeconds = model.preparation.restSuggestion(slot),
                        enabled = enabled,
                        notificationExplanation =
                            "Rest never blocks your next set. Completion alerts follow your iPhone notification settings.",
                        onAction = model::restAction,
                        onPreferencesChange = model::restPreferences,
                        onNotificationsChange = { notify ->
                            scope.launch {
                                try {
                                    alertError = null
                                    if (!notify || session.reminders.requestPermission()) {
                                        val prefs = model.state.value.restPreferences
                                        model.restPreferences(prefs.copy(notifications = notify))
                                    } else alertError = "Notification access is off."
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    alertError = "Could not change rest alerts."
                                }
                            }
                        },
                        showVibrationPreference = false,
                        slot = slot,
                        onUseTime = model::useTimedSeconds,
                        cues = state.cues,
                        onCuesChange = model::saveCues,
                    )
                    alertError?.let { Text(it) }
                },
                onGuide = openExercise,
                onMobility = openRoutine,
                onCue = { cues, countdown ->
                    // 1057 is the short system "tink", 1103 a shorter tick; the silent switch
                    // still applies. The countdown does not vibrate when it can sound, because
                    // the system vibration lasts longer than a tick.
                    if (cues.sound)
                        platform.AudioToolbox.AudioServicesPlaySystemSound(
                            if (countdown) 1103u else 1057u
                        )
                    if (cues.vibration && !(countdown && cues.sound))
                        platform.AudioToolbox.AudioServicesPlaySystemSound(
                            platform.AudioToolbox.kSystemSoundID_Vibrate
                        )
                },
            )
        }
    }
}

internal fun appleGymTarget(
    slot: GymWorkoutDefinition.Slot,
    unit: org.racedaydreams.domain.body.MassUnit = org.racedaydreams.domain.body.MassUnit.KG,
): String = buildString {
    append(StrengthPrescriptionText.instructions(slot).joinToString(" "))
    slot.target()?.effort()?.let { append(" ").append(StrengthPrescriptionText.effortDetails(it)) }
    slot.target()?.referenceLoadKg()?.let {
        append(" Optional reference: ")
            .append(org.racedaydreams.domain.presentation.MassText.label(it, unit))
            .append(".")
    }
}

private fun actual(
    set: StrengthSession.SetEntry,
    exercise: StrengthExercise,
    unit: org.racedaydreams.domain.body.MassUnit,
): String {
    val load =
        if (
            exercise.measurement().usesLoad() && exercise.mode() != StrengthExercise.Mode.BODYWEIGHT
        )
            "${org.racedaydreams.domain.presentation.MassText.label(set.kilograms(), unit)}" +
                "${org.racedaydreams.domain.strength.SetDetailsPolicy.loadSuffix(set, exercise.id())} · "
        else ""
    val task =
        when {
            exercise.measurement().usesReps() ->
                "${set.reps()} repetitions" +
                    org.racedaydreams.domain.strength.SetDetailsPolicy.countSuffix(set)
            set.durationSeconds() != null -> "${set.durationSeconds()} seconds"
            set.mainCalories() != null -> "${set.mainCalories()} machine calories"
            else ->
                "${number(requireNotNull(set.distanceMetres()))} metres" +
                    if (SetDetailsPolicy.distancePerDirection(exercise.id())) " per direction"
                    else ""
        }
    val effort =
        set.rpe()?.let { " · RPE ${number(it)}" }
            ?: set.repetitionsInReserve()?.let { " · RIR ${number(it)}" }.orEmpty()
    val extras =
        org.racedaydreams.domain.strength.SetDetailsPolicy.extras(set)?.let { " · $it" }.orEmpty()
    return load + task + effort + extras + if (set.warmUp()) " · warm-up" else ""
}

private fun number(value: Double): String = value.toString().removeSuffix(".0")
