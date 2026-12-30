package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.GymProgramme
import org.racedaydreams.domain.strength.StrengthProgramme

/** The current programme: every block and session, exactly as planned. */
@Composable
fun SharedAuthoredProgrammeOverview(
    programme: StrengthProgramme,
    open: (String) -> Unit,
    formatDate: (org.racedaydreams.domain.time.LocalDate) -> String,
    author: (() -> Unit)? = null,
    /** Six-week blocks from before 0.36, for reading only. */
    older: List<GymProgramme> = emptyList(),
    /** Reviews the workouts still to come (C1-25). */
    change: (() -> Unit)? = null,
    /** Fewer sessions, less time or other equipment for a while, and putting that back. */
    differentWeeks: (() -> Unit)? = null,
) {
    CoachPage {
        ScreenHeader(Discipline.STRENGTH, Glyph.CALENDAR, "Gym programme", programme.name())
        if (change != null) GymRowAction("Change future workouts", true, change)
        if (differentWeeks != null) GymRowAction("A few different weeks", true, differentWeeks)
        if (author != null) GymRowAction("Build my own programme", true, author)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "Programme version ${programme.revision()}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "${formatDate(programme.start())} – ${formatDate(programme.end())} · ${blockCount(programme.blocks().size)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        WhyDetails(programme.reason(), "Why this version?")
        if (programme.tradeoffs().isNotEmpty())
            WhyDetails(programme.tradeoffs().joinToString("\n"), "Programme trade-offs")
        programme.blocks().forEach { block ->
            // Block header: the block (phase) name, its dates and length, then its sessions.
            SectionLabel(
                block.name().replaceFirstChar { it.uppercase() },
                Glyph.FLAG,
                ChartHue.PLUM,
                caption =
                    "${formatDate(block.start())} – ${formatDate(block.end())} · ${block.weeks()} weeks",
            )
            Panel(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)) {
                WhyDetails(block.explanation(), "What these weeks are for")
                var limit by
                    remember(programme.id(), programme.revision(), block.id()) {
                        mutableIntStateOf(7)
                    }
                val chronological =
                    remember(block) { block.workouts().sortedBy { it.date().toEpochDay() } }
                chronological.take(limit).forEach { workout ->
                    HorizontalDivider()
                    GymSessionLink(
                        formatDate(workout.date()),
                        workout.definition().title(),
                        "${exerciseCount(workout.definition().slots().size)} · about ${workout.estimatedMinutes()} min",
                    ) {
                        open(workout.id())
                    }
                }
                if (limit < block.workouts().size)
                    TextButton(
                        onClick = { limit += 7 },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Show more sessions")
                    }
            }
        }
        SharedOlderProgrammes(older, formatDate)
    }
}

/** No programme yet, or one that was stopped. Earlier blocks can still be read. */
@Composable
fun SharedNoProgramme(
    older: List<GymProgramme>,
    formatDate: (org.racedaydreams.domain.time.LocalDate) -> String,
    create: () -> Unit,
    author: (() -> Unit)? = null,
) = CoachPage {
    ScreenHeader(
        Discipline.STRENGTH,
        Glyph.CALENDAR,
        "Gym programme",
        "You don't have a strength programme yet",
    )
    Text(
        "Create one from your days, session length and equipment. Logging workouts and Gym now work without one."
    )
    StrengthPrimaryButton("Create gym programme", onClick = create)
    if (author != null) GymRowAction("Build my own programme", true, author)
    SharedOlderProgrammes(older, formatDate)
}

/**
 * Blocks from before 0.36, version by version, exactly as they were stored. They cannot be edited
 * or started; the current programme already holds the latest one.
 */
@Composable
fun SharedOlderProgrammes(
    older: List<GymProgramme>,
    formatDate: (org.racedaydreams.domain.time.LocalDate) -> String,
) {
    if (older.isEmpty()) return
    var open by rememberSaveable { mutableStateOf(false) }
    var shown by rememberSaveable { mutableStateOf<String?>(null) }
    TextButton(onClick = { open = !open }, modifier = Modifier.heightIn(min = 48.dp)) {
        Text(if (open) "Hide earlier programmes" else "Earlier programmes")
    }
    if (!open) return
    Text(
        "Six-week blocks from earlier versions of the app, kept as they were.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    older.take(20).forEach { block ->
        val key = "${block.id()}:v${block.version()}"
        SemanticCard(Tile.Strength) {
            Text(
                "${formatDate(block.start())} – ${formatDate(block.end())}",
                style = MaterialTheme.typography.titleMedium,
            )
            Text("Version ${block.version()} · ${block.sessions().size} sessions")
            TextButton(
                onClick = { shown = if (shown == key) null else key },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(if (shown == key) "Hide sessions" else "Show sessions")
            }
            if (shown == key)
                block.sessions().forEach { session ->
                    HorizontalDivider()
                    Text(
                        "${formatDate(session.date())} · ${session.title()}",
                        fontWeight = FontWeight.SemiBold,
                    )
                    session.exercises().forEach { row -> Text(olderTarget(row)) }
                }
        }
    }
}

private fun olderTarget(row: GymProgramme.Prescription): String {
    val name =
        ExerciseCatalog.definition(row.exerciseId())?.exercise()?.name() ?: "Your own exercise"
    val work =
        row.seconds()?.let { "$it seconds" }
            ?: row.metres()?.let { "${it.toInt()} metres" }
            ?: "${row.minimumReps()}–${row.maximumReps()} reps"
    return "$name · ${row.sets()} × $work"
}

private fun blockCount(count: Int) = if (count == 1) "1 block" else "$count blocks"

@Composable
fun SharedAuthoredProgrammeWorkout(
    programme: StrengthProgramme,
    id: String?,
    start: (() -> Unit)?,
    formatDate: (org.racedaydreams.domain.time.LocalDate) -> String,
    formatTarget: (org.racedaydreams.domain.strength.GymWorkoutDefinition.Slot) -> String,
    /** Moving, shortening or skipping this session. */
    changes: @Composable (StrengthProgramme.Workout) -> Unit = {},
) {
    val workout = programme.workouts().firstOrNull { it.id() == id }
    CoachPage {
        if (workout == null) {
            CoachHeading("Session unavailable")
            Text("This session is not part of your current programme. What you recorded is safe.")
        } else {
            CoachHeading(workout.definition().title())
            Text("${formatDate(workout.date())} · version ${programme.revision()}")
            Text("About ${workout.estimatedMinutes()} min · planned, not recorded")
            workout.definition().slots().forEach { slot ->
                SemanticCard(Tile.Strength) {
                    Text(slot.exercise().name(), style = MaterialTheme.typography.titleLarge)
                    SharedPlainWorkoutTarget(slot, formatTarget)
                }
            }
            workout.notes()?.let { Text(it) }
            if (start != null) CoachButton("Start workout", start)
            changes(workout)
            Text(
                "Your entered sets are recorded independently. Starting does not complete the planned session."
            )
        }
    }
}
