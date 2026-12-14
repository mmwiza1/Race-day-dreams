package org.racedaydreams.coach

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import org.racedaydreams.coach.strength.GymSetDraft
import org.racedaydreams.coach.strength.SharedGymNowCoordinator
import org.racedaydreams.coach.strength.historicalSetText
import org.racedaydreams.coach.strength.parseIsoDate
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseConventions
import org.racedaydreams.domain.strength.StrengthSession

/** 0.24 Part 7D: the shared past-workout log reads sets exactly as Gym Now does. */
class HistoricalStrengthLogTest {
    private val perSide =
        ExerciseCatalog.exercises().first {
            ExerciseConventions.count(it.id()) == ExerciseConventions.Count.EACH_SIDE &&
                it.measurement().name == "LOAD_REPS"
        }

    @Test
    fun draftSetMatchesGymNowRulesAndStampsDetails() {
        val set =
            SharedGymNowCoordinator.gymDraftSet(
                perSide,
                GymSetDraft("a", kilograms = "12.5", repetitions = "8", dropSet = true),
                MassUnit.KG,
            )
        assertEquals(8, set.reps())
        assertEquals(12.5, set.kilograms())
        assertEquals(true, set.dropSet())
        assertEquals(ExerciseConventions.Count.EACH_SIDE, set.countBasis())
    }

    @Test
    fun marchDraftAndSavedEditKeepTheEquipmentConfiguration() {
        val march = ExerciseCatalog.definition("overhead-march")!!.exercise()
        val draft =
            GymSetDraft(
                "march-set",
                kilograms = "12",
                repetitions = "8",
                configuration = "double-kettlebell",
            )
        val set = SharedGymNowCoordinator.gymDraftSet(march, draft, MassUnit.KG)
        val revised =
            SharedGymNowCoordinator.gymDraftSet(
                march,
                draft.copy(repetitions = "9"),
                MassUnit.KG,
                set,
            )
        assertEquals("double-kettlebell", revised.configuration())
        assertEquals(set.id(), revised.id())
        assertEquals(9, revised.reps())
        assertEquals(ExerciseConventions.Load.EACH_IMPLEMENT, revised.loadBasis())
        val old = set.withConfiguration(null)
        val legacyEdit =
            SharedGymNowCoordinator.gymDraftSet(
                march,
                draft.copy(configuration = null),
                MassUnit.KG,
                old,
            )
        assertNull(legacyEdit.configuration())
        assertEquals(
            "12.0 kg each × 8 reps/side · Configuration not recorded",
            historicalSetText(legacyEdit, MassUnit.KG, march.id()) { it.toString() },
        )
    }

    @Test
    fun invalidNumbersAreRejected() {
        assertFailsWith<IllegalArgumentException> {
            SharedGymNowCoordinator.gymDraftSet(
                perSide,
                GymSetDraft("a", kilograms = "x", repetitions = "8"),
                MassUnit.KG,
            )
        }
    }

    @Test
    fun legacySetTextHasNoInventedSuffixes() {
        val legacy = StrengthSession.SetEntry("s", 10, 20.0, null, false, null, null, null)
        assertEquals("20.0 kg × 10 reps", historicalSetText(legacy, MassUnit.KG) { it.toString() })
    }

    @Test
    fun isoDatesParseStrictly() {
        assertEquals("2026-12-05", parseIsoDate("2026-12-05").toString())
        assertNull(parseIsoDate("2026-13-05"))
        assertNull(parseIsoDate("5 Dec"))
    }
}
