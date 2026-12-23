@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach.climbing

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.domain.time.LocalDate

private fun projectLine(summary: ClimbingProjectHistory.Summary): String =
    if (summary.entries.isEmpty()) "No attempts recorded yet"
    else
        "${if (summary.sentOn != null) "Sent" else "Not sent yet"} · ${plural(summary.attempts, "recorded attempt")} in ${plural(summary.sessions, "session")}"

/** Active projects first, archived ones behind a heading; a project opens its history. */
@Composable
fun SharedClimbingProjects(
    model: SharedBoulderingCoordinator,
    onBack: () -> Unit,
    openProject: (String) -> Unit,
    appBarBack: Boolean = false,
) = CoachPage {
    val state by model.state.collectAsState()
    var creating by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(model) { if (state.loading) model.refresh() }
    if (!appBarBack) BackRow(onBack)
    ScreenHeader(Discipline.BOULDERING, Glyph.PEAK, "Bouldering", "Projects")
    Text("A project follows one problem across sessions, so you can see every recorded try.")
    Button(
        { creating = true },
        Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("climbing-new-project"),
    ) {
        Text("New project")
    }
    Feedback(state)
    val (archived, active) = state.projects.partition { it.archived }
    if (active.isEmpty()) Panel { Text("No projects yet.") }
    else ProjectRows(active, state, openProject)
    if (archived.isNotEmpty()) {
        SectionLabel("Archived", Glyph.LIST, ChartHue.PLUM)
        ProjectRows(archived, state, openProject)
    }
    if (creating)
        ProjectEditor(null, state, { creating = false }) { name, pick, venue, notes ->
            creating = false
            openProject(model.createProject(name, pick.first, venue, notes, pick.second))
        }
}

@Composable
internal fun ProjectRows(
    projects: List<ClimbingProject>,
    state: BoulderingState,
    open: (String) -> Unit,
) =
    ActionGroup(null) {
        projects.forEach { project ->
            ActionRow(
                project.title,
                projectLine(
                    remember(project, state.sessions) {
                        ClimbingProjectHistory.summary(project, state.sessions)
                    }
                ),
                state.scales.label(project.grade, project.gym),
                tag = "climbing-project-${project.id}",
            ) {
                open(project.id)
            }
        }
    }

