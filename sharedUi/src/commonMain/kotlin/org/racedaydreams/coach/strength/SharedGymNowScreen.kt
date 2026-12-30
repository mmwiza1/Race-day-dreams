@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach.strength

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.ChartHue
import org.racedaydreams.coach.CoachBusy
import org.racedaydreams.coach.CoachFilterChip
import org.racedaydreams.coach.CoachLoading
import org.racedaydreams.coach.CoachPage
import org.racedaydreams.coach.CoachSpace
import org.racedaydreams.coach.DestructiveConfirmation
import org.racedaydreams.coach.Discipline
import org.racedaydreams.coach.ExpandableSection
import org.racedaydreams.coach.FormMessage
import org.racedaydreams.coach.Glyph
import org.racedaydreams.coach.HeroSurface
import org.racedaydreams.coach.HeroTitle
import org.racedaydreams.coach.Panel
import org.racedaydreams.coach.ScreenHeader
import org.racedaydreams.coach.SectionLabel
import org.racedaydreams.coach.SemanticCard
import org.racedaydreams.coach.Tile
import org.racedaydreams.coach.WhyDetails
import org.racedaydreams.coach.chartAccent
import org.racedaydreams.coach.plural
import org.racedaydreams.domain.presentation.WorkoutBlockText
import org.racedaydreams.domain.strength.ConditioningCoach
import org.racedaydreams.domain.strength.EquipmentChoices
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseMetadata
import org.racedaydreams.domain.strength.ExerciseMetadataCatalog
import org.racedaydreams.domain.strength.GymNowWorkouts
import org.racedaydreams.domain.strength.GymProgramme
import org.racedaydreams.domain.strength.MuscleWishes
import org.racedaydreams.domain.strength.ReviewedAlternatives
import org.racedaydreams.domain.strength.SessionPlan
import org.racedaydreams.domain.strength.SuggestedSetup
import org.racedaydreams.domain.strength.TrainingWeek
import org.racedaydreams.domain.strength.WorkoutBlock
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate

