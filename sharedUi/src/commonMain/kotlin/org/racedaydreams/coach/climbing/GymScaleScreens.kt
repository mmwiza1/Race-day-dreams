@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach.climbing

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.domain.climbing.*

private fun GymColour.paint(): Color =
    when (this) {
        GymColour.WHITE -> Color(0xFFFFFFFF)
        GymColour.YELLOW -> Color(0xFFFFD42A)
        GymColour.ORANGE -> Color(0xFFF57C1F)
        GymColour.RED -> Color(0xFFD62839)
        GymColour.PINK -> Color(0xFFF279B2)
        GymColour.PURPLE -> Color(0xFF7B3FB5)
        GymColour.BLUE -> Color(0xFF2469D8)
        GymColour.TURQUOISE -> Color(0xFF1DB5B0)
        GymColour.GREEN -> Color(0xFF2E9E4B)
        GymColour.BROWN -> Color(0xFF80522D)
        GymColour.GREY -> Color(0xFF8A8F98)
        GymColour.BLACK -> Color(0xFF16181C)
    }

/** The grade's colour, outlined so white and black show on any theme. Its name is always beside. */
@Composable
internal fun GymSwatch(colour: GymColour, size: Dp = 18.dp) {
    Box(
        Modifier.size(size)
            .clip(CircleShape)
            .background(colour.paint())
            .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .clearAndSetSemantics {}
    )
}

@Composable
private fun GymGradeLabel(name: String, colour: GymColour?) =
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        colour?.let { GymSwatch(it) }
        Text(name)
    }

/**
 * The grade being chosen, as plain text so it survives rotation. [source] is a grading system's
 * name or "gym:" and a scale's identity; [value] is a grade label or a gym grade's identity.
 */
internal data class GradePick(val source: String, val value: String?) {
    val system: GradeSystem?
        get() = GradeSystem.entries.firstOrNull { it.name == source }

    fun grade(): ClimbingGrade? = system?.let { s -> value?.let { ClimbingGrade(s, it) } }

    fun gym(scales: List<GymScale>): GymGradeRef? {
        val scale = scales.firstOrNull { source == gymSource(it.id) } ?: return null
        return value?.let(scale::grade)?.let(scale::ref)
    }

    fun label(scales: List<GymScale>): String? = grade()?.label ?: gym(scales)?.grade?.name

    companion object {
        fun gymSource(id: String) = "gym:$id"

        fun of(
            grade: ClimbingGrade?,
            gym: GymGradeRef?,
            system: GradeSystem,
            scales: GymScales,
        ): GradePick =
            when {
                gym != null -> GradePick(gymSource(gym.scaleId), gym.grade.id)
                grade != null -> GradePick(grade.system.name, grade.label)
                else -> GradePick(scales.preferredId?.let(::gymSource) ?: system.name, null)
            }

        /** The scales to choose from, plus a recorded grade that its scale no longer has. */
        fun choices(scales: GymScales, recorded: GymGradeRef?): List<GymScale> {
            if (recorded == null) return scales.scales
            val scale = scales.scale(recorded.scaleId)
            return when {
                scale == null ->
                    scales.scales +
                        GymScale(recorded.scaleId, recorded.scaleName, listOf(recorded.grade))
                scale.grade(recorded.grade.id) != null -> scales.scales
                else ->
                    scales.scales.map { if (it.id == scale.id) it.keeping(recorded.grade) else it }
            }
        }

        private fun GymScale.keeping(old: GymGrade): GymScale =
            // A full scale, or a new grade with the old name, leaves no room to offer it again.
            runCatching { copy(grades = grades + old) }.getOrDefault(this)
    }
}

/** The grade as shown for one climb: approximate only between V-scale and Fontainebleau. */
internal fun gradeText(
    grade: ClimbingGrade?,
    gym: GymGradeRef?,
    preferred: GradeSystem,
    scales: GymScales,
): String =
    when {
        gym != null -> scales.current(gym).grade.name
        grade == null -> "Ungraded"
        grade.system == preferred || scales.preferred != null -> grade.label
        else -> "${grade.label} (≈ ${ClimbingGrade.approximately(grade, preferred).label})"
    }

/** The grade exactly as entered, or null when ungraded. */
internal fun GymScales.label(grade: ClimbingGrade?, gym: GymGradeRef?): String? =
    grade?.label ?: gym?.let { current(it).grade.name }

