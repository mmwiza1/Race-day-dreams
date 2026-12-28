package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.application.CheckInCoordinator
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.recovery.HybridCoordination.Sport
import org.racedaydreams.domain.recovery.RecoverySignals
import org.racedaydreams.domain.time.LocalDate
import org.racedaydreams.domain.wellbeing.*
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment.Option
import org.racedaydreams.domain.wellbeing.AcceptedAdjustment.Status

private fun Sport.discipline(): Discipline =
    when (this) {
        Sport.RUN -> Discipline.RUNNING
        Sport.STRENGTH -> Discipline.STRENGTH
        Sport.CLIMB -> Discipline.BOULDERING
    }

private fun Sport.glyph(): Glyph =
    when (this) {
        Sport.RUN -> Glyph.RUN
        Sport.STRENGTH -> Glyph.DUMBBELL
        Sport.CLIMB -> Glyph.PEAK
    }

private fun dayName(date: LocalDate, today: LocalDate, dates: CoachCalendarDates): String =
    when (date.toEpochDay() - today.toEpochDay()) {
        0L -> "Today"
        1L -> "Tomorrow"
        else -> dates.label(date)
    }

/** What each choice does to the session, in the runner's words. */
private fun effect(option: Option): String =
    when (option) {
        Option.EASY_INSTEAD -> "Same day, easy effort, no hard running."
        Option.SHORTER -> "About two thirds of the run, at an easy effort."
        Option.FEWER_SETS -> "One set fewer for each exercise, where there is more than one."
        Option.LIGHTER -> "A reminder to use lighter, easier work. Nothing else changes."
        Option.REST -> "Leaves it out. You do not need to make it up."
    }

