package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.racedaydreams.domain.UnitSystem
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.CalendarDates

/** Original four-tab detail UI; hosts supply reviewed artwork, exact locale labels and actions. */
@Composable
fun SharedExerciseDetail(
    state: CoachUiState,
    id: String?,
    onExerciseChoice: (String, Boolean, Boolean) -> Unit,
    onExclusion:
        (String, org.racedaydreams.domain.strength.ExerciseExclusionRepository.Reason?) -> Unit,
    onSaveExercise: (StrengthExercise) -> Unit,
    onDeleteHistorical: (String) -> Unit,
    source: (String) -> Unit,
    formatDate: (org.racedaydreams.domain.time.LocalDate) -> String,
    formatNumber: (Double) -> String,
    displaySet:
        (StrengthSession.SetEntry, org.racedaydreams.domain.body.MassUnit, UnitSystem) -> String,
    technique: @Composable (String) -> Unit,
    customMetadata: CustomStrengthExercise? = null,
    /** "Progress" opens the exercise's performance history (0.25 Part 8F.4). */
    initialSection: String = "Overview",
    today: org.racedaydreams.domain.time.LocalDate? = null,
    asOf: org.racedaydreams.domain.time.Instant? = null,
    shortDate: ((org.racedaydreams.domain.time.LocalDate) -> String)? = null,
    /** The exercise's artwork, or null where it has none; shown when the page opens. */
    illustration: (@Composable (String) -> (@Composable () -> Unit)?)? = null,
    /** 0.41: adds or removes a name of the athlete's own; null hides them. */
    onAddName: ((String, String) -> Unit)? = null,
    onRemoveName: (String, String) -> Unit = { _, _ -> },
    /** 0.43: opens another exercise's article as its own page; Back returns here. */
    openExercise: ((String) -> Unit)? = null,
) {
    val e = state.exercises.firstOrNull { it.id() == id } ?: return
    var section by
        rememberSaveable(id) {
            mutableStateOf(
                // Earlier saved state may still say "PBs"; it is now part of Progress.
                initialSection.takeIf { it in exerciseSections }
                    ?: if (initialSection == "PBs") "Progress" else "Overview"
            )
        }
    var renamed by rememberSaveable(id) { mutableStateOf(e.name()) }
    val choice = state.exerciseChoices.firstOrNull { it.exerciseId() == id }
    val sessions =
        remember(state.strengthSessions, id) {
            state.strengthSessions
                .filter { s -> s.exercises().any { it.exercise().id() == id } }
                .sortedByDescending { it.startedAt() }
        }
    CoachPage {
        // Compact strength header: the exercise name is the page heading and the favourite star
        // is its single trailing control (spoken label unchanged).
        ScreenHeader(
            discipline = Discipline.STRENGTH,
            glyph = Glyph.DUMBBELL,
            eyebrow = exerciseEyebrow(e.id()),
            title = e.name(),
        ) {
            IconButton(
                onClick = {
                    onExerciseChoice(
                        e.id(),
                        choice?.favourite() != true,
                        choice?.archived() == true,
                    )
                },
                modifier = Modifier.size(CoachSpace.Touch),
            ) {
                Text(
                    if (choice?.favourite() == true) "★" else "☆",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Discipline.STRENGTH.onContainer(),
                    modifier =
                        Modifier.semantics {
                            contentDescription =
                                (if (choice?.favourite() == true)
                                    "Remove ${e.name()} from favourites"
                                else "Add ${e.name()} to favourites")
                        },
                )
            }
        }
        CoachSectionTabs(exerciseSections, section) { section = it }
        when (section) {
            "Overview" -> {
                // UX26-017: what the movement is, at a glance; 0.43: then the whole article.
                ExerciseArticle(e.id(), illustration?.invoke(e.id()), openExercise)
                if (sessions.isNotEmpty())
                // Outlined: Favourite stays the screen's one filled action.
                OutlinedButton(
                        onClick = { section = "History" },
                        modifier = Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch),
                    ) {
                        Text("Your history with this exercise")
                    }
                SectionLabel("Your choices", Glyph.SETTINGS, ChartHue.TEAL)
                org.racedaydreams.coach.strength.ExerciseExclusionControl(
                    e.name(),
                    state.exerciseExclusions.any { it.exerciseId() == e.id() },
                    state.busy,
                ) {
                    onExclusion(e.id(), it)
                }
                Panel {
                    Text(
                        ExerciseCatalog.definition(e.id())?.category() ?: "Custom exercise",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    val equipment =
                        ExerciseCatalog.definition(e.id())?.equipment()
                            ?: customMetadata?.let {
                                org.racedaydreams.coach.strength.customEquipmentDescription(it)
                            }
                            ?: "User defined"
                    Text("Equipment: $equipment")
                    Text(org.racedaydreams.domain.presentation.AthleteLanguage.measurement(e))
                    WhyDetails(
                        org.racedaydreams.domain.presentation.AthleteLanguage.GYM_TERMS,
                        "Sets and repetitions explained",
                    )
                    customMetadata?.let {
                        org.racedaydreams.coach.strength.CustomExerciseMetadataSummary(it)
                    }
                }
                if (onAddName != null)
                    OwnExerciseNamesPanel(
                        state,
                        e,
                        { onAddName(e.id(), it) },
                        { onRemoveName(e.id(), it) },
                    )
                CoachButton(if (choice?.favourite() == true) "Unfavourite" else "Favourite") {
                    onExerciseChoice(
                        e.id(),
                        choice?.favourite() != true,
                        choice?.archived() == true,
                    )
                }
                TextButton(
                    onClick = {
                        onExerciseChoice(
                            e.id(),
                            choice?.favourite() == true,
                            choice?.archived() != true,
                        )
                    }
                ) {
                    Text(
                        if (choice?.archived() == true) "Restore to My Exercises"
                        else if (ExerciseCatalog.definition(e.id()) == null) "Archive exercise"
                        else "Hide from My Exercises"
                    )
                }
                Text(
                    "${sessions.size} recorded workouts",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (ExerciseCatalog.definition(e.id()) == null) {
                    CoachTextInput("Custom exercise name", renamed, { renamed = it })
                    // The Favourite button stays the screen's one filled action.
                    OutlinedButton(
                        onClick = {
                            onSaveExercise(
                                StrengthExercise(
                                    e.id(),
                                    renamed.trim(),
                                    e.region(),
                                    e.mode(),
                                    e.estimateOneRepMax(),
                                    e.measurement(),
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch),
                    ) {
                        Text("Save exercise name")
                    }
                }
            }
            "How to do it" -> {
                technique(e.id())
                if (ExerciseInstructionCatalog.find(e.id()) != null)
                    OutlinedButton(
                        onClick = { section = "Overview" },
                        modifier = Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch),
                    ) {
                        Text("Read the full article")
                    }
            }
            "History" -> {
                if (sessions.isEmpty())
                    Text(
                        "No workouts for this exercise yet. Log a workout to start its history.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                var limit by rememberSaveable { mutableIntStateOf(20) }
                sessions.take(limit).forEach { s ->
                    Panel(contentPadding = PaddingValues(16.dp)) {
                        Text(
                            formatDate(CalendarDates.atOffset(s.startedAt(), s.offset())),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Discipline.STRENGTH.accent(),
                        )
                        s.exercises()
                            .filter { it.exercise().id() == id }
                            .forEach {
                                it.sets().forEach { set ->
                                    Text(
                                        displaySet(
                                            set,
                                            state.massUnit,
                                            state.profile?.preferences()?.units()
                                                ?: UnitSystem.METRIC,
                                        )
                                    )
                                }
                            }
                    }
                }
                if (sessions.size > limit)
                    TextButton(onClick = { limit += 20 }) { Text("Load more") }
            }
            "Progress" -> {
                // Performance analytics from the shared snapshot, then every recorded and
                // manually entered record with its edit and delete actions.
                val latest = sessions.firstOrNull()
                val now = asOf ?: latest?.startedAt()
                val day =
                    today ?: latest?.let { CalendarDates.atOffset(it.startedAt(), it.offset()) }
                if (now != null && day != null) {
                    val snapshot = rememberStrengthSnapshot(state, day, now)
                    var variant by rememberSaveable(id) { mutableStateOf<String?>(null) }
                    val model =
                        remember(snapshot, e, variant, day) {
                            if (snapshot == null) null
                            else
                                org.racedaydreams.domain.strength.ExerciseAnalytics.build(
                                    snapshot,
                                    e.id(),
                                    e,
                                    variant,
                                    day,
                                )
                        }
                    if (model == null) AnalyticsLoading()
                    else
                        ExerciseAnalyticsContent(
                            model,
                            StrengthFormat(
                                state.massUnit,
                                shortDate ?: formatDate,
                                formatDate,
                                formatNumber,
                            ),
                            { variant = it },
                            source,
                        )
                } else
                    ProgressEmptyState(
                        Glyph.DUMBBELL,
                        "No workouts with ${e.name()} yet",
                        "Log a workout with this exercise to start its history.",
                        "Your best sets, records and trends will appear here.",
                    )
                SectionLabel("Record log", Glyph.FLAG, ChartHue.PLUM, "Recorded and entered bests")
                val records =
                    remember(state.strengthSessions, state.historicalStrength, id) {
                        StrengthProgression.timeline(
                                state.strengthSessions,
                                state.historicalStrength,
                            )
                            .filter { it.exerciseId() == id }
                    }
                if (records.isEmpty())
                    Text(
                        "No personal best recorded yet. Record your main sets or add a previous result from PBs & progression.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                // The full log repeats the PB history above, so long logs start folded; entered
                // records stay one tap away with their edit and delete actions.
                var showLog by rememberSaveable(id) { mutableStateOf(records.size <= 3) }
                if (records.size > 3)
                    TextButton(
                        onClick = { showLog = !showLog },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("record-log-toggle"),
                    ) {
                        Text(
                            if (showLog) "Hide record log"
                            else "Show record log (${records.size} entries)"
                        )
                    }
                if (showLog)
                    records.forEach { r ->
                        // Borderless record panel: the label, then the result as the figure that
                        // leads.
                        Panel(contentPadding = PaddingValues(16.dp)) {
                            Text(
                                org.racedaydreams.domain.presentation.AthleteLanguage.recordLabel(
                                    // A loaded hold or carry's key names its kg load (B-05).
                                    org.racedaydreams.domain.presentation.MassText.category(
                                        requireNotNull(r.category()),
                                        state.massUnit,
                                    )
                                ),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Discipline.STRENGTH.accent(),
                                text =
                                    if (requireNotNull(r.category()).startsWith("Duration"))
                                        StrengthMeasurementPolicy.duration(r.value().toLong())
                                    else if (requireNotNull(r.category()).startsWith("Distance"))
                                        "${formatNumber(r.value())} m"
                                    else if (r.category() == "Estimated 1RM")
                                        "Estimated maximum for one repetition: ~${kotlin.math.round(state.massUnit.fromKilograms(r.value())).toInt()} ${state.massUnit.name.lowercase()}"
                                    else if (r.category() == "Bodyweight reps") "${r.reps()} reps"
                                    else
                                        "${formatNumber(state.massUnit.fromKilograms(r.kilograms()))} ${state.massUnit.name.lowercase()} × ${r.reps()}",
                            )
                            Text(
                                requireNotNull(r.provenance()),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                text =
                                    r.date()?.let {
                                        (if (
                                            r.precision() ==
                                                HistoricalStrengthRecord.DatePrecision.APPROXIMATE
                                        )
                                            "Around "
                                        else "") + formatDate(it)
                                    } ?: "Date unknown · outside chronology",
                            )
                            Text(
                                if (r.sessionId() == null) "Entered manually" else "From a workout",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (r.sessionId() != null)
                                TextButton(onClick = { source(requireNotNull(r.sessionId())) }) {
                                    Text("Edit source workout")
                                }
                            if (r.sessionId() == null)
                                TextButton(
                                    onClick = { onDeleteHistorical(requireNotNull(r.id())) }
                                ) {
                                    Text("Delete historical PB")
                                }
                        }
                    }
            }
        }
    }
}

internal val exerciseSections = listOf("Overview", "How to do it", "History", "Progress")

/** Names the kind of movement, so a mobility drill is not headed as a strength exercise. */
internal fun exerciseEyebrow(id: String): String {
    val roles = ExerciseMetadataCatalog.find(id)?.roles().orEmpty()
    return when {
        ExerciseMetadata.Role.STATIC_STRETCH in roles ||
            ExerciseMetadata.Role.DYNAMIC_MOBILITY in roles ||
            ExerciseCatalog.definition(id)?.category() == "Mobility" -> "Mobility exercise"
        ExerciseMetadata.Role.ACTIVATION in roles -> "Activation exercise"
        else -> "Strength exercise"
    }
}
