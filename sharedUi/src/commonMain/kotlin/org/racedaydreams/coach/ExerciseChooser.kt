package org.racedaydreams.coach

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.racedaydreams.domain.hyrox.RunSegment
import org.racedaydreams.domain.strength.ExerciseSearch
import org.racedaydreams.domain.strength.StrengthExercise

/** The host's small exercise picture, by exercise id; null draws rows without pictures. */
val LocalExerciseThumbnail = staticCompositionLocalOf<(@Composable (String) -> Unit)?> { null }

/** "1 exercise", "12 exercises", "3 similar exercises". */
fun exerciseCount(count: Int, kind: String = ""): String =
    "$count ${if (kind.isEmpty()) "" else "$kind "}${if (count == 1) "exercise" else "exercises"}"

/** What a search found; [similar] when nothing is spelled like the words typed. */
class ExerciseFindings(
    val rows: List<StrengthExercise>,
    val similar: Boolean = false,
    /** The first rows are called what was typed; the others are only related (0.41). */
    val named: Int = rows.size,
) {
    constructor(found: ExerciseSearch.Found) : this(found.rows, found.similar, found.named)

    val related: Int
        get() = if (similar) 0 else rows.size - named
}

/** Between what is called that and what only has to do with it. */
@Composable
fun RelatedExercisesHeading(named: Int, related: Int, modifier: Modifier = Modifier) =
    Column(modifier.fillMaxWidth().padding(vertical = CoachSpace.Related)) {
        Text(
            "Related: ${exerciseCount(related)}",
            Modifier.testTag("related-exercises").semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            if (named == 0)
                "No exercise has this name. These use some of the same words, equipment or muscles."
            else "Other exercises with some of the same words, equipment or muscles.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

/**
 * The one page on which an exercise is chosen, wherever that happens: logging, a live workout, the
 * workout builder and goals (0.40, C1-13). The list takes all room above the keyboard.
 */
@Composable
fun ExerciseChooser(
    title: String,
    find: (String) -> ExerciseFindings,
    excluded: Set<String>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    /** What the caller's list depends on: a change looks again. */
    key: Any? = null,
    onChoose: (StrengthExercise) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val found = remember(query, key) { find(query) }
    val list = rememberLazyListState()
    val focus = LocalFocusManager.current
    val dragged by list.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(dragged) { if (dragged) focus.clearFocus() }
    LaunchedEffect(query) { list.scrollToItem(0) }
    BoxWithConstraints(modifier.fillMaxSize().imePadding()) {
        // On a very small screen the keyboard left no room for a single result. The title gives way
        // while typing; it comes back with the first drag of the list, which closes the keyboard.
        val roomForTitle = maxHeight >= ROOM_FOR_TITLE
        Column(
            Modifier.fillMaxSize().padding(horizontal = CoachSpace.Screen),
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Related),
        ) {
            if (roomForTitle)
                Row(
                    Modifier.fillMaxWidth().padding(top = CoachSpace.Related),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        title,
                        Modifier.weight(1f).semantics { heading() },
                        style = MaterialTheme.typography.titleLarge,
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = CoachSpace.Touch),
                    ) {
                        Text("Cancel")
                    }
                }
            CoachExerciseSearch(query) { query = it }
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().testTag("exercise-chooser-list"),
                state = list,
                contentPadding = PaddingValues(bottom = CoachSpace.Screen),
            ) {
                item(key = "count") {
                    Text(
                        when {
                            found.rows.isEmpty() -> "No matching exercises. Try another name."
                            query.isBlank() ->
                                "${exerciseCount(found.rows.size)}. Recent and favourites come first."
                            found.similar ->
                                "Nothing is spelled like that. ${exerciseCount(found.rows.size, "similar")}:"
                            found.named == 0 -> "No exercise is called that."
                            else -> exerciseCount(found.named, "matching")
                        },
                        Modifier.fillMaxWidth()
                            .padding(vertical = CoachSpace.Tiny)
                            .testTag("exercise-chooser-count")
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val row: @Composable (StrengthExercise) -> Unit = { exercise ->
                    ExerciseChoiceRow(exercise, exercise.id() in excluded) { onChoose(exercise) }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                val first = found.rows.size - found.related
                items(found.rows.take(first), key = { it.id() }) { row(it) }
                if (found.related > 0)
                    item(key = "related") { RelatedExercisesHeading(first, found.related) }
                items(found.rows.drop(first), key = { it.id() }) { row(it) }
            }
        }
    }
}

private val ROOM_FOR_TITLE = 300.dp

/** [ExerciseChooser] over the whole screen. */
@Composable
fun ExerciseChooserDialog(
    title: String,
    find: (String) -> ExerciseFindings,
    excluded: Set<String>,
    onDismiss: () -> Unit,
    key: Any? = null,
    onChoose: (StrengthExercise) -> Unit,
) {
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            ExerciseChooser(title, find, excluded, onDismiss, key = key, onChoose = onChoose)
        }
    }
}

/** Picture, name, and muscle group with equipment. Every row starts at the same edge. */
@Composable
private fun ExerciseChoiceRow(exercise: StrengthExercise, excluded: Boolean, choose: () -> Unit) {
    val thumbnail = LocalExerciseThumbnail.current
    val run = exercise == RunSegment.exercise
    Row(
        Modifier.fillMaxWidth()
            .clickable(role = Role.Button, onClick = choose)
            .testTag("exercise-choice-${exercise.id()}")
            .heightIn(min = 64.dp)
            .padding(vertical = CoachSpace.Related),
        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Card),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // With large text the words need the width more than the picture does.
        if (thumbnail != null && LocalDensity.current.fontScale < 1.5f)
            Box(Modifier.size(56.dp).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
                if (!run) thumbnail(exercise.id())
            }
        Column(Modifier.weight(1f)) {
            Text(
                exercise.name(),
                Modifier.testTag("exercise-choice-name").fillMaxWidth(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            // The added run is not a catalogue exercise.
            if (!run)
                Text(
                    gymExerciseContext(exercise),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            if (excluded)
                Text(
                    "You excluded this from recommendations. You can still choose it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
        }
    }
}
