package org.racedaydreams.coach.strength

import org.racedaydreams.domain.strength.StrengthExercise
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.storage.StrengthEvidenceJson

/**
 * 0.25 Part 8G.2 (F24-35 / F25-21): the unsaved past-workout form, kept in the platform's retained
 * input store (the same store Gym Now uses for typed sets) so it survives leaving the screen and
 * process death. One draft per target: a new workout, or each edited workout by id. A draft is
 * input only; nothing here is workout evidence until the user taps Finish workout.
 */
class HistoricalLogDraft(
    private val store: GymNowRetainedState,
    editingId: String?,
    /** A planned day has its own draft, so its workout never opens with another day's entries. */
    plannedDay: String? = null,
) {
    data class Snapshot(
        val date: String,
        val minutes: String,
        val notes: String,
        val groups: List<StrengthSession.ExerciseSets>,
        val current: StrengthExercise?,
        val currentSets: List<StrengthSession.SetEntry>,
        /**
         * 0.31: the rest of the shared form. A draft written before it simply has none of these.
         */
        val rpe: String = "",
        /** Which of [groups] the current exercise replaces, or -1 when it is not among them yet. */
        val active: Int = -1,
        val exerciseSaved: Boolean = false,
        /** What is typed for the set being entered, by field name. */
        val entry: Map<String, String> = emptyMap(),
        /** 0.34: the blocks the exercises were done in. */
        val blocks: List<org.racedaydreams.domain.strength.BlockRecord> = emptyList(),
        /** 0.42: exercises without full results, and the workout taken as a reminder. */
        val remembered: List<org.racedaydreams.domain.strength.RememberedExercise> = emptyList(),
        val outline: org.racedaydreams.domain.strength.GymWorkoutDefinition? = null,
        val skipped: Set<String> = emptySet(),
    )

    private val prefix = "log.${editingId ?: plannedDay?.let { "day-$it" } ?: "new"}."

    /** The saved draft, or null when there is none or it can no longer be read. */
    fun read(exercises: List<StrengthExercise>): Snapshot? {
        val date = store[prefix + "date"] as? String ?: return null
        return try {
            val current =
                (store[prefix + "current"] as? String)?.let { id ->
                    exercises.firstOrNull { it.id() == id }
                }
            Snapshot(
                date,
                store[prefix + "minutes"] as? String ?: "",
                store[prefix + "notes"] as? String ?: "",
                (store[prefix + "groups"] as? String)
                    ?.let(StrengthEvidenceJson::decodeExerciseSets)
                    .orEmpty(),
                current,
                if (current == null) emptyList()
                else
                    (store[prefix + "currentSets"] as? String)
                        ?.let(StrengthEvidenceJson::decodeExerciseSets)
                        ?.firstOrNull()
                        ?.sets()
                        .orEmpty(),
                store[prefix + "rpe"] as? String ?: "",
                (store[prefix + "active"] as? String)?.toIntOrNull() ?: -1,
                store[prefix + "exerciseSaved"] == "true",
                ENTRY_FIELDS.mapNotNull { field ->
                        (store["${prefix}entry.$field"] as? String)?.let { field to it }
                    }
                    .toMap(),
                (store[prefix + "blocks"] as? String)
                    ?.let(org.racedaydreams.storage.WorkoutStructureJson::readRecords)
                    .orEmpty(),
                (store[prefix + "remembered"] as? String)
                    ?.let(StrengthEvidenceJson::decodeRemembered)
                    .orEmpty(),
                (store[prefix + "outline"] as? String)?.let(
                    org.racedaydreams.storage.FrozenGymWorkoutJson::decode
                ),
                (store[prefix + "skipped"] as? String)?.split("\n").orEmpty().toSet(),
            )
        } catch (_: IllegalArgumentException) {
            clear()
            null
        } catch (_: IllegalStateException) {
            clear()
            null
        }
    }

    fun write(snapshot: Snapshot) {
        store[prefix + "date"] = snapshot.date
        store[prefix + "minutes"] = snapshot.minutes
        store[prefix + "notes"] = snapshot.notes
        if (snapshot.groups.isEmpty()) store.remove(prefix + "groups")
        else store[prefix + "groups"] = StrengthEvidenceJson.encodeExerciseSets(snapshot.groups)
        val current = snapshot.current
        if (current == null) store.remove(prefix + "current")
        else store[prefix + "current"] = current.id()
        if (current == null || snapshot.currentSets.isEmpty()) store.remove(prefix + "currentSets")
        else
            store[prefix + "currentSets"] =
                StrengthEvidenceJson.encodeExerciseSets(
                    listOf(StrengthSession.ExerciseSets(current, snapshot.currentSets))
                )
        store[prefix + "rpe"] = snapshot.rpe
        store[prefix + "active"] = snapshot.active.toString()
        store[prefix + "exerciseSaved"] = snapshot.exerciseSaved.toString()
        if (snapshot.blocks.isEmpty()) store.remove(prefix + "blocks")
        else
            store[prefix + "blocks"] =
                org.racedaydreams.storage.WorkoutStructureJson.writeRecords(snapshot.blocks)
        fun keep(field: String, value: String?) {
            if (value == null) store.remove(prefix + field) else store[prefix + field] = value
        }
        keep(
            "remembered",
            snapshot.remembered
                .takeIf { it.isNotEmpty() }
                ?.let(StrengthEvidenceJson::encodeRemembered),
        )
        keep(
            "outline",
            snapshot.outline?.let(org.racedaydreams.storage.FrozenGymWorkoutJson::encode),
        )
        keep("skipped", snapshot.skipped.takeIf { it.isNotEmpty() }?.joinToString("\n"))
        ENTRY_FIELDS.forEach { field ->
            val value = snapshot.entry[field]
            if (value.isNullOrEmpty()) store.remove("${prefix}entry.$field")
            else store["${prefix}entry.$field"] = value
        }
    }

    fun clear() {
        (listOf(
                "date",
                "minutes",
                "notes",
                "groups",
                "current",
                "currentSets",
                "rpe",
                "active",
                "exerciseSaved",
                "blocks",
                "remembered",
                "outline",
                "skipped",
            ) + ENTRY_FIELDS.map { "entry.$it" })
            .forEach { store.remove(prefix + it) }
    }

    companion object {
        internal val ENTRY_FIELDS =
            listOf(
                "load",
                "unit",
                "measure",
                "effort",
                "measures",
                "rir",
                "warmUp",
                "dropSet",
                "setting",
                "loadBasis",
                "configuration",
                "editing",
                "dirty",
            )
    }
}