/** One project: what was recorded for it, session by session. */
@Composable
fun SharedClimbingProject(
    model: SharedBoulderingCoordinator,
    projectId: String,
    friendlyDate: (LocalDate) -> String,
    onBack: () -> Unit,
    openDetail: (String) -> Unit,
    appBarBack: Boolean = false,
) = CoachPage {
    val state by model.state.collectAsState()
    var editing by rememberSaveable { mutableStateOf(false) }
    var removing by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(model) { if (state.loading) model.refresh() }
    if (!appBarBack) BackRow(onBack)
    val project = state.projects.firstOrNull { it.id == projectId }
    if (project == null) {
        CoachHeading("Project")
        Text(if (state.loading || state.busy) "Loading…" else "This project is no longer saved.")
        return@CoachPage
    }
    val summary =
        remember(project, state.sessions) {
            ClimbingProjectHistory.summary(project, state.sessions)
        }
    HeroSurface(
        Discipline.BOULDERING,
        Glyph.PEAK,
        when {
            project.archived -> "Archived project"
            summary.sentOn != null -> "Project sent"
            else -> "Project"
        },
    ) {
        HeroTitle(project.title)
        listOfNotNull(
                state.scales.label(project.grade, project.gym),
                project.venue.ifBlank { null },
            )
            .takeIf { it.isNotEmpty() }
            ?.let { Text(it.joinToString(" · ")) }
        summary.sentOn?.let {
            Text(
                "Sent ${friendlyDate(it)} after ${plural(summary.attemptsToSend ?: 0, "recorded attempt")}"
            )
        }
    }
    Feedback(state)
    if (summary.entries.isEmpty())
        Panel {
            Text("No attempts recorded yet.")
            QuietNote("While logging a session, add the problem and choose this project.")
        }
    else {
        Panel {
            KpiGrid(
                listOf(
                    Kpi("Recorded attempts", summary.attempts.toString(), "All sessions"),
                    Kpi("Sessions", summary.sessions.toString(), "With this project"),
                    Kpi("First tried", summary.firstTried?.let(friendlyDate) ?: "None", ""),
                    Kpi("Last tried", summary.lastTried?.let(friendlyDate) ?: "None", ""),
                )
            )
            QuietNote("Attempts you made before logging them here are not counted.")
        }
        ExpressiveSection(
            "History",
            Glyph.LIST,
            ChartHue.PLUM,
            contentPadding = PaddingValues(vertical = 8.dp),
        ) {
            summary.entries.forEach { entry ->
                ActionRow(
                    friendlyDate(entry.session.date()),
                    "${entry.problem.outcome} · ${plural(entry.problem.attempts, "attempt")}",
                    state.scales.label(entry.problem.grade, entry.problem.gym),
                ) {
                    openDetail(entry.session.id)
                }
                TextButton(
                    { model.unlink(project.id, entry.session.id, entry.problem.id) },
                    Modifier.padding(horizontal = 8.dp).heightIn(min = 48.dp),
                ) {
                    Text("Not this project")
                }
            }
        }
    }
    if (project.notes.isNotBlank())
        ExpressiveSection("Notes", Glyph.LIST, ChartHue.PLUM) { Text(project.notes) }
    OutlinedButton({ editing = true }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text("Edit project")
    }
    TextButton(
        { model.saveProject(project.copy(archived = !project.archived)) },
        Modifier.heightIn(min = 48.dp),
    ) {
        Text(if (project.archived) "Make active again" else "Archive project")
    }
    TextButton({ removing = true }, Modifier.heightIn(min = 48.dp)) {
        Text("Delete project…", color = MaterialTheme.colorScheme.error)
    }
    if (editing)
        ProjectEditor(project, state, { editing = false }) { name, pick, venue, notes ->
            editing = false
            model.saveProject(
                project.copy(
                    name = name,
                    grade = pick.first,
                    venue = venue,
                    notes = notes,
                    gym = pick.second,
                )
            )
        }
    if (removing) {
        val delete = {
            removing = false
            model.deleteProject(project.id)
            onBack()
        }
        AlertDialog(
            onDismissRequest = { removing = false },
            title = { Text("Delete this project?") },
            text = { Text("Your sessions and the climbs in them stay as they are.") },
            confirmButton = { TextButton(delete) { Text("Delete project") } },
            dismissButton = { TextButton({ removing = false }) { Text("Keep") } },
        )
    }
}