@Composable
internal fun GradePicker(pick: GradePick, scales: List<GymScale>, choose: (GradePick) -> Unit) {
    Text("Grade", style = MaterialTheme.typography.labelLarge)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        (GradeSystem.entries.map { it.name to it.label } +
                scales.map { GradePick.gymSource(it.id) to it.name })
            .forEach { (source, label) ->
                CoachFilterChip(
                    selected = source == pick.source,
                    onClick = { if (source != pick.source) choose(GradePick(source, null)) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("grade-source-$source"),
                )
            }
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        CoachFilterChip(
            selected = pick.value == null,
            onClick = { choose(pick.copy(value = null)) },
            label = { Text("Ungraded") },
        )
        pick.system?.let { system ->
            for (label in ClimbingGrade.labels(system)) CoachFilterChip(
                selected = pick.value == label,
                onClick = { choose(pick.copy(value = label)) },
                label = { Text(label) },
                modifier = Modifier.testTag("grade-$label"),
            )
        }
        scales
            .firstOrNull { pick.source == GradePick.gymSource(it.id) }
            ?.let { scale ->
                for (grade in scale.grades) CoachFilterChip(
                    selected = pick.value == grade.id,
                    onClick = { choose(pick.copy(value = grade.id)) },
                    label = {
                        Box(Modifier.semantics { contentDescription = scale.spoken(grade) }) {
                            GymGradeLabel(grade.name, grade.colour)
                        }
                    },
                    modifier = Modifier.testTag("gym-grade-${grade.id}"),
                )
            }
    }
}

/** Which grades the bouldering charts use, and the gym scales the climber keeps. */
@Composable
internal fun GradeScalesSection(model: SharedBoulderingCoordinator, state: BoulderingState) {
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    val scales = state.scales
    Text("Show charts and start new climbs in", style = MaterialTheme.typography.labelLarge)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (system in GradeSystem.entries) CoachFilterChip(
            selected = scales.preferredId == null && system == state.gradeSystem,
            onClick = { model.setGradeSystem(system) },
            label = { Text(system.label) },
            modifier = Modifier.testTag("grade-system-${system.name}"),
        )
        for (scale in scales.scales) CoachFilterChip(
            selected = scales.preferredId == scale.id,
            onClick = { model.preferScale(scale.id) },
            label = { Text(scale.name) },
            modifier = Modifier.testTag("grade-scale-${scale.id}"),
        )
    }
    Text(
        "Grades are always kept as you entered them. Conversions between V-scale and Fontainebleau are approximate. A gym's own grades are never converted.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (scales.scales.isNotEmpty())
        ActionGroup("Gym grades") {
            scales.scales.forEach { scale ->
                ActionRow(
                    scale.name,
                    scale.grades.joinToString(" · ") { it.name },
                    tag = "gym-scale-${scale.id}",
                ) {
                    editing = scale.id
                }
            }
        }
    if (scales.scales.size < GymScales.MAX_SCALES)
        OutlinedButton(
            { editing = NEW },
            Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("gym-scale-new"),
        ) {
            Text("Add a gym's grades or colours")
        }
    editing?.let { id ->
        key(id) {
            GymScaleEditor(
                scales.scale(id),
                model::newProblemId,
                dismiss = { editing = null },
                delete = {
                    editing = null
                    model.deleteScale(id)
                },
            ) {
                editing = null
                model.saveScale(it)
            }
        }
    }
}

private const val NEW = "new"

/** A grade being edited. Kept as text through rotation: identity, name and colour. */
private data class GradeRowDraft(val id: String, val name: String, val colour: GymColour?)

private val rowsSaver =
    androidx.compose.runtime.saveable.listSaver<List<GradeRowDraft>, String>(
        { rows -> rows.flatMap { listOf(it.id, it.name, it.colour?.name.orEmpty()) } },
        { text ->
            text.chunked(3).map { (id, name, colour) ->
                GradeRowDraft(id, name, GymColour.entries.firstOrNull { it.name == colour })
            }
        },
    )

