@file:OptIn(ExperimentalLayoutApi::class)

package org.racedaydreams.coach.strength

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.domain.hyrox.simulation
import org.racedaydreams.domain.presentation.EntryNumbers
import org.racedaydreams.domain.presentation.WorkoutBlockText
import org.racedaydreams.domain.strength.*

/** 0.34: plan a workout by time first. It stays folded for an ordinary list of exercises. */
@Composable
internal fun SessionTimeSection(
    model: SharedGymNowCoordinator,
    state: GymNowState,
    enabled: Boolean,
) {
    val plan = state.builder.structure
    var choosing by rememberSaveable { mutableStateOf(false) }
    var minutes by rememberSaveable { mutableStateOf<Int?>(null) }
    var naming by rememberSaveable { mutableStateOf(false) }
    if (plan == null) {
        if (!choosing) {
            OutlinedButton(
                onClick = { choosing = true },
                enabled = enabled,
                modifier =
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("builder-plan-by-time"),
            ) {
                Text("Plan by time or blocks")
            }
            return
        }
        ExpressiveSection("Plan by time", Glyph.TIMER, ChartHue.PLUM) {
            Text("How long do you have?", style = MaterialTheme.typography.titleMedium)
            MinuteChoice(minutes, enabled) { minutes = it }
            StructureChoice(model, state, enabled, minutes) { choosing = false }
            TextButton(onClick = { choosing = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Keep a plain list of exercises")
            }
        }
        return
    }
    val budget =
        remember(plan, state.builder.slots) { SessionPlan.budget(plan, state.builder.slots) }
    ExpressiveSection("Your time", Glyph.TIMER, ChartHue.PLUM) {
        MinuteChoice(plan.totalSeconds?.let { it / 60 }, enabled) {
            model.builder.builderTimes(it?.times(60), plan.preparationSeconds, plan.cooldownSeconds)
        }
        SessionTimeline(plan, budget)
        val remaining = budget.remaining
        Text(
            "${WorkoutBlockText.time(budget.allocated)} planned" +
                when {
                    remaining == null -> ""
                    remaining > 0 -> " · ${WorkoutBlockText.time(remaining)} left"
                    remaining == 0 -> " · all your time is used"
                    else -> " · ${WorkoutBlockText.time(-remaining)} over"
                },
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.testTag("builder-budget"),
        )
        if (budget.over)
            SemanticCard(Tile.Warning) {
                Text(
                    "This is longer than the time you chose. Shorten or remove a block, or choose a longer session. You can still start it."
                )
            }
        TimeStepper("Preparation", plan.preparationSeconds, 60, 0..3600, enabled) {
            model.builder.builderTimes(plan.totalSeconds, it, plan.cooldownSeconds)
        }
        TimeStepper("Cooldown", plan.cooldownSeconds, 60, 0..3600, enabled) {
            model.builder.builderTimes(plan.totalSeconds, plan.preparationSeconds, it)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (plan.totalSeconds != null)
                StrengthChipAction(
                    "Share time equally",
                    Glyph.SWAP,
                    onClick = { model.builder.builderShareTime() },
                    enabled = enabled,
                )
            StrengthChipAction(
                "Change structure",
                Glyph.LIST,
                onClick = { choosing = !choosing },
                enabled = enabled,
            )
            StrengthChipAction(
                "Save structure",
                Glyph.FLAG,
                onClick = { naming = true },
                enabled = enabled,
            )
        }
        Text(
            "Locked blocks keep their time when you share it. Time you don't use is fine.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (choosing) {
            Text(
                "Your exercises stay, in the same order. The blocks are replaced.",
                style = MaterialTheme.typography.bodyMedium,
            )
            StructureChoice(model, state, enabled, plan.totalSeconds?.let { it / 60 }) {
                choosing = false
            }
            TextButton(
                onClick = {
                    model.builder.builderStructure(null)
                    choosing = false
                },
                enabled = enabled,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Remove the blocks and keep the exercises")
            }
        }
    }
    if (naming)
        NameDialog("Save this structure", "Structure name", state.builder.title, "Save") { name ->
            naming = false
            if (name != null) model.builder.saveStructure(name)
        }
}

@Composable
private fun MinuteChoice(minutes: Int?, enabled: Boolean, onChange: (Int?) -> Unit) {
    var custom by
        rememberSaveable(minutes) {
            mutableStateOf(
                minutes?.takeIf { it !in SessionPlan.PRESET_MINUTES }?.toString().orEmpty()
            )
        }
    FlowRow(
        Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CoachFilterChip(
            minutes == null,
            { onChange(null) },
            { Text("No limit") },
            enabled = enabled,
        )
        SessionPlan.PRESET_MINUTES.forEach { value ->
            CoachFilterChip(
                minutes == value,
                { onChange(value) },
                { Text("$value min") },
                enabled = enabled,
            )
        }
    }
    val typed = EntryNumbers.whole(custom)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CoachTextInput(
            "Other length · minutes",
            custom,
            { custom = it },
            keyboard = KeyboardType.Number,
            enabled = enabled,
            modifier = Modifier.weight(1f),
        )
        OutlinedButton(
            onClick = { onChange(typed) },
            enabled = enabled && typed != null && typed in 5..240 && typed != minutes,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text("Use")
        }
    }
}

