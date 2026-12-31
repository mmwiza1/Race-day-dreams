@file:OptIn(ExperimentalLayoutApi::class)

package org.racedaydreams.coach.journeys

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import org.racedaydreams.coach.*
import org.racedaydreams.domain.activity.ActivityDates
import org.racedaydreams.domain.journeys.*
import org.racedaydreams.domain.journeys.DreamJourney.Status
import org.racedaydreams.domain.support.DreamCourses
import org.racedaydreams.domain.support.DreamRoutes
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.storage.SqliteDreamJourneys

private const val PROMISE =
    "Your runs stay exactly as they are. A journey changes no distance, pace, personal best or plan."

/** How a journey page shows things; the same for every page. */
class JourneyLook(val imperial: Boolean, val date: (LocalDate) -> String, val city: CityMap)

/** Settings › Training and Progress › Running lead here. */
@Composable
fun JourneysScreen(journeys: Journeys, look: JourneyLook, open: (String) -> Unit) {
    val state by journeys.state.collectAsState()
    var choosing by rememberSaveable { mutableStateOf(false) }
    var course by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(journeys) { journeys.reload() }
    CoachPage {
        FormMessage(state.error)
        if (!state.loaded) {
            if (state.error == null) CoachBusy("Reading your journeys")
            else TextButton(onClick = journeys::reload) { Text("Try again") }
            return@CoachPage
        }
        if (state.journeys.isEmpty())
            Text(
                "Cover a real marathon course with your ordinary runs, a few kilometres at a time."
            )
        state.main?.let { MainJourney(it, look) { open(it.journey.id) } }
        JourneyGroup("Other journeys", state, look, open) {
            !it.journey.primary && it.journey.status in UNDER_WAY
        }
        val chosen = course?.let(DreamCourses::of)
        when {
            chosen != null ->
                CoursePreview(chosen, state, look, back = { course = null }) { start ->
                    journeys.begin(chosen.routeId, start) {
                        course = null
                        choosing = false
                        open(it)
                    }
                }
            choosing || state.journeys.isEmpty() ->
                ActionGroup("Choose a course") {
                    DreamCourses.current().forEach {
                        ActionRow(
                            it.name,
                            "${it.place} · ${JourneyText.course(look.imperial)} · ${it.edition}",
                            tag = "course-${it.routeId}",
                        ) {
                            journeys.clearError()
                            course = it.routeId
                        }
                    }
                }
            else ->
                OutlinedButton(
                    onClick = { choosing = true },
                    Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch),
                ) {
                    Text("Choose another course")
                }
        }
        JourneyGroup("Completed", state, look, open) { it.journey.status == Status.COMPLETED }
        JourneyGroup("Archived", state, look, open) { it.journey.status == Status.ARCHIVED }
        QuietNote(PROMISE)
    }
}

private val UNDER_WAY = listOf(Status.ACTIVE, Status.PAUSED, Status.PLANNED)

@Composable
private fun JourneyGroup(
    title: String,
    state: Journeys.State,
    look: JourneyLook,
    open: (String) -> Unit,
    which: (JourneyProgress) -> Boolean,
) {
    val shown = state.journeys.filter(which).sortedByDescending { it.journey.createdAt }
    if (shown.isEmpty()) return
    ActionGroup(title) {
        shown.forEach {
            ActionRow(it.course.name, summary(it, look), tag = "journey-row") {
                open(it.journey.id)
            }
        }
    }
}

private fun day(at: org.racedaydreams.domain.time.Instant, look: JourneyLook) =
    look.date(ActivityDates.localDate(at, null))

private fun summary(value: JourneyProgress, look: JourneyLook): String {
    val finish = value.journey.completion
    return when {
        value.journey.status == Status.COMPLETED && finish != null ->
            "Finished ${day(finish.lastRun, look)} · ${plural(finish.runs, "run")}"
        value.journey.status == Status.PLANNED -> Status.PLANNED.label
        else -> "${value.journey.status.label} · ${JourneyText.progress(value, look.imperial)}"
    }
}

@Composable
private fun MainJourney(value: JourneyProgress, look: JourneyLook, open: () -> Unit) = Panel {
    Text(
        value.course.name,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.semantics { heading() },
    )
    JourneyCourseMap(value.course, 0.0, value.metres, look.imperial, look.city)
    JourneyFigures(value, look)
    CoachButton("Open journey", open)
}

@Composable
private fun JourneyFigures(value: JourneyProgress, look: JourneyLook) {
    Text(
        JourneyText.progress(value, look.imperial),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
    )
    val done = (value.metres / DreamCourses.METRES).toFloat().coerceIn(0f, 1f)
    LinearProgressIndicator(
        progress = { done },
        // The words above say the same.
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
    )
    if (!value.covered) Text("${JourneyText.distance(value.remaining, look.imperial)} to go")
    JourneyText.next(value, look.imperial)?.let { Text(it) }
}

