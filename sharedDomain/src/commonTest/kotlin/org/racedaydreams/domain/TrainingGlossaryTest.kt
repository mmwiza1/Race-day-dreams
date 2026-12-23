package org.racedaydreams.domain

import kotlin.test.*
import org.racedaydreams.domain.presentation.TrainingGlossary
import org.racedaydreams.domain.presentation.TrainingGlossary.Term

class TrainingGlossaryTest {
    @Test
    fun everyWordIsExplainedBrieflyOnce() {
        assertEquals(Term.entries.size, Term.entries.map { it.title }.toSet().size)
        Term.entries.forEach { assertTrue(it.text.length in 40..260, it.name) }
    }

    @Test
    fun estimatesAreNeverPresentedAsMeasured() {
        assertContains(Term.ESTIMATED_MAX.text, "not a lift you have done")
        assertContains(Term.RIR.text, "estimate")
        assertContains(Term.GRADES.text, "approximate")
        assertContains(Term.RECOVERY.text, "not a medical assessment")
    }

    @Test
    fun aRunExplainsItsOwnWord() {
        assertEquals(
            Term.TEMPO,
            TrainingGlossary.forRun(WorkoutCategory.TEMPO_THRESHOLD_RUN).first(),
        )
        WorkoutCategory.entries.forEach { assertTrue(TrainingGlossary.forRun(it).isNotEmpty()) }
    }
}