@Composable
private fun StructureChoice(
    model: SharedGymNowCoordinator,
    state: GymNowState,
    enabled: Boolean,
    minutes: Int?,
    onChosen: () -> Unit,
) {
    var renaming by rememberSaveable { mutableStateOf<String?>(null) }
    ExpandableSection(
        title = "Ready-made structures",
        summary = "Timed blocks, or strength with a finisher",
        tag = "builder-presets",
    ) {
        SessionPlan.Preset.entries.forEach { preset ->
            ChoiceRow(preset.label, preset.explanation, enabled) {
                if (model.builder.builderPreset(preset, minutes?.times(60))) onChosen()
            }
        }
    }
    if (state.structures.isNotEmpty())
        Text("Your structures", style = MaterialTheme.typography.titleMedium)
    state.structures.forEach { saved ->
        ChoiceRow(
            saved.name,
            "Saved · " +
                saved.structure.blocks.joinToString(", ") { block ->
                    block.plannedSeconds()?.let(WorkoutBlockText::time) ?: block.kind.label
                },
            enabled,
        ) {
            if (model.builder.builderTemplate(saved)) onChosen()
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(
                onClick = { renaming = saved.id },
                enabled = enabled,
                modifier =
                    Modifier.heightIn(min = 48.dp).semantics {
                        contentDescription = "Rename ${saved.name}"
                    },
            ) {
                Text("Rename")
            }
            TextButton(
                onClick = { model.builder.removeStructure(saved) },
                enabled = enabled,
                modifier =
                    Modifier.heightIn(min = 48.dp).semantics {
                        contentDescription = "Remove ${saved.name}. Workouts made from it stay"
                    },
            ) {
                Text("Remove")
            }
        }
    }
    state.structures
        .firstOrNull { it.id == renaming }
        ?.let { saved ->
            NameDialog("Rename this structure", "Structure name", saved.name, "Rename") { name ->
                renaming = null
                if (name != null) model.builder.renameStructure(saved, name)
            }
        }
}

@Composable
private fun ChoiceRow(title: String, detail: String, enabled: Boolean, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(title)
            Text(detail, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun NameDialog(
    title: String,
    label: String,
    initial: String,
    confirm: String,
    onDone: (String?) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initial.take(80)) }
    AlertDialog(
        onDismissRequest = { onDone(null) },
        title = { Text(title) },
        text = { CoachTextInput(label, name, { name = it.take(80) }) },
        confirmButton = {
            TextButton(onClick = { onDone(name) }, enabled = name.isNotBlank()) { Text(confirm) }
        },
        dismissButton = { TextButton(onClick = { onDone(null) }) { Text("Cancel") } },
    )
}