@Composable
private fun CoursePreview(
    course: DreamCourses.Course,
    state: Journeys.State,
    look: JourneyLook,
    back: () -> Unit,
    begin: (Boolean) -> Unit,
) = Panel {
    Text(
        course.name,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.semantics { heading() },
    )
    Text("${course.place} · ${JourneyText.course(look.imperial)} · ${course.edition}")
    JourneyCourseMap(course, 0.0, 0.0, look.imperial, look.city)
    Landmarks(course, 0.0, look)
    AboutCourse(course)
    val main = state.main
    Text(
        if (main == null)
            "Start now, and runs you begin from this moment count by themselves. You can add earlier runs yourself."
        else
            "Start now, and new runs count here instead of for ${main.course.name}. That journey keeps its distance."
    )
    CoachButton("Start this journey") { if (!state.busy) begin(true) }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
    ) {
        TextButton(onClick = { begin(false) }, enabled = !state.busy) { Text("Save for later") }
        TextButton(onClick = back) { Text("Other courses") }
    }
}

@Composable
private fun AboutCourse(course: DreamCourses.Course) {
    WhyDetails(
        "Start: ${course.start}. Finish: ${course.finish}. ${course.approximate} The line is fitted to the official 42.195 km, so places on the map are approximate; your distance is exact. " +
            DreamRoutes.attribution(DreamRoutes.forId(course.routeId)),
        "About this course",
    )
}

/** The same numbers as on the map, in the order of running. */
@Composable
private fun Landmarks(course: DreamCourses.Course, metres: Double, look: JourneyLook) =
    Column(verticalArrangement = Arrangement.spacedBy(CoachSpace.Related)) {
        course.landmarks.forEachIndexed { index, place ->
            val passed = place.metres <= metres
            Text(
                "${index + 1}  ${place.label} · about ${JourneyText.about(place.metres, look.imperial)}" +
                    if (passed) " · passed" else "",
                fontWeight = if (passed) FontWeight.Bold else null,
            )
        }
    }

/** One journey: where it is, what moved it and everything the athlete can change. */
@Composable
fun JourneyScreen(
    journeys: Journeys,
    id: String,
    look: JourneyLook,
    openRun: (String) -> Unit,
    open: (String) -> Unit,
    gone: () -> Unit,
) {
    val state by journeys.state.collectAsState()
    var adding by rememberSaveable(id) { mutableStateOf(false) }
    LaunchedEffect(journeys, id) { journeys.reload() }
    CoachPage {
        val value = state.of(id)
        FormMessage(state.error)
        if (value == null) {
            when {
                state.loaded -> Text("This journey is no longer here.")
                state.error == null -> CoachBusy("Reading this journey")
                else -> TextButton(onClick = journeys::reload) { Text("Try again") }
            }
            return@CoachPage
        }
        CoachHeading(value.course.name)
        Text(status(value, state))
        Panel {
            JourneyCourseMap(value.course, 0.0, value.metres, look.imperial, look.city)
            JourneyFigures(value, look)
            QuietNote("A virtual position, separate from the routes you really ran.")
        }
        value.journey.completion?.let { Finished(value, it, look) }
        if (value.changedSinceCompletion) {
            Panel {
                Text(
                    "A run changed after you finished. ${JourneyText.distance(value.metres, look.imperial)} is counted now. Your finish stays recorded as it was."
                )
                if (value.journey.status == Status.COMPLETED)
                    OutlinedButton(onClick = { journeys.carryOn(id) }, enabled = !state.busy) {
                        Text("Carry on with this journey")
                    }
            }
        }
        Commands(journeys, value, state, open, gone)
        val moving = value.journey.status in listOf(Status.ACTIVE, Status.PAUSED)
        Runs(value, look, openRun, state.busy) { journeys.exclude(id, it) }
        if (moving) {
            if (adding) AddRuns(journeys, value, look, state) { adding = false }
            else
                OutlinedButton(
                    onClick = {
                        journeys.clearError()
                        adding = true
                    },
                    Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch),
                ) {
                    Text("Add earlier runs")
                }
        }
        Text(
            "Landmarks",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        Landmarks(value.course, value.metres, look)
        AboutCourse(value.course)
        WhyDetails(JourneyEligibility.EXPLANATION, "Which runs count")
        QuietNote(PROMISE)
    }
}

