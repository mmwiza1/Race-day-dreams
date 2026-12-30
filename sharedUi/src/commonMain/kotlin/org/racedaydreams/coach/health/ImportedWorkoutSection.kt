@file:OptIn(ExperimentalLayoutApi::class)

package org.racedaydreams.coach.health

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import org.racedaydreams.coach.*
import org.racedaydreams.domain.health.HealthAccess
import org.racedaydreams.domain.health.HealthImportOutcome
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.strength.TrainingPlace
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.workouts.*

/** What the page of an imported workout needs from the phone. */
class ImportedWorkoutActions(
    val answer: (String, ImportedAnswers) -> Unit,
    /** Saves the effort of a workout that has no exercises yet. */
    val saveEffort: (StrengthSession) -> Unit,
    /** The planned session it was, or null for none. */
    val link: (String, String?) -> Unit,
    val addDetails: () -> Unit,
    val date: (LocalDate) -> String,
    val distance: (Double) -> String,
    val places: List<TrainingPlace> = emptyList(),
)

object ImportedText {
    fun length(seconds: Long): String = HealthText.duration(maxOf(1L, seconds / 60).toDouble())

    /** The app a workout came from, in words the athlete knows. */
    fun app(source: String): String = HealthText.source(source)

    /** "Samsung Health · Galaxy Watch6". */
    fun source(item: ImportedWorkout): String =
        listOfNotNull(HealthText.source(item.sourceApp), item.device).distinct().joinToString(" · ")

    fun day(item: ImportedWorkout): LocalDate =
        CalendarDates.atOffset(item.start, Offsets.ofTotalSeconds(item.offsetSeconds))

    /** One line for the form that adds exercises. */
    fun summary(item: ImportedWorkout, date: (LocalDate) -> String): String =
        "${item.chosenKind.label} · ${date(day(item))} · ${length(item.seconds)}\nFrom ${source(item)}"

    /** The kinds an athlete can choose; the catch-all is not an answer. */
    val kinds = ImportedKind.entries - ImportedKind.OTHER

    fun twin(kind: WorkoutTwin.Kind): String =
        when (kind) {
            WorkoutTwin.Kind.RUN -> "a run"
            WorkoutTwin.Kind.CLIMB -> "a climbing session"
            WorkoutTwin.Kind.STRENGTH -> "a gym workout you recorded here"
            WorkoutTwin.Kind.IMPORT -> "another imported workout"
        }
}

