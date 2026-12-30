package org.racedaydreams.coach

import kotlin.test.*
import org.racedaydreams.domain.strength.ExerciseExclusionRepository.Reason

class ExercisePickerTest {
    @Test
    fun legacyManualPickerOmitsExcludedDefaultsButRetainsExplicitAliasSearch() {
        val excluded =
            org.racedaydreams.domain.strength.ExerciseExclusionRepository.Exclusion(
                "romanian-deadlift",
                Reason.PREFERENCE,
                java.time.Instant.parse("2026-12-30T09:00:00Z"),
            )
        val state = CoachUiState(loading = false, exerciseExclusions = listOf(excluded))
        assertFalse(exerciseFindings(state, "").rows.any { it.id() == excluded.exerciseId() })
        assertTrue(exerciseFindings(state, "RDL").rows.any { it.id() == excluded.exerciseId() })
        val restored = state.copy(exerciseExclusions = emptyList())
        assertTrue(exerciseFindings(restored, "").rows.any { it.id() == excluded.exerciseId() })
        assertEquals(state.exercises, restored.exercises)
    }
}