/** Every entry starts the same durable engine; none silently replaces a programme session. */
@Composable
fun SharedGymNowScreen(
    model: SharedGymNowCoordinator,
    onWorkout: () -> Unit,
    onBuild: () -> Unit,
    onBack: () -> Unit,
    state: GymNowState,
    today: LocalDate,
    formatDate: (LocalDate) -> String,
    formatRecordedDate: (Instant) -> String,
    formatTarget: (org.racedaydreams.domain.strength.GymWorkoutDefinition.Slot) -> String,
    plannedDate: LocalDate? = null,
    backHandler: @Composable (Boolean, () -> Unit) -> Unit,
    appBarBack: Boolean = false,
    /** Exercise artwork where the platform has it; a numbered tile otherwise. */
    exerciseThumbnail: (@Composable (String) -> Unit)? = null,
    /** Opens the exercise library without starting a workout (UX26-026). */
    openLibrary: (() -> Unit)? = null,
    /** 0.34: recent health readings suggest asking how the person feels. Advice only. */
    recoveryCaution: Boolean = false,
) {
    var elsewhereId by rememberSaveable { mutableStateOf<String?>(null) }
    state.programme
        ?.workouts()
        ?.firstOrNull { it.id() == elsewhereId }
        ?.let { workout ->
            ElsewhereDialog(
                model,
                state,
                workout,
                !state.busy && state.view?.pending() == null,
                onWorkout,
            ) {
                elsewhereId = null
            }
        }
    LaunchedEffect(model) { model.refresh() }
    var section by
        rememberSaveable(plannedDate?.toString()) {
            mutableStateOf(if (plannedDate == null) "Overview" else "Planned workouts")
        }
    var discardId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmReload by rememberSaveable { mutableStateOf(false) }
    var plannedLimit by rememberSaveable { mutableStateOf(7) }
    var earlySessionId by rememberSaveable { mutableStateOf<String?>(null) }
    val mutable =
        !state.loading &&
            !state.busy &&
            state.view?.pending() == null &&
            state.association?.pending() == null
    val mayStart = mutable && state.unfinished.isEmpty()
    backHandler(section != "Overview") { section = "Overview" }

    CoachPage {
        // Where the host's app bar already has a Back that leaves Gym now (Android), the overview
        // does not repeat it. iOS has no app bar Back, so it keeps this in-content control.
        // Sub-sections always keep "Back to Gym now", which returns to the overview.
        if (section != "Overview" || !appBarBack)
            TextButton(
                onClick = { if (section == "Overview") onBack() else section = "Overview" },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(if (section == "Overview") "Back" else "Back to Gym now")
            }
        when (section) {
            "Overview" -> Unit
            else -> ScreenHeader(Discipline.STRENGTH, sectionGlyph(section), "Gym now", section)
        }
        if (state.loading) CoachLoading("Loading workout…")
        if (state.busy && !state.loading) CoachBusy("Saving your workout")
        state.error?.let { message ->
            SemanticCard(Tile.Warning) {
                Text(message)
                TextButton(onClick = model::clearMessage) { Text("Dismiss message") }
            }
        }
        state.notice?.let { message -> SemanticCard(Tile.Insight) { Text(message) } }
        if (state.view?.pending() != null || state.association?.pending() != null) {
            SemanticCard(Tile.Warning) {
                Text("Confirm your saved action", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Your entered values are kept, but saving has not been confirmed. Retry the same action before changing this workout."
                )
                Button(onClick = model::retry, enabled = !state.busy) { Text("Retry saved action") }
                TextButton(onClick = { confirmReload = true }, enabled = !state.busy) {
                    Text("Review saved workout instead")
                }
            }
        }
        state.unfinished.forEach { saved ->
            val savedId = requireNotNull(saved.id())
            val attached = state.view?.accepted()?.execution()?.id() == savedId
            SemanticCard(Tile.Insight) {
                Text(
                    requireNotNull(saved.title()).ifBlank { "Unfinished workout" },
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    "${plural(saved.actualSetCount(), "recorded set")} · ${requireNotNull(saved.status()).name.lowercase().replace('_', ' ')}"
                )
                Text(
                    if (attached)
                        "Your workout remains on this device. Open it to continue or finish."
                    else
                        "Your sets are safe. Review this unfinished workout; any interruption is kept as a gap."
                )
                Button(
                    onClick = { if (attached) onWorkout() else model.recover(savedId, onWorkout) },
                    enabled = mutable,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(if (attached) "Continue workout" else "Review unfinished workout")
                }
                TextButton(onClick = { discardId = savedId }, enabled = mutable) {
                    Text("Discard unfinished workout")
                }
            }
        }
        when (section) {
            "Overview" -> {
                val programme = state.programme
                val due =
                    remember(programme, today, state.completedProgrammeSessions) {
                        programme?.workouts()?.firstOrNull {
                            it.date() == today && it.id() !in state.completedProgrammeSessions
                        }
                    }
                // The likeliest choice first: today's planned session, or a suggested workout.
                HeroSurface(Discipline.STRENGTH, Glyph.DUMBBELL, "Gym now") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        HeroTitle(due?.definition()?.title() ?: "Train your way")
                        Text(
                            if (due != null)
                                "Planned for today · ${exerciseCount(due.definition().slots().size)} · about ${due.estimatedMinutes()} min"
                            else
                                "Say how long you have and what you want to train. You can review and change the workout before you start.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = LocalContentColor.current.copy(alpha = 0.85f),
                        )
                    }
                    if (due != null) {
                        GymStartAction("Start today's planned workout", mayStart) {
                            model.startPlanned(due.id(), onWorkout)
                        }
                        TextButton(
                            onClick = { elsewhereId = due.id() },
                            enabled = mayStart,
                            colors =
                                ButtonDefaults.textButtonColors(
                                    contentColor = LocalContentColor.current
                                ),
                        ) {
                            Text("Less time or another place today")
                        }
                    } else GymStartAction(GENERATE, mutable, Glyph.SPARK) { section = GENERATE }
                }
                SectionLabel(
                    "Other ways to start",
                    Glyph.LIST,
                    ChartHue.PLUM,
                    caption = "One-off workouts stay separate from your programme",
                )
                GymOptionTiles {
                    if (programme != null)
                        GymOptionTile(
                            "Start planned workout",
                            "Choose an upcoming or earlier session from your programme",
                            Glyph.CALENDAR,
                            mutable,
                        ) {
                            section = "Planned workouts"
                        }
                    if (due != null)
                        GymOptionTile(
                            GENERATE,
                            "A suggestion for your time, focus and equipment",
                            Glyph.SPARK,
                            mutable,
                        ) {
                            section = GENERATE
                        }
                    GymOptionTile(
                        "Build my own workout",
                        if (state.builder.unfinished)
                            "Continue ${state.builder.title.ifBlank { "the workout" }}, which you have not finished"
                        else "Choose exercises, sets and targets, or a saved structure",
                        Glyph.LIST,
                        mutable,
                    ) {
                        model.builder.openBuilder()
                        onBuild()
                    }
                    GymOptionTile(
                        "Start open workout",
                        "Begin now and add exercises as you go",
                        Glyph.PLAY,
                        mayStart,
                    ) {
                        model.startFree(onWorkout)
                    }
                }
                SectionLabel("Saved and recent workouts", Glyph.FLAG, ChartHue.PLUM)
                GymOptionTiles {
                    GymOptionTile(
                        "Favourite workouts",
                        "Start or edit a workout you saved",
                        Glyph.FLAG,
                        mutable,
                    ) {
                        section = "Favourite workouts"
                    }
                    GymOptionTile(
                        "Repeat previous workout",
                        "Use the structure of a recent workout with empty sets",
                        Glyph.TREND,
                        mutable,
                    ) {
                        section = "Repeat previous workout"
                    }
                    if (openLibrary != null)
                        GymOptionTile(
                            "Exercise library",
                            "Look up a movement without starting a workout",
                            Glyph.LIST,
                            true,
                            openLibrary,
                        )
                }
            }
            "Planned workouts" -> {
                val programme = state.programme
                if (programme == null) {
                    Text(
                        "There is no active gym programme. You can create one from Strength, or generate a one-off workout here."
                    )
                    OutlinedButton(onClick = { section = GENERATE }, enabled = mutable) {
                        Text(GENERATE)
                    }
                } else {
                    SectionLabel(
                        programme.name(),
                        Glyph.CALENDAR,
                        ChartHue.PLUM,
                        caption = "Each session starts exactly as planned",
                    )
                    val sessions =
                        remember(programme) {
                            programme.workouts().map { w ->
                                PlannedSessionDisplay(
                                    w.id(),
                                    w.date(),
                                    w.definition().title(),
                                    w.definition().slots().joinToString(" · ") {
                                        it.exercise().name()
                                    },
                                    w.estimatedMinutes(),
                                    w.definition().slots().size,
                                )
                            }
                        }
                    val ordered =
                        remember(sessions, today, plannedDate) {
                            if (plannedDate != null) sessions.filter { it.date == plannedDate }
                            else {
                                val rows = sessions.sortedBy { it.date.toEpochDay() }
                                rows.filter { it.date.toEpochDay() >= today.toEpochDay() } +
                                    rows
                                        .filter { it.date.toEpochDay() < today.toEpochDay() }
                                        .asReversed()
                            }
                        }
                    val caption = MaterialTheme.colorScheme.onSurfaceVariant
                    if (plannedDate != null) {
                        Text("Programme sessions for ${formatDate(plannedDate)}")
                        if (ordered.isEmpty()) Text("No strength session is planned for this date.")
                    } else {
                        Text(
                            "Today and upcoming sessions first. Earlier sessions stay available; you do not have to catch up.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = caption,
                        )
                    }
                    if (ordered.isNotEmpty())
                        Panel {
                            ordered.take(plannedLimit).forEachIndexed { index, session ->
                                if (index > 0) HorizontalDivider()
                                GymSessionRow(
                                    formatDate(session.date),
                                    session.title,
                                    exerciseCount(session.exerciseCount),
                                ) {
                                    Text(
                                        session.exercises,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    session.minutes?.let {
                                        Text(
                                            "About $it min · planned, not recorded",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = caption,
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    when {
                                        session.id in state.completedProgrammeSessions -> {
                                            Text(
                                                "Completed",
                                                style = MaterialTheme.typography.labelLarge,
                                            )
                                        }
                                        session.date.toEpochDay() > today.toEpochDay() -> {
                                            GymRowAction("Start early", mayStart) {
                                                earlySessionId = session.id
                                            }
                                        }
                                        else -> {
                                            GymRowAction("Start this session", mayStart) {
                                                model.startPlanned(session.id, onWorkout)
                                            }
                                            GymRowAction(
                                                "Less time or another place today",
                                                mayStart,
                                            ) {
                                                elsewhereId = session.id
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    ordered
                        .firstOrNull {
                            it.id == earlySessionId && it.id !in state.completedProgrammeSessions
                        }
                        ?.let { session ->
                            AlertDialog(
                                onDismissRequest = { earlySessionId = null },
                                title = { Text("Start this session early?") },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            "${session.title} is planned for ${formatDate(session.date)}. Finishing today will complete that programme session."
                                        )
                                        if (
                                            sessions.any {
                                                it.date == today &&
                                                    it.id !in state.completedProgrammeSessions
                                            }
                                        )
                                            Text(
                                                "Another strength session is planned for today. Consider leaving recovery time between sessions."
                                            )
                                        if (state.nearbyDemandingRunDates.isNotEmpty())
                                            Text(
                                                "A demanding run is planned near today. Consider keeping leg work lighter or waiting for the original day."
                                            )
                                        val hardDays =
                                            org.racedaydreams.domain.strength.StrengthAnalytics
                                                .hardLowerBodyDates(state.recent)
                                        if (today in hardDays || today.minusDays(1) in hardDays)
                                            Text(
                                                "You logged hard lower-body work recently. Consider leaving more recovery time."
                                            )
                                    }
                                },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            earlySessionId = null
                                            model.startPlanned(session.id, onWorkout)
                                        },
                                        enabled = mayStart,
                                    ) {
                                        Text("Start today's workout")
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { earlySessionId = null }) {
                                        Text("Keep scheduled day")
                                    }
                                },
                            )
                        }
                    if (plannedLimit < ordered.size)
                        TextButton(
                            onClick = { plannedLimit += 7 },
                            enabled = mutable,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("Show more programme sessions")
                        }
                }
            }
            GENERATE ->
                OneOffWorkoutPicker(
                    state = state,
                    model = model,
                    formatTarget = formatTarget,
                    mayStart = mayStart,
                    enabled = mutable,
                    onWorkout = onWorkout,
                    exerciseThumbnail = exerciseThumbnail,
                    onBuild = onBuild,
                    recoveryCaution = recoveryCaution,
                )
            "Favourite workouts" -> {
                Text(
                    "Start a workout you saved, or edit it. Your earlier results stay as they are."
                )
                if (state.favourites.isEmpty()) {
                    Text("No favourite workouts on this page yet.")
                    OutlinedButton(
                        onClick = {
                            model.builder.openBuilder()
                            onBuild()
                        },
                        enabled = mutable,
                    ) {
                        Text("Build a favourite workout")
                    }
                }
                state.favourites.forEach { definition ->
                    Panel {
                        Text(
                            definition.title(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "${exerciseCount(definition.slots().size)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = chartAccent(ChartHue.PLUM).strong,
                        )
                        definition.structure()?.let { plan ->
                            Text(
                                plan.blocks.joinToString("\n") {
                                    "${it.title} · ${WorkoutBlockText.summary(it)}"
                                }
                            )
                        }
                        Text(definition.slots().joinToString(" · ") { it.exercise().name() })
                        GymRowAction("Start favourite", mayStart) {
                            model.startFavourite(definition, onWorkout)
                        }
                        TextButton(
                            onClick = {
                                model.builder.editFavourite(definition)
                                onBuild()
                            },
                            enabled = mutable,
                        ) {
                            Text("Edit workout")
                        }
                        TextButton(
                            onClick = {
                                model.builder.duplicateFavourite(definition)
                                onBuild()
                            },
                            enabled = mutable,
                        ) {
                            Text("Duplicate workout")
                        }
                        TextButton(
                            onClick = { model.builder.removeFavourite(definition) },
                            enabled = mutable,
                        ) {
                            Text("Remove from favourites")
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                    verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                ) {
                    if (state.favouritePage > 0)
                        OutlinedButton(onClick = { model.favouritePage(-1) }, enabled = mutable) {
                            Text("Previous favourites")
                        }
                    if (state.hasMoreFavourites)
                        OutlinedButton(onClick = { model.favouritePage(1) }, enabled = mutable) {
                            Text("More favourites")
                        }
                }
            }
            "Repeat previous workout" -> {
                Text(
                    "Do a recent workout again with empty sets. Earlier weights are not copied into the new log."
                )
                if (state.recent.isEmpty())
                    Text("No completed strength workouts yet. Start an open workout or build one.")
                state.recent.forEach { actual ->
                    Panel {
                        GymSessionRow(
                            formatRecordedDate(actual.startedAt()),
                            actual.exercises().joinToString(" · ") { it.exercise().name() },
                            "${plural(actual.exercises().sumOf { it.sets().size }, "recorded set")} in the original workout",
                        )
                        GymRowAction("Repeat workout", mayStart) {
                            model.repeatPrevious(actual.id(), onWorkout)
                        }
                        if (actual.id() in state.nativeRecentIds)
                            TextButton(
                                onClick = { model.openCompleted(actual.id(), onWorkout) },
                                enabled = mayStart,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("Review recorded workout")
                            }
                    }
                }
            }
        }
    }
    discardId?.let { id ->
        val message =
            "It will remain marked as discarded and will not count as completed training or towards PBs."
        DestructiveConfirmation(
            "Discard this unfinished workout?",
            message,
            "Discard workout",
            "Keep workout",
            {
                // A native alert closes on any tap: while busy it discards nothing.
                if (mutable) model.discardUnfinished(id)
                discardId = null
            },
            { discardId = null },
        ) {
            AlertDialog(
                onDismissRequest = { discardId = null },
                title = { Text("Discard this unfinished workout?") },
                text = { Text(message) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            model.discardUnfinished(id)
                            discardId = null
                        },
                        enabled = mutable,
                    ) {
                        Text("Discard workout")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { discardId = null }) { Text("Keep workout") }
                },
            )
        }
    }
    if (confirmReload)
        AlertDialog(
            onDismissRequest = { confirmReload = false },
            title = { Text("Reload your saved sets?") },
            text = {
                Text(
                    "This stops waiting for confirmation and loads what is actually stored. Your form values remain available to review. A saved interrupted workout requires explicit recovery."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        model.reloadSavedEvidence()
                        confirmReload = false
                    },
                    enabled = !state.busy,
                ) {
                    Text("Reload saved sets")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReload = false }) { Text("Keep pending action") }
            },
        )
}