/**
 * UX26-031: how do you feel, what the app suggests for the next day or two, and the changes already
 * made. Nothing changes until a choice is tapped, and each choice can be undone until its day.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedCheckIn(
    state: CoachUiState,
    dates: CoachCalendarDates,
    actions: CheckInCoordinator,
    weekly: () -> Unit,
) {
    val today = dates.today()
    val current = CheckInGuidance.current(state.checkIns, today)
    var answering by rememberSaveable(current?.id) { mutableStateOf(current == null) }
    var feeling by rememberSaveable(current?.id) { mutableStateOf<Feeling?>(null) }
    var factorNames by rememberSaveable(current?.id) { mutableStateOf(emptyList<String>()) }
    val guidance = remember(state, today) { state.checkInGuidance(today) }
    CoachPage {
        ScreenHeader(Discipline.RUNNING, Glyph.SPARK, "Check in", "How do you feel?")
        // Before anything else that can be chosen, so "See or undo" finds it at once.
        val changes: @Composable () -> Unit = {
            val changed = state.currentAdjustments(today)
            if (changed.isNotEmpty()) {
                SectionLabel("Changes you made", Glyph.LIST, ChartHue.TEAL)
                changed.forEach { AcceptedChange(it, state, dates, actions) }
            }
        }
        if (answering || guidance == null) changes()
        if (answering) {
            Panel(contentPadding = PaddingValues(vertical = 8.dp)) {
                Column(Modifier.selectableGroup()) {
                    Feeling.entries.forEach { option ->
                        Row(
                            Modifier.fillMaxWidth()
                                .selectable(feeling == option, role = Role.RadioButton) {
                                    feeling = option
                                }
                                .heightIn(min = 52.dp)
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RadioButton(feeling == option, null)
                            Text(option.label, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
            state.recoverySignals
                ?.takeIf { it.findings.isNotEmpty() || it.notes.isNotEmpty() }
                ?.let { insight ->
                    WhyDetails(
                        (insight.observations + insight.notes).joinToString("\n") +
                            "\n\n${RecoverySignals.UNCERTAINTY} Your answer decides what is suggested.",
                        "What your readings show",
                    )
                }
            if (feeling != null && feeling != Feeling.GOOD)
                Panel {
                    Text("What is it? (optional)", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FeelingFactor.entries.forEach { factor ->
                            CoachFilterChip(
                                factor.name in factorNames,
                                {
                                    factorNames =
                                        if (factor.name in factorNames) factorNames - factor.name
                                        else factorNames + factor.name
                                },
                                { Text(factor.label) },
                            )
                        }
                    }
                }
            Button(
                onClick = {
                    actions.checkIn(
                        requireNotNull(feeling),
                        factorNames.map(FeelingFactor::valueOf).toSet(),
                    )
                },
                enabled = feeling != null && !state.busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("check-in-save"),
            ) {
                Text("See suggestions")
            }
            if (current != null)
                TextButton({ answering = false }, Modifier.heightIn(min = 48.dp)) {
                    Text("Keep my last answer")
                }
            QuietNote("Answering changes nothing in your programme. It is not medical advice.")
        } else if (current != null && guidance != null) {
            SemanticCard(if (guidance.medical != null) Tile.Warning else Tile.Insight) {
                Text(
                    "You said: ${current.feeling.label}",
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    guidance.headline,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
                Text(guidance.message)
                guidance.medical?.let { Text(it) }
            }
            changes()
            if (guidance.proposals.isNotEmpty())
                SectionLabel("Your choices", Glyph.CALENDAR, ChartHue.BLUE)
            guidance.proposals.forEach { proposal ->
                val session = proposal.session
                Panel {
                    SessionTitle(session, dayName(session.date, today, dates))
                    proposal.options.forEach { option ->
                        OutlinedButton(
                            onClick = { actions.accept(session.id, option) },
                            enabled = !state.busy,
                            modifier =
                                Modifier.fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("check-in-${option.name}"),
                        ) {
                            Text(option.label)
                        }
                        QuietNote(effect(option))
                    }
                }
            }
            if (guidance.proposals.isNotEmpty())
                QuietNote(
                    "To carry on as planned, just leave this page. To move a run, open it in your plan."
                )
            TextButton({ answering = true }, Modifier.heightIn(min = 48.dp)) {
                Text("I feel different now")
            }
            QuietNote(
                "This answer counts for ${CheckIn.VALID_DAYS} days. After that the app asks nothing and assumes nothing."
            )
        }
        TextButton(weekly, Modifier.heightIn(min = 48.dp)) { Text("Weekly coaching review") }
    }
}

@Composable
private fun SessionTitle(session: HybridCoordination.Session, day: String) =
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.semantics(mergeDescendants = true) {},
    ) {
        SessionDisc(session.sport.glyph(), session.sport.discipline(), DiscTone.TONAL)
        Column(Modifier.weight(1f)) {
            Text(session.title, style = MaterialTheme.typography.titleMedium)
            Text(
                day,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

@Composable
private fun AcceptedChange(
    change: AcceptedAdjustment,
    state: CoachUiState,
    dates: CoachCalendarDates,
    actions: CheckInCoordinator,
) = Panel {
    Text(
        when (change.target) {
            AcceptedAdjustment.Target.RUN -> "Run"
            AcceptedAdjustment.Target.STRENGTH -> "Strength"
            AcceptedAdjustment.Target.CLIMB -> "Climbing"
        } + " · ${dayName(change.targetDate, dates.today(), dates)}",
        style = MaterialTheme.typography.titleMedium,
    )
    Text(change.outcome())
    change.explanation()?.let { QuietNote(it) }
    if (!change.status.dormant)
        OutlinedButton(
            onClick = { actions.undo(change.id) },
            enabled = !state.busy,
            modifier = Modifier.heightIn(min = 48.dp).testTag("check-in-undo"),
        ) {
            Text("Undo and keep the original")
        }
}

private fun AcceptedAdjustment.outcome(): String =
    when (status) {
        Status.NOT_PLANNED -> "No session is planned now"
        Status.RACE_DAY -> "This is now your race day"
        Status.ALREADY_EASIER -> "Your programme is already easier here"
        else -> option.changed()
    }

/** Said only when the programme changed under an accepted choice. */
private fun AcceptedAdjustment.explanation(): String? =
    when (status) {
        Status.AS_CHOSEN -> null
        Status.REAPPLIED ->
            "Your programme changed and planned a different session here, so your choice was applied to it. Undo brings back the new session."
        Status.ADDED ->
            "Your new programme planned harder training here while you are taking it easier, so it was eased too. Undo brings it back."
        Status.ALREADY_EASIER -> "Your programme changed, so your choice is no longer needed."
        Status.NOT_PLANNED ->
            "Your programme changed and the session you made easier is no longer in it."
        Status.RACE_DAY ->
            "The app does not change a race. Decide on the day, and it is fine not to start."
    }

private fun Option.changed(): String =
    when (this) {
        Option.EASY_INSTEAD -> "Swapped for an easy run"
        Option.SHORTER -> "Shortened"
        Option.LIGHTER -> "Keeping it light"
        Option.FEWER_SETS -> "Fewer sets"
        Option.REST -> "Resting instead"
    }

