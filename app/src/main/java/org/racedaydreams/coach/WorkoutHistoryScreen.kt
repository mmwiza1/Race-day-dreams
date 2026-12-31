@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.racedaydreams.data.WorkoutHistoryStore
import org.racedaydreams.domain.activity.WorkoutHistoryQuery

@Composable
fun WorkoutHistoryScreen(
    state: CoachUiState,
    openRun: (String) -> Unit,
    openStrength: (String) -> Unit,
    initialKind: String = "ALL",
    /** 0.42: imported gym workouts that need an answer. */
    imports: @Composable () -> Unit = {},
) {
    var filter by
        rememberSaveable(stateSaver = WorkoutHistoryFilter.Saver) {
            mutableStateOf(WorkoutHistoryFilter(WorkoutHistoryQuery.Kind.valueOf(initialKind)))
        }
    var more by rememberSaveable { mutableIntStateOf(0) }
    // How much was on screen, so coming back from a workout returns to the same place.
    var seen by rememberSaveable { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    val prescriptions =
        remember(state.planVersions) {
            state.planVersions.flatMap { it.plan().workouts() }.distinctBy { it.id() }
        }
    val context = LocalContext.current
    var rows by remember { mutableStateOf<List<WorkoutHistoryStore.Row>>(emptyList()) }
    var next by remember { mutableStateOf<WorkoutHistoryStore.Cursor?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var loadedKey by remember { mutableStateOf<List<Any?>?>(null) }
    val queryKey =
        listOf(
            filter,
            state.activities,
            state.strengthSessions,
            state.imports,
            state.planVersions,
            state.exerciseNames,
        )
    LaunchedEffect(queryKey, more) {
        val append = loadedKey == queryKey
        if (!append) {
            rows = emptyList()
            next = null
            loadedKey = queryKey
        }
        loading = true
        error = null
        try {
            val result =
                withContext(Dispatchers.IO) {
                    WorkoutHistoryStore(context, state.exerciseNames)
                        .page(
                            filter.kind,
                            filter.type,
                            filter.query,
                            filter.from.takeIf { it.isNotBlank() }?.let(LocalDate::parse),
                            filter.through.takeIf { it.isNotBlank() }?.let(LocalDate::parse),
                            prescriptions,
                            if (append) next else null,
                            limit = if (append) 30 else seen.coerceIn(30, 100),
                            versions = state.planVersions,
                        )
                }
            rows = if (append) rows + result.rows else result.rows
            next = result.next
            seen = rows.size
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            error =
                "History could not be loaded. Check the dates and try again. Your records are safe."
        } finally {
            loading = false
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        // Filters share the list's scroll viewport, so expanded controls do not hide history at
        // 200%.
        // Nothing is drawn before the first rows, or the list would forget its place.
        if (loadedKey == null || (loading && rows.isEmpty() && listState.firstVisibleItemIndex > 0))
            Column(Modifier.fillMaxWidth().padding(20.dp)) { CoachLoading("Loading your history…") }
        else
            LazyColumn(
                state = listState,
                modifier =
                    Modifier.fillMaxHeight().widthIn(max = 840.dp).fillMaxWidth().imePadding(),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    // The header takes the colour of the selected kind, as Progress does for its
                    // tab.
                    val strengthOnly = filter.kind == WorkoutHistoryQuery.Kind.STRENGTH
                    ScreenHeader(
                        if (strengthOnly) Discipline.STRENGTH else Discipline.RUNNING,
                        if (strengthOnly) Glyph.DUMBBELL else Glyph.LIST,
                        "Your recorded training",
                        "Activity history",
                    )
                }
                item(key = "filters") {
                    WorkoutHistoryFilters(filter) {
                        filter = it
                        seen = 0
                    }
                }
                item(key = "imports") { imports() }
                error?.let { message ->
                    item {
                        Text(message)
                        TextButton(onClick = { more++ }) { Text("Try again") }
                    }
                }
                item {
                    Text(
                        "${rows.size} workouts loaded",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (rows.isEmpty() && !loading && error == null)
                    item {
                        RecordedWorkoutSummaryRow(Discipline.RUNNING, Glyph.LIST) {
                            RowDetail(
                                "No workouts match. Try a wider range or clear the filters.",
                                MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                // Rows arrive newest first; group them under month labels. Each row keeps its own
                // date,
                // so a row is still found and announced by its day.
                rows
                    .groupBy { java.time.YearMonth.from(it.date) }
                    .forEach { (month, entries) ->
                        item(key = "month:$month") {
                            HistoryDateLabel(
                                month.format(
                                    java.time.format.DateTimeFormatter.ofPattern(
                                        "MMMM uuuu",
                                        java.util.Locale.UK,
                                    )
                                )
                            )
                        }
                        items(entries.size, key = { entries[it].kind.name + entries[it].id }) {
                            index ->
                            WorkoutHistoryRow(entries[index], state, openRun, openStrength)
                        }
                    }
                if (loading) item { CoachLoading("Loading more activities…") }
                else if (next != null)
                    item {
                        TextButton(
                            onClick = { more++ },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Text("Load more")
                        }
                    }
            }
    }
}

@Composable
private fun WorkoutHistoryRow(
    entry: WorkoutHistoryStore.Row,
    state: CoachUiState,
    openRun: (String) -> Unit,
    openStrength: (String) -> Unit,
) {
    val running = entry.kind == WorkoutHistoryQuery.Kind.RUNNING
    RecordedWorkoutRow(
        if (running) Discipline.RUNNING else Discipline.STRENGTH,
        if (running) Glyph.RUN else Glyph.DUMBBELL,
        onClick = { if (running) openRun(entry.id) else openStrength(entry.id) },
    ) {
        Text(
            entry.label.replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            friendlyDate(entry.date),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        entry.distanceMetres?.let {
            Text(
                formatDistance(it, state),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
        }
        entry.minutes?.let {
            Text(
                if (entry.exerciseCount == 0) "$it min"
                else "${entry.exerciseCount} exercises · $it min",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        entry.source?.let {
            RowDetail("From ${org.racedaydreams.coach.health.ImportedText.app(it)}")
        }
        if (running && entry.distanceMetres == null) RowDetail("Distance unavailable")
        Text(
            "View recorded workout",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