/** Where it came from, what was measured, and what the athlete can still say about it. */
@Composable
fun ImportedWorkoutSection(
    state: CoachUiState,
    item: ImportedWorkout,
    session: StrengthSession,
    actions: ImportedWorkoutActions,
) {
    val measures = item.measures
    val detail = remember(session) { WorkoutDetail.of(session) }
    Text(
        item.chosenKind.label,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.semantics { heading() },
    )
    item.title?.takeIf { it.isNotBlank() && it != item.chosenKind.label }?.let { Text(it) }
    Text(
        "${actions.date(ImportedText.day(item))}\nFrom ${ImportedText.source(item)}",
        Modifier.testTag("import-source"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    KpiGrid(
        listOfNotNull(
            Kpi("Duration", ImportedText.length(item.seconds), "Start to finish"),
            measures.activeSeconds
                ?.takeIf { it < item.seconds }
                ?.let { Kpi("Active time", ImportedText.length(it), "Without pauses") },
            measures.averageHeartRate?.let {
                Kpi(
                    "Average heart rate",
                    "${it.roundToInt()} bpm",
                    measures.highestHeartRate?.let { top -> "Highest ${top.roundToInt()} bpm" }
                        ?: "Whole workout",
                )
            },
            measures.activeCalories?.let {
                Kpi("Active calories", "${it.roundToInt()} kcal", "From moving")
            },
            measures.totalCalories?.let {
                Kpi("Total calories", "${it.roundToInt()} kcal", "Includes resting")
            },
            measures.metres
                ?.takeIf { it > 0 && item.chosenKind.showsDistance }
                ?.let { Kpi("Distance", actions.distance(it), "From your device") },
        )
    )
    if (measures.empty)
        QuietNote(
            "No heart rate or calories were shared for this workout. Your watch may not have measured them, or access is off."
        )
    if (item.goneAtSource)
        QuietNote(
            "${HealthText.source(item.sourceApp)} no longer has this workout. It stays here because you added something to it."
        )
    Button(
        actions.addDetails,
        Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch).testTag("import-details"),
        enabled = !state.busy,
    ) {
        Text(if (detail == WorkoutDetail.NONE) "Add exercise details" else "Edit exercise details")
    }
    if (detail == WorkoutDetail.NONE)
        QuietNote(
            "This already counts as a workout. Add exercises if you want sets, records and progress too."
        )
    PlannedAs(state, item, actions)
    if (detail == WorkoutDetail.NONE) EffortChoice(session, state.busy, actions.saveEffort)
    AboutImport(item, state.busy, actions)
}

@Composable
private fun EffortChoice(session: StrengthSession, busy: Boolean, save: (StrengthSession) -> Unit) {
    Text("How hard was it? (optional)", style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
    ) {
        for ((label, effort) in listOf("Light" to 3.0, "Moderate" to 6.0, "Hard" to 8.0)) {
            val chosen =
                when (label) {
                    "Light" -> session.rpe()?.let { it <= 4 } == true
                    "Hard" -> session.rpe()?.let { it >= 7 } == true
                    else -> session.rpe()?.let { it > 4 && it < 7 } == true
                }
            CoachFilterChip(
                chosen,
                { if (!chosen) save(session.withEffort(effort)) },
                { Text(label) },
                enabled = !busy,
            )
        }
    }
}

private fun StrengthSession.withEffort(effort: Double) =
    StrengthSession(
        id(),
        startedAt(),
        offset(),
        duration(),
        effort,
        notes(),
        exercises(),
        blocks(),
        remembered(),
    )

@Composable
private fun PlannedAs(state: CoachUiState, item: ImportedWorkout, actions: ImportedWorkoutActions) {
    val programme = state.gymProgramme
    val link = state.gymLinks[item.id]
    val linked = state.strengthPlannedDates[item.id]
    var choosing by rememberSaveable(item.id) { mutableStateOf(false) }
    val done = remember(state.gymLinks, state.strengthSessions) { programmeLinks(state).keys }
    val suggestions =
        remember(item, programme, done) {
            programme?.let { ImportedPlanMatch.suggestions(item, it, done) }.orEmpty()
        }
    if (link == null && linked == null && suggestions.isEmpty()) return
    Panel(Modifier.testTag("import-plan")) {
        if (link != null || linked != null) {
            val title =
                programme
                    ?.workouts()
                    ?.firstOrNull { it.id() == link?.prescribedSessionId() }
                    ?.definition()
                    ?.title()
            Text("Planned workout", style = MaterialTheme.typography.titleSmall)
            Text(listOfNotNull(title, linked?.let(actions.date)).joinToString(" · "))
            FlowRow(verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip)) {
                if (suggestions.isNotEmpty())
                    TextButton(
                        { choosing = !choosing },
                        Modifier.heightIn(min = CoachSpace.Touch),
                        enabled = !state.busy,
                    ) {
                        Text("Change")
                    }
                TextButton(
                    { actions.link(item.id, null) },
                    Modifier.heightIn(min = CoachSpace.Touch),
                    enabled = !state.busy,
                ) {
                    Text("Remove link")
                }
            }
        } else {
            Text("Was this a planned workout?", style = MaterialTheme.typography.titleSmall)
            Text("Nothing is linked unless you choose it.")
        }
        if (link == null && linked == null || choosing)
            for (option in suggestions.take(3)) TextButton(
                {
                    choosing = false
                    actions.link(item.id, option.workout.id())
                },
                Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch),
                enabled = !state.busy,
            ) {
                Text(
                    "${option.workout.definition().title()} · ${actions.date(option.workout.date())} · about ${option.workout.expectedMinutes()} min"
                )
            }
    }
}

