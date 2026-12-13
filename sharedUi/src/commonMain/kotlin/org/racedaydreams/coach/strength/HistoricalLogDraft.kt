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
class HistoricalLogDraft(private val store: GymNowRetainedState, editingId: String?) {
    data class Snapshot(
        val date: String,
        val minutes: String,
        val notes: String,
        val groups: List<StrengthSession.ExerciseSets>,
        val current: StrengthExercise?,
        val currentSets: List<StrengthSession.SetEntry>,
    )

    private val prefix = "log.${editingId ?: "new"}."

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
    }

    fun clear() {
        listOf("date", "minutes", "notes", "groups", "current", "currentSets").forEach {
            store.remove(prefix + it)
        }
    }
}