/** The parts of the session to scale. Screen readers get the same as a sentence. */
@Composable
private fun SessionTimeline(plan: WorkoutStructure, budget: SessionPlan.Budget) {
    val strong = chartAccent(ChartHue.PLUM).strong
    val soft = MaterialTheme.colorScheme.surfaceContainerHighest
    val parts =
        listOf(Triple("Preparation", budget.preparation, soft)) +
            plan.blocks.zip(budget.blocks).mapIndexed { i, (block, seconds) ->
                Triple(block.title, seconds, strong.copy(alpha = if (i % 2 == 0) 1f else 0.65f))
            } +
            listOf(Triple("Cooldown", budget.cooldown, soft))
    val shown = parts.filter { it.second > 0 }
    if (shown.isEmpty()) return
    Row(
        Modifier.fillMaxWidth().height(20.dp).clip(RoundedCornerShape(6.dp)).clearAndSetSemantics {
            contentDescription =
                "Session timeline: " +
                    shown.joinToString(", ") { "${it.first} ${WorkoutBlockText.time(it.second)}" }
        },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        shown.forEach { (_, seconds, colour) ->
            Box(Modifier.weight(seconds.toFloat()).fillMaxHeight().background(colour))
        }
    }
    // The same parts by name, in order; the bar itself is too narrow for words.
    FlowRow(
        Modifier.clearAndSetSemantics {}.testTag("builder-timeline-key"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        shown.forEach { (name, seconds, colour) ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(colour))
                Text(
                    "$name ${WorkoutBlockText.time(seconds)}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun TimeStepper(
    label: String,
    seconds: Int,
    step: Int,
    range: IntRange,
    enabled: Boolean,
    onChange: (Int) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        IconButton(
            onClick = { onChange((seconds - step).coerceIn(range)) },
            enabled = enabled && seconds > range.first,
            modifier = Modifier.size(48.dp).semantics { contentDescription = "Shorten $label" },
        ) {
            Text("−", style = MaterialTheme.typography.titleLarge)
        }
        Text(
            WorkoutBlockText.time(seconds),
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
        )
        IconButton(
            onClick = { onChange((seconds + step).coerceIn(range)) },
            enabled = enabled && seconds < range.last,
            modifier = Modifier.size(48.dp).semantics { contentDescription = "Lengthen $label" },
        ) {
            Text("+", style = MaterialTheme.typography.titleLarge)
        }
    }
}

/** The blocks with their exercises, and what can be added next. */
@Composable
internal fun BuilderBlocks(
    model: SharedGymNowCoordinator,
    state: GymNowState,
    enabled: Boolean,
    exerciseCard: @Composable (GymWorkoutDefinition.Slot) -> Unit,
    onAddExercise: (String) -> Unit,
) {
    val draft = state.builder
    val plan = draft.structure ?: return
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }
    plan.blocks.forEachIndexed { index, block ->
        key(block.id) {
            val own = draft.slots.filter { it.id() in block.slotIds }
            Panel(
                modifier = Modifier.testTag("builder-block-${index + 1}"),
                contentPadding = PaddingValues(16.dp),
            ) {
                Text(
                    "${index + 1}. ${block.title}" + if (block.optional) " · optional" else "",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    "${block.kind.label} · ${WorkoutBlockText.summary(block)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val seconds = SessionPlan.plannedSeconds(block, own)
                if (block.plannedSeconds() != null) {
                    val step =
                        when (block.kind) {
                            WorkoutBlock.Kind.EMOM -> block.workSeconds!!
                            WorkoutBlock.Kind.INTERVALS ->
                                block.workSeconds!! + (block.restSeconds ?: 0)
                            else -> if (seconds < 180) 30 else 60
                        }
                    TimeStepper(block.title, seconds, step, 30..14400, enabled) {
                        model.builder.builderStructure(
                            SessionPlan.withBlockSeconds(plan, block.id, it)
                        )
                    }
                } else if (own.isNotEmpty())
                    Text(
                        "About ${WorkoutBlockText.time(seconds)}, estimated from its exercises",
                        style = MaterialTheme.typography.bodySmall,
                    )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NamedChipAction("Edit block", "Edit ${block.title}", Glyph.TUNE, enabled) {
                        model.clearMessage()
                        editing = block.id
                    }
                    NamedChipAction(
                        "Duplicate",
                        "Duplicate ${block.title}",
                        Glyph.PLUS,
                        enabled && plan.blocks.size < 20,
                    ) {
                        model.builder.builderDuplicateBlock(block.id)
                    }
                    if (block.plannedSeconds() != null)
                        CoachFilterChip(
                            block.locked,
                            {
                                model.builder.builderChangeBlock(block.copy(locked = !block.locked))
                            },
                            { Text(if (block.locked) "Time locked" else "Lock time") },
                            enabled = enabled,
                        )
                    ArrangeActions(
                        block.title,
                        enabled,
                        if (index > 0) {
                            { model.builder.builderMoveBlock(block.id, -1) }
                        } else null,
                        if (index < plan.blocks.lastIndex) {
                            { model.builder.builderMoveBlock(block.id, 1) }
                        } else null,
                        {
                            if (own.isEmpty()) model.builder.builderRemoveBlock(block.id)
                            else removing = block.id
                        },
                    )
                }
                if (own.isEmpty())
                    Text(
                        if (block.optional) "No exercises. An empty optional block is left out."
                        else "No exercises yet.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                OutlinedButton(
                    onClick = { onAddExercise(block.id) },
                    enabled = enabled && own.size < 20 && draft.slots.size < 100,
                    modifier =
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics {
                            contentDescription = "Add exercise to ${block.title}"
                        },
                ) {
                    Text("Add exercise")
                }
            }
            own.forEach { exerciseCard(it) }
        }
    }
    if (!adding)
        OutlinedButton(
            onClick = { adding = true },
            enabled = enabled && plan.blocks.size < 20,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("Add block")
        }
    else
        ExpressiveSection("Add a block", Glyph.PLUS, ChartHue.PLUM) {
            WorkoutBlock.Kind.entries.forEach { kind ->
                ChoiceRow(kind.label, WorkoutBlockText.explanation(kind), enabled) {
                    if (model.builder.builderAddBlock(kind, WorkoutBlock.Purpose.MAIN))
                        adding = false
                }
            }
            ChoiceRow("Finisher", "A short optional block at the end.", enabled) {
                if (
                    model.builder.builderAddBlock(
                        WorkoutBlock.Kind.TIMED,
                        WorkoutBlock.Purpose.FINISHER,
                    )
                )
                    adding = false
            }
            TextButton(onClick = { adding = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    plan.block(editing)?.let { block ->
        BlockEditor(block, state.error, { editing = null }) {
            if (model.builder.builderChangeBlock(it)) editing = null
        }
    }
    plan.block(removing)?.let { block ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("Remove ${block.title}?") },
            text = { Text("Its exercises are removed from this draft too.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        removing = null
                        model.builder.builderRemoveBlock(block.id)
                    }
                ) {
                    Text("Remove block")
                }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Keep block") } },
        )
    }
}

@Composable
private fun BlockEditor(
    block: WorkoutBlock,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (WorkoutBlock) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf(block.title) }
    var kindName by rememberSaveable { mutableStateOf(block.kind.name) }
    var purposeName by rememberSaveable { mutableStateOf(block.purpose.name) }
    var time by rememberSaveable { mutableStateOf(clockText(block.seconds)) }
    var rounds by rememberSaveable { mutableStateOf(block.rounds?.toString().orEmpty()) }
    var work by rememberSaveable { mutableStateOf(clockText(block.workSeconds)) }
    var rest by rememberSaveable { mutableStateOf(clockText(block.restSeconds)) }
    var between by rememberSaveable { mutableStateOf(clockText(block.stationRestSeconds)) }
    var setUp by rememberSaveable {
        mutableStateOf(clockText(block.transitionSeconds.takeIf { it > 0 }))
    }
    var alternating by rememberSaveable { mutableStateOf(block.alternating) }
    var optional by rememberSaveable { mutableStateOf(block.optional) }
    var problem by rememberSaveable { mutableStateOf<String?>(null) }
    val kind = WorkoutBlock.Kind.valueOf(kindName)
    fun fill(from: WorkoutBlock) {
        time = clockText(from.seconds)
        rounds = from.rounds?.toString().orEmpty()
        work = clockText(from.workSeconds)
        rest = clockText(from.restSeconds)
        title = from.title
        alternating = from.alternating
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit block") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                (problem ?: error)?.let { SemanticCard(Tile.Warning) { Text(it) } }
                BlockField(title, { title = it }, "Block name", KeyboardType.Text)
                Text("Type", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WorkoutBlock.Kind.entries.forEach { option ->
                        CoachFilterChip(
                            option == kind,
                            {
                                if (option != kind) {
                                    fill(SessionPlan.converted(block, option))
                                    kindName = option.name
                                }
                            },
                            { Text(option.label) },
                        )
                    }
                }
                Text(WorkoutBlockText.explanation(kind), style = MaterialTheme.typography.bodySmall)
                val intervals =
                    kind == WorkoutBlock.Kind.EMOM || kind == WorkoutBlock.Kind.INTERVALS
                if (!intervals)
                    BlockField(
                        time,
                        { time = it },
                        when (kind) {
                            WorkoutBlock.Kind.TIMED,
                            WorkoutBlock.Kind.AMRAP -> "Length · minutes:seconds"
                            WorkoutBlock.Kind.FOR_TIME -> "Time cap · minutes:seconds, optional"
                            else -> "Time set aside · minutes:seconds, optional"
                        },
                        KeyboardType.Text,
                    )
                if (
                    intervals ||
                        kind == WorkoutBlock.Kind.ROUNDS ||
                        kind == WorkoutBlock.Kind.FOR_TIME
                )
                    BlockField(
                        rounds,
                        { rounds = it },
                        if (intervals) "Number of intervals" else "Rounds",
                        KeyboardType.Number,
                    )
                if (intervals)
                    BlockField(
                        work,
                        { work = it },
                        if (kind == WorkoutBlock.Kind.EMOM) "Each interval · minutes:seconds"
                        else "Work · minutes:seconds",
                        KeyboardType.Text,
                    )
                if (kind == WorkoutBlock.Kind.INTERVALS || kind == WorkoutBlock.Kind.ROUNDS)
                    BlockField(
                        rest,
                        { rest = it },
                        if (kind == WorkoutBlock.Kind.ROUNDS) "Rest after each round · optional"
                        else "Easy time between · optional",
                        KeyboardType.Text,
                    )
                if (kind == WorkoutBlock.Kind.ROUNDS)
                    BlockField(
                        between,
                        { between = it },
                        "Rest between exercises · optional",
                        KeyboardType.Text,
                    )
                if (kind == WorkoutBlock.Kind.EMOM)
                    BlockCheck("One exercise each interval, in turn", alternating) {
                        alternating = it
                    }
                BlockField(
                    setUp,
                    { setUp = it },
                    "Set-up before the next block · optional",
                    KeyboardType.Text,
                )
                Text("Purpose", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Only the app's own plans call a workout a simulation, so a shorter one is
                    // never labelled as the full race.
                    WorkoutBlock.Purpose.entries
                        .filter { !it.simulation || it.name == purposeName }
                        .forEach { option ->
                            CoachFilterChip(
                                option.name == purposeName,
                                { purposeName = option.name },
                                { Text(option.label) },
                            )
                        }
                }
                BlockCheck("Optional: leaving it out is not missed work", optional) {
                    optional = it
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    try {
                        fun span(text: String, name: String) =
                            if (text.isBlank()) null
                            else
                                requireNotNull(clockSeconds(text)) {
                                    "$name: enter minutes and seconds, such as 5:00."
                                }
                        val usesClock =
                            kind == WorkoutBlock.Kind.EMOM || kind == WorkoutBlock.Kind.INTERVALS
                        val usesRounds =
                            usesClock ||
                                kind == WorkoutBlock.Kind.ROUNDS ||
                                kind == WorkoutBlock.Kind.FOR_TIME
                        val length = if (usesClock) null else span(time, "Time")
                        onSave(
                            block.copy(
                                title = title.trim(),
                                kind = kind,
                                purpose = WorkoutBlock.Purpose.valueOf(purposeName),
                                seconds = length,
                                rounds =
                                    if (usesRounds)
                                        requireNotNull(EntryNumbers.whole(rounds)) {
                                            "Enter how many as a whole number."
                                        }
                                    else null,
                                workSeconds = if (usesClock) span(work, "Interval") else null,
                                restSeconds =
                                    if (
                                        kind == WorkoutBlock.Kind.INTERVALS ||
                                            kind == WorkoutBlock.Kind.ROUNDS
                                    )
                                        span(rest, "Rest")
                                    else null,
                                stationRestSeconds =
                                    if (kind == WorkoutBlock.Kind.ROUNDS)
                                        span(between, "Rest between exercises")
                                    else null,
                                alternating = alternating && kind == WorkoutBlock.Kind.EMOM,
                                transitionSeconds = span(setUp, "Set-up") ?: 0,
                                optional = optional,
                                // A time the athlete typed is theirs, so sharing leaves it alone.
                                locked = block.locked || length != null && length != block.seconds,
                            )
                        )
                        problem = null
                    } catch (wrong: IllegalArgumentException) {
                        problem = wrong.message
                    }
                }
            ) {
                Text("Save block")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun BlockField(
    value: String,
    change: (String) -> Unit,
    label: String,
    keyboard: KeyboardType,
) {
    CoachTextInput(label, value, change, keyboard = keyboard)
}

@Composable
internal fun BlockCheck(
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked, onCheckedChange = null, enabled = enabled)
        Text(label, Modifier.padding(start = 8.dp))
    }
}

/** One line per block for the preview. */
internal fun blockPreview(layout: WorkoutLayout): String =
    layout.structure!!.blocks.joinToString("\n\n") { block ->
        val rows =
            layout.slots
                .filter { it.id() in block.slotIds }
                .joinToString("\n") { slot ->
                    val target = slot.target()
                    "${slot.exercise().name()} · " +
                        when {
                            target == null -> "open"
                            block.kind == WorkoutBlock.Kind.SETS && target.ladder().isEmpty() ->
                                "${target.sets()} × "
                            else -> ""
                        } +
                        (target?.let {
                            org.racedaydreams.domain.presentation.StrengthPrescriptionText.task(
                                it,
                                slot.exercise().id(),
                            )
                        } ?: "")
                }
        "${block.title}: ${WorkoutBlockText.summary(block)}" + if (rows.isEmpty()) "" else "\n$rows"
    }

/** "5:00" for an entry field; blank when there is no value. */
internal fun clockText(seconds: Int?): String =
    seconds?.let { "${it / 60}:${(it % 60).toString().padStart(2, '0')}" }.orEmpty()

internal fun clockSeconds(text: String): Int? {
    val parts = text.trim().split(':')
    if (
        parts.size !in 1..2 || parts.any { it.toIntOrNull()?.takeIf { n -> n in 0..14400 } == null }
    )
        return null
    return if (parts.size == 1) parts[0].toInt()
    else if (parts[1].toInt() >= 60) null else parts[0].toInt() * 60 + parts[1].toInt()
}