private fun status(value: JourneyProgress, state: Journeys.State): String {
    val journey = value.journey
    return when (journey.status) {
        Status.PLANNED -> "Not started. No runs count yet."
        Status.PAUSED -> "Paused. New runs do not count until you resume."
        Status.COMPLETED -> "Completed. New runs no longer count here."
        Status.ARCHIVED -> "Archived. New runs do not count here."
        Status.ACTIVE ->
            when {
                journey.primary && journey.automatic -> "In progress. New runs count by themselves."
                journey.primary -> "In progress. You add runs yourself."
                state.main != null ->
                    "In progress. New runs go to ${state.main!!.course.name}, your main journey."
                else -> "In progress. No journey is your main one, so new runs do not count."
            }
    }
}

@Composable
private fun Finished(value: JourneyProgress, finish: DreamJourney.Completion, look: JourneyLook) =
    Panel {
        Text(
            "Course completed",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        val first = ActivityDates.localDate(finish.firstRun, null)
        val last = ActivityDates.localDate(finish.lastRun, null)
        val days = (last.toEpochDay() - first.toEpochDay() + 1).toInt()
        Text("Finished on ${look.date(last)}.")
        Text(
            "${plural(finish.runs, "run")} over ${plural(days, "day")}, adding up to ${JourneyText.course(look.imperial)}."
        )
        QuietNote("A journey over ordinary runs. It is not a race time or a marathon result.")
    }

@Composable
private fun Commands(
    journeys: Journeys,
    value: JourneyProgress,
    state: Journeys.State,
    open: (String) -> Unit,
    gone: () -> Unit,
) {
    val id = value.journey.id
    val status = value.journey.status
    var removing by rememberSaveable(id) { mutableStateOf(false) }
    if (status == Status.PLANNED) CoachButton("Start this journey") { journeys.start(id) }
    if (status == Status.ACTIVE && !value.journey.primary)
        OutlinedButton(onClick = { journeys.primary(id) }, enabled = !state.busy) {
            Text("Make this my main journey")
        }
    if (status == Status.ACTIVE && value.journey.primary)
        CheckRow("Count new runs by themselves", value.journey.automatic, !state.busy) {
            journeys.automatic(id, it)
        }
    if (status == Status.PAUSED) CoachButton("Resume journey") { journeys.resume(id) }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
    ) {
        if (status == Status.ACTIVE)
            TextButton(onClick = { journeys.pause(id) }, enabled = !state.busy) { Text("Pause") }
        if (status == Status.COMPLETED)
            TextButton(
                onClick = {
                    // The same course again, on its newest line.
                    val newest = DreamCourses.current().firstOrNull { it.name == value.course.name }
                    journeys.begin((newest ?: value.course).routeId, start = true, open)
                },
                enabled = !state.busy,
            ) {
                Text("Run this course again")
            }
        if (status == Status.ARCHIVED)
            TextButton(onClick = { journeys.unarchive(id) }, enabled = !state.busy) {
                Text("Take out of the archive")
            }
        else
            TextButton(onClick = { journeys.archive(id) }, enabled = !state.busy) {
                Text("Archive")
            }
        TextButton(onClick = { removing = true }, enabled = !state.busy) { Text("Remove") }
    }
    if (removing)
        AlertDialog(
            onDismissRequest = { removing = false },
            title = { Text("Remove this journey?") },
            text = {
                Text(
                    "${value.course.name} and its progress go away for good. None of your runs is removed or changed."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        removing = false
                        journeys.remove(id, gone)
                    }
                ) {
                    Text("Remove journey")
                }
            },
            dismissButton = { TextButton(onClick = { removing = false }) { Text("Keep it") } },
        )
}

private const val FIRST = 10