@Composable
internal fun GymScaleEditor(
    initial: GymScale?,
    newId: () -> String,
    dismiss: () -> Unit,
    delete: () -> Unit,
    save: (GymScale) -> Unit,
) {
    val scaleId = rememberSaveable { initial?.id ?: newId() }
    var name by rememberSaveable { mutableStateOf(initial?.name.orEmpty()) }
    var rows by
        rememberSaveable(stateSaver = rowsSaver) {
            mutableStateOf(
                initial?.grades?.map { GradeRowDraft(it.id, it.name, it.colour) }.orEmpty()
            )
        }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var removing by rememberSaveable { mutableStateOf(false) }
    fun change(id: String, edit: (GradeRowDraft) -> GradeRowDraft) {
        rows = rows.map { if (it.id == id) edit(it) else it }
        error = null
    }
    fun move(index: Int, by: Int) {
        rows = rows.toMutableList().apply { add(index + by, removeAt(index)) }
    }
    if (removing) {
        AlertDialog(
            onDismissRequest = { removing = false },
            title = { Text("Delete these gym grades?") },
            text = { Text("Climbs and projects already graded with them keep their grade.") },
            confirmButton = { TextButton(delete) { Text("Delete grades") } },
            dismissButton = { TextButton({ removing = false }) { Text("Keep") } },
        )
        return
    }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(if (initial == null) "New gym grades" else "Edit gym grades") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CoachTextInput(
                    "Gym or scale name",
                    name,
                    {
                        if (it.length <= GymScale.MAX_NAME) name = it
                        error = null
                    },
                    modifier = Modifier.testTag("gym-scale-name"),
                )
                Text("Grades, easiest first", style = MaterialTheme.typography.labelLarge)
                if (rows.isEmpty()) Text("Add this gym's colours or circuits in order.")
                rows.forEachIndexed { index, row ->
                    key(row.id) {
                        GradeRowEditor(
                            row,
                            index,
                            rows.size,
                            expanded = open == row.id,
                            toggle = { open = if (open == row.id) null else row.id },
                            change = { edit -> change(row.id, edit) },
                            move = { move(index, it) },
                            remove = {
                                rows = rows.filter { it.id != row.id }
                                error = null
                            },
                        )
                    }
                }
                if (rows.size < GymScale.MAX_GRADES)
                    OutlinedButton(
                        {
                            val row = GradeRowDraft(newId(), "", null)
                            rows = rows + row
                            open = row.id
                            error = null
                        },
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("gym-grade-add"),
                    ) {
                        Text(if (rows.isEmpty()) "Add a grade" else "Add a harder grade")
                    }
                if (initial != null)
                    Text(
                        "New names and order also apply to climbs already recorded with these grades. If the gym changes its grades, add a new set instead.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                error?.let {
                    Text(
                        it,
                        Modifier.testTag("gym-scale-error").semantics {
                            liveRegion = LiveRegionMode.Polite
                        },
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (initial != null)
                    TextButton({ removing = true }, Modifier.heightIn(min = 48.dp)) {
                        Text("Delete these grades…", color = MaterialTheme.colorScheme.error)
                    }
            }
        },
        confirmButton = {
            Button(
                {
                    try {
                        save(
                            GymScale(
                                scaleId,
                                name.trim(),
                                rows.map { GymGrade(it.id, it.name.trim(), it.colour) },
                            )
                        )
                    } catch (invalid: IllegalArgumentException) {
                        error = invalid.message
                    }
                },
                Modifier.heightIn(min = 48.dp).testTag("gym-scale-save"),
            ) {
                Text("Save grades")
            }
        },
        dismissButton = { TextButton(dismiss) { Text("Cancel") } },
    )
}

@Composable
private fun GradeRowEditor(
    row: GradeRowDraft,
    index: Int,
    count: Int,
    expanded: Boolean,
    toggle: () -> Unit,
    change: ((GradeRowDraft) -> GradeRowDraft) -> Unit,
    move: (Int) -> Unit,
    remove: () -> Unit,
) {
    val shown = row.name.ifBlank { "Grade ${index + 1}" }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
            Surface(
                onClick = toggle,
                color = Color.Transparent,
                modifier =
                    Modifier.fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("gym-grade-row-$index")
                        .semantics {
                            role = Role.Button
                            stateDescription = if (expanded) "Open" else "Closed"
                        },
            ) {
                Box(contentAlignment = Alignment.CenterStart) { GymGradeLabel(shown, row.colour) }
            }
            if (!expanded) return@Column
            CoachTextInput(
                "Name",
                row.name,
                { text -> if (text.length <= GymGrade.MAX_NAME) change { it.copy(name = text) } },
                modifier = Modifier.testTag("gym-grade-name"),
            )
            Text("Colour (optional)", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CoachFilterChip(
                    row.colour == null,
                    { change { it.copy(colour = null) } },
                    { Text("None") },
                )
                for (colour in GymColour.entries) CoachFilterChip(
                    row.colour == colour,
                    {
                        change {
                            // A grade named only after its colour follows the colour.
                            val follows = it.name.isBlank() || it.name == it.colour?.label
                            it.copy(name = if (follows) colour.label else it.name, colour = colour)
                        }
                    },
                    { GymGradeLabel(colour.label, colour) },
                    Modifier.testTag("gym-colour-${colour.name}"),
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
            ) {
                TextButton(
                    { move(-1) },
                    Modifier.heightIn(min = 48.dp).semantics {
                        contentDescription = "Move $shown easier"
                    },
                    enabled = index > 0,
                ) {
                    Text("Easier")
                }
                TextButton(
                    { move(1) },
                    Modifier.heightIn(min = 48.dp).semantics {
                        contentDescription = "Move $shown harder"
                    },
                    enabled = index < count - 1,
                ) {
                    Text("Harder")
                }
                TextButton(
                    remove,
                    Modifier.heightIn(min = 48.dp).semantics {
                        contentDescription = "Remove $shown"
                    },
                ) {
                    Text("Remove")
                }
            }
        }
    }
}
