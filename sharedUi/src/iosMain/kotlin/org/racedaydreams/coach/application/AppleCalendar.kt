package org.racedaydreams.coach.application

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import kotlinx.datetime.TimeZone
import org.racedaydreams.coach.*
import org.racedaydreams.domain.UnitSystem
import org.racedaydreams.domain.coaching.goalFor
import org.racedaydreams.domain.presentation.CalendarData
import org.racedaydreams.domain.presentation.StrengthPrescriptionText
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.recording.AppleRecordingClock
import org.racedaydreams.reminders.KotlinxReminderCalendar

internal object AppleCalendarDates : CoachCalendarDates {
    override fun today(): LocalDate =
        KotlinxReminderCalendar.at(AppleRecordingClock.now(), TimeZone.currentSystemDefault().id)
            .date

    override fun parse(value: String): LocalDate =
        kotlinx.datetime.LocalDate.parse(value).let {
            CalendarDates.of(it.year, it.monthNumber, it.dayOfMonth)
        }

    override fun shiftMonth(date: LocalDate, months: Long): LocalDate {
        val shifted = date.getYear().toLong() * 12 + date.getMonthValue() - 1 + months
        val start = CalendarDates.of(shifted.floorDiv(12L).toInt(), shifted.mod(12L).toInt() + 1, 1)
        val next =
            if (start.getMonthValue() == 12) CalendarDates.of(start.getYear() + 1, 1, 1)
            else CalendarDates.of(start.getYear(), start.getMonthValue() + 1, 1)
        return start.plusDays(
            (date.getDayOfMonth() - 1L).coerceAtMost(next.toEpochDay() - start.toEpochDay() - 1)
        )
    }

    override fun monthStart(date: LocalDate): LocalDate =
        CalendarDates.of(date.getYear(), date.getMonthValue(), 1)

    override fun weekStart(date: LocalDate): LocalDate =
        date.minusDays(date.getDayOfWeek().getValue() - 1L)

    override fun label(date: LocalDate): String =
        "${date.getDayOfMonth()} ${monthName(date).take(3)} ${date.getYear()}"

    override fun monthLabel(date: LocalDate): String = "${monthName(date)} ${date.getYear()}"

    private fun monthName(date: LocalDate): String = months[date.getMonthValue() - 1]

    private val months =
        listOf(
            "January",
            "February",
            "March",
            "April",
            "May",
            "June",
            "July",
            "August",
            "September",
            "October",
            "November",
            "December",
        )
}

/**
 * Whether a calendar detail shows its own "Back to calendar" control. Not when the host provides
 * navigation and the detail is the page's own destination: there the native Back already returns to
 * the preceding destination, and the in-page control would show a calendar inside that page.
 */
internal fun calendarDetailNeedsInPageBack(hostProvidesNavigation: Boolean, openedAsPage: Boolean) =
    !(hostProvidesNavigation && openedAsPage)

/** A planned strength session: what it contains, and starting it. */
@Composable
private fun AppleStrengthSession(
    session: AppleCoachSession<*>,
    state: CoachUiState,
    planned: StrengthDestination.Planned,
    start: () -> Unit,
) {
    // The day's sessions are chosen in Gym now, which records actual sets separately.
    val authored = state.authoredGymProgramme
    if (authored != null) {
        org.racedaydreams.coach.strength.SharedAuthoredProgrammeWorkout(
            authored,
            planned.id,
            start,
            AppleCalendarDates::label,
        ) {
            appleGymTarget(it, state.massUnit)
        }
        return
    }
    val workout = state.gymProgramme?.sessions()?.firstOrNull { it.id() == planned.id } ?: return
    CoachPage {
        CoachHeading(workout.title())
        Text(AppleCalendarDates.label(workout.date()))
        workout.exercises().forEach { exercise ->
            CoachCard {
                Text(
                    state.exercises.firstOrNull { it.id() == exercise.exerciseId() }?.name()
                        ?: "Exercise unavailable",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    exercise.seconds()?.let { "${exercise.sets()} sets of $it seconds" }
                        ?: exercise.metres()?.let { "${exercise.sets()} sets of $it metres" }
                        ?: "${exercise.sets()} sets of ${exercise.minimumReps()}–${exercise.maximumReps()} repetitions"
                )
            }
        }
        CoachButton("Start workout", start)
    }
}