@Composable
private fun Runs(
    value: JourneyProgress,
    look: JourneyLook,
    openRun: (String) -> Unit,
    busy: Boolean,
    leaveOut: (String) -> Unit,
) {
    var shown by rememberSaveable(value.journey.id) { mutableIntStateOf(FIRST) }
    Text(
        "Runs on this journey",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
    if (value.shares.isEmpty()) {
        Text("None yet.")
        return
    }
    val change = value.journey.status in listOf(Status.ACTIVE, Status.PAUSED)
    val newest = value.shares.asReversed()
    ActionGroup(null) {
        newest.take(shown).forEach { share ->
            val date = look.date(ActivityDates.localDate(share.run.activity))
            ActionRow(date, JourneyText.share(share, look.imperial), tag = "journey-run") {
                openRun(share.run.id)
            }
            if (change)
                TextButton(
                    onClick = { leaveOut(share.run.id) },
                    enabled = !busy,
                    modifier =
                        Modifier.heightIn(min = CoachSpace.Touch).semantics {
                            contentDescription = "Leave out the run of $date"
                        },
                ) {
                    Text("Leave out")
                }
        }
    }
    if (newest.size > shown)
        TextButton(onClick = { shown += 50 }) { Text("Show older runs (${newest.size - shown})") }
}

@Composable
private fun AddRuns(
    journeys: Journeys,
    value: JourneyProgress,
    look: JourneyLook,
    state: Journeys.State,
    done: () -> Unit,
) = Panel {
    val id = value.journey.id
    var loaded by remember(id) { mutableStateOf(false) }
    val runs by
        produceState<List<SqliteDreamJourneys.Available>?>(null, id, state.journeys) {
            this.value = journeys.available(id)
            loaded = true
        }
    Text(
        "Add earlier runs",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
    Text("Each run counts once, for the part no other journey uses.")
    val offered = runs
    when {
        !loaded -> CoachBusy("Reading your runs")
        offered == null -> Text("Your runs could not be read. They are safe. Try again later.")
        offered.isEmpty() -> Text("There is no other run with a known distance.")
        else ->
            offered.forEach { run ->
                val date = look.date(ActivityDates.localDate(run.run.activity))
                val move = run.left < 1
                Column {
                    Text(date, fontWeight = FontWeight.Bold)
                    Text(JourneyText.offered(run, look.imperial))
                    TextButton(
                        onClick = { journeys.include(id, run.run.id, move) },
                        enabled = !state.busy,
                        modifier =
                            Modifier.heightIn(min = CoachSpace.Touch).semantics {
                                contentDescription =
                                    if (move) "Move the run of $date here"
                                    else "Add the run of $date"
                            },
                    ) {
                        Text(if (move) "Move here" else "Add")
                    }
                }
            }
    }
    if (offered?.size == Journeys.MOST_OFFERED)
        QuietNote("The ${Journeys.MOST_OFFERED} newest runs are shown.")
    OutlinedButton(
        onClick = done,
        Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch).testTag("journey-add-done"),
    ) {
        Text("Done")
    }
}

/** On a run's own page: what this run gave to a journey, apart from its real route. */
@Composable
fun JourneyRunCards(
    journeys: Journeys,
    activityId: String,
    look: JourneyLook,
    open: (String) -> Unit,
) {
    val state by journeys.state.collectAsState()
    state.journeys.forEach { value ->
        val share = value.shares.firstOrNull { activityId in it.run.ids } ?: return@forEach
        Column(
            Modifier.testTag("journey-run-card"),
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Related),
        ) {
            Text(value.course.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "This run added ${JourneyText.distance(share.metres, look.imperial)}: from ${JourneyText.distance(share.before, look.imperial)} to ${JourneyText.distance(share.after, look.imperial)} of ${JourneyText.course(look.imperial)}."
            )
            JourneyCourseMap(value.course, share.before, share.after, look.imperial, look.city)
            val reached = JourneyProgress.reached(value.course, share)
            if (reached.isNotEmpty()) Text("You reached: ${reached.joinToString()}.")
            JourneyText.rest(share, value.course.name, look.imperial)?.let { Text(it) }
            QuietNote("A virtual journey. Your real route and figures are separate.")
            TextButton(
                onClick = { open(value.journey.id) },
                modifier = Modifier.heightIn(min = CoachSpace.Touch),
            ) {
                Text("Open journey")
            }
        }
    }
}

/** Whether a run is on any journey, so that its page can offer the card. */
fun Journeys.State.has(activityId: String): Boolean =
    journeys.any { j -> j.shares.any { activityId in it.run.ids } }

/** The Settings row. */
@Composable
fun JourneysRow(open: () -> Unit) =
    ActionGroup(null) {
        ActionRow(
            "Virtual journeys",
            "Cover a marathon course with your runs",
            tag = "settings-journeys",
            onClick = open,
        )
    }

/** While a run is recorded: where it would bring the journey that new runs count for. */
@Composable
fun LiveJourney(journeys: Journeys, metres: Double, look: JourneyLook) {
    val state by journeys.state.collectAsState()
    LaunchedEffect(journeys) { journeys.reload() }
    val value =
        state.main?.takeIf { it.journey.status == Status.ACTIVE && it.journey.automatic } ?: return
    var show by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { show = !show }) {
        Text(if (show) "Hide virtual journey" else "Virtual journey")
    }
    if (!show) return
    // Whole steps of ten metres, so that the line is not drawn again for every reading.
    val to = minOf(DreamCourses.METRES, value.metres + (metres / 10).toLong() * 10.0)
    Text(
        "${value.course.name}: ${JourneyText.distance(to, look.imperial)} of ${JourneyText.course(look.imperial)} with this run"
    )
    JourneyCourseMap(value.course, 0.0, to, look.imperial, look.city)
    QuietNote("It counts once the run is saved. This is not your real position.")
}