@Composable
private fun AboutImport(item: ImportedWorkout, busy: Boolean, actions: ImportedWorkoutActions) {
    var removing by rememberSaveable(item.id) { mutableStateOf(false) }
    val answers = item.answers
    WhyDetails("Type, place and more") {
        Text("What was it?", style = MaterialTheme.typography.titleSmall)
        KindChips(item.chosenKind, busy) {
            actions.answer(item.id, answers.copy(kind = it.takeIf { kind -> kind != item.kind }))
        }
        Text("Mostly for (optional)", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
        ) {
            for (focus in WorkoutFocus.entries) CoachFilterChip(
                answers.focus == focus,
                {
                    actions.answer(
                        item.id,
                        answers.copy(focus = focus.takeIf { it != answers.focus }),
                    )
                },
                { Text(focus.label) },
                enabled = !busy,
            )
        }
        if (actions.places.isNotEmpty() || answers.placeName != null) {
            Text("Where (optional)", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
            ) {
                // The name is a copy, so a place deleted later still says where this was.
                if (answers.placeName != null && actions.places.none { it.id == answers.placeId })
                    CoachFilterChip(
                        true,
                        { actions.answer(item.id, answers.copy(placeId = null, placeName = null)) },
                        { Text(answers.placeName.orEmpty()) },
                        enabled = !busy,
                    )
                for (place in actions.places) {
                    val on = answers.placeId == place.id
                    CoachFilterChip(
                        on,
                        {
                            actions.answer(
                                item.id,
                                if (on) answers.copy(placeId = null, placeName = null)
                                else answers.copy(placeId = place.id, placeName = place.name),
                            )
                        },
                        { Text(place.name) },
                        enabled = !busy,
                    )
                }
            }
        }
        TextButton(
            { removing = true },
            Modifier.heightIn(min = CoachSpace.Touch).testTag("import-remove"),
            enabled = !busy,
        ) {
            Text("Take out of my training")
        }
    }
    if (removing)
        AlertDialog(
            onDismissRequest = { removing = false },
            title = { Text("Take this workout out?") },
            text = {
                Text(
                    "It will no longer count here and will not be imported again. The original in ${HealthText.source(item.sourceApp)} does not change. You can bring it back under Health and recovery."
                )
            },
            confirmButton = {
                TextButton({
                    removing = false
                    actions.answer(item.id, answers.copy(removed = true))
                }) {
                    Text("Take out")
                }
            },
            dismissButton = { TextButton({ removing = false }) { Text("Cancel") } },
        )
}

@Composable
private fun KindChips(chosen: ImportedKind?, busy: Boolean, choose: (ImportedKind) -> Unit) =
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
    ) {
        for (kind in ImportedText.kinds) CoachFilterChip(
            chosen == kind,
            { choose(kind) },
            { Text(kind.label) },
            enabled = !busy,
        )
    }

/**
 * Imports the app cannot place by itself: one that covers the same minutes as something else, and
 * one whose type the source did not say. Until answered they do not count, so nothing is doubled.
 */
