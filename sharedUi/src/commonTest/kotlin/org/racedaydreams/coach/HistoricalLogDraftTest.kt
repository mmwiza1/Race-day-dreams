package org.racedaydreams.coach

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.racedaydreams.coach.strength.GymNowRetainedState
import org.racedaydreams.coach.strength.HistoricalLogDraft
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.StrengthSession

/** 0.25 Part 8G.2 (F25-21): the past-workout draft survives a new store reader (process death). */
class HistoricalLogDraftTest {
    private class MemoryStore : GymNowRetainedState {
        val values = mutableMapOf<String, Any?>()

        override fun get(key: String) = values[key]

        override fun set(key: String, value: Any?) {
            values[key] = value
        }

        override fun remove(key: String) {
            values.remove(key)
        }

        override fun strings(key: String) = (values[key] as? List<*>)?.filterIsInstance<String>()
    }

    private val loaded = ExerciseCatalog.exercises().first { it.measurement().name == "LOAD_REPS" }
    private val other =
        ExerciseCatalog.exercises().first {
            it.measurement().name == "LOAD_REPS" && it.id() != loaded.id()
        }

    private fun set(id: String, reps: Int, kg: Double) =
        StrengthSession.SetEntry(id, reps, kg, null, false, null, null)

    @Test
    fun savedGroupsAndTheExerciseInProgressAreRestored() {
        val store = MemoryStore()
        val snapshot =
            HistoricalLogDraft.Snapshot(
                "2026-12-01",
                "45",
                "felt good",
                listOf(StrengthSession.ExerciseSets(loaded, listOf(set("a", 5, 100.0)))),
                other,
                listOf(set("b", 8, 40.0)),
            )
        HistoricalLogDraft(store, null).write(snapshot)
        val restored = HistoricalLogDraft(store, null).read(ExerciseCatalog.exercises())
        assertEquals(snapshot.date, restored?.date)
        assertEquals(snapshot.minutes, restored?.minutes)
        assertEquals(snapshot.notes, restored?.notes)
        assertEquals(loaded.id(), restored?.groups?.single()?.exercise()?.id())
        assertEquals(100.0, restored?.groups?.single()?.sets()?.single()?.kilograms())
        assertEquals(other.id(), restored?.current?.id())
        assertEquals(8, restored?.currentSets?.single()?.reps())
        // Drafts for different targets are separate, and clearing removes everything.
        assertNull(HistoricalLogDraft(store, "workout-1").read(ExerciseCatalog.exercises()))
        HistoricalLogDraft(store, null).clear()
        assertEquals(emptyMap(), store.values)
    }

    @Test
    fun unreadableDraftsAreDroppedRatherThanCrashing() {
        val store = MemoryStore()
        store.values["log.new.date"] = "2026-12-01"
        store.values["log.new.groups"] = "{not json"
        assertNull(HistoricalLogDraft(store, null).read(ExerciseCatalog.exercises()))
        assertEquals(emptyMap(), store.values)
    }
}
