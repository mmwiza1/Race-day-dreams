@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import org.racedaydreams.coach.climbing.climbingTime
import org.racedaydreams.domain.PaceCalculator
import org.racedaydreams.domain.UnitSystem
import org.racedaydreams.domain.activity.ActivityDates
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.WorkoutHistoryQuery
import org.racedaydreams.domain.climbing.ClimbingSession
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.time.ZoneOffset

@Composable
fun SharedActivityHistoryScreen(
    state: CoachUiState,
    open: (String) -> Unit,
    openStrength: (String) -> Unit,
    openClimb: (String) -> Unit,
    loadSummaryPage: suspend (Instant?, String?, Int) -> List<ActivityRecord>,
    activityDate: (ActivityRecord) -> String,
    strengthDate: (Instant, ZoneOffset) -> String,
    distance: (Double) -> String,
    elapsedPace: (ActivityRecord, Boolean) -> String?,
    emptyMessage: String,
    syncStatus: (@Composable () -> Unit)? = null,
    /** Pace over moving time for a paused run, else null (UX26-007). */
    movingPace: (ActivityRecord, Boolean) -> String? = { _, _ -> null },
    /** The history page starts with its filters on this kind; null is the calendar's plain list. */
    filterFrom: WorkoutHistoryQuery.Kind? = null,
    /** 0.42: imported gym workouts that need an answer; draws nothing when there are none. */
    imports: @Composable () -> Unit = {},
) {
    var filter by
        rememberSaveable(stateSaver = WorkoutHistoryFilter.Saver) {
            mutableStateOf(WorkoutHistoryFilter(filterFrom ?: WorkoutHistoryQuery.Kind.ALL))
        }
    var shown by rememberSaveable { mutableIntStateOf(FILTERED_PAGE) }
    val matches =
        remember(
            filter,
            state.activities,
            state.strengthSessions,
            state.climbingSessions,
            state.planVersions,
            state.runResponses,
        ) {
            if (!filter.active) null
            else
                filter.apply(state).let { (found, strength, climbs) ->
                    RecordedWorkout.merge(found, strength, climbs)
                }
        }
    var page by remember { mutableIntStateOf(0) }
    var visible by remember { mutableStateOf<List<ActivityRecord>>(emptyList()) }
    var hasMore by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }
    var loadedSource by remember { mutableStateOf<List<ActivityRecord>?>(null) }
    LaunchedEffect(state.activities, page) {
        val requestedSource = state.activities
        val append = loadedSource == requestedSource
        loading = true
        error = false
        try {
            val last = if (append) visible.lastOrNull() else null
            // The optional suspend boundary permits deterministic interrupted-query tests;
            // production continues to read the same bounded, summary-only page on IO.
            val found = loadSummaryPage(last?.start(), last?.id(), 31)
            visible = if (append) visible + found.take(30) else found.take(30)
            hasMore = found.size > 30
            loadedSource = requestedSource
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            error = true
        } finally {
            // A cancelled predecessor can finish after its replacement has started.
            // It must not advertise that replacement's still-pending page as ready.
            if (currentCoroutineContext().isActive) loading = false
        }
    }
    val workoutPbs = org.racedaydreams.coach.strength.rememberWorkoutPbs(state.strengthSessions)
    // A parent refresh can replace the source before LaunchedEffect starts its new
    // query. Do not advertise the old page as ready during that transition.
    val runsPending = loading || state.busy || (!error && loadedSource != state.activities)
    // Runs arrive in pages, newest first. Other workouts join them only as far back as the runs
    // reach, so the list stays in date order and nothing appears above a run still to load.
    val recent =
        remember(
            visible,
            hasMore,
            runsPending,
            error,
            state.strengthSessions,
            state.climbingSessions,
        ) {
            val reached = visible.lastOrNull()?.start()
            RecordedWorkout.merge(
                visible,
                state.strengthSessions,
                state.climbingSessions,
                since = reached.takeIf { hasMore },
                waiting = reached == null && runsPending && !error,
            )
        }
    val groups = remember(matches, shown, recent) { matches?.let { firstOf(it, shown) } ?: recent }
    // Filters look through the summaries already in memory, so nothing is still to come.
    val historyPending = runsPending && matches == null
    val failed = error && matches == null
    val total = matches?.values?.sumOf { it.size }
    val listState = rememberLazyListState()
    HostScrollToTop(listState)
    Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier =
                Modifier.fillMaxHeight().widthIn(max = 840.dp).fillMaxWidth().semantics {
                    stateDescription =
                        if (historyPending) "Loading recorded history"
                        else if (failed) "History unavailable" else "Recorded history ready"
                },
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                // The same header as the Week and Month views, so the three calendar views match.
                val strengthOnly = filter.kind == WorkoutHistoryQuery.Kind.STRENGTH
                if (filterFrom != null)
                    ScreenHeader(
                        if (strengthOnly) Discipline.STRENGTH else Discipline.RUNNING,
                        if (strengthOnly) Glyph.DUMBBELL else Glyph.LIST,
                        "Your recorded training",
                        "Activity history",
                    )
                else
                    ScreenHeader(
                        Discipline.RUNNING,
                        Glyph.LIST,
                        "Recorded workouts · list view",
                        "Activity calendar",
                    )
                Text(
                    "Your week can change. Recorded activities stay, whatever happens to the plan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            if (filterFrom != null)
                item(key = "filters") {
                    WorkoutHistoryFilters(filter) {
                        filter = it
                        shown = FILTERED_PAGE
                    }
                }
            if (total != null)
                item(key = "matches") {
                    Text(
                        "$total ${if (total == 1) "workout" else "workouts"}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            if (syncStatus != null) item { syncStatus() }
            item(key = "imports") { imports() }
            if (failed)
                item {
                    Text("History could not be loaded. Your records are safe.")
                    TextButton(onClick = { page++ }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Try again")
                    }
                }
            if (groups.isEmpty() && !historyPending && !failed)
                item {
                    RecordedWorkoutSummaryRow(Discipline.RUNNING, Glyph.RUN) {
                        RowDetail(
                            if (filter.narrowed)
                                "No workouts match. Try a wider range or clear the filters."
                            else if (filter.kind == WorkoutHistoryQuery.Kind.STRENGTH)
                                "No strength workouts yet. Finish one in Gym now or log one you've done."
                            else emptyMessage,
                            MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            if (groups.isNotEmpty())
                item(key = "workouts-label") {
                    SectionLabel("Recorded workouts", Glyph.LIST, ChartHue.BLUE)
                }
            groups.forEach { (date, entries) ->
                item(key = "date:$date") {
                    HistoryDateLabel(
                        when (val first = entries.first()) {
                            is RecordedWorkout.Run -> activityDate(first.activity)
                            is RecordedWorkout.Strength ->
                                strengthDate(first.session.startedAt(), first.session.offset())
                            is RecordedWorkout.Climb ->
                                strengthDate(first.session.startedAt, first.session.offset)
                        }
                    )
                }
                items(entries, key = { it.key }) { entry ->
                    if (entry is RecordedWorkout.Strength) {
                        RecordedStrengthRow(
                            entry.session,
                            workoutPbs[entry.session.id()],
                            import = state.imports[entry.session.id()],
                        ) {
                            openStrength(entry.session.id())
                        }
                        return@items
                    }
                    if (entry is RecordedWorkout.Climb) {
                        RecordedClimbRow(entry.session) { openClimb(entry.session.id) }
                        return@items
                    }
                    val activity = (entry as RecordedWorkout.Run).activity
                    RecordedWorkoutRow(
                        Discipline.RUNNING,
                        Glyph.RUN,
                        onClick = { open(activity.id()) },
                    ) {
                        Text(
                            if (activity.source().provider() == "assessment") "Assessment run"
                            else "Recorded run",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        val miles = state.profile?.preferences()?.units() == UnitSystem.IMPERIAL
                        // The pace shown always belongs to the time shown beside it.
                        val moving = movingPace(activity, miles)
                        val pace = moving ?: elapsedPace(activity, miles)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            HistoryFigure(
                                activity.distanceMetres()?.let { distance(it) }
                                    ?: "Distance unavailable",
                                "distance",
                            )
                            HistoryFigure(
                                PaceCalculator.formatTime(
                                    if (moving != null) requireNotNull(activity.movingTime())
                                    else activity.elapsedTime()
                                ),
                                if (moving != null) "moving" else "elapsed",
                            )
                            pace?.let {
                                HistoryFigure(
                                    it,
                                    if (moving != null) "moving average pace"
                                    else "elapsed average pace",
                                )
                            }
                        }
                        val source =
                            org.racedaydreams.domain.activity.ActivitySources.friendly(
                                activity.source()
                            )
                        val environment =
                            when (activity.environment()) {
                                org.racedaydreams.domain.activity.RunEnvironment.TREADMILL ->
                                    "Treadmill"
                                org.racedaydreams.domain.activity.RunEnvironment.INDOOR -> "Indoor"
                                null -> null
                            }
                        RowDetail(listOfNotNull(environment, "Source: $source").joinToString(" · "))
                        val score =
                            remember(activity, state.runResponses, state.planVersions) {
                                val response =
                                    state.runResponses.firstOrNull {
                                        it.activityId() == activity.id()
                                    }
                                val prescription =
                                    state.planVersions
                                        .firstOrNull { it.id() == response?.planVersionId() }
                                        ?.plan()
                                        ?.workouts()
                                        ?.firstOrNull { it.id() == response?.plannedWorkoutId() }
                                if (prescription == null) null
                                else
                                    org.racedaydreams.domain.coaching.RunScoreEngine.analyse(
                                            prescription,
                                            activity,
                                            response,
                                        )
                                        .score()
                            }
                        score?.let { RowDetail("Run Score $it/10") }
                        RowDetail("Completed")
                    }
                }
            }
            if (historyPending) item { CoachLoading("Loading more activities…") }
            else if (if (total != null) total > shown else hasMore)
                item {
                    TextButton(
                        onClick = { if (total != null) shown += FILTERED_PAGE else page++ },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text("Load more workouts")
                    }
                }
        }
    }
}

private const val FILTERED_PAGE = 30

/** The newest [count] workouts, still in their days. */
private fun firstOf(days: Map<LocalDate, List<RecordedWorkout>>, count: Int) =
    days.values.flatten().take(count).groupBy { it.date }

/** Any finished workout, so one list can hold them all in date order (NAV-07). */
internal sealed class RecordedWorkout(val key: String, val at: Instant, val date: LocalDate) {
    class Run(val activity: ActivityRecord) :
        RecordedWorkout(activity.id(), activity.start(), ActivityDates.localDate(activity))

    class Strength(val session: StrengthSession) :
        RecordedWorkout(
            "strength:" + session.id(),
            session.startedAt(),
            ActivityDates.localDate(session.startedAt(), session.offset()),
        )

    class Climb(val session: ClimbingSession) :
        RecordedWorkout(
            "climb:" + session.id,
            session.startedAt,
            ActivityDates.localDate(session.startedAt, session.offset),
        )

    companion object {
        /** Days newest first, each with its workouts newest first. */
        fun merge(
            runs: List<ActivityRecord>,
            strength: List<StrengthSession>,
            climbs: List<ClimbingSession>,
            /** The oldest run loaded so far while there are more; earlier workouts wait. */
            since: Instant? = null,
            /** The first runs are still loading. */
            waiting: Boolean = false,
        ): Map<LocalDate, List<RecordedWorkout>> {
            if (waiting) return emptyMap()
            val others =
                (strength.map(::Strength) + climbs.map(::Climb)).filter {
                    since == null || it.at >= since
                }
            return (runs.map(::Run) + others)
                .sortedWith(
                    compareByDescending<RecordedWorkout> { it.date.toEpochDay() }
                        .thenByDescending { it.at }
                )
                .groupBy { it.date }
        }
    }
}

/** One finished strength workout in any list: what was done, and a tap opens it. */
@Composable
internal fun RecordedStrengthRow(
    session: StrengthSession,
    pbs: List<org.racedaydreams.domain.strength.StrengthAchievements.Achievement>?,
    date: String? = null,
    import: org.racedaydreams.domain.workouts.ImportedWorkout? = null,
    open: () -> Unit,
) =
    RecordedWorkoutRow(Discipline.STRENGTH, Glyph.DUMBBELL, onClick = open) {
        date?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            import?.chosenKind?.label ?: "Strength workout",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        val exercises = session.exercises().size + session.remembered().size
        val count =
            if (exercises == 0) null
            else "$exercises ${if (exercises == 1) "exercise" else "exercises"}"
        Text(
            if (session.hasRecordedDuration())
                listOfNotNull("${session.duration().getSeconds() / 60} min", count)
                    .joinToString(" · ")
            else count.orEmpty(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        // The workout itself lists everything; a row stays short.
        val names =
            session.exercises().map { it.exercise().name() } +
                session.remembered().map { it.exercise.name() }
        import?.let {
            RowDetail("From ${org.racedaydreams.coach.health.HealthText.source(it.sourceApp)}")
        }
        if (names.isEmpty()) RowDetail("Open it to add exercise details")
        else
            RowDetail(
                names.take(4).joinToString(", ") +
                    if (names.size > 4) " and ${names.size - 4} more" else ""
            )
        org.racedaydreams.coach.strength.WorkoutPbBadge(pbs)
        RowDetail("Completed")
    }

@Composable
private fun RecordedClimbRow(session: ClimbingSession, open: () -> Unit) =
    RecordedWorkoutRow(Discipline.BOULDERING, Glyph.PEAK, onClick = open) {
        Text(
            "Bouldering",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        val problems = session.problems.size
        Text(
            "${climbingTime(session.durationSeconds)} · $problems ${if (problems == 1) "problem" else "problems"}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        if (session.location.isNotBlank()) RowDetail(session.location)
        RowDetail("Completed")
    }

/** A history figure: the value in bold with its plain-word measure after it, read as one phrase. */
@Composable
private fun HistoryFigure(value: String, measure: String) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(value) }
            append(" ")
            withStyle(
                SpanStyle(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = MaterialTheme.typography.labelMedium.fontSize,
                )
            ) {
                append(measure)
            }
        },
        style = MaterialTheme.typography.titleMedium,
    )
}