@Composable
fun ImportedQuestions(
    state: GymImportState,
    date: (LocalDate) -> String,
    answer: (String, ImportedAnswers) -> Unit,
) {
    val asked = state.questions.mapNotNull { q -> state.workout(q.importId)?.let { q to it } }
    val unknown =
        state.workouts.filter {
            it.unknown &&
                !it.answers.removed &&
                it.answers.sameAs == null &&
                it.id !in state.counted &&
                asked.none { (_, item) -> item.id == it.id }
        }
    if (asked.isEmpty() && unknown.isEmpty()) return
    Panel(Modifier.testTag("import-questions")) {
        Text(
            "Imported workouts to check",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text("These do not count until you answer.")
        state.failed?.let { FormMessage(it) }
        for ((question, item) in asked.take(SHOWN)) {
            Text(line(item, date), style = MaterialTheme.typography.titleSmall)
            Text(
                "This overlaps ${ImportedText.twin(question.twin.kind)} at the same time. Was it the same workout?"
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CoachSpace.Related),
                verticalArrangement = Arrangement.spacedBy(CoachSpace.Related),
            ) {
                OutlinedButton(
                    { answer(item.id, item.answers.copy(sameAs = question.twin)) },
                    Modifier.heightIn(min = CoachSpace.Touch).semantics {
                        contentDescription = "Same workout, ${line(item, date)}"
                    },
                ) {
                    Text("Same workout")
                }
                OutlinedButton(
                    {
                        answer(
                            item.id,
                            item.answers.copy(
                                separateFrom = item.answers.separateFrom + question.twin
                            ),
                        )
                    },
                    Modifier.heightIn(min = CoachSpace.Touch).semantics {
                        contentDescription = "Two workouts, ${line(item, date)}"
                    },
                ) {
                    Text("Two workouts")
                }
            }
        }
        for (item in unknown.take((SHOWN - asked.size).coerceAtLeast(0))) {
            Text(line(item, date), style = MaterialTheme.typography.titleSmall)
            Text("${HealthText.source(item.sourceApp)} did not say what this was.")
            KindChips(null, state.busy) { answer(item.id, item.answers.copy(kind = it)) }
            TextButton(
                { answer(item.id, item.answers.copy(removed = true)) },
                Modifier.heightIn(min = CoachSpace.Touch).semantics {
                    contentDescription = "Not gym training, ${line(item, date)}"
                },
            ) {
                Text("Not gym training")
            }
        }
        val more = asked.size + unknown.size - SHOWN
        if (more > 0) Text("$more more after these.")
    }
}

private fun line(item: ImportedWorkout, date: (LocalDate) -> String) =
    "${item.chosenKind.label} · ${date(ImportedText.day(item))} · ${ImportedText.length(item.seconds)}"

private const val SHOWN = 3

/** Home: yesterday's or today's imported workout, while its exercises are still unknown. */
@Composable
fun RecentImportCard(state: CoachUiState, today: LocalDate, quick: (String) -> Unit) {
    val item =
        remember(state.imports, state.strengthSessions, today) { recentImport(state, today) }
            ?: return
    SemanticCard(Tile.Insight) {
        Text(
            "${item.chosenKind.label} · ${ImportedText.length(item.seconds)}",
            style = MaterialTheme.typography.titleMedium,
        )
        Text("From ${HealthText.source(item.sourceApp)}. It counts as done.")
        TextButton(
            { quick("strength/source/${item.id}") },
            Modifier.heightIn(min = CoachSpace.Touch).testTag("home-import"),
        ) {
            Text("Add what you did")
        }
    }
}

internal fun recentImport(state: CoachUiState, today: LocalDate): ImportedWorkout? =
    state.strengthSessions
        .filter { it.id() in state.imports && WorkoutDetail.of(it) == WorkoutDetail.NONE }
        .maxByOrNull { it.startedAt() }
        ?.let { state.imports[it.id()] }
        ?.takeIf { today.toEpochDay() - ImportedText.day(it).toEpochDay() in 0..1 }

/** What the settings panel needs from the phone. */
class GymImportActions(
    val state: GymImportState,
    /** The system's own permission request, then the switch. */
    val turnOn: () -> Unit,
    val turnOff: (forget: Boolean) -> Unit,
    val sync: (readAgain: Boolean) -> Unit,
    val answer: (String, ImportedAnswers) -> Unit,
)