/** Home: an accepted change for today or tomorrow, or a low answer that has run out. */
@Composable
internal fun HomeCheckInCard(
    state: CoachUiState,
    today: LocalDate,
    keep: ((String) -> Unit)? = null,
    open: () -> Unit,
) {
    val changed =
        state.currentAdjustments(today).filter {
            it.targetDate.toEpochDay() - today.toEpochDay() <= 1
        }
    if (changed.isNotEmpty())
        SemanticCard(Tile.Insight) {
            Text(
                if (changed.all { it.checkInId != null }) "Changed after your check-in"
                else "Changes you chose",
                style = MaterialTheme.typography.titleMedium,
            )
            changed.forEach {
                Text(
                    (if (it.targetDate == today) "Today" else "Tomorrow") +
                        ": ${it.outcome().replaceFirstChar { c -> c.lowercase() }}"
                )
            }
            TextButton(open, Modifier.heightIn(min = 48.dp)) { Text("See or undo") }
        }
    else if (CheckInGuidance.worthAsking(state.checkIns, today) != null)
        SemanticCard(Tile.Insight) {
            Text("How are you feeling now?", style = MaterialTheme.typography.titleMedium)
            Text("You said you were not at your best a few days ago.")
            TextButton(open, Modifier.heightIn(min = 48.dp)) { Text("Check in again") }
        }
    else {
        val prompt = remember(state, today) { state.signalPrompt(today) }
        if (prompt != null)
            SemanticCard(Tile.Insight) {
                Text(
                    "How are you feeling?",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.testTag("signal-prompt").semantics { heading() },
                )
                prompt.insight.observations.forEach { Text("• $it") }
                prompt.preview.first().let {
                    Text(
                        "If you feel tired, ${if (it.session.date == today) "today" else "tomorrow"}'s ${it.session.title} could be made easier: ${it.options.first().label.lowercase()}."
                    )
                }
                Text(
                    "${RecoverySignals.UNCERTAINTY} Your plan has not changed.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                FlowActions(
                    listOfNotNull(
                        "Check in" to open,
                        keep?.let { "Keep as planned" to { it(prompt.insight.key(today)) } },
                    )
                )
            }
    }
}

/** 0.30: the strength Home's version of what the running Home shows around its hero. */
@Composable
fun StrengthHomeNotes(
    state: CoachUiState,
    today: LocalDate,
    quick: (String) -> Unit,
    keepNote: ((String) -> Unit)?,
    choose: ((HybridCoordination.Choice) -> Unit)? = null,
) {
    if (state.intendedStrengthDay(today, today))
        SemanticCard(Tile.Planned) {
            Text("Strength day", style = MaterialTheme.typography.titleMedium)
            Text("You chose this day for strength. Create a programme to know what to do.")
            Button(
                { quick("gym-programme-templates") },
                Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Create gym programme")
            }
        }
    if (
        state.plannedClimbs.any {
            it.date == today &&
                it.state == org.racedaydreams.domain.climbing.PlannedClimb.State.PLANNED
        }
    )
        ActionGroup(null) {
            ActionRow("Climbing today", "Planned bouldering session") { quick("bouldering") }
        }
    HomeCheckInCard(state, today, keepNote) { quick("check-in") }
    val advice = remember(state, today) { state.hybridAdvice(today).firstOrNull() }
    advice?.let { note ->
        HybridAdviceCard(
            note,
            today,
            { quick("calendar") },
            keepNote?.let { keep -> { keep(note.key) } },
            choose,
        )
    }
    ActionGroup(null) {
        ActionRow("Not feeling 100%?", "Check in and make the next day or two easier") {
            quick("check-in")
        }
    }
}

/** For example "Easy run instead: Thursday's intervals" as one plain button. */
private fun HybridCoordination.Choice.title(today: LocalDate): String {
    val day =
        when (session.date.toEpochDay() - today.toEpochDay()) {
            0L -> "today"
            1L -> "tomorrow"
            else -> WeekAtAGlance.dayLabel(session.date)
        }
    return "${option.label}: ${session.title}, $day"
}

/** One coordination note at a time; keeping the plan is always the quickest answer. */
@Composable
internal fun HybridAdviceCard(
    advice: HybridCoordination.Advice,
    today: LocalDate,
    openCalendar: (() -> Unit)?,
    keep: (() -> Unit)?,
    choose: ((HybridCoordination.Choice) -> Unit)? = null,
) =
    SemanticCard(Tile.Insight) {
        Text(
            when (advice.date.toEpochDay() - today.toEpochDay()) {
                0L -> "Today"
                1L -> "Tomorrow"
                else -> WeekAtAGlance.dayLabel(advice.date)
            },
            style = MaterialTheme.typography.labelLarge,
        )
        Text(
            advice.headline,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(advice.why)
        if (choose != null)
            advice.choices.forEach { choice ->
                OutlinedButton({ choose(choice) }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(choice.title(today))
                }
                Text(effect(choice.option), style = MaterialTheme.typography.bodySmall)
            }
        if (choose != null && advice.choices.isNotEmpty())
            Text(
                "Only the session you choose changes, and you can undo it until its day is over.",
                style = MaterialTheme.typography.bodySmall,
            )
        val others = advice.options.filterNot { it.startsWith("Keep it as planned") }
        if (others.isNotEmpty())
            Text(
                "${if (choose != null && advice.choices.isNotEmpty()) "Or" else "You could"}: " +
                    others.joinToString("; ") { it.replaceFirstChar { c -> c.lowercase() } } +
                    ".",
                style = MaterialTheme.typography.bodyMedium,
            )
        FlowActions(
            listOfNotNull(
                keep?.let {
                    (if (advice.weekly) "Keep it every week" else "Keep as planned") to it
                },
                openCalendar?.let { "Open Calendar" to it },
            )
        )
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowActions(actions: List<Pair<String, () -> Unit>>) =
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        actions.forEach { (label, action) ->
            TextButton(action, Modifier.heightIn(min = 48.dp)) { Text(label) }
        }
    }
