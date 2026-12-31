package org.racedaydreams.coach

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.strength.DisclosureLabel
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.activity.ActivityDates
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.WorkoutHistoryQuery.Kind
import org.racedaydreams.domain.climbing.ClimbingSession
import org.racedaydreams.domain.presentation.CalendarData
import org.racedaydreams.domain.strength.ExerciseSearch
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.time.LocalDate

/** What the athlete narrowed their history to. The dates are ISO text, or blank. */
data class WorkoutHistoryFilter(
    val kind: Kind = Kind.ALL,
    val type: WorkoutCategory? = null,
    val query: String = "",
    val from: String = "",
    val through: String = "",
) {
    /** Whether anything beyond the kind chips narrows the list. */
    val narrowed
        get() = type != null || query.isNotBlank() || from.isNotBlank() || through.isNotBlank()

    val active
        get() = narrowed || kind != Kind.ALL

    /**
     * Each finished workout that passes every filter, by Android's history rules.
     * [CoachUiState.activities] has a summary of every run; only GPS detail is limited to recent
     * ones.
     */
    internal fun apply(
        state: CoachUiState
    ): Triple<List<ActivityRecord>, List<StrengthSession>, List<ClimbingSession>> {
        val first = isoDateOrNull(from)
        val last = isoDateOrNull(through)
        fun inRange(date: LocalDate) =
            (first == null || date.toEpochDay() >= first.toEpochDay()) &&
                (last == null || date.toEpochDay() <= last.toEpochDay())
        val search = query.trim()
        val runs =
            if (kind == Kind.STRENGTH || search.isNotEmpty()) emptyList()
            else {
                val responses = state.runResponses.associateBy { it.activityId() }
                val versions =
                    state.planVersions.associate { version ->
                        version.id() to
                            version.plan().workouts().associate { it.id() to it.category() }
                    }
                val latest = state.planVersions.flatMap { it.plan().workouts() }
                val types = latest.distinctBy { it.id() }.associate { it.id() to it.category() }
                // A run counts as the type it was planned as in the version it was done under.
                fun typeOf(run: ActivityRecord): WorkoutCategory? {
                    val response = responses[run.id()]
                    val workout = response?.plannedWorkoutId() ?: run.plannedWorkoutId()
                    return versions[response?.planVersionId()]?.get(workout) ?: types[workout]
                }
                state.activities.filter {
                    inRange(ActivityDates.localDate(it)) && (type == null || typeOf(it) == type)
                }
            }
        val strength =
            if (kind == Kind.RUNNING || type != null) emptyList()
            else {
                // Each exercise is searched once, however often it was done.
                val exercises =
                    if (search.isEmpty()) null
                    else
                        ExerciseSearch.search(
                                state.strengthSessions
                                    .flatMap { session ->
                                        session.exercises().map { it.exercise() } +
                                            session.remembered().map { it.exercise }
                                    }
                                    .distinctBy { it.id() },
                                search,
                                emptySet(),
                                emptyList(),
                                emptySet(),
                                state.exerciseNames,
                            )
                            .mapTo(HashSet()) { it.id() }
                state.strengthSessions.filter { session ->
                    inRange(ActivityDates.localDate(session.startedAt(), session.offset())) &&
                        (exercises == null ||
                            (session.exercises().map { it.exercise().id() } +
                                    session.remembered().map { it.exercise.id() })
                                .any { it in exercises })
                }
            }
        val climbs =
            if (kind != Kind.ALL || type != null || search.isNotEmpty()) emptyList()
            else
                state.climbingSessions.filter {
                    inRange(ActivityDates.localDate(it.startedAt, it.offset))
                }
        return Triple(runs, strength, climbs)
    }

    companion object {
        val Saver: Saver<WorkoutHistoryFilter, Any> =
            listSaver(
                save = {
                    listOf(it.kind.name, it.type?.name.orEmpty(), it.query, it.from, it.through)
                },
                restore = {
                    WorkoutHistoryFilter(
                        Kind.valueOf(it[0]),
                        it[1].takeIf(String::isNotEmpty)?.let(WorkoutCategory::valueOf),
                        it[2],
                        it[3],
                        it[4],
                    )
                },
            )
    }
}

/** The history filters of both apps: kind, then exercise, dates and run type on request. */
@Composable
fun WorkoutHistoryFilters(filter: WorkoutHistoryFilter, change: (WorkoutHistoryFilter) -> Unit) {
    var open by rememberSaveable { mutableStateOf(filter.narrowed) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
        ) {
            Kind.entries.forEach { kind ->
                CoachFilterChip(
                    selected = filter.kind == kind,
                    onClick = { change(filter.copy(kind = kind)) },
                    label = { Text(kind.name.lowercase().replaceFirstChar { it.uppercase() }) },
                )
            }
        }
        TextButton(
            onClick = { open = !open },
            modifier =
                Modifier.heightIn(min = 48.dp).semantics {
                    stateDescription =
                        (if (open) "Expanded" else "Collapsed") +
                            if (filter.narrowed) ", filters on" else ""
                },
        ) {
            DisclosureLabel(
                if (filter.narrowed && !open) "Search and date filters · on"
                else "Search and date filters",
                open,
            )
        }
        if (open) {
            CoachTextInput(
                "Strength exercise or alias",
                filter.query,
                { change(filter.copy(query = it)) },
            )
            CoachDateField(
                "From (optional)",
                filter.from,
                { change(filter.copy(from = it)) },
                optional = true,
                latest = isoDateOrNull(filter.through),
            )
            CoachDateField(
                "Through (optional)",
                filter.through,
                { change(filter.copy(through = it)) },
                optional = true,
                earliest = isoDateOrNull(filter.from),
            )
            var types by remember { mutableStateOf(false) }
            Box {
                OutlinedButton(
                    onClick = { types = true },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(filter.type?.let(CalendarData::label) ?: "All run types")
                }
                DropdownMenu(expanded = types, onDismissRequest = { types = false }) {
                    (listOf<WorkoutCategory?>(null) + WorkoutCategory.entries).forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type?.let(CalendarData::label) ?: "All run types") },
                            onClick = {
                                types = false
                                change(filter.copy(type = type))
                            },
                        )
                    }
                }
            }
            TextButton(
                enabled = filter.narrowed,
                onClick = { change(WorkoutHistoryFilter(filter.kind)) },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Clear filters")
            }
        }
    }
}