@Composable
internal fun ProjectEditor(
    initial: ClimbingProject?,
    state: BoulderingState,
    dismiss: () -> Unit,
    save: (String, Pair<ClimbingGrade?, GymGradeRef?>, String, String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initial?.name.orEmpty()) }
    val start = remember {
        GradePick.of(initial?.grade, initial?.gym, state.gradeSystem, state.scales)
    }
    var source by rememberSaveable { mutableStateOf(start.source) }
    var value by rememberSaveable { mutableStateOf(start.value) }
    val pick = GradePick(source, value)
    val choices = remember(state.scales) { GradePick.choices(state.scales, initial?.gym) }
    var venue by rememberSaveable { mutableStateOf(initial?.venue.orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(initial?.notes.orEmpty()) }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(if (initial == null) "New project" else "Edit project") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    name,
                    { if (it.length <= ClimbingProblem.MAX_NAME) name = it },
                    label = { Text("Name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("project-name"),
                )
                OutlinedTextField(
                    venue,
                    { if (it.length <= ClimbingSession.MAX_LOCATION) venue = it },
                    label = { Text("Gym or crag (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                GradePicker(pick, choices) {
                    source = it.source
                    value = it.value
                }
                OutlinedTextField(
                    notes,
                    { if (it.length <= ClimbingSession.MAX_NOTES) notes = it },
                    label = { Text("Notes (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                {
                    save(name.trim(), pick.grade() to pick.gym(choices), venue.trim(), notes.trim())
                },
                Modifier.heightIn(min = 48.dp).testTag("project-save"),
            ) {
                Text("Save project")
            }
        },
        dismissButton = { TextButton(dismiss) { Text("Cancel") } },
    )
}

/** Climbs the climber intends to do. A plan has no programme behind it and prescribes nothing. */
@Composable
internal fun PlannedClimbs(
    model: SharedBoulderingCoordinator,
    state: BoulderingState,
    today: LocalDate,
    friendlyDate: (LocalDate) -> String,
    openSession: () -> Unit,
) {
    var adding by rememberSaveable { mutableStateOf(false) }
    val shown =
        state.planned.filter {
            it.state != PlannedClimb.State.COMPLETED &&
                it.date.toEpochDay() >= today.toEpochDay() - 7 &&
                (it.state == PlannedClimb.State.PLANNED ||
                    it.date.toEpochDay() >= today.toEpochDay())
        }
    ExpressiveSection(
        "Planned climbing",
        Glyph.CALENDAR,
        ChartHue.PLUM,
        trailing = { TextButton({ adding = true }) { Text("Plan a day") } },
    ) {
        if (shown.isEmpty()) Text("Plan a climbing day to see it on Home and in your Calendar.")
        shown.forEach { climb ->
            val past = climb.date.toEpochDay() < today.toEpochDay()
            Column(Modifier.fillMaxWidth().testTag("planned-climb-${climb.id}")) {
                Text(friendlyDate(climb.date), style = MaterialTheme.typography.titleMedium)
                if (climb.note.isNotBlank()) Text(climb.note)
                if (climb.state == PlannedClimb.State.CANCELLED) QuietNote("Cancelled")
                else if (past) QuietNote("Not logged")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (past && state.draft == null)
                        TextButton(
                            {
                                model.startPast(climb.date)
                                openSession()
                            },
                            Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("Log it")
                        }
                    if (!past)
                        TextButton(
                            {
                                model.saveClimb(
                                    climb.copy(
                                        state =
                                            if (climb.state == PlannedClimb.State.CANCELLED)
                                                PlannedClimb.State.PLANNED
                                            else PlannedClimb.State.CANCELLED
                                    )
                                )
                            },
                            Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(
                                if (climb.state == PlannedClimb.State.CANCELLED) "Plan it again"
                                else "Cancel"
                            )
                        }
                    TextButton({ model.removeClimb(climb.id) }, Modifier.heightIn(min = 48.dp)) {
                        Text("Remove")
                    }
                }
            }
        }
    }
    if (adding)
        PlanClimb(today, friendlyDate, { adding = false }) { date, note ->
            adding = false
            model.planClimb(date, note)
        }
}

@Composable
private fun PlanClimb(
    today: LocalDate,
    friendlyDate: (LocalDate) -> String,
    dismiss: () -> Unit,
    save: (LocalDate, String) -> Unit,
) {
    var days by rememberSaveable { mutableStateOf(0) }
    var note by rememberSaveable { mutableStateOf("") }
    val date = today.plusDays(days.toLong())
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Plan a climbing day") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(friendlyDate(date), style = MaterialTheme.typography.titleLarge)
                FlowRow {
                    TextButton({ days -= 1 }, Modifier.heightIn(min = 48.dp), enabled = days > 0) {
                        Text("‹ Earlier day")
                    }
                    TextButton(
                        { days += 1 },
                        Modifier.heightIn(min = 48.dp).testTag("plan-climb-later"),
                        enabled = days < 60,
                    ) {
                        Text("Later day ›")
                    }
                }
                OutlinedTextField(
                    note,
                    { if (it.length <= PlannedClimb.MAX_NOTE) note = it },
                    label = { Text("Note (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button({ save(date, note.trim()) }, Modifier.testTag("plan-climb-save")) {
                Text("Plan it")
            }
        },
        dismissButton = { TextButton(dismiss) { Text("Cancel") } },
    )
}