@Composable
fun GymImportPanel(
    actions: GymImportActions,
    provider: String,
    hidesRefusal: Boolean,
    manage: (() -> Unit)?,
    moment: (Instant) -> String,
    date: (LocalDate) -> String,
) {
    val state = actions.state
    if (!state.loaded || !state.available) return
    var stopping by rememberSaveable { mutableStateOf(false) }
    ImportedQuestions(state, date, actions.answer)
    ExpressiveSection("Gym workouts from $provider", Glyph.DUMBBELL, ChartHue.BLUE) {
        val last = state.progress?.lastSuccess
        Text(
            when {
                !state.on ->
                    "Off. Turn this on if a watch or another app records your gym workouts."
                state.busy -> "Reading gym workouts…"
                state.access == HealthAccess.NOT_ALLOWED ->
                    "$provider does not allow this app to read workouts yet."
                last == null -> "On. Nothing has been read yet."
                else ->
                    "On. ${state.counted.size} ${if (state.counted.size == 1) "workout counts" else "workouts count"} as training. Last read ${moment(last)}."
            },
            Modifier.testTag("gym-import-status").semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (
            state.on &&
                state.progress?.let {
                    it.outcome == HealthImportOutcome.FAILED || it.failure != null
                } == true
        )
            Text(
                "The last update did not finish. Your workouts are kept, and the app will try again."
            )
        if (!state.on || state.access == HealthAccess.NOT_ALLOWED)
            Button(
                actions.turnOn,
                Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("gym-import-on"),
                enabled = !state.busy,
            ) {
                Text(if (state.on) "Allow access" else "Import gym workouts")
            }
        if (state.connected) {
            OutlinedButton(
                { actions.sync(false) },
                Modifier.fillMaxWidth().heightIn(min = 48.dp),
                enabled = !state.busy,
            ) {
                Text("Update now")
            }
            for (kind in WorkoutMeasures.Kind.entries) {
                val access = state.measures[kind] ?: continue
                Row(
                    Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(kind.label, Modifier.weight(1f))
                    Text(
                        when (access) {
                            HealthAccess.ALLOWED -> "Shared"
                            HealthAccess.HIDDEN -> "Shown when available"
                            HealthAccess.NOT_ALLOWED -> "Not shared"
                            HealthAccess.UNSUPPORTED -> "Not on this phone"
                        },
                        Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (state.measures.values.any { it == HealthAccess.NOT_ALLOWED } && manage != null)
                TextButton(manage, Modifier.heightIn(min = 48.dp)) { Text("Change access") }
            TextButton(
                { actions.sync(true) },
                Modifier.heightIn(min = 48.dp),
                enabled = !state.busy,
            ) {
                Text("Read everything again")
            }
        }
        if (state.on)
            TextButton(
                { stopping = true },
                Modifier.heightIn(min = 48.dp).testTag("gym-import-off"),
            ) {
                Text("Stop importing")
            }
        SetAside(state, date, actions.answer)
        WhyDetails(
            "Workout type, times, heart rate, calories and distance are copied to this phone. You can add exercises to them; an update from $provider never changes what you added. " +
                "Most watches do not share exercises or weights, so these are asked from you. Nothing here is written back to $provider, and the original is never changed. " +
                "Heart rate and calories are not in backups; they are read again. " +
                if (hidesRefusal)
                    "Apple does not tell apps when access is refused, so missing readings may mean either."
                else "Older workouts may need access to past data in $provider.",
            "How this works",
        )
    }
    if (stopping)
        AlertDialog(
            onDismissRequest = { stopping = false },
            title = { Text("Stop importing gym workouts?") },
            text = {
                Text(
                    "You can keep the workouts that are here. If you remove them, those you added something to still stay."
                )
            },
            confirmButton = {
                TextButton({
                    stopping = false
                    actions.turnOff(false)
                }) {
                    Text("Stop and keep")
                }
            },
            dismissButton = {
                TextButton({
                    stopping = false
                    actions.turnOff(true)
                }) {
                    Text("Stop and remove")
                }
                TextButton({ stopping = false }) { Text("Cancel") }
            },
        )
}

/** Taken out, or the same as something else: both can be undone here. */
@Composable
private fun SetAside(
    state: GymImportState,
    date: (LocalDate) -> String,
    answer: (String, ImportedAnswers) -> Unit,
) {
    val aside = state.workouts.filter { it.answers.removed || it.answers.sameAs != null }
    if (aside.isEmpty()) return
    WhyDetails("Workouts that do not count (${aside.size})") {
        for (item in aside.take(30)) {
            Text(line(item, date), style = MaterialTheme.typography.titleSmall)
            Text(
                if (item.answers.removed) "You took this out."
                else
                    "You said this is the same as ${ImportedText.twin(item.answers.sameAs!!.kind)}, which counts instead."
            )
            TextButton(
                { answer(item.id, item.answers.copy(removed = false, sameAs = null)) },
                Modifier.heightIn(min = 48.dp).semantics {
                    contentDescription = "Undo, ${line(item, date)}"
                },
                enabled = !state.busy,
            ) {
                Text("Undo")
            }
        }
    }
}