@Composable
internal fun AppleCalendar(
    session: AppleCoachSession<*>,
    initialWorkout: String?,
    /** A strength session opened as its own page. */
    strengthId: String? = null,
    startPlanned: (String) -> Unit,
    startStrength: (LocalDate) -> Unit,
    openStrength: (String) -> Unit,
    strengthHistory: () -> Unit = {},
    record: @Composable (String) -> Unit = {},
    activity: (String) -> Unit,
    openExercise: ((String) -> Unit)? = null,
    climb: (String?) -> Unit = {},
    createStrength: () -> Unit = {},
    openRaces: () -> Unit = {},
) {
    val state by session.services.operations.state.collectAsState()
    val imperial = state.profile?.preferences()?.units() == UnitSystem.IMPERIAL
    var plannedId by remember(initialWorkout) { mutableStateOf(initialWorkout) }
    val runId = plannedId
    // N23-28: a workout opened as its own native page (from Home, Plan, Strength or a reminder) has
    // the native Back, which returns to where it was opened from. Only a workout chosen inside the
    // calendar itself needs the in-page control to return to the calendar.
    val inPageBack =
        calendarDetailNeedsInPageBack(
            LocalHostProvidesNavigation.current,
            openedAsPage = initialWorkout != null,
        )
    when {
        runId != null ->
            CoachPage {
                if (inPageBack) CoachButton("Back to calendar") { plannedId = null }
                val workout =
                    (state.currentPlan?.plan()?.workouts() ?: state.plannedWorkouts).firstOrNull {
                        it.id() == runId
                    }
                if (workout == null) Text("This planned workout is unavailable.")
                else {
                    CoachHeading(CalendarData.label(workout))
                    Text(AppleCalendarDates.label(workout.date()))
                    workout.distanceKm()?.let { Text(distanceLabel(it * 1_000, imperial)) }
                    workout.duration()?.let { Text("${it.getSeconds() / 60} min planned") }
                    val completed =
                        state.runResponses.any { it.plannedWorkoutId() == runId } ||
                            state.activities.any { it.plannedWorkoutId() == runId }
                    val hyroxRace =
                        workout.category() == org.racedaydreams.domain.WorkoutCategory.RACE &&
                            state.currentPlan?.goalFor(workout, state.races)?.distance() ==
                                org.racedaydreams.domain.RaceDistance.HYROX
                    if (state.currentPlan != null && !completed && !hyroxRace) {
                        CoachButton("Start with Live Coach") { startPlanned(runId) }
                    }
                    val plan = state.currentPlan
                    if (
                        plan != null &&
                            !completed &&
                            workout.date().toEpochDay() >= AppleCalendarDates.today().toEpochDay()
                    )
                        org.racedaydreams.coach.RunningPreparationPanel(
                            session.services.preparation,
                            workout,
                            plan.goalFor(workout, state.races).distance().kilometres(),
                            state.activities,
                            state.strengthSessions,
                            onGuide = openExercise,
                        )
                    workout.segments().forEach { segment ->
                        CoachCard {
                            Text(
                                segment.kind().name.lowercase().replace('_', ' ').replaceFirstChar {
                                    it.uppercase()
                                }
                            )
                            segment.duration()?.let { Text("${it.getSeconds() / 60} min") }
                            segment.distanceKm()?.let { Text(distanceLabel(it * 1_000, imperial)) }
                            segment.rpe()?.let {
                                Text(
                                    "Aim for a ${StrengthPrescriptionText.effortDescription(it)} effort."
                                )
                            }
                        }
                    }
                }
            }
        strengthId != null ->
            // One rule for planned, recorded and missing sessions on both platforms (NAV-01).
            when (val open = state.strengthDestination(strengthId)) {
                is StrengthDestination.Recorded ->
                    record(open.id)
                is StrengthDestination.Planned ->
                    AppleStrengthSession(session, state, open) { startStrength(open.date) }
                StrengthDestination.Missing ->
                    if (!state.loading) StrengthSessionMissing(createStrength, strengthHistory)
            }
        else ->
            SharedActivityCalendarScreen(
                state = state,
                onViewChange = { session.services.settings.setting("calendar.view", it) },
                workout = { plannedId = it },
                strength = openStrength,
                activity = activity,
                dates = AppleCalendarDates,
                distanceLabel = { distanceLabel(it, imperial) },
                strengthAction = "View workout",
                climb = climb,
                createStrength = createStrength,
                openRaces = openRaces,
                history = { AppleHistoryScreen(session, open = activity) },
            )
    }
}
