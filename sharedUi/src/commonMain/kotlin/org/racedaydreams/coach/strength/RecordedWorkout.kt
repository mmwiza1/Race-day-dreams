package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import org.racedaydreams.coach.CoachSpace
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.strength.StrengthExercise
import org.racedaydreams.domain.strength.StrengthSession

/** The sets of one exercise that were done in one part of a workout. */
internal data class RecordedGroup(
    val exercise: StrengthExercise,
    val sets: List<StrengthSession.SetEntry>,
)

/** 0.41 (C1-33): a workout in the order it was done: its blocks, then the sets outside them. */
internal object RecordedOrder {
    fun inBlock(session: StrengthSession, setIds: List<String>): List<RecordedGroup> =
        groups(session) { it.id() in setIds }

    fun outside(session: StrengthSession): List<RecordedGroup> {
        val inBlocks = session.blocks().flatMap { it.setIds }.toSet()
        return groups(session) { it.id() !in inBlocks }
    }

    private fun groups(session: StrengthSession, wanted: (StrengthSession.SetEntry) -> Boolean) =
        session
            .exercises()
            .map { RecordedGroup(it.exercise(), it.sets().filter(wanted)) }
            .filter { it.sets.isNotEmpty() }
}

/** A past workout read back block by block, the same on both phones. */
@Composable
fun RecordedWorkout(
    session: StrengthSession,
    mass: MassUnit,
    yards: Boolean,
    badges: Map<String, SetBadge>,
    /** The exercises that have a page of their own. */
    known: Set<String>,
    openExercise: ((String) -> Unit)?,
) {
    val sets: @Composable (RecordedGroup) -> Unit = {
        RecordedSets(it, mass, yards, badges, known, openExercise)
    }
    Column(verticalArrangement = Arrangement.spacedBy(CoachSpace.Related)) {
        WorkoutBlockResults(session.blocks(), session = session) { record ->
            RecordedOrder.inBlock(session, record.setIds).forEach { sets(it) }
        }
        val outside = RecordedOrder.outside(session)
        if (outside.isNotEmpty()) {
            Text(
                if (session.blocks().isEmpty()) "Recorded sets" else "Outside the blocks",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            outside.forEach { sets(it) }
        }
        val remembered = session.remembered()
        if (remembered.isNotEmpty()) {
            Text(
                "Also done",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                "Not every set is known, so these do not count for records, volume or progress.",
                style = MaterialTheme.typography.bodySmall,
            )
            for (entry in remembered) {
                Text(entry.exercise.name(), style = MaterialTheme.typography.titleSmall)
                Text(rememberedText(entry, mass), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun RecordedSets(
    group: RecordedGroup,
    mass: MassUnit,
    yards: Boolean,
    badges: Map<String, SetBadge>,
    known: Set<String>,
    openExercise: ((String) -> Unit)?,
) {
    val exercise = group.exercise
    Column {
        Text(exercise.name(), style = MaterialTheme.typography.titleMedium)
        Text(
            if (group.sets.size == 1) "1 set" else "${group.sets.size} sets",
            style = MaterialTheme.typography.labelMedium,
        )
        // 0.25 Part 8F.4: the exercise's performance history from the workout it was in.
        if (openExercise != null && exercise.id() in known)
            TextButton(
                onClick = { openExercise(exercise.id()) },
                modifier = Modifier.heightIn(min = CoachSpace.Touch),
            ) {
                Text("${exercise.name()} progress ›")
            }
        StrengthSetTable(
            exercise,
            mass,
            group.sets,
            StrengthRowState.SAVED,
            yards = yards,
            badges = badges,
        )
    }
}