@Composable
private fun OneOffWorkoutPicker(
    state: GymNowState,
    model: SharedGymNowCoordinator,
    formatTarget: (org.racedaydreams.domain.strength.GymWorkoutDefinition.Slot) -> String,
    mayStart: Boolean,
    enabled: Boolean,
    onWorkout: () -> Unit,
    exerciseThumbnail: (@Composable (String) -> Unit)? = null,
    onBuild: () -> Unit = {},
    recoveryCaution: Boolean = false,
) {
    // 0.34: strength stays the default, so nothing changes for people who do not choose this.
    var conditioningChosen by rememberSaveable { mutableStateOf(false) }
    val conditioning = conditioningChosen
    var objective by rememberSaveable { mutableStateOf(ConditioningCoach.Objective.GENERAL.name) }
    var style by rememberSaveable { mutableStateOf(ConditioningCoach.Style.RECOMMENDED.name) }
    var blockCount by rememberSaveable { mutableIntStateOf(0) }
    var finisher by rememberSaveable { mutableStateOf(false) }
    var pattern by rememberSaveable { mutableStateOf("") }
    // 0.36 (UX-11): starts from what the athlete has already chosen or recorded, and says so.
    val suggested = state.suggested
    var minutes by rememberSaveable { mutableStateOf(suggested.minutes ?: 45) }
    var equipment by rememberSaveable { mutableStateOf(suggested.labels()) }
    var placeId by rememberSaveable { mutableStateOf<String?>(null) }
    var placeKit by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var placeName by rememberSaveable { mutableStateOf("") }
    val there = placeId?.let { placeKit.map(ExerciseMetadata.Equipment::valueOf).toSet() }
    // A place answers for itself; the chips then only repeat it.
    val labels = (there?.let { SuggestedSetup(equipment = it).labels() } ?: equipment).toSet()
    val equipmentWords =
        if (placeId != null) "At $placeName"
        else
            "Selected: " +
                EquipmentChoices.effective(equipment).joinToString { EquipmentChoices.label(it) }
    var focus by rememberSaveable { mutableStateOf(GymNowWorkouts.Focus.FULL_BODY.name) }
    var spare by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var groups by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var variant by rememberSaveable { mutableIntStateOf(0) }
    var goal by rememberSaveable { mutableStateOf(GymProgramme.Goal.GENERAL.name) }
    var experience by rememberSaveable {
        mutableStateOf((suggested.experience ?: GymProgramme.Experience.BEGINNER).name)
    }
    var priority by rememberSaveable { mutableStateOf(GymProgramme.Priority.STRENGTH_FIRST.name) }
    var effort by rememberSaveable { mutableStateOf(GymProgramme.Effort.RPE.name) }
    var showPreview by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    val generate: () -> Unit = {
        try {
            if (conditioning) {
                val request =
                    ConditioningCoach.Request(
                        minutes,
                        labels,
                        GymProgramme.Experience.valueOf(experience),
                        ConditioningCoach.Objective.valueOf(objective),
                        ConditioningCoach.Style.valueOf(style),
                        blockCount.takeIf { it > 0 },
                        finisher,
                        variant,
                        pattern = SessionPlan.Preset.entries.firstOrNull { it.name == pattern },
                        place = there,
                        spare = spare.map(ExerciseMetadata.BodyArea::valueOf).toSet(),
                    )
                variant++
                error = null
                showPreview = true
                model.suggestions.generateConditioning(request, recoveryCaution)
            } else {
                val request =
                    GymNowWorkouts.Request(
                        minutes,
                        labels,
                        GymNowWorkouts.Focus.valueOf(focus),
                        GymProgramme.Goal.valueOf(goal),
                        GymProgramme.Experience.valueOf(experience),
                        GymProgramme.Priority.valueOf(priority),
                        GymProgramme.Effort.valueOf(effort),
                        groups.map(GymNowWorkouts.MuscleGroup::valueOf).toSet(),
                        variant,
                        there,
                        spare.map(ExerciseMetadata.BodyArea::valueOf).toSet(),
                    )
                variant++
                error = null
                showPreview = true
                model.suggestions.generate(request)
            }
        } catch (invalid: IllegalArgumentException) {
            error = invalid.message ?: "Review the workout choices."
            showPreview = false
        }
    }
    val suggestion = state.generated?.takeIf { showPreview }
    FormMessage(error)
    if (showPreview && state.busy && suggestion == null) {
        Text("Preparing your workout…", style = MaterialTheme.typography.bodyMedium)
    } else if (suggestion == null) {
        Text(
            "A one-off workout for today. It does not change your programme or complete a planned session."
        )
        suggested.explanation()?.let {
            SemanticCard(Tile.Insight) { Text(it, Modifier.testTag("suggested-setup")) }
        }
        run {
            Text("Kind of workout", style = MaterialTheme.typography.titleMedium)
            ChoiceChips(
                listOf(false to "Strength", true to "Conditioning"),
                conditioning,
                enabled,
            ) {
                conditioningChosen = it
                variant = 0
                showPreview = false
            }
            if (conditioning)
                Text(
                    "Circuits, intervals or a mix with strength, in timed blocks. Your programme stays as it is.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
        }
        Text("Available time", style = MaterialTheme.typography.titleMedium)
        MinutesChoice(minutes, enabled, none = null, allowed = TrainingWeek.MINUTES) {
            if (it != null) minutes = it
            showPreview = false
        }
        if (conditioning) {
            ExpandableSection(
                title = "Equipment",
                summary = equipmentWords,
                tag = "gym-now-equipment",
                initiallyExpanded = suggested.equipment.isEmpty(),
            ) {
                PlaceChoice(model.places, placeId, enabled, "Choose equipment") {
                    placeId = it?.id
                    placeName = it?.name.orEmpty()
                    placeKit = it?.equipment.orEmpty().map { item -> item.name }
                    showPreview = false
                }
                if (placeId == null)
                    OutlinedButton(
                        onClick = {
                            equipment = listOf("bodyweight")
                            showPreview = false
                        },
                        enabled = enabled,
                    ) {
                        Text(
                            if (EquipmentChoices.bodyweightOnly(equipment))
                                "Bodyweight only selected"
                            else "No equipment / Bodyweight only"
                        )
                    }
                if (placeId == null)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                        verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                    ) {
                        GYM_EQUIPMENT.forEach { value ->
                            CoachFilterChip(
                                selected = EquipmentChoices.selected(value, equipment),
                                onClick = {
                                    equipment = EquipmentChoices.toggle(equipment, value)
                                    showPreview = false
                                },
                                enabled = enabled,
                                label = { Text(EquipmentChoices.label(value)) },
                            )
                        }
                    }
            }
            ExpandableSection(
                title = "Muscles to spare today",
                summary =
                    if (spare.isEmpty()) "None"
                    else
                        MuscleWishes.words(spare.map(ExerciseMetadata.BodyArea::valueOf).toSet())
                            .replaceFirstChar { it.uppercase() },
                tag = "gym-now-spare",
            ) {
                MuscleChips(spare.map(ExerciseMetadata.BodyArea::valueOf).toSet(), enabled) {
                    spare = if (it.name in spare) spare - it.name else spare + it.name
                    showPreview = false
                }
            }
            ConditioningChoices(
                objective,
                experience,
                style,
                blockCount,
                finisher,
                enabled,
                onObjective = { objective = it },
                onExperience = { experience = it },
                onStyle = { style = it },
                onBlocks = { blockCount = it },
                onFinisher = { finisher = it },
                pattern = pattern,
                onPattern = { pattern = it },
            ) {
                variant = 0
                showPreview = false
            }
        }
        if (!conditioning) {
            Text("Focus", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
            ) {
                GymNowWorkouts.Focus.values().forEach { value ->
                    CoachFilterChip(
                        selected = groups.isEmpty() && focus == value.name,
                        onClick = {
                            focus = value.name
                            groups = emptyList()
                            showPreview = false
                        },
                        enabled = enabled,
                        label = { Text(value.title().removeSuffix(" workout")) },
                    )
                }
            }
            ExpandableSection(
                title = "Equipment",
                summary = equipmentWords,
                tag = "gym-now-equipment",
                initiallyExpanded = suggested.equipment.isEmpty(),
            ) {
                PlaceChoice(model.places, placeId, enabled, "Choose equipment") {
                    placeId = it?.id
                    placeName = it?.name.orEmpty()
                    placeKit = it?.equipment.orEmpty().map { item -> item.name }
                    showPreview = false
                }
                if (placeId == null)
                    OutlinedButton(
                        onClick = {
                            equipment = listOf("bodyweight")
                            showPreview = false
                        },
                        enabled = enabled,
                    ) {
                        Text(
                            if (EquipmentChoices.bodyweightOnly(equipment))
                                "Bodyweight only selected"
                            else "No equipment / Bodyweight only"
                        )
                    }
                if (placeId == null)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                        verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                    ) {
                        GYM_EQUIPMENT.forEach { value ->
                            CoachFilterChip(
                                selected = EquipmentChoices.selected(value, equipment),
                                onClick = {
                                    equipment = EquipmentChoices.toggle(equipment, value)
                                    showPreview = false
                                },
                                enabled = enabled,
                                label = { Text(EquipmentChoices.label(value)) },
                            )
                        }
                    }
            }

            ExpandableSection(
                title = "Muscles to spare today",
                summary =
                    if (spare.isEmpty()) "None"
                    else
                        MuscleWishes.words(spare.map(ExerciseMetadata.BodyArea::valueOf).toSet())
                            .replaceFirstChar { it.uppercase() },
                tag = "gym-now-spare",
            ) {
                MuscleChips(spare.map(ExerciseMetadata.BodyArea::valueOf).toSet(), enabled) {
                    spare = if (it.name in spare) spare - it.name else spare + it.name
                    showPreview = false
                }
            }
            ExpandableSection(
                title = "More choices",
                summary =
                    "Muscle groups, goal and level · ${gymEnumLabel(experience)}, ${gymGoalLabel(GymProgramme.Goal.valueOf(goal)).lowercase()}",
                tag = "gym-now-more-choices",
                initiallyExpanded = suggested.experience == null,
            ) {
                Text(
                    "Or choose one or more muscle groups",
                    style = MaterialTheme.typography.titleMedium,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                    verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                ) {
                    GymNowWorkouts.MuscleGroup.entries.forEach { group ->
                        CoachFilterChip(
                            selected = group.name in groups,
                            onClick = {
                                groups =
                                    if (group.name in groups) groups - group.name
                                    else groups + group.name
                                showPreview = false
                            },
                            enabled = enabled,
                            label = { Text(group.label) },
                        )
                    }
                }
                Text("Goal", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                    verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                ) {
                    GymProgramme.Goal.values().forEach { value ->
                        CoachFilterChip(
                            selected = goal == value.name,
                            onClick = {
                                goal = value.name
                                showPreview = false
                            },
                            enabled = enabled,
                            label = { Text(gymGoalLabel(value)) },
                        )
                    }
                }
                Text("Experience", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                    verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                ) {
                    GymProgramme.Experience.values().forEach { value ->
                        CoachFilterChip(
                            selected = experience == value.name,
                            onClick = {
                                experience = value.name
                                showPreview = false
                            },
                            enabled = enabled,
                            label = { Text(gymEnumLabel(value.name)) },
                        )
                    }
                }
                ExpandableSection(
                    title = "Advanced training preferences",
                    summary = "Optional · Effort guidance and training priority",
                    tag = "gym-now-advanced-training-preferences",
                ) {
                    Text("Effort guidance", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                        verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                    ) {
                        GymProgramme.Effort.values().forEach { value ->
                            CoachFilterChip(
                                selected = effort == value.name,
                                onClick = {
                                    effort = value.name
                                    showPreview = false
                                },
                                enabled = enabled,
                                label = { Text(value.name) },
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(CoachSpace.Related)) {
                        Text("RPE: Rate how demanding each set feels, on a 1–10 scale.")
                        Text(
                            "RIR: Estimate how many more repetitions you could complete before stopping."
                        )
                    }
                    Text("Training priority", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                        verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                    ) {
                        GymProgramme.Priority.values().forEach { value ->
                            CoachFilterChip(
                                selected = priority == value.name,
                                onClick = {
                                    priority = value.name
                                    showPreview = false
                                },
                                enabled = enabled,
                                label = { Text(gymEnumLabel(value.name)) },
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = generate,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch),
        ) {
            Text("Review suggested workout")
        }
    } else {
        val previewTop = remember { BringIntoViewRequester() }
        LaunchedEffect(Unit) {
            withFrameNanos {}
            previewTop.bringIntoView()
        }
        // The suggestion as a workout: a header with its size and length, one card per exercise
        // with its prescription badge, then the start action.
        Box(Modifier.bringIntoViewRequester(previewTop)) {
            SectionLabel(
                suggestion.definition().title(),
                Glyph.SPARK,
                ChartHue.PLUM,
                caption =
                    "Your workout · " +
                        exerciseCount(suggestion.definition().slots().size) +
                        " · about ${state.generatedEstimateMinutes ?: minutes} min" +
                        (if (
                            state.generatedEstimateMinutes != null &&
                                state.generatedEstimateMinutes != minutes
                        )
                            " estimated ($minutes requested)"
                        else ""),
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Related),
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Tiny),
        ) {
            // A start within reach at the top of a long workout; the full start action stays
            // after the cards, once the person has reviewed them.
            NamedChipAction("Start", "Start this workout now", Glyph.PLAY, mayStart) {
                model.suggestions.startGenerated(onWorkout)
            }
            StrengthChipAction("Edit workout choices", Glyph.TUNE, { showPreview = false }, enabled)
            if (conditioning)
                StrengthChipAction(
                    "Change in the builder",
                    Glyph.TUNE,
                    {
                        model.suggestions.editGenerated()
                        onBuild()
                    },
                    enabled,
                )
            if (groups.isNotEmpty() || conditioning)
                StrengthChipAction("Regenerate suggested workout", Glyph.SPARK, generate, enabled)
        }
        state.generatedMissingGoals.forEach { goal ->
            MissingGoalNotice(goal, "workout", enabled) { showPreview = false }
        }
        Column(verticalArrangement = Arrangement.spacedBy(CoachSpace.Related)) {
            val structure = suggestion.definition().structure()
            suggestion.definition().slots().forEachIndexed { index, slot ->
                structure
                    ?.blockOf(slot.id())
                    ?.takeIf { it.slotIds.first() == slot.id() }
                    ?.let { GeneratedBlockHeading(it) }
                val requirements = ExerciseMetadataCatalog.find(slot.exercise().id())?.equipment()
                val capabilities = GymNowWorkouts.capabilities(equipment.toSet())
                val setup =
                    requirements?.alternatives()?.firstOrNull { capabilities.containsAll(it) }
                val equipmentText =
                    setup?.joinToString { gymEnumLabel(it.name) }?.ifEmpty { "Bodyweight" }
                        ?: ExerciseCatalog.definition(slot.exercise().id())?.equipment()
                GeneratedExerciseCard(
                    index + 1,
                    slot,
                    equipmentText,
                    formatTarget,
                    exerciseThumbnail,
                    enabled,
                    suggestion.reasons[slot.id()],
                    structure?.blockOf(slot.id())?.kind?.let { it != WorkoutBlock.Kind.SETS } ==
                        true,
                ) {
                    model.suggestions.openGeneratedAlternatives(slot.id())
                }
                state.generatedSwap
                    ?.takeIf { it.slotId == slot.id() }
                    ?.let { review ->
                        Panel {
                            Text(
                                "Alternatives for ${slot.exercise().name()}",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            if (review.choices.isEmpty())
                                Text(
                                    ReviewedAlternatives.whyNone(slot.exercise().id())
                                        ?: "No compatible alternative fits the chosen equipment and target."
                                )
                            review.choices.forEach { alternative ->
                                TextButton(
                                    onClick = {
                                        model.suggestions.replaceGenerated(
                                            slot.id(),
                                            alternative.exercise(),
                                        )
                                    },
                                    enabled = enabled,
                                ) {
                                    Text(
                                        "Use ${alternative.exercise().name()}" +
                                            if (alternative.measurementChanged())
                                                " · measured differently"
                                            else ""
                                    )
                                }
                                Text(
                                    alternative.explanation(),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            TextButton(onClick = model.suggestions::closeGeneratedAlternatives) {
                                Text("Keep original exercise")
                            }
                        }
                    }
            }
        }
        MuscleCoverage(suggestion.definition())
        suggestion.limitations().forEach { limitation ->
            Text(limitation, style = MaterialTheme.typography.bodySmall)
        }
        GymStartAction("Start this workout", mayStart) {
            model.suggestions.startGenerated(onWorkout)
        }
        // 0.26 Part 9E: preparation is offered after Start, never before it.
        state.generatedPreparation?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        WhyDetails(suggestion.explanation(), title = "How this workout was chosen")
    }
}

/** One suggested exercise: artwork or number, name and equipment, the prescription badge, swap. */
@Composable
private fun GeneratedExerciseCard(
    number: Int,
    slot: org.racedaydreams.domain.strength.GymWorkoutDefinition.Slot,
    equipment: String?,
    formatTarget: (org.racedaydreams.domain.strength.GymWorkoutDefinition.Slot) -> String,
    thumbnail: (@Composable (String) -> Unit)?,
    enabled: Boolean,
    reason: String? = null,
    inBlock: Boolean = false,
    findAlternative: () -> Unit,
) {
    val colours = MaterialTheme.colorScheme
    val large = LocalDensity.current.fontScale >= 1.5f
    val name = slot.exercise().name()
    // 0.41 (C1-27): one line each, so the whole workout is seen at once; touch for the rest.
    var details by rememberSaveable(slot.id()) { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colours.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().testTag("generated-exercise-$number"),
    ) {
        Column(
            Modifier.padding(horizontal = CoachSpace.Card, vertical = CoachSpace.Related),
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Related),
        ) {
            Row(
                Modifier.fillMaxWidth()
                    .heightIn(min = CoachSpace.Touch)
                    .clickable(
                        onClickLabel = if (details) "Show less" else "Show details",
                        role = Role.Button,
                    ) {
                        details = !details
                    }
                    .semantics { stateDescription = if (details) "Expanded" else "Collapsed" },
                horizontalArrangement = Arrangement.spacedBy(CoachSpace.Card),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colours.surfaceContainerHighest)
                        .clearAndSetSemantics {},
                    contentAlignment = Alignment.Center,
                ) {
                    val picture =
                        thumbnail ?: org.racedaydreams.coach.LocalExerciseThumbnail.current
                    if (picture != null) picture(slot.exercise().id())
                    else
                        Text(
                            "$number",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    if (large)
                        slotBadge(slot, inBlock)?.let { (value, caption) ->
                            Text("$value $caption", style = MaterialTheme.typography.bodyMedium)
                        }
                }
                if (!large)
                    slotBadge(slot, inBlock)?.let { (value, caption) ->
                        PrescriptionBadge(
                            value,
                            caption,
                            if (inBlock) null
                            else
                                org.racedaydreams.domain.presentation.StrengthPrescriptionText
                                    .instructions(slot)
                                    .first(),
                        )
                    }
            }
            if (details) {
                equipment?.let {
                    Text(
                        "Equipment: $it",
                        style = MaterialTheme.typography.bodySmall,
                        color = colours.onSurfaceVariant,
                    )
                }
                SharedCompactWorkoutTarget(slot, formatTarget)
                reason?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = colours.onSurfaceVariant,
                    )
                }
                // Compact on screen; read in full so the exercise it replaces is clear.
                StrengthChipAction(
                    "Replace",
                    Glyph.SWAP,
                    findAlternative,
                    enabled,
                    Modifier.clearAndSetSemantics {
                        text = androidx.compose.ui.text.AnnotatedString("Find alternative to $name")
                        role = Role.Button
                        onClick {
                            findAlternative()
                            true
                        }
                        if (!enabled) disabled()
                    },
                )
            }
        }
    }
}

/** The one way to ask for a suggested workout (UX-04). */
private const val GENERATE = "Generate a workout"

private val GYM_EQUIPMENT = GymProgramme.SUPPORTED_EQUIPMENT

internal fun gymEnumLabel(value: String) =
    value.lowercase().replace('_', ' ').replaceFirstChar { it.titlecase() }

private fun gymGoalLabel(goal: GymProgramme.Goal) =
    when (goal) {
        GymProgramme.Goal.SUPPORT_RUNNING -> "Support running"
        GymProgramme.Goal.STRENGTH -> "Get stronger"
        GymProgramme.Goal.MUSCLE -> "Build muscle"
        GymProgramme.Goal.GENERAL -> "General fitness"
        GymProgramme.Goal.POWER -> "Power preparation"
        GymProgramme.Goal.ENDURANCE,
        GymProgramme.Goal.MOBILITY,
        GymProgramme.Goal.BALANCE,
        GymProgramme.Goal.MAINTAIN,
        GymProgramme.Goal.SUPPORT_CLIMBING,
        GymProgramme.Goal.SUPPORT_HYROX -> programmeLabel(goal.name)
    }

private data class PlannedSessionDisplay(
    val id: String,
    val date: LocalDate,
    val title: String,
    val exercises: String,
    val minutes: Int?,
    val exerciseCount: Int,
)

private fun sectionGlyph(section: String) =
    when (section) {
        "Planned workouts" -> Glyph.CALENDAR
        GENERATE -> Glyph.SPARK
        "Favourite workouts" -> Glyph.FLAG
        "Repeat previous workout" -> Glyph.TREND
        else -> Glyph.DUMBBELL
    }
